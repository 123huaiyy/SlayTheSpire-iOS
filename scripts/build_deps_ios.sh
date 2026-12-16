#!/usr/bin/env bash
# Builds static iOS arm64 native dependencies for SlayTheSpire-iOS:
#   - OpenAL-Soft 1.24.2 (CoreAudio backend)
#   - FreeType 2.13.3 (system zlib, no HarfBuzz/PNG/BZip2)
#   - liblzma 5.6.4 + libarchive 3.7.7 (ZIP/RAR4/RAR5/7Z/TAR)
#   - LibGDX 1.9.5 upstream JNI C/C++ natives (Gdx2DPixmap, ETC1, Matrix4, BufferUtils, FreeType)
#   - Single-header/file C libs: lz4 v1.10.0, stb_vorbis.c, dr_mp3.h
# Usage: scripts/build_deps_ios.sh <output_dir>
set -euo pipefail

OUT="$(mkdir -p "$1" && cd "$1" && pwd)"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

MIN_IOS="${MIN_IOS:-16.0}"
SDK="$(xcrun --sdk iphoneos --show-sdk-path)"
CC="$(xcrun --sdk iphoneos -f clang)"
CXX="$(xcrun --sdk iphoneos -f clang++)"
AR="$(xcrun --sdk iphoneos -f ar)"
export CMAKE_POLICY_VERSION_MINIMUM=3.5

mkdir -p "$OUT/lib" "$OUT/include/AL" "$OUT/include/freetype2" "$OUT/src/gdx-jni"

CMAKE_GEN=""
if command -v ninja >/dev/null 2>&1; then
    CMAKE_GEN="-G Ninja"
fi

echo "::group::Build OpenAL-Soft 1.24.2 (iOS arm64 static, CoreAudio)"
git clone --quiet --depth 1 --branch 1.24.2 https://github.com/kcat/openal-soft.git "$WORK/openal"
cmake -S "$WORK/openal" -B "$WORK/openal-build" $CMAKE_GEN \
    -DCMAKE_SYSTEM_NAME=iOS \
    -DCMAKE_OSX_SYSROOT="$SDK" \
    -DCMAKE_OSX_ARCHITECTURES=arm64 \
    -DCMAKE_OSX_DEPLOYMENT_TARGET="$MIN_IOS" \
    -DCMAKE_BUILD_TYPE=Release \
    -DLIBTYPE=STATIC \
    -DALSOFT_UTILS=OFF \
    -DALSOFT_EXAMPLES=OFF \
    -DALSOFT_TESTS=OFF \
    -DALSOFT_BACKEND_COREAUDIO=ON \
    -DALSOFT_EMBED_HRTF_DATA=OFF
cmake --build "$WORK/openal-build" --parallel
cp "$WORK/openal-build/libopenal.a" "$OUT/lib/libopenal.a"
cp "$WORK/openal/include/AL/"*.h "$OUT/include/AL/"
echo "::endgroup::"

echo "::group::Build FreeType 2.13.3 (iOS arm64 static)"
git clone --quiet --depth 1 --branch VER-2-13-3 https://github.com/freetype/freetype.git "$WORK/freetype"
cmake -S "$WORK/freetype" -B "$WORK/freetype-build" $CMAKE_GEN \
    -DCMAKE_SYSTEM_NAME=iOS \
    -DCMAKE_OSX_SYSROOT="$SDK" \
    -DCMAKE_OSX_ARCHITECTURES=arm64 \
    -DCMAKE_OSX_DEPLOYMENT_TARGET="$MIN_IOS" \
    -DCMAKE_BUILD_TYPE=Release \
    -DCMAKE_INSTALL_PREFIX="$WORK/ft-install" \
    -DBUILD_SHARED_LIBS=OFF \
    -DFT_DISABLE_HARFBUZZ=ON \
    -DFT_DISABLE_BROTLI=ON \
    -DFT_DISABLE_BZIP2=ON \
    -DFT_DISABLE_PNG=ON \
    -DFT_DISABLE_ZLIB=OFF \
    -DZLIB_INCLUDE_DIR="$SDK/usr/include" \
    -DZLIB_LIBRARY="$SDK/usr/lib/libz.tbd"
cmake --build "$WORK/freetype-build" --parallel
cmake --install "$WORK/freetype-build"
cp "$WORK/ft-install/lib/libfreetype.a" "$OUT/lib/libfreetype.a"
cp -R "$WORK/ft-install/include/freetype2/." "$OUT/include/freetype2/"
echo "::endgroup::"

