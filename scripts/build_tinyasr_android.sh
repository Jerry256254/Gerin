#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TINYASR_DIR="${1:?Usage: $0 <path-to-tinyasr-repo>}"
NDK_DIR="${ANDROID_NDK_HOME:-/home/admin/Android/Sdk/ndk/26.1.10909125}"
TOOLCHAIN="$NDK_DIR/toolchains/llvm/prebuilt/linux-x86_64/bin"
JNI_SRC="$REPO_ROOT/native/tinyasr/tinyasr_jni.c"
OUT_ROOT="$REPO_ROOT/app/src/main/jniLibs"

source "$HOME/.cargo/env"

build_abi() {
    local rust_target="$1"
    local android_abi="$2"
    local clang_bin="$3"
    local extra_cflags="$4"
    local extra_rustflags="${5:-}"

    echo "=== Building tinyasr for $android_abi ($rust_target) ==="
    local env_target
    env_target="$(echo "$rust_target" | tr '[:lower:]-' '[:upper:]_')"

    (
        cd "$TINYASR_DIR"
        export "CARGO_TARGET_${env_target}_LINKER=$TOOLCHAIN/$clang_bin"
        export "CARGO_TARGET_${env_target}_AR=$TOOLCHAIN/llvm-ar"
        if [ -n "$extra_rustflags" ]; then
            export "CARGO_TARGET_${env_target}_RUSTFLAGS=$extra_rustflags"
        fi
        cargo build --release --features c-api --target "$rust_target"
    )

    mkdir -p "$OUT_ROOT/$android_abi"
    local static_lib="$TINYASR_DIR/target/$rust_target/release/libtinyasr.a"
    local out_so="$OUT_ROOT/$android_abi/libtinyasr_jni.so"

    "$TOOLCHAIN/$clang_bin" \
        -shared -fPIC -O3 -Wall -Wextra \
        $extra_cflags \
        -I"$TINYASR_DIR/include" \
        "$JNI_SRC" \
        "$static_lib" \
        -Wl,--gc-sections \
        -Wl,--exclude-libs,ALL \
        -lm -ldl \
        -o "$out_so"

    "$TOOLCHAIN/llvm-strip" --strip-unneeded "$out_so"
    ls -lh "$out_so"
    file "$out_so"
}

build_abi "aarch64-linux-android" "arm64-v8a" "aarch64-linux-android26-clang" "" ""
build_abi "armv7-linux-androideabi" "armeabi-v7a" "armv7a-linux-androideabi26-clang" "" "-C target-feature=+neon"
build_abi "x86_64-linux-android" "x86_64" "x86_64-linux-android26-clang" "" ""

echo "=== All 3 Android ABIs built cleanly! ==="
