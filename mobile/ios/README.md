# Elthoria Mobile (iOS)

SwiftUI iOS app combining:

1. **Kompile's SDX Local Model Execution (`SdxLlm.xcframework`)** — ported from `kompile-chat-local`:
   - Dedicated OS-thread affine executor (`SdxAffineExecutor`) for single-isolate GraalVM AOT libraries (`-H:-SpawnIsolates`).
   - Metal / CoreML-ANE `.sdz` bundle loading with persistent compilation cache + 512 MB disk KV prefix cache.
   - Live phase telemetry (`ND4J_SDX_LIVE_PHASE_FILE`) and streaming token decode with cooperative cancel.
   - Multi-round structured tool calling (`ElthoriaLocalGmEngine`) with automatic protocol-error retry.
2. **Embedded Elthoria AOT Harness (`ElthoriaHarness.xcframework`)**:
   - Thread-affine `emh_*` C ABI runtime exposing all 26 offline Elthoria RPCs (`world.*`, `graph.query`, `bot.*`, `combat.recommend`, `oracle.fate_check`, and 5-ft square `board.*` battlemap tracking).

## Build on macOS (Apple Silicon)

```bash
# 1. Build Elthoria's dual-slice iOS XCFramework
./elthoria-mobile-aot/build-ios-xcframework.sh

# 2. Stage ElthoriaHarness.xcframework (and SdxLlm.xcframework from Kompile/DL4J)
mkdir -p mobile/ios/Frameworks
cp -R elthoria-mobile-aot/target/ios-aot/ElthoriaHarness.xcframework mobile/ios/Frameworks/
# Optional: cp -R /path/to/SdxLlm.xcframework mobile/ios/Frameworks/

# 3. Generate Xcode project and build/test
cd mobile/ios
xcodegen generate
xcodebuild -project ElthoriaMobile.xcodeproj -scheme ElthoriaMobile \
  -destination 'platform=iOS Simulator,name=iPhone 16' test
```