echo "::group::Build liblzma 5.6.4 + libarchive 3.7.7 (ZIP/RAR4/RAR5/7Z/TAR)"
XZ_VER="5.6.4"
LA_VER="3.7.7"
curl -fsSL --retry 5 -o "$WORK/xz.tar.gz" \
    "https://github.com/tukaani-project/xz/releases/download/v${XZ_VER}/xz-${XZ_VER}.tar.gz"
tar -xzf "$WORK/xz.tar.gz" -C "$WORK"
cmake -S "$WORK/xz-${XZ_VER}" -B "$WORK/xz-build" $CMAKE_GEN \
    -DCMAKE_SYSTEM_NAME=iOS \
    -DCMAKE_OSX_SYSROOT="$SDK" \
    -DCMAKE_OSX_ARCHITECTURES=arm64 \
    -DCMAKE_OSX_DEPLOYMENT_TARGET="$MIN_IOS" \
    -DCMAKE_BUILD_TYPE=Release \
    -DCMAKE_INSTALL_PREFIX="$OUT" \
    -DBUILD_SHARED_LIBS=OFF \
    -DBUILD_TESTING=OFF \
    -DXZ_TOOL_XZ=OFF -DXZ_TOOL_XZDEC=OFF -DXZ_TOOL_LZMADEC=OFF -DXZ_TOOL_LZMAINFO=OFF -DXZ_TOOL_SCRIPTS=OFF -DXZ_DOC=OFF -DXZ_NLS=OFF
cmake --build "$WORK/xz-build" --parallel
cmake --install "$WORK/xz-build"

curl -fsSL --retry 5 -o "$WORK/libarchive.tar.gz" \
    "https://github.com/libarchive/libarchive/releases/download/v${LA_VER}/libarchive-${LA_VER}.tar.gz"
tar -xzf "$WORK/libarchive.tar.gz" -C "$WORK"
cmake -S "$WORK/libarchive-${LA_VER}" -B "$WORK/la-build" $CMAKE_GEN \
    -DCMAKE_SYSTEM_NAME=iOS \
    -DCMAKE_OSX_SYSROOT="$SDK" \
    -DCMAKE_OSX_ARCHITECTURES=arm64 \
    -DCMAKE_OSX_DEPLOYMENT_TARGET="$MIN_IOS" \
    -DCMAKE_BUILD_TYPE=Release \
    -DBUILD_SHARED_LIBS=OFF \
    -DENABLE_TEST=OFF -DENABLE_TAR=OFF -DENABLE_CPIO=OFF -DENABLE_CAT=OFF -DENABLE_UNZIP=OFF \
    -DENABLE_ZLIB=ON -DZLIB_INCLUDE_DIR="$SDK/usr/include" -DZLIB_LIBRARY="$SDK/usr/lib/libz.tbd" \
    -DENABLE_LZMA=ON -DLIBLZMA_INCLUDE_DIR="$OUT/include" -DLIBLZMA_LIBRARY="$OUT/lib/liblzma.a" \
    -DENABLE_BZip2=OFF -DENABLE_ICONV=OFF -DENABLE_LIBXML2=OFF -DENABLE_EXPAT=OFF \
    -DENABLE_OPENSSL=OFF -DENABLE_NETTLE=OFF -DENABLE_MBEDTLS=OFF -DENABLE_CNG=OFF \
    -DENABLE_LZ4=OFF -DENABLE_LZO=OFF -DENABLE_ZSTD=OFF -DENABLE_LIBB2=OFF \
    -DENABLE_PCREPOSIX=OFF -DENABLE_PCRE2POSIX=OFF -DENABLE_ACL=OFF -DENABLE_XATTR=OFF -DENABLE_WERROR=OFF
cmake --build "$WORK/la-build" --parallel --target archive_static
cp "$WORK/la-build/libarchive/libarchive.a" "$OUT/lib/libarchive.a"
cp "$WORK/libarchive-${LA_VER}/libarchive/archive.h" "$OUT/include/"
cp "$WORK/libarchive-${LA_VER}/libarchive/archive_entry.h" "$OUT/include/"
echo "::endgroup::"

echo "::group::Fetch LZ4, stb_vorbis, dr_mp3, and LibGDX 1.9.5 JNI sources"
curl -fsSL --retry 5 -o "$OUT/src/lz4.c" https://raw.githubusercontent.com/lz4/lz4/v1.10.0/lib/lz4.c
curl -fsSL --retry 5 -o "$OUT/src/lz4.h" https://raw.githubusercontent.com/lz4/lz4/v1.10.0/lib/lz4.h
curl -fsSL --retry 5 -o "$OUT/src/stb_vorbis.c" https://raw.githubusercontent.com/nothings/stb/master/stb_vorbis.c
curl -fsSL --retry 5 -o "$OUT/src/dr_mp3.h" https://raw.githubusercontent.com/mackron/dr_libs/master/dr_mp3.h

