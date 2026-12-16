#!/usr/bin/env bash
# Builds static OpenJDK Mobile Zero libraries (ios-aarch64-zero-release),
# jlink runtime image, and PollingWatchService RuntimePatch.jar.
# Usage: jvm/build_openjdk_ios.sh <output_dir>
set -euo pipefail

OUT="$(mkdir -p "$1" && cd "$1" && pwd)"
MIN_IOS="${MIN_IOS:-16.0}"
WORK="${OPENJDK_BUILD_WORK:-$(mktemp -d)}"
CLEANUP_WORK=0
if [ -z "${OPENJDK_BUILD_WORK:-}" ]; then
    CLEANUP_WORK=1
fi
trap '[ "$CLEANUP_WORK" = "1" ] && rm -rf "$WORK"' EXIT

for cmd in xcodebuild xcrun git python3 javac jar gmake autoconf; do
    command -v "$cmd" >/dev/null 2>&1 || { echo "Missing required tool: $cmd" >&2; exit 2; }
done

MOBILE_COMMIT="c13417aa36f8f44755d0984b58aa735d0b41f233"
LIBFFI_SHA256="4f39fd1d53fbd69d1bdbd915413077d130daa3f6792d1b3a03a690a9cbd4dea3"
LIBFFI_URL="https://github.com/openjdk-mobile/ios-tools/releases/download/libffi-build/libffi-ios.zip"

mkdir -p "$OUT/lib" "$OUT/include" "$WORK"

if [ -d "$OUT/runtime" ] && [ -f "$OUT/lib/libOpenJDK.a" ] && [ -f "$OUT/RuntimePatch.jar" ] && [ -f "$OUT/module-check.json" ]; then
    echo "OpenJDK iOS Zero artifacts already present in $OUT; skipping rebuild."
    exit 0
fi

echo "::group::Checkout openjdk/mobile @ $MOBILE_COMMIT"
MOBILE_DIR="$WORK/mobile"
if [ ! -d "$MOBILE_DIR/.git" ]; then
    git init "$MOBILE_DIR"
    git -C "$MOBILE_DIR" remote add origin https://github.com/openjdk/mobile.git
    git -C "$MOBILE_DIR" fetch --depth 1 origin "$MOBILE_COMMIT"
    git -C "$MOBILE_DIR" checkout --detach FETCH_HEAD
fi
test "$(git -C "$MOBILE_DIR" rev-parse HEAD)" = "$MOBILE_COMMIT"
echo "::endgroup::"

echo "::group::Apply OpenJDK Mobile iOS Zero patches"
python3 - "$MOBILE_DIR" <<'PY'
import pathlib, sys
mobile = pathlib.Path(sys.argv[1])

# 1. Exclude macOS/AArch64 JIT WX helpers consistently when building Zero.
p = mobile / "src/hotspot/share/utilities/macros.hpp"
s = p.read_text()
before = """#define MACOS_AARCH64_ONLY(x) MACOS_ONLY(AARCH64_ONLY(x))
#if defined(__APPLE__) && defined(AARCH64)
#define MACOS_AARCH64 1"""
after = """#define MACOS_AARCH64_ONLY(x) NOT_ZERO(MACOS_ONLY(AARCH64_ONLY(x)))
#if defined(__APPLE__) && defined(AARCH64) && !defined(ZERO)
#define MACOS_AARCH64 1"""
if before in s:
    assert s.count(before) == 1
    p.write_text(s.replace(before, after))
else:
    assert after in s, "Unexpected macros.hpp WX macro layout"

p = mobile / "src/hotspot/share/runtime/thread.inline.hpp"
s = p.read_text()
before = "#if defined(__APPLE__) && defined(AARCH64)"
after = "#ifdef MACOS_AARCH64"
if before in s:
    assert s.count(before) == 1
    p.write_text(s.replace(before, after))
else:
    assert after in s, "Unexpected thread.inline.hpp WX guard"

# 2. Implement ucontext_get_pc / ucontext_set_pc for Apple ARM64 BSD Zero signal chaining.
p = mobile / "src/hotspot/os_cpu/bsd_zero/os_bsd_zero.cpp"
s = p.read_text()
before = "#if defined(AARCH64) && defined(__APPLE__)"
after = "#ifdef MACOS_AARCH64"
if before in s:
    assert s.count(before) == 1
    s = s.replace(before, after)
else:
    assert after in s, "Unexpected os_bsd_zero.cpp WX guard"

