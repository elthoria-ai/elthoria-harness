# Elthoria Mobile Apps (Android & iOS)

Native mobile apps mirroring Kompile's `kompile-chat-local` classifier distribution and local SDX AOT model execution stack on top of Elthoria's embedded GraalVM 21 mobile AOT harness (`elthoria-mobile-aot`).

## Release Classifier Matrix (Mirrors Kompile)

| Classifier | Platform | Bundled Native Binaries | Use Case |
|---|---|---|---|
| `android-remote` | Android arm64 | **None** (small remote-only APK) | Lightweight client connecting to a remote Elthoria / Kompile server |
| `android-vulkan` | Android arm64 | `libsdx_llm.so`, `libjnisdx_llm.so`, `libnd4jvulkan.so`, `libjnisdx.so`, tokenizers, `libelthoria_harness_android.so` | Offline local LLM/VLM on any Android Vulkan GPU |
| `android-tensorG3` | Android arm64 | `libsdx_llm.so`, `libjnisdx_llm.so`, `libnd4jnnapi.so`, `libarm_compute.so`, `libjnisdx.so`, tokenizers, `libelthoria_harness_android.so` | Offline local LLM/VLM pinned to Pixel Tensor G3 Edge TPU / NNAPI accelerator |
| `android-hexagon` | Android arm64 | `libsdx_llm.so`, `libjnisdx_llm.so`, `libnd4jhexagon.so`, `libsdx_hexagon_runtime_skel.so`, `libjnisdx.so`, tokenizers, `libelthoria_harness_android.so` | Offline local LLM/VLM on Qualcomm Snapdragon Hexagon HTP |
| `android-tensorG5` | Android arm64 | `libsdx_llm.so`, `libjnisdx_llm.so`, `liblitert-lm.so`, `libLiteRtDispatch_GoogleTensor.so`, `libGemmaModelConstraintProvider.so`, `libelthoria_harness_android.so` | Offline local LLM/VLM on Pixel Tensor G5 NPU (LiteRT-LM) |
| `ios-ios-arm64-metal` | iOS arm64 | `SdxLlm.xcframework` (Metal/CoreML-ANE) + `ElthoriaHarness.xcframework` | Offline local LLM/VLM on iPhone / iPad Apple Silicon |

## Features (Full Kompile Parity)

- **Dual Inference Router:** `remote` flavor talks to any Elthoria/Kompile server (`/v1/chat/completions` with tools); accelerator flavors run 100% offline via SDX AOT (`.sdz` bundles + on-device `.gguf`/`.ggml` preparation) and can also switch to a remote server.
- **Model Acquisition:** Built-in HuggingFace GGUF catalog & custom repo browser with resumable HTTP Range downloads, companion `tokenizer.json`/`config.json` fetching, SHA-256 verification, Android SAF file picker import, and LAN Kompile Model Staging (`/download?target=<SDX_TARGET_PROFILE>&artifact=model`) handoff.
- **Local Execution & Diagnostics:** Single-OS-thread isolate ownership (`SdxOwnerThreadLifecycle` / `SdxAffineExecutor`), persistent device compile cache + 512 MB disk KV prefix cache, `ND4J_SDX_LIVE_PHASE_FILE` live phase badges, RAM preflight (`ModelPreparationMemoryPreflight`), Foreground Service (`ElthoriaGenerationForegroundService`), Native Runtime Health Inspector, and storage cache management.
- **Embedded Elthoria AOT Harness:** World sim, Kompile `GraphQueryEngine`, OWL-RL health, bot world-state hooks, tactical combat advisor, solo fate oracle, and 5-ft square tabletop battlemap tracking (`board.*`).

## Build & Verify All Android Classifiers Locally

```bash
# Build & audit all 5 flavors (remote, vulkan, tensorG3, hexagon, tensorG5) with real bundled SDX binaries:
bash mobile/android/tools/build-elthoria-mobile-apks.sh --flavors all --version 0.1.9

# Or build just remote + vulkan + tensorG3:
bash mobile/android/tools/build-elthoria-mobile-apks.sh --flavors remote,vulkan,tensorG3
```

Outputs verified APKs and `.sha256` sidecars under `mobile/android/build/offline-dist/`.

## iOS Build

See [mobile/ios/README.md](ios/README.md) and [.github/workflows/build-elthoria-mobile-ios.yml](../.github/workflows/build-elthoria-mobile-ios.yml).