# Shallow clone only the gdx/jni and extensions/gdx-freetype/jni directories from libgdx 1.9.5 (Apache 2.0)
git init --quiet "$WORK/libgdx"
git -C "$WORK/libgdx" remote add origin https://github.com/libgdx/libgdx.git
git -C "$WORK/libgdx" config core.sparseCheckout true
cat > "$WORK/libgdx/.git/info/sparse-checkout" <<'EOF'
gdx/jni/
extensions/gdx-freetype/jni/
EOF
git -C "$WORK/libgdx" fetch --quiet --depth 1 origin refs/tags/1.9.5:refs/tags/1.9.5
git -C "$WORK/libgdx" checkout --quiet refs/tags/1.9.5

cp -R "$WORK/libgdx/gdx/jni/." "$OUT/src/gdx-jni/"
mkdir -p "$OUT/src/gdx-freetype-jni"
cp "$WORK/libgdx/extensions/gdx-freetype/jni/com.badlogic.gdx.graphics.g2d.freetype.FreeType.cpp" "$OUT/src/gdx-freetype-jni/"
cp "$WORK/libgdx/extensions/gdx-freetype/jni/com.badlogic.gdx.graphics.g2d.freetype.FreeType.h" "$OUT/src/gdx-freetype-jni/"
echo "::endgroup::"

echo "::group::Compile LibGDX 1.9.5 + FreeType JNI static library (libgdx_ios_native.a)"
JNI_INC="$OUT/src/gdx-jni/jni-headers"
COMMON_CFLAGS=( -isysroot "$SDK" -arch arm64 -miphoneos-version-min="$MIN_IOS" -O2 -fvisibility=default -I"$JNI_INC" -I"$JNI_INC/mac" -I"$OUT/src/gdx-jni" )
mkdir -p "$WORK/gdx-objs"

C_FILES=(
    "$OUT/src/gdx-jni/gdx2d/gdx2d.c"
)
CPP_FILES=(
    "$OUT/src/gdx-jni/com.badlogic.gdx.graphics.g2d.Gdx2DPixmap.cpp"
    "$OUT/src/gdx-jni/com.badlogic.gdx.graphics.glutils.ETC1.cpp"
    "$OUT/src/gdx-jni/com.badlogic.gdx.math.Matrix4.cpp"
    "$OUT/src/gdx-jni/com.badlogic.gdx.utils.BufferUtils.cpp"
    "$OUT/src/gdx-jni/gdx2d/jpgd.cpp"
    "$OUT/src/gdx-jni/gdx2d/jpgd_c.cpp"
    "$OUT/src/gdx-jni/etc1/etc1_utils.cpp"
)

# Normalize deprecated 'register' storage-class specifier for C++11/14 Clang compatibility
python3 - "$OUT/src/gdx-jni" "$OUT/src/gdx-freetype-jni" <<'PY'
import pathlib, sys
for root_arg in sys.argv[1:]:
    for ext in ("*.c", "*.cpp", "*.h"):
        for p in pathlib.Path(root_arg).rglob(ext):
            s = p.read_text(errors="ignore")
            ns = s.replace("register ", "")
            if ns != s:
                p.write_text(ns)
PY

GDX_OBJS=()
for f in "${C_FILES[@]}"; do
    obj="$WORK/gdx-objs/$(basename "$f" .c).o"
    "$CC" "${COMMON_CFLAGS[@]}" -I"$OUT/src/gdx-jni/gdx2d" -c "$f" -o "$obj"
    GDX_OBJS+=( "$obj" )
done
for f in "${CPP_FILES[@]}"; do
    obj="$WORK/gdx-objs/$(basename "$f" .cpp).o"
    "$CXX" "${COMMON_CFLAGS[@]}" -std=gnu++11 -Wno-writable-strings -Wno-deprecated-declarations \
        -I"$OUT/src/gdx-jni/gdx2d" -I"$OUT/src/gdx-jni/etc1" -c "$f" -o "$obj"
    GDX_OBJS+=( "$obj" )
done
"$CXX" "${COMMON_CFLAGS[@]}" -std=gnu++11 -Wno-writable-strings -Wno-deprecated-declarations \
    -I"$OUT/include/freetype2" -I"$OUT/src/gdx-freetype-jni" \
    -c "$OUT/src/gdx-freetype-jni/com.badlogic.gdx.graphics.g2d.freetype.FreeType.cpp" \
    -o "$WORK/gdx-objs/FreeType.o"
GDX_OBJS+=( "$WORK/gdx-objs/FreeType.o" )

"$AR" rcs "$OUT/lib/libgdx_ios_native.a" "${GDX_OBJS[@]}"
echo "::endgroup::"

ls -lh "$OUT/lib"
