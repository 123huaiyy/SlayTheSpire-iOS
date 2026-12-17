#!/usr/bin/env python3
"""Reproducible Java build & test script for SlayTheSpire-iOS (Windows/macOS/Linux).
Builds without Gradle/Maven daemon by caching exact Maven Central artifacts in java/libs/cache/:
  - java/build/gdx-ios-sdl2.jar
  - java/build/sts1-boot.jar
  - java/build/modthespire.jar
  - java/build/sts1-runtime-compat.jar
  - Optional test runner (--test) and fat runtime deps bundle (--bundle-deps)
"""

import argparse
import hashlib
import os
import pathlib
import shutil
import subprocess
import sys
import urllib.request
import zipfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
JAVA_DIR = ROOT / "java"
CACHE_DIR = JAVA_DIR / "libs" / "cache"
OUT_DIR = JAVA_DIR / "build"

MAVEN_DEPS = [
    # (group, artifact, version, scope: 'compile'|'runtime')
    ("com.badlogicgames.gdx", "gdx", "1.9.5", "compile"),
    ("com.badlogicgames.gdx", "gdx-freetype", "1.9.5", "compile"),
    ("org.ow2.asm", "asm", "9.7", "runtime"),
    ("org.ow2.asm", "asm-commons", "9.7", "runtime"),
    ("org.ow2.asm", "asm-tree", "9.7", "runtime"),
    ("org.ow2.asm", "asm-util", "9.7", "runtime"),
    ("org.javassist", "javassist", "3.29.2-GA", "runtime"),
    ("org.scannotation", "scannotation", "1.0.3", "runtime"),
    ("com.google.code.gson", "gson", "2.8.9", "runtime"),
    ("com.vdurmont", "semver4j", "2.2.0", "runtime"),
    ("org.apache.commons", "commons-lang3", "3.7", "runtime"),
    ("commons-logging", "commons-logging", "1.2", "runtime"),
    ("org.jetbrains.kotlin", "kotlin-stdlib", "1.4.10", "runtime"),
    ("org.jetbrains.kotlin", "kotlin-stdlib-common", "1.4.10", "runtime"),
    ("org.jetbrains.kotlin", "kotlin-reflect", "1.4.10", "runtime"),
]


def ensure_maven_jars():
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    jars = {}
    for group, artifact, version, scope in MAVEN_DEPS:
        fname = f"{artifact}-{version}.jar"
        dest = CACHE_DIR / fname
        if not dest.is_file() or dest.stat().st_size < 1024:
            url = (
                "https://repo1.maven.org/maven2/"
                + group.replace(".", "/")
                + f"/{artifact}/{version}/{fname}"
            )
            print(f"[deps] downloading {url}")
            req = urllib.request.Request(url, headers={"User-Agent": "SlayTheSpire-iOS/1.0"})
            with urllib.request.urlopen(req, timeout=60) as resp:
                dest.write_bytes(resp.read())
        jars[artifact] = (dest, scope)
    return jars


def find_jdk_tool(name: str) -> str:
    java_home = os.environ.get("JAVA_HOME", "")
    if java_home:
        cand = pathlib.Path(java_home) / "bin" / (name + (".exe" if os.name == "nt" else ""))
        if cand.is_file():
            return str(cand)
    exe = shutil.which(name)
    if exe:
        return exe
    for win_jdk in sorted(pathlib.Path(r"C:\Program Files\Eclipse Adoptium").glob("jdk-*/bin")):
        cand = win_jdk / f"{name}.exe"
        if cand.is_file():
            return str(cand)
    raise FileNotFoundError(f"Cannot locate JDK tool: {name}")