before_uc = """address os::Posix::ucontext_get_pc(const ucontext_t* uc) {
  ShouldNotCallThis();
  return nullptr;
}

void os::Posix::ucontext_set_pc(ucontext_t * uc, address pc) {
  ShouldNotCallThis();
}"""
after_uc = """address os::Posix::ucontext_get_pc(const ucontext_t* uc) {
#if defined(__APPLE__) && defined(AARCH64)
  return (address)__darwin_arm_thread_state64_get_pc(uc->uc_mcontext->__ss);
#else
  ShouldNotCallThis();
  return nullptr;
#endif
}

void os::Posix::ucontext_set_pc(ucontext_t * uc, address pc) {
#if defined(__APPLE__) && defined(AARCH64)
  __darwin_arm_thread_state64_set_pc_fptr(uc->uc_mcontext->__ss, (void*)pc);
#else
  ShouldNotCallThis();
#endif
}"""
if before_uc in s:
    assert s.count(before_uc) == 1
    s = s.replace(before_uc, after_uc)
else:
    assert after_uc in s, "Unexpected os_bsd_zero.cpp ucontext layout"
p.write_text(s)

# 3. Honor JAVA_HOME from embedding app environment before bootstrap path lookup on __IOS__.
p = mobile / "src/hotspot/os/bsd/os_bsd.cpp"
s = p.read_text()
before_jh = "#endif\n    Arguments::set_java_home(buf);"
after_jh = """#endif
#ifdef __IOS__
    // JNI embedding initializes the bootstrap path before parsing -D options.
    const char* ios_java_home = ::getenv("JAVA_HOME");
    Arguments::set_java_home((ios_java_home != nullptr && *ios_java_home) ? ios_java_home : buf);
#else
    Arguments::set_java_home(buf);
#endif"""
if after_jh not in s:
    assert s.count(before_jh) == 1, "Unexpected os_bsd.cpp java_home layout"
    p.write_text(s.replace(before_jh, after_jh))

# 4. Reserve Zero entry-descriptor code buffer without PROT_EXEC on __IOS__.
p = mobile / "src/hotspot/share/memory/memoryReserver.cpp"
s = p.read_text()
before_mr = """                                 ExecMem,
                                 mtCode);"""
after_mr = """#if defined(__IOS__) && defined(ZERO)
                                 // Zero interprets bytecode and does not JIT executable pages.
                                 !ExecMem,
#else
                                 ExecMem,
#endif
                                 mtCode);"""
if after_mr not in s:
    assert s.count(before_mr) == 1, "Unexpected memoryReserver.cpp layout"
    p.write_text(s.replace(before_mr, after_mr))

print("Applied all OpenJDK Mobile iOS Zero patches successfully.")
PY
echo "::endgroup::"

echo "::group::Download and verify libffi-ios"
SUPPORT_ROOT="$WORK/support"
mkdir -p "$SUPPORT_ROOT"
LIBFFI_ZIP="$WORK/libffi-ios.zip"
if [ ! -f "$LIBFFI_ZIP" ]; then
    curl -fsSL --retry 5 -o "$LIBFFI_ZIP" "$LIBFFI_URL"
fi
python3 - "$LIBFFI_ZIP" "$LIBFFI_SHA256" "$SUPPORT_ROOT" <<'PY'
import hashlib, pathlib, sys, zipfile
p = pathlib.Path(sys.argv[1])
expected = sys.argv[2]
out = pathlib.Path(sys.argv[3])
actual = hashlib.sha256(p.read_bytes()).hexdigest()
assert actual == expected, f"libffi SHA256 mismatch: {actual} != {expected}"
with zipfile.ZipFile(p) as z:
    for name in z.namelist():
        if name.startswith("/") or ".." in pathlib.PurePosixPath(name).parts:
            raise ValueError(f"Unsafe zip path: {name}")
    z.extractall(out)
PY
echo "::endgroup::"

IOS_SDK_ROOT="$(xcrun --sdk iphoneos --show-sdk-path)"
MAC_SDK_ROOT="$(xcrun --sdk macosx --show-sdk-path)"
VERSION_OPTS=( --with-version-opt=sts1-ios --with-vendor-name=StS1iOS )
BOOT_JDK_OPT=()
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
    BOOT_JDK_OPT=( --with-boot-jdk="$JAVA_HOME" )
fi

echo "::group::Build host macOS JDK (matching jmod/jlink)"
cd "$MOBILE_DIR"
HOST_ARCH="$(uname -m)"
if [ "$HOST_ARCH" = "arm64" ]; then
    HOST_CONF="macos-aarch64-server-release"
