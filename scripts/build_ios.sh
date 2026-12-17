#!/usr/bin/env bash
# Compiles the native C/ObjC/Swift SlayTheSpire-iOS shell and packs an unsigned .ipa.
# Usage: scripts/build_ios.sh <jvm_dir> <deps_dir> <java_build_dir> <output_ipa>
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
JVM_DIR="${1:-$ROOT/build/jvm-ios}"
DEPS_DIR="${2:-$ROOT/build/deps-ios}"
JAVA_BUILD="${3:-$ROOT/java/build}"
OUT_IPA="${4:-$ROOT/dist/StS1-iOS-Shell-unsigned.ipa}"
MIN_IOS="${MIN_IOS:-16.0}"

SDK="$(xcrun --sdk iphoneos --show-sdk-path)"
CC="$(xcrun --sdk iphoneos -f clang)"
CXX="$(xcrun --sdk iphoneos -f clang++)"
SWIFTC="$(xcrun --sdk iphoneos -f swiftc)"
SWIFT_TOOLCHAIN_LIB="$(cd "$(dirname "$SWIFTC")/../lib/swift/iphoneos" && pwd)"

test -d "$JVM_DIR/runtime" || { echo "Missing OpenJDK runtime at $JVM_DIR/runtime" >&2; exit 2; }
test -f "$JVM_DIR/lib/libOpenJDK.a" || { echo "Missing libOpenJDK.a at $JVM_DIR/lib/libOpenJDK.a" >&2; exit 2; }
for lib in libopenal.a libfreetype.a liblzma.a libarchive.a libgdx_ios_native.a; do
    test -f "$DEPS_DIR/lib/$lib" || { echo "Missing dep static lib: $DEPS_DIR/lib/$lib" >&2; exit 2; }
done
for jar in sts1-boot.jar gdx-ios-sdl2.jar modthespire.jar sts1-runtime-compat.jar; do
    test -f "$JAVA_BUILD/$jar" || { echo "Missing Java artifact: $JAVA_BUILD/$jar" >&2; exit 2; }
done

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

OBJ_DIR="$WORK/objs"
PAYLOAD_DIR="$WORK/Payload"
APP_DIR="$PAYLOAD_DIR/SlayTheSpire.app"
mkdir -p "$OBJ_DIR" "$APP_DIR" "$(dirname "$OUT_IPA")"

JVM_INC_OS="$JVM_DIR/include/ios"
if [ ! -d "$JVM_INC_OS" ] && [ -d "$JVM_DIR/include/darwin" ]; then
    JVM_INC_OS="$JVM_DIR/include/darwin"
fi

COMMON_INC=(
    -I"$ROOT/native"
    -I"$ROOT/native/workshop/SwiftSteam"
    -I"$JVM_DIR/include"
    -I"$JVM_INC_OS"
    -I"$DEPS_DIR/include"
    -I"$DEPS_DIR/include/freetype2"
    -I"$DEPS_DIR/src"
)

C_FLAGS=(
    -isysroot "$SDK" -arch arm64 -miphoneos-version-min="$MIN_IOS"
    -O2 -fvisibility=default -DGLES_SILENCE_DEPRECATION
    -Wall -Wextra -Wno-unused-parameter -Wno-unused-function
    "${COMMON_INC[@]}"
)

OBJC_FLAGS=(
    "${C_FLAGS[@]}" -fobjc-arc
)

C_SRCS=(
    "$ROOT/native/SVZipArchive.c"
    "$ROOT/native/gdx_jni_bridge.c"
    "$ROOT/native/sts1_audio_openal.c"
    "$ROOT/native/sts1_register_natives.c"
    "$ROOT/native/workshop/SwiftSteam/chunk_zip.c"
    "$ROOT/native/workshop/SwiftSteam/lzma_shim.c"
    "$ROOT/native/workshop/SwiftSteam/zstd_edu.c"
)

OBJC_SRCS=(
    "$ROOT/native/sts1_host.m"
    "$ROOT/native/main_bridge.m"
    "$ROOT/native/SVArchiveExtractor.m"
    "$ROOT/native/SVDownloader.m"
)

OBJS=()
echo "::group::Compile C/ObjC sources"
for src in "${C_SRCS[@]}"; do
    obj="$OBJ_DIR/$(basename "$src" .c).c.o"
    echo "  CC  $(basename "$src")"
    "$CC" "${C_FLAGS[@]}" -c "$src" -o "$obj"
    OBJS+=( "$obj" )
done

for src in "${OBJC_SRCS[@]}"; do
    obj="$OBJ_DIR/$(basename "$src" .m).m.o"
    echo "  OBJC $(basename "$src")"
    "$CC" "${OBJC_FLAGS[@]}" -c "$src" -o "$obj"
    OBJS+=( "$obj" )
done
echo "::endgroup::"

echo "::group::Compile Swift UI & Workshop sources"
SWIFT_SRCS=()
while IFS= read -r -d '' f; do
    SWIFT_SRCS+=( "$f" )
done < <(find "$ROOT/native/workshop" "$ROOT/native/ui" -type f -name '*.swift' -print0 | sort -z)

