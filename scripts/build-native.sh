#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
root="$PWD"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
: "${sdk:?Set ANDROID_HOME to the installed SDK}"
export ANDROID_NDK_HOME="$sdk/ndk/28.2.13676358"
export ANDROID_NDK_ROOT="$ANDROID_NDK_HOME"
export ANDROID_NDK="$ANDROID_NDK_HOME"
unset ANDROID_NDK_LATEST_HOME
[[ -d "$ANDROID_NDK_HOME" ]] || { echo "Install NDK 28.2.13676358" >&2; exit 1; }
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
cargo ndk --version >/dev/null 2>&1 || cargo install cargo-ndk --version 4.1.2 --locked
cd rust
cargo ndk -t arm64-v8a -t armeabi-v7a -t x86_64 --platform 29 -o "$root/android/app/build/generated/tendaJni" build --release --locked -p tenda-android