else
    HOST_CONF="macos-x86_64-server-release"
fi
HOST_JDK="$MOBILE_DIR/build/$HOST_CONF/images/jdk"
if [ ! -x "$HOST_JDK/bin/jlink" ]; then
    bash configure --with-conf-name="$HOST_CONF" --disable-warnings-as-errors \
        --with-jvm-variants=server --with-sysroot="$MAC_SDK_ROOT" \
        "${BOOT_JDK_OPT[@]}" "${VERSION_OPTS[@]}"
    gmake CONF="$HOST_CONF" images
fi
test -x "$HOST_JDK/bin/jmod" && test -x "$HOST_JDK/bin/jlink"
"$HOST_JDK/bin/java" -version
echo "::endgroup::"

echo "::group::Build iOS arm64 Zero static JDK libs & modules"
TARGET_CONF="ios-aarch64-zero-release"
DEVICE_ROOT="$MOBILE_DIR/build/$TARGET_CONF"
bash configure --with-conf-name="$TARGET_CONF" \
    --openjdk-target=aarch64-macos-ios --with-jvm-variants=zero \
    "${BOOT_JDK_OPT[@]}" "${VERSION_OPTS[@]}" \
    --disable-warnings-as-errors \
    --with-build-jdk="$HOST_JDK" \
    --with-sysroot="$IOS_SDK_ROOT" \
    --with-extra-cflags="-miphoneos-version-min=$MIN_IOS" \
    --with-extra-cxxflags="-miphoneos-version-min=$MIN_IOS" \
    --with-libffi-include="$SUPPORT_ROOT/include/ffi" \
    --with-libffi-lib="$SUPPORT_ROOT" \
    --with-cups-include="$MAC_SDK_ROOT/usr/include"

gmake CONF="$TARGET_CONF" \
    hotspot-zero-static-libs java.base-static-libs \
    java.management-static-libs jdk.management-static-libs \
    java.base-gendata java.base-copy \
    java.logging-java java.management-java java.naming-java java.security.sasl-java \
    java.sql-java java.transaction.xa-java java.xml-java jdk.management-java jdk.unsupported-java jdk.zipfs-java \
    java.desktop-java java.datatransfer-java java.prefs-java java.scripting-java java.rmi-java \
    java.instrument-java java.security.jgss-java

# Optional static libs if buildable cleanly in this JDK tree (prefs/instrument)
gmake CONF="$TARGET_CONF" java.prefs-static-libs java.instrument-static-libs || true
echo "::endgroup::"

echo "::group::Assemble jlink iOS runtime image and RuntimePatch.jar"
cd "$OUT"
rm -rf "$OUT/runtime" "$WORK/ios-jmods" "$WORK/module-data"
export DEVICE_ROOT HOST_JDK MOBILE_DIR OUT_DIR="$OUT" WORK_DIR="$WORK"
python3 - <<'PY'
import json, os, pathlib, shutil, subprocess

device = pathlib.Path(os.environ["DEVICE_ROOT"])
host = pathlib.Path(os.environ["HOST_JDK"])
mobile = pathlib.Path(os.environ["MOBILE_DIR"])
out = pathlib.Path(os.environ["OUT_DIR"])
work = pathlib.Path(os.environ["WORK_DIR"])

modules = [
    "java.base", "java.logging", "java.management", "java.naming", "java.security.sasl",
    "java.sql", "java.transaction.xa", "java.xml", "jdk.management", "jdk.unsupported", "jdk.zipfs",
    "java.desktop", "java.datatransfer", "java.prefs", "java.scripting", "java.rmi",
    "java.instrument", "java.security.jgss",
]
jmods = work / "ios-jmods"
jmods.mkdir(parents=True, exist_ok=True)

for module in modules:
    classes = device / "jdk/modules" / module
    if not (classes / "module-info.class").is_file():
        raise SystemExit(f"Missing compiled module {module}")
    args = [str(host / "bin/jmod"), "create", "--target-platform", "ios-aarch64", "--class-path", str(classes)]
    conf = device / "support/modules_conf" / module
    if conf.is_dir():
        args += ["--config", str(conf)]
    libs = device / "support/modules_libs" / module
    if libs.is_dir():
        staging = work / "module-data" / module
        for source in libs.rglob("*"):
            if source.is_file() and source.suffix not in {".so", ".dylib", ".a", ".dll", ".pdb", ".debuginfo"}:
                target = staging / source.relative_to(libs)
                target.parent.mkdir(parents=True, exist_ok=True)
                shutil.copy2(source, target)
        if staging.is_dir():
            args += ["--libs", str(staging)]
    modified = device / "support/modules_legal" / module
    original = mobile / "src" / module / "share/legal"
    notices = [device / "support/modules_legal/common", modified if modified.is_dir() else original]
    notices = [str(p) for p in notices if p.is_dir()]
    if notices:
        args += ["--legal-notices", os.pathsep.join(notices)]
    subprocess.run(args + [str(jmods / f"{module}.jmod")], check=True)

