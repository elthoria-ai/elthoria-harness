# Elthoria Mobile Apps (Android & iOS)

Native mobile apps for **offline, on-device AI Game Mastering**, porting Kompile's proven `kompile-chat-local` SDX AOT local model execution stack directly onto Elthoria's embedded GraalVM 21 mobile AOT harness (`elthoria-mobile-aot`).

## Architecture

| Layer | Android (`mobile/android/`) | iOS (`mobile/ios/`) |
|---|---|---|
| **Local LLM / VLM / Audio** | Kompile SDX C ABI v2 (`libsdx_llm.so` + zero-JavaCPP `libjnisdx_llm.so`) | Kompile SDX C ABI v2 (`SdxLlm.xcframework`) |
| **Hardware Flavors / Profiles** | `vulkan`, `hexagon`, `tensorG3`, `tensorG5` (`accelerators.json`) | `ios-arm64-metal` (Metal / CoreML-ANE) |
| **Single-Isolate Threading** | `SdxOwnerThreadLifecycle` (1 dedicated OS thread per isolate) | `SdxAffineExecutor` (`Foundation.Thread` + `NSCondition`, no GCD) |
| **Caching & Telemetry** | Persistent device compile cache, 512 MB disk KV prefix cache, `ND4J_SDX_LIVE_PHASE_FILE` | Persistent Metal compile cache, 512 MB disk KV prefix cache, `ND4J_SDX_LIVE_PHASE_FILE` |
| **Embedded Elthoria Harness** | `libelthoria_harness_android.so` + `libjnielthoria_harness.so` (`emh_*` C ABI) | `ElthoriaHarness.xcframework` (`emh_*` C ABI) |
| **GM Tool Loop** | `ElthoriaLocalGmEngine` (multi-round structured tool calls + protocol retry) | `ElthoriaLocalGmEngine` (multi-round structured tool calls + protocol retry) |
| **UI** | Jetpack Compose Material 3 (`GM Chat`, `World & Graph`, `5-ft Board`, `Local Model`) | SwiftUI (`GM Chat`, `World & Graph`, `5-ft Board`, `Local Model`) |

## Android Quickstart

```bash
# 1. Build Elthoria's Android arm64-v8a AOT harness (or reuse existing target/)
./elthoria-mobile-aot/build-android-ndk.sh

# 2. Stage libelthoria_harness_android.so and build 16 KiB-aligned libjnielthoria_harness.so
#    (Optionally pass --sdx-llm-so /path/to/libsdx_llm.so to also build libjnisdx_llm.so)
ANDROID_NDK=$ANDROID_HOME/ndk/28.1.13356709 ./mobile/android/stage-native-libs.sh

# 3. Run host JVM unit tests & assemble an accelerator-flavored APK
#    Optionally pass -PsdxVulkanAar=/path/to/sdx-runtime-android-arm64-vulkan.aar
./mobile/android/gradlew -p mobile/android :app:testVulkanDebugUnitTest :app:assembleVulkanDebug
```

Available Android Gradle flavors:
- `vulkanDebug` / `vulkanRelease` (`android-arm64-vulkan`, universal Vulkan GPU)
- `hexagonDebug` / `hexagonRelease` (`android-arm64-hexagon-htp`, Snapdragon QNN/HTP)
- `tensorG3Debug` / `tensorG3Release` (`android-arm64-nnapi-accelerator`, Pixel Tensor G3)
- `tensorG5Debug` / `tensorG5Release` (`android-arm64-google-tensor-g5`, Pixel Tensor G5)

## iOS Quickstart

See [mobile/ios/README.md](ios/README.md) for XcodeGen + `ElthoriaHarness.xcframework` / `SdxLlm.xcframework` build steps.
