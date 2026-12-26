#!/usr/bin/env bash
# Stage Elthoria mobile AOT native libraries and compile direct zero-JavaCPP Android JNI bridges
# (libjnielthoria_harness.so and, when libsdx_llm.so is present, libjnisdx_llm.so) with 16 KiB
# alignment and RELRO/BIND_NOW hardening for Android arm64-v8a.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"
ANDROID_NDK="${ANDROID_NDK:-${ANDROID_NDK_ROOT:-${ANDROID_NDK_HOME:-}}}"
ANDROID_API="${ANDROID_API:-28}"
NDK_HOST_TAG="${NDK_HOST_TAG:-linux-x86_64}"
HARNESS_SO="${HARNESS_SO:-$REPO_ROOT/elthoria-mobile-aot/target/android-aot/jni/arm64-v8a/libelthoria_harness_android.so}"
SDX_LLM_SO="${SDX_LLM_SO:-}"
JNI_OUT="$SCRIPT_DIR/app/src/main/jniLibs/arm64-v8a"
CPP_DIR="$SCRIPT_DIR/app/src/main/cpp"
INCLUDE_DIR="$REPO_ROOT/elthoria-mobile-aot/include"

while [[ $# -gt 0 ]]; do
    case "$1" in
        --android-ndk) ANDROID_NDK="${2:?}"; shift 2 ;;
        --harness-so) HARNESS_SO="${2:?}"; shift 2 ;;
        --sdx-llm-so) SDX_LLM_SO="${2:?}"; shift 2 ;;
        --android-api) ANDROID_API="${2:?}"; shift 2 ;;
        *) echo "Unknown arg: $1" >&2; exit 2 ;;
    esac
done

[[ -d "$ANDROID_NDK" ]] || { echo "ERROR: Android NDK not found: $ANDROID_NDK" >&2; exit 1; }
CLANGXX="$ANDROID_NDK/toolchains/llvm/prebuilt/$NDK_HOST_TAG/bin/aarch64-linux-android${ANDROID_API}-clang++"
[[ -x "$CLANGXX" ]] || { echo "ERROR: NDK clang++ not found: $CLANGXX" >&2; exit 1; }

mkdir -p "$JNI_OUT"

if [[ -f "$HARNESS_SO" ]]; then
    cp -f "$HARNESS_SO" "$JNI_OUT/libelthoria_harness_android.so"
    "$CLANGXX" -shared -fPIC -O2 -std=c++17 \
        -I"$INCLUDE_DIR" \
        "$CPP_DIR/elthoria_harness_android_jni.cpp" \
        -L"$JNI_OUT" -lelthoria_harness_android \
        -Wl,-z,relro,-z,now \
        -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384 \
        -Wl,-soname,libjnielthoria_harness.so \
        -o "$JNI_OUT/libjnielthoria_harness.so"
    echo "Staged libelthoria_harness_android.so + built libjnielthoria_harness.so"
else
    echo "WARN: $HARNESS_SO not found; run elthoria-mobile-aot/build-android-ndk.sh first" >&2
fi

if [[ -n "$SDX_LLM_SO" && -f "$SDX_LLM_SO" ]]; then
    cp -f "$SDX_LLM_SO" "$JNI_OUT/libsdx_llm.so"
    "$CLANGXX" -shared -fPIC -O2 -std=c++17 \
        -I"$CPP_DIR" \
        "$CPP_DIR/sdx_llm_android_jni.cpp" \
        -L"$JNI_OUT" -lsdx_llm \
        -Wl,-z,relro,-z,now \
        -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384 \
        -Wl,-soname,libjnisdx_llm.so \
        -o "$JNI_OUT/libjnisdx_llm.so"
    echo "Staged libsdx_llm.so + built libjnisdx_llm.so"
fi