def pack_jar(
    out_jar: pathlib.Path,
    classes_dirs: list[pathlib.Path],
    res_dirs: list[pathlib.Path] | None = None,
    extra_jars_to_merge: list[pathlib.Path] | None = None,
):
    out_jar.parent.mkdir(parents=True, exist_ok=True)
    if out_jar.exists():
        out_jar.unlink()
    written = set()
    with zipfile.ZipFile(out_jar, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as zout:
        # 1. Module classes win first
        for cdir in classes_dirs:
            if cdir.is_dir():
                for f in sorted(cdir.rglob("*")):
                    if f.is_file():
                        rel = f.relative_to(cdir).as_posix()
                        if rel not in written:
                            written.add(rel)
                            zout.write(f, rel)
        # 2. Module resources overwrite/win next
        if res_dirs:
            for rd in res_dirs:
                if rd.is_dir():
                    for rf in sorted(rd.rglob("*")):
                        if rf.is_file():
                            rel = rf.relative_to(rd).as_posix()
                            if rel not in written:
                                written.add(rel)
                                zout.write(rf, rel)
        # 3. Shaded dependencies fill remaining entries without disk extraction
        if extra_jars_to_merge:
            for dep_jar in extra_jars_to_merge:
                with zipfile.ZipFile(dep_jar, "r") as zf:
                    for info in zf.infolist():
                        if info.is_dir():
                            continue
                        norm = info.filename.replace("\\", "/")
                        if norm in written or norm == "module-info.class" or norm.startswith("META-INF/versions/"):
                            continue
                        if norm.startswith("META-INF/") and (
                            norm.endswith(".SF") or norm.endswith(".DSA") or norm.endswith(".RSA") or norm == "META-INF/MANIFEST.MF"
                        ):
                            continue
                        low = norm.lower()
                        if low.endswith((".dll", ".so", ".dylib", ".jnilib")):
                            continue
                        written.add(norm)
                        zout.writestr(norm, zf.read(info))
    print(f"[build] -> {out_jar} ({out_jar.stat().st_size:,} bytes)")


def compile_module(
    javac: str,
    jar_tool: str,
    src_dirs: list[pathlib.Path],
    classpath: list[pathlib.Path],
    out_jar: pathlib.Path,
    classes_dir: pathlib.Path,
    res_dirs: list[pathlib.Path] | None = None,
    extra_jars_to_merge: list[pathlib.Path] | None = None,
    release: str = "8",
):
    if classes_dir.exists():
        shutil.rmtree(classes_dir)
    classes_dir.mkdir(parents=True, exist_ok=True)

    sources = []
    for sd in src_dirs:
        if sd.is_dir():
            sources.extend(sorted(str(p) for p in sd.rglob("*.java")))
    if not sources:
        raise RuntimeError(f"No Java sources in {src_dirs}")

    argfile = classes_dir.parent / f"{out_jar.stem}.sources.txt"
    rel_sources = [os.path.relpath(s, ROOT).replace(os.sep, "/") for s in sources]
    argfile.write_text("\n".join(f'"{s}"' for s in rel_sources), encoding="utf-8")

    cp_str = os.pathsep.join(str(p) for p in classpath if p.exists())
    cmd = [javac, "-g", "-parameters", "--release", release, "-encoding", "UTF-8", "-Xlint:none", "-d", str(classes_dir)]
    if cp_str:
        cmd += ["-cp", cp_str]
    cmd.append(f"@{argfile}")
    print(f"[build] compiling {out_jar.name} ({len(sources)} files)...")
    subprocess.run(cmd, cwd=str(ROOT), check=True)
    pack_jar(out_jar, [classes_dir], res_dirs=res_dirs, extra_jars_to_merge=extra_jars_to_merge)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--test", action="store_true", help="Compile and run unit & integration tests")
    parser.add_argument("--game-jar", default="", help="Optional path to desktop-1.0.jar for integration tests")
    args = parser.parse_args()

    javac = find_jdk_tool("javac")
    jar_tool = find_jdk_tool("jar")
    java_tool = find_jdk_tool("java")
    deps = ensure_maven_jars()

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    gdx_jar = deps["gdx"][0]
    gdx_ft_jar = deps["gdx-freetype"][0]
    gson_jar = deps["gson"][0]
    asm_jars = [deps["asm"][0], deps["asm-commons"][0], deps["asm-tree"][0], deps["asm-util"][0]]
    mts_deps = [
        deps["javassist"][0],
        deps["scannotation"][0],
        deps["semver4j"][0],
        deps["commons-lang3"][0],
        deps["commons-logging"][0],
        deps["kotlin-stdlib"][0],
        deps["kotlin-stdlib-common"][0],
        deps["kotlin-reflect"][0],
    ]

    # 1. gdx-ios-sdl2.jar (LibGDX iOS backend + shaded GDX 1.9.5/FreeType + LWJGL/Steam/Discord/Java8 shims)
    gdx_ios_jar = OUT_DIR / "gdx-ios-sdl2.jar"
    compile_module(
        javac, jar_tool,
        src_dirs=[JAVA_DIR / "gdx-ios-sdl2" / "src"],
        classpath=[gdx_jar, gdx_ft_jar, gson_jar],
        out_jar=gdx_ios_jar,
        classes_dir=OUT_DIR / "classes-gdx",
        res_dirs=[JAVA_DIR / "gdx-ios-sdl2" / "resources"],
        extra_jars_to_merge=[gdx_jar, gdx_ft_jar],
    )

    # 2. sts1-compile-stubs.jar (tiny open-source StS1 signature stubs used ONLY at compile time)
    stubs_jar = OUT_DIR / "sts1-compile-stubs.jar"
    compile_module(
        javac, jar_tool,
        src_dirs=[JAVA_DIR / "sts1-compile-stubs" / "src"],
        classpath=[gdx_jar, gdx_ft_jar, gdx_ios_jar],
        out_jar=stubs_jar,
        classes_dir=OUT_DIR / "classes-stubs",
    )

    # 3. modthespire.jar + corepatches.jar (corepatches goes inside modthespire.jar as /corepatches.jar!)
    mts_src = JAVA_DIR / "modthespire" / "src"
    mts_patches_src = mts_src / "com" / "evacipated" / "cardcrawl" / "modthespire" / "patches"

    # Collect core non-patch MTS java sources
    mts_core_classes = OUT_DIR / "classes-mts-core"
    if mts_core_classes.exists():
        shutil.rmtree(mts_core_classes)
    mts_core_classes.mkdir(parents=True, exist_ok=True)
    all_mts_java = sorted(mts_src.rglob("*.java"))
    patch_sources = [p for p in all_mts_java if mts_patches_src in p.parents]
    core_sources = [p for p in all_mts_java if mts_patches_src not in p.parents]

    mts_cp = os.pathsep.join(str(p) for p in ([gdx_jar, gdx_ios_jar, gson_jar, stubs_jar] + asm_jars + mts_deps) if p.exists())
    core_arg = OUT_DIR / "mts-core.sources.txt"
    core_arg.write_text("\n".join(f'"{os.path.relpath(p, ROOT).replace(os.sep, "/")}"' for p in core_sources), encoding="utf-8")
    print(f"[build] compiling ModTheSpire core ({len(core_sources)} files)...")
    subprocess.run([javac, "-g", "-parameters", "--release", "8", "-encoding", "UTF-8", "-Xlint:none", "-d", str(mts_core_classes), "-cp", mts_cp, f"@{core_arg}"], cwd=str(ROOT), check=True)

    # Compile corepatches.jar against core MTS + stubs + libs
    corepatches_classes = OUT_DIR / "classes-corepatches"
    if corepatches_classes.exists():
        shutil.rmtree(corepatches_classes)
    corepatches_classes.mkdir(parents=True, exist_ok=True)
    cp_arg = OUT_DIR / "mts-corepatches.sources.txt"
    cp_arg.write_text("\n".join(f'"{os.path.relpath(p, ROOT).replace(os.sep, "/")}"' for p in patch_sources), encoding="utf-8")
    print(f"[build] compiling ModTheSpire corepatches.jar ({len(patch_sources)} files)...")
    subprocess.run([javac, "-g", "-parameters", "--release", "8", "-encoding", "UTF-8", "-Xlint:none", "-d", str(corepatches_classes), "-cp", str(mts_core_classes) + os.pathsep + mts_cp, f"@{cp_arg}"], cwd=str(ROOT), check=True)

    # Copy MTS icon into corepatches images/ui/icon.png just like pom.xml does
    mts_icon = JAVA_DIR / "modthespire" / "resources" / "assets" / "icon.png"
    if mts_icon.is_file():
        dst_icon = corepatches_classes / "images" / "ui" / "icon.png"
        dst_icon.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(mts_icon, dst_icon)

    corepatches_jar = OUT_DIR / "mts-extra-res" / "corepatches.jar"
    pack_jar(corepatches_jar, [corepatches_classes])

    mts_jar = OUT_DIR / "modthespire.jar"
    pack_jar(
        mts_jar,
        [mts_core_classes],
        res_dirs=[JAVA_DIR / "modthespire" / "resources", corepatches_jar.parent],
        extra_jars_to_merge=mts_deps + [gson_jar],
    )

    # 4. sts1-boot.jar (StS1SystemClassLoader + AutoCompat ASM Rewriter + Crash Sentinel + BootMain)
    boot_jar = OUT_DIR / "sts1-boot.jar"
    compile_module(
        javac, jar_tool,
        src_dirs=[JAVA_DIR / "sts1-boot-autocompact" / "src"],
        classpath=[gdx_jar, gdx_ios_jar, mts_jar, stubs_jar, gson_jar] + asm_jars,
        out_jar=boot_jar,
        classes_dir=OUT_DIR / "classes-boot",
        extra_jars_to_merge=asm_jars,
    )

    # 5. sts1-runtime-compat.jar (Bundled ModTheSpire compat mod: Touch Lift, 2F RMB, CJK lag, NarrowAspect, SaveRescue)
    compat_jar = OUT_DIR / "sts1-runtime-compat.jar"
    compile_module(
        javac, jar_tool,
        src_dirs=[JAVA_DIR / "sts1-runtime-compat" / "src"],
        classpath=[gdx_jar, gdx_ft_jar, gdx_ios_jar, mts_jar, boot_jar, stubs_jar, gson_jar],
        out_jar=compat_jar,
        classes_dir=OUT_DIR / "classes-compat",
        res_dirs=[JAVA_DIR / "sts1-runtime-compat" / "resources"],
    )

    if args.test:
        test_jar = OUT_DIR / "sts1-tests.jar"
        compile_module(
            javac, jar_tool,
            src_dirs=[JAVA_DIR / "sts1-tests" / "src"],
            classpath=[gdx_jar, gdx_ft_jar, gdx_ios_jar, mts_jar, boot_jar, compat_jar, stubs_jar, gson_jar] + asm_jars,
            out_jar=test_jar,
            classes_dir=OUT_DIR / "classes-tests",
        )
        test_cp = os.pathsep.join([str(test_jar), str(boot_jar), str(gdx_ios_jar), str(mts_jar), str(compat_jar), str(gdx_jar), str(gson_jar), str(stubs_jar)] + [str(j) for j in asm_jars])
        cmd = [java_tool, "-ea"]
        if args.game_jar and pathlib.Path(args.game_jar).is_file():
            cmd.append(f"-Dsts1.test.desktop_jar={args.game_jar}")
        cmd += ["-cp", test_cp, "io.sts1ios.tests.StS1TestSuite"]
        print(f"[test] running StS1TestSuite...")
        subprocess.run(cmd, cwd=str(ROOT), check=True)


if __name__ == "__main__":
    main()