SWIFT_OBJ="$OBJ_DIR/sts1_swift.o"
"$SWIFTC" \
    -target "arm64-apple-ios${MIN_IOS}" \
    -sdk "$SDK" \
    -O -whole-module-optimization -parse-as-library \
    -module-name SlayTheSpire \
    -import-objc-header "$ROOT/native/StS1-Bridging-Header.h" \
    -I"$ROOT/native" \
    -I"$ROOT/native/workshop/SwiftSteam" \
    -I"$DEPS_DIR/include" \
    -emit-object -o "$SWIFT_OBJ" \
    "${SWIFT_SRCS[@]}"
OBJS+=( "$SWIFT_OBJ" )
echo "::endgroup::"

echo "::group::Link SlayTheSpire Mach-O binary"
"$CXX" \
    -isysroot "$SDK" -arch arm64 -miphoneos-version-min="$MIN_IOS" \
    -dead_strip_dylibs \
    -Wl,-export_dynamic \
    -Wl,-rpath,/usr/lib/swift \
    -Wl,-u,_sts1_swift_attach_scene \
    -Wl,-u,_sts1_swift_notify_screen_tap \
    -Wl,-u,_sts1_swift_notify_controller_state \
    -Wl,-u,_sts1_swift_set_loading_progress \
    -Wl,-u,_sts1_swift_show_fatal_error \
    "${OBJS[@]}" \
    -Wl,-force_load,"$JVM_DIR/lib/libOpenJDK.a" \
    -Wl,-force_load,"$DEPS_DIR/lib/libgdx_ios_native.a" \
    "$DEPS_DIR/lib/libfreetype.a" \
    "$DEPS_DIR/lib/libopenal.a" \
    "$DEPS_DIR/lib/libarchive.a" \
    "$DEPS_DIR/lib/liblzma.a" \
    -L"$SWIFT_TOOLCHAIN_LIB" -L"$SDK/usr/lib/swift" \
    -framework UIKit \
    -framework Foundation \
    -framework OpenGLES \
    -framework QuartzCore \
    -framework CoreGraphics \
    -framework CoreAudio \
    -framework AudioToolbox \
    -framework AVFoundation \
    -framework GameController \
    -framework WebKit \
    -framework Security \
    -framework UniformTypeIdentifiers \
    -framework CoreServices \
    -framework SystemConfiguration \
    -framework Network \
    -lz -lbz2 -liconv -lc++ -lm \
    -o "$APP_DIR/SlayTheSpire"

chmod 0755 "$APP_DIR/SlayTheSpire"
ls -lh "$APP_DIR/SlayTheSpire"
echo "Checking required exported JNI symbols:"
xcrun nm -gU "$APP_DIR/SlayTheSpire" | grep -E '_JNI_OnLoad_(java|gdx|gdx_freetype|sts1ios)$|_VerifyClassForMajorVersion$|_sts1_swift_attach_scene$' || true
echo "::endgroup::"

echo "::group::Assemble unsigned SlayTheSpire.app bundle & shell IPA"
cp "$ROOT/native/Info.plist" "$APP_DIR/Info.plist"
plutil -convert binary1 "$APP_DIR/Info.plist" 2>/dev/null || true

cp -R "$JVM_DIR/runtime" "$APP_DIR/runtime"
if [ -f "$JVM_DIR/RuntimePatch.jar" ]; then
    cp "$JVM_DIR/RuntimePatch.jar" "$APP_DIR/RuntimePatch.jar"
fi

cp "$JAVA_BUILD/sts1-boot.jar" "$APP_DIR/sts1-boot.jar"
cp "$JAVA_BUILD/gdx-ios-sdl2.jar" "$APP_DIR/gdx-ios-sdl2.jar"
cp "$JAVA_BUILD/modthespire.jar" "$APP_DIR/modthespire.jar"
cp "$JAVA_BUILD/sts1-runtime-compat.jar" "$APP_DIR/sts1-runtime-compat.jar"

# Generate clean valid PNG placeholder icons (overwritten by package_local_ipa.ps1 from user's game files)
python3 - "$APP_DIR" <<'PY'
import pathlib, struct, zlib, sys
app_dir = pathlib.Path(sys.argv[1])
def make_png(w, h, rgba=(18, 22, 34, 255)):
    row = b"\x00" + bytes(rgba) * w
    raw = zlib.compress(row * h, 6)
    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xffffffff)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) + chunk(b"IDAT", raw) + chunk(b"IEND", b"")

for name, sz in [
    ("AppIcon60x60@2x.png", 120),
    ("AppIcon60x60@3x.png", 180),
    ("AppIcon76x76@2x~ipad.png", 152),
    ("AppIcon83.5x83.5@2x~ipad.png", 167),
]:
    (app_dir / name).write_bytes(make_png(sz, sz))
PY

ABS_OUT="$(cd "$(dirname "$OUT_IPA")" && pwd)/$(basename "$OUT_IPA")"
rm -f "$ABS_OUT"
(cd "$WORK" && zip -q -r -y "$ABS_OUT" Payload)
ls -lh "$ABS_OUT"
echo "::endgroup::"
