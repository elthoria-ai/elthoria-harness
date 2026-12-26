#!/usr/bin/env bash
# Build and fail-closed verify Elthoria Mobile Android APKs across the exact Kompile
# classifier matrix:
#   - remote    (small remote-only client, ZERO SDX / accelerator binaries)
#   - vulkan    (android-arm64-vulkan provider AAR + sdx-aot libsdx_llm.so + Elthoria AOT harness)
#   - tensorG3  (android-arm64-tensor-g3 Edge TPU/NNAPI AAR + sdx-aot + Elthoria AOT harness)
#   - hexagon   (android-arm64-hexagon HTP AAR + sdx-aot + Elthoria AOT harness)
#   - tensorG5  (android-arm64-google-tensor-g5 LiteRT-LM AAR + sdx-aot + Elthoria AOT harness)
#
# Output: mobile/android/build/offline-dist/elthoria-mobile-<version>-android-<flavor>-<buildType>[-<kind>].apk (+ .sha256)
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ANDROID_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
REPO_ROOT="$(cd "$ANDROID_DIR/../.." && pwd)"

FLAVORS="remote,vulkan,tensorG3"
BUILD_TYPE="debug"
VERSION="0.1.9"
ANDROID_SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/dev-apps/android-sdk}}"
ANDROID_NDK="${ANDROID_NDK:-${ANDROID_NDK_ROOT:-$ANDROID_SDK/ndk/28.1.13356709}}"
ANDROID_API="${ANDROID_API:-28}"
NDK_HOST_TAG="${NDK_HOST_TAG:-linux-x86_64}"
HARNESS_SO="${HARNESS_SO:-$REPO_ROOT/elthoria-mobile-aot/target/android-aot/jni/arm64-v8a/libelthoria_harness_android.so}"
SDX_AOT_ZIP="${SDX_AOT_ZIP:-}"
OUT_DIR="${OUT_DIR:-$ANDROID_DIR/build/offline-dist}"
SKIP_TESTS="${SKIP_TESTS:-false}"
M2_REPO="${M2_REPO:-$HOME/.m2/repository}"

while [[ $# -gt 0 ]]; do
    case "$1" in
        --flavors) FLAVORS="${2:?}"; shift 2 ;;
        --build-type) BUILD_TYPE="${2:?}"; shift 2 ;;
        --version) VERSION="${2:?}"; shift 2 ;;
        --android-sdk) ANDROID_SDK="${2:?}"; shift 2 ;;
        --android-ndk) ANDROID_NDK="${2:?}"; shift 2 ;;
        --harness-so) HARNESS_SO="${2:?}"; shift 2 ;;
        --sdx-aot-zip) SDX_AOT_ZIP="${2:?}"; shift 2 ;;
        --out-dir) OUT_DIR="${2:?}"; shift 2 ;;
        --skip-tests) SKIP_TESTS="true"; shift ;;
        *) echo "Unknown argument: $1" >&2; exit 2 ;;
    esac
done

if [[ "$FLAVORS" == "all" ]]; then
    FLAVORS="remote,vulkan,tensorG3,hexagon,tensorG5"
fi

[[ -d "$ANDROID_SDK" ]] || { echo "ERROR: Android SDK not found: $ANDROID_SDK" >&2; exit 1; }
[[ -d "$ANDROID_NDK" ]] || { echo "ERROR: Android NDK not found: $ANDROID_NDK" >&2; exit 1; }

TOOLCHAIN="$ANDROID_NDK/toolchains/llvm/prebuilt/$NDK_HOST_TAG/bin"
CLANGXX="$TOOLCHAIN/aarch64-linux-android${ANDROID_API}-clang++"
LLVM_NM="$TOOLCHAIN/llvm-nm"
LLVM_READELF="$TOOLCHAIN/llvm-readelf"
[[ -x "$CLANGXX" ]] || { echo "ERROR: NDK clang++ not found: $CLANGXX" >&2; exit 1; }

mkdir -p "$OUT_DIR"
WORK_BASE="$ANDROID_DIR/build/packager-work"
rm -rf "$WORK_BASE"
mkdir -p "$WORK_BASE"

