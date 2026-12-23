#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
RUST_DIR="$REPO_ROOT/rust"
OUT_BASE="$REPO_ROOT/core/rust/src/main/jniLibs"
MIN_API="${MIN_API:-26}"

if command -v cargo-ndk >/dev/null 2>&1; then
  cd "$RUST_DIR"
  cargo ndk -t arm64-v8a -t armeabi-v7a -o "$OUT_BASE" build --release
  exit 0
fi

SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
NDK_DIR="$(ls -d "$SDK_ROOT/ndk/"* | sort -V | tail -n1)"
UNAME_S="$(uname -s)"
case "$UNAME_S" in
  Darwin*) HOST_TAG="darwin-x86_64" ;;
  *) HOST_TAG="linux-x86_64" ;;
esac
BIN_DIR="$NDK_DIR/toolchains/llvm/prebuilt/$HOST_TAG/bin"

cd "$RUST_DIR"
for entry in "aarch64-linux-android:arm64-v8a:aarch64-linux-android${MIN_API}-clang" "armv7-linux-androideabi:armeabi-v7a:armv7a-linux-androideabi${MIN_API}-clang"; do
  IFS=":" read -r TARGET ABI CLANG <<< "$entry"
  ENV_NAME="CARGO_TARGET_$(echo "$TARGET" | tr '[:lower:]-' '[:upper:]_')_LINKER"
  export "$ENV_NAME=$BIN_DIR/$CLANG"
  cargo build --release --target "$TARGET"
  mkdir -p "$OUT_BASE/$ABI"
  cp "target/$TARGET/release/libuniland_core.so" "$OUT_BASE/$ABI/libuniland_core.so"
done
echo "Done! Native libraries copied to $OUT_BASE"