runtime_dir = out / "runtime"
subprocess.run([
    str(host / "bin/jlink"),
    "--module-path", str(jmods),
    "--add-modules", ",".join(modules),
    "--strip-debug", "--no-header-files", "--no-man-pages",
    "--output", str(runtime_dir),
], check=True)

release = (runtime_dir / "release").read_text()
module_line = next(x for x in release.splitlines() if x.startswith("MODULES="))
installed = set(module_line.split("=", 1)[1].strip('"').split())
missing = sorted(set(modules) - installed)
(out / "module-check.json").write_text(json.dumps({"missing": missing, "modules": sorted(installed)}, indent=2))
if missing:
    raise SystemExit("iOS runtime missing modules: " + ",".join(missing))

for filename in ["conf/security/java.security", "lib/tzdb.dat", "lib/modules"]:
    if not (runtime_dir / filename).is_file():
        raise SystemExit(f"Missing runtime data: {filename}")
for filename in ["LICENSE", "ASSEMBLY_EXCEPTION"]:
    shutil.copy2(mobile / filename, runtime_dir / filename)
(runtime_dir / "SOURCE.txt").write_text(
    "OpenJDK Mobile source: https://github.com/openjdk/mobile/tree/c13417aa36f8f44755d0984b58aa735d0b41f233\n"
)
(runtime_dir / "LOCAL-PATCHES.txt").write_text(
    "iOS Zero patches: macros.hpp, thread.inline.hpp, os_bsd_zero.cpp, os_bsd.cpp, memoryReserver.cpp + PollingWatchService RuntimePatch.jar\n"
)
PY

mkdir -p "$WORK/patch-source/sun/nio/fs" "$WORK/java-base-patch"
cp "$MOBILE_DIR/src/java.base/share/classes/sun/nio/fs/PollingWatchService.java" "$WORK/patch-source/sun/nio/fs/"
"$HOST_JDK/bin/javac" --patch-module java.base="$WORK/patch-source" -d "$WORK/java-base-patch" \
    "$WORK/patch-source/sun/nio/fs/PollingWatchService.java"
"$HOST_JDK/bin/jar" --create --file "$OUT/RuntimePatch.jar" -C "$WORK/java-base-patch" .
echo "::endgroup::"

echo "::group::Combine OpenJDK static archives -> libOpenJDK.a"
LIBRARIES=(
    "$DEVICE_ROOT/hotspot/variant-zero/libjvm/objs/static/libjvm.a"
    "$SUPPORT_ROOT/libffi.a"
)
for entry in java.base/java java.base/verify java.base/zip java.base/net java.base/nio java.base/jimage java.management/management jdk.management/management_ext; do
    mod="${entry%/*}"
    lib="${entry#*/}"
    native_lib="$DEVICE_ROOT/support/native/$mod/lib$lib/static/lib$lib.a"
    test -f "$native_lib" || { echo "Missing required iOS static lib: $native_lib" >&2; exit 3; }
    LIBRARIES+=( "$native_lib" )
done
for opt_entry in java.prefs/prefs java.instrument/instrument; do
    mod="${opt_entry%/*}"
    lib="${opt_entry#*/}"
    native_lib="$DEVICE_ROOT/support/native/$mod/lib$lib/static/lib$lib.a"
    if [ -f "$native_lib" ]; then
        LIBRARIES+=( "$native_lib" )
    fi
done

libtool -static -o "$OUT/lib/libOpenJDK.a" "${LIBRARIES[@]}"
cp "$DEVICE_ROOT"/jdk/include/*.h "$OUT/include/"
cp "$DEVICE_ROOT"/jdk/include/ios/*.h "$OUT/include/"

echo "Verify exported JNI_OnLoad_java and VerifyClassForMajorVersion symbols:"
xcrun nm -gU "$OUT/lib/libOpenJDK.a" | grep -E '(_JNI_OnLoad_java|_VerifyClassForMajorVersion)$' || true

ls -lh "$OUT/lib/libOpenJDK.a" "$OUT/RuntimePatch.jar"
du -sh "$OUT/runtime"
echo "::endgroup::"