# Locate sdx-aot android-arm64 zip if not explicitly passed.
if [[ -z "$SDX_AOT_ZIP" ]]; then
    for candidate in \
        "$ANDROID_DIR/build/sdx-aot-sdk/sdx-aot-android-arm64.zip" \
        "$M2_REPO/org/eclipse/deeplearning4j/sdx-aot/1.0.0-SNAPSHOT/sdx-aot-1.0.0-SNAPSHOT-android-arm64.zip"; do
        if [[ -s "$candidate" ]]; then
            SDX_AOT_ZIP="$candidate"
            break
        fi
    done
fi

# Prepare shared accelerator JNI staging directory (libsdx_llm.so + libjnisdx_llm.so + CPU importer + Elthoria AOT harness).
ACCEL_JNI_ROOT="$WORK_BASE/accel-jniLibs"
ACCEL_ABI_DIR="$ACCEL_JNI_ROOT/arm64-v8a"
mkdir -p "$ACCEL_ABI_DIR"

stage_accel_jni() {
    if [[ -f "$WORK_BASE/.accel-jni-ready" ]]; then
        return 0
    fi
    [[ -n "$SDX_AOT_ZIP" && -s "$SDX_AOT_ZIP" ]] || {
        echo "ERROR: sdx-aot android-arm64 zip not found. Pass --sdx-aot-zip or fetch org.eclipse.deeplearning4j:sdx-aot:1.0.0-SNAPSHOT:zip:android-arm64." >&2
        exit 1
    }

    local sdx_extract="$WORK_BASE/sdx-aot-extract"
    mkdir -p "$sdx_extract"
    unzip -oq "$SDX_AOT_ZIP" -d "$sdx_extract"
    test -s "$sdx_extract/include/sdx_llm_c.h"
    test -s "$sdx_extract/jni/arm64-v8a/libsdx_llm.so"
    test -s "$sdx_extract/metadata/cmake-owned-native-libraries.txt"

    # Stage every audited library from SDX AOT SDK except provider-owned tokenizers.
    while IFS= read -r lib_name; do
        [[ -n "$lib_name" ]] || continue
        case "$lib_name" in
            libjnitokenizers.so|libtokenizers_ffi.so|libtokenizers_wrapper.so) continue ;;
        esac
        test -s "$sdx_extract/jni/arm64-v8a/$lib_name"
        cp -f "$sdx_extract/jni/arm64-v8a/$lib_name" "$ACCEL_ABI_DIR/$lib_name"
    done < "$sdx_extract/metadata/cmake-owned-native-libraries.txt"

    # Build direct zero-JavaCPP libjnisdx_llm.so against sdx_llm_c.h + libsdx_llm.so.
    local sdx_cpp="$ANDROID_DIR/app/src/main/cpp/sdx_llm_android_jni.cpp"
    local sdx_java="$ANDROID_DIR/app/src/main/java/ai/elthoria/mobile/model/SdxAndroidLlmNative.java"
    "$CLANGXX" -shared -fPIC -O2 -std=c++17 -DANDROID \
        -Wl,--no-undefined -Wl,--build-id=sha1 \
        -Wl,-z,relro,-z,now -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384 \
        -Wl,-soname,libjnisdx_llm.so \
        -I"$sdx_extract/include" "$sdx_cpp" "$ACCEL_ABI_DIR/libsdx_llm.so" \
        -o "$ACCEL_ABI_DIR/libjnisdx_llm.so" -llog -ldl -lm

    # Audit every JNI binding and confirm zero libjnijavacpp.so dependency on libjnisdx_llm.so.
    local sym_file="$WORK_BASE/libjnisdx_llm.syms"
    "$LLVM_NM" -D --defined-only "$ACCEL_ABI_DIR/libjnisdx_llm.so" > "$sym_file"
    local native_count=0
    while IFS= read -r line; do
        if [[ "$line" =~ public[[:space:]]+static[[:space:]]+native[[:space:]]+[^[:space:]]+[[:space:]]+([A-Za-z_][A-Za-z0-9_]*)\( ]]; then
            local binding="${BASH_REMATCH[1]}"
            native_count=$((native_count + 1))
            grep -Fq "Java_ai_elthoria_mobile_model_SdxAndroidLlmNative_${binding}" "$sym_file" || {
                echo "ERROR: libjnisdx_llm.so missing JNI binding: $binding" >&2
                exit 1
            }
        fi
    done < "$sdx_java"
    test "$native_count" -gt 0
    if "$LLVM_READELF" -d "$ACCEL_ABI_DIR/libjnisdx_llm.so" | grep -q 'Shared library: \[libjnijavacpp[.]so\]'; then
        echo "ERROR: libjnisdx_llm.so must not depend on libjnijavacpp.so" >&2
        exit 1
    fi

    # Stage Elthoria GraalVM AOT harness + compile libjnielthoria_harness.so when present.
    if [[ -s "$HARNESS_SO" ]]; then
        cp -f "$HARNESS_SO" "$ACCEL_ABI_DIR/libelthoria_harness_android.so"
        "$CLANGXX" -shared -fPIC -O2 -std=c++17 -DANDROID \
            -Wl,--no-undefined -Wl,--build-id=sha1 \
            -Wl,-z,relro,-z,now -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384 \
            -Wl,-soname,libjnielthoria_harness.so \
            -I"$REPO_ROOT/elthoria-mobile-aot/include" \
            "$ANDROID_DIR/app/src/main/cpp/elthoria_harness_android_jni.cpp" \
            "$ACCEL_ABI_DIR/libelthoria_harness_android.so" \
            -o "$ACCEL_ABI_DIR/libjnielthoria_harness.so" -llog -ldl -lm
    fi

    if "$LLVM_READELF" -d "$ACCEL_ABI_DIR"/*.so 2>/dev/null | grep -Fq 'libc++_shared.so'; then
        cp -f "$ANDROID_NDK/toolchains/llvm/prebuilt/$NDK_HOST_TAG/sysroot/usr/lib/aarch64-linux-android/libc++_shared.so" \
            "$ACCEL_ABI_DIR/libc++_shared.so"
    fi

    touch "$WORK_BASE/.accel-jni-ready"
}

resolve_provider_aar() {
    local flavor="$1"
    local candidate=""
    case "$flavor" in
        vulkan)
            candidate="${SDX_VULKAN_AAR:-$M2_REPO/org/eclipse/deeplearning4j/nd4j-sdx/1.0.0-SNAPSHOT/nd4j-sdx-1.0.0-SNAPSHOT-android-arm64-vulkan.aar}"
            ;;
        tensorG3)
            candidate="${SDX_TENSOR_G3_AAR:-$M2_REPO/org/eclipse/deeplearning4j/nd4j-sdx/1.0.0-SNAPSHOT/nd4j-sdx-1.0.0-SNAPSHOT-android-arm64-tensor-g3.aar}"
            ;;
        hexagon)
            candidate="${SDX_HEXAGON_AAR:-$M2_REPO/org/eclipse/deeplearning4j/nd4j-sdx/1.0.0-SNAPSHOT/nd4j-sdx-1.0.0-SNAPSHOT-android-arm64-hexagon.aar}"
            ;;
        tensorG5)
            candidate="${SDX_TENSOR_G5_AAR:-$M2_REPO/org/eclipse/deeplearning4j/nd4j-sdx-litertlm/1.0.0-SNAPSHOT/nd4j-sdx-litertlm-1.0.0-SNAPSHOT-android-arm64-google-tensor-g5.aar}"
            ;;
    esac
    echo "$candidate"
}

BUILD_CAP="$(echo "$BUILD_TYPE" | awk '{print toupper(substr($0,1,1)) tolower(substr($0,2))}')"
IFS=',' read -r -a FLAVOR_LIST <<< "$FLAVORS"

for flavor in "${FLAVOR_LIST[@]}"; do
    flavor="$(echo "$flavor" | xargs)"
    [[ -n "$flavor" ]] || continue

    case "$flavor" in
        remote)   FLAVOR_CAP="Remote" ;;
        vulkan)   FLAVOR_CAP="Vulkan" ;;
        tensorG3) FLAVOR_CAP="TensorG3" ;;
        hexagon)  FLAVOR_CAP="Hexagon" ;;
        tensorG5) FLAVOR_CAP="TensorG5" ;;
        *) echo "ERROR: Unsupported flavor '$flavor'" >&2; exit 2 ;;
    esac

    GRADLE_ARGS=(--no-daemon "-PapkBuildId=${VERSION}-${flavor}")
    AAR_KIND="remote"
    if [[ "$flavor" != "remote" ]]; then
        stage_accel_jni
        AAR_PATH="$(resolve_provider_aar "$flavor")"
        [[ -s "$AAR_PATH" ]] || {
            echo "ERROR: Provider AAR missing for flavor '$flavor': $AAR_PATH" >&2
            exit 1
        }
        AAR_KIND="release-provider"
        GRADLE_ARGS+=(
            "-PelthoriaJniLibsDir=$ACCEL_JNI_ROOT"
            "-PsdxAarKind=$AAR_KIND"
        )
        case "$flavor" in
            vulkan)   GRADLE_ARGS+=("-PsdxVulkanAar=$AAR_PATH") ;;
            tensorG3) GRADLE_ARGS+=("-PsdxTensorG3Aar=$AAR_PATH") ;;
            hexagon)  GRADLE_ARGS+=("-PsdxHexagonAar=$AAR_PATH") ;;
            tensorG5) GRADLE_ARGS+=("-PsdxTensorG5Aar=$AAR_PATH") ;;
        esac
    else
        GRADLE_ARGS+=("-PsdxAarKind=remote")
    fi

    TASKS=(":app:assemble${FLAVOR_CAP}${BUILD_CAP}")
    if [[ "$SKIP_TESTS" != "true" ]]; then
        TASKS=(":app:test${FLAVOR_CAP}DebugUnitTest" "${TASKS[@]}")
    fi

    echo "=== Building Elthoria Mobile Android [$flavor / $BUILD_TYPE / $AAR_KIND] ==="
    ANDROID_HOME="$ANDROID_SDK" "$ANDROID_DIR/gradlew" -p "$ANDROID_DIR" "${TASKS[@]}" "${GRADLE_ARGS[@]}"

    APK_FILE="$(find "$ANDROID_DIR/app/build/outputs/apk/$flavor/$BUILD_TYPE" -maxdepth 1 -name '*.apk' | head -n 1)"
    test -s "$APK_FILE"
    APK_ENTRIES="$(unzip -Z1 "$APK_FILE")"

    # Fail-closed APK native library audit per flavor.
    if [[ "$flavor" == "remote" ]]; then
        for forbidden in libsdx_llm.so libjnisdx_llm.so libnd4jvulkan.so libnd4jnnapi.so libnd4jhexagon.so liblitert-lm.so libnd4jcpu.so; do
            if grep -Fq "lib/arm64-v8a/$forbidden" <<< "$APK_ENTRIES"; then
                echo "ERROR: Remote-only APK leaked forbidden local-model library: $forbidden" >&2
                exit 1
            fi
        done
        OUT_NAME="elthoria-mobile-${VERSION}-android-remote-${BUILD_TYPE}.apk"
    else
        REQUIRED=(libsdx_llm.so libjnisdx_llm.so libnd4jcpu.so libjnind4jcpu.so libopenblas.so libjnijavacpp.so libomp.so)
        if [[ -s "$HARNESS_SO" ]]; then
            REQUIRED+=(libelthoria_harness_android.so libjnielthoria_harness.so)
        fi
        case "$flavor" in
            vulkan)   REQUIRED+=(libnd4jvulkan.so libjnisdx.so libjnitokenizers.so libtokenizers_wrapper.so libtokenizers_ffi.so) ;;
            tensorG3) REQUIRED+=(libnd4jnnapi.so libarm_compute.so libjnisdx.so libjnitokenizers.so libtokenizers_wrapper.so libtokenizers_ffi.so) ;;
            hexagon)  REQUIRED+=(libnd4jhexagon.so libsdx_hexagon_runtime_skel.so libjnisdx.so libjnitokenizers.so libtokenizers_wrapper.so libtokenizers_ffi.so) ;;
            tensorG5) REQUIRED+=(liblitert-lm.so libLiteRtDispatch_GoogleTensor.so libGemmaModelConstraintProvider.so) ;;
        esac
        for req in "${REQUIRED[@]}"; do
            if ! grep -Fq "lib/arm64-v8a/$req" <<< "$APK_ENTRIES"; then
                echo "ERROR: Required native library missing from $flavor APK: lib/arm64-v8a/$req" >&2
                exit 1
            fi
        done
        OUT_NAME="elthoria-mobile-${VERSION}-android-${flavor}-${BUILD_TYPE}-${AAR_KIND}.apk"
    fi

    cp -f "$APK_FILE" "$OUT_DIR/$OUT_NAME"
    (cd "$OUT_DIR" && sha256sum "$OUT_NAME" > "$OUT_NAME.sha256" && sha256sum -c "$OUT_NAME.sha256")
    echo "VERIFIED: $OUT_DIR/$OUT_NAME ($(stat -c %s "$OUT_DIR/$OUT_NAME") bytes)"
done

echo "=== All requested Elthoria Mobile Android APKs built and verified in $OUT_DIR ==="
ls -lh "$OUT_DIR"
