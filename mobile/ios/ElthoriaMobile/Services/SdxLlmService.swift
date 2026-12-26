import Foundation
#if canImport(SdxLlm)
import SdxLlm
#endif

/// Dedicated OS-thread affine executor ported from Kompile's `SdxLlmService.swift`.
/// Never uses a GCD `DispatchQueue` because GCD can hop between worker threads, which
/// violates GraalVM AOT single-isolate (`-H:-SpawnIsolates`) thread-local ownership.
final class SdxAffineExecutor: @unchecked Sendable {
    private let condition = NSCondition()
    private var queue: [() -> Void] = []
    private var stopped = false
    private var worker: Thread?

    init(name: String) {
        let thread = Thread { [weak self] in
            self?.runLoop()
        }
        thread.name = name
        thread.qualityOfService = .userInitiated
        self.worker = thread
        thread.start()
    }

    func sync<T>(_ work: @escaping () throws -> T) throws -> T {
        if Thread.current == worker {
            return try work()
        }
        let done = NSCondition()
        var result: Result<T, Error>?
        condition.lock()
        guard !stopped else {
            condition.unlock()
            throw NSError(domain: "ElthoriaSdx", code: 1, userInfo: [NSLocalizedDescriptionKey: "Affine executor stopped"])
        }
        queue.append {
            let outcome = Result { try work() }
            done.lock()
            result = outcome
            done.signal()
            done.unlock()
        }
        condition.signal()
        condition.unlock()

        done.lock()
        while result == nil {
            done.wait()
        }
        done.unlock()
        return try result!.get()
    }

    func stop() {
        condition.lock()
        stopped = true
        condition.signal()
        condition.unlock()
    }

    private func runLoop() {
        while true {
            condition.lock()
            while queue.isEmpty && !stopped {
                condition.wait()
            }
            if stopped && queue.isEmpty {
                condition.unlock()
                return
            }
            let next = queue.removeFirst()
            condition.unlock()
            next()
        }
    }
}

public struct SdxLivePhase: Sendable, Equatable {
    public let badge: String
    public let detail: String
    public let elapsedMs: Int64

    public static func parse(_ rawLine: String) -> SdxLivePhase? {
        let trimmed = rawLine.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return nil }
        let parts = trimmed.split(separator: "|", maxSplits: 3, omittingEmptySubsequences: false).map(String.init)
        let phase = parts.first?.trimmingCharacters(in: .whitespaces) ?? ""
        guard !phase.isEmpty else { return nil }
        let detail = parts.count > 1 && !parts[1].isEmpty ? parts[1] : phase
        let elapsed = parts.count > 2 ? (Int64(parts[2].trimmingCharacters(in: .whitespaces)) ?? 0) : 0
        return SdxLivePhase(badge: badgeFor(phase), detail: detail, elapsedMs: elapsed)
    }

    public static func badgeFor(_ phase: String) -> String {
        let upper = phase.uppercased()
        if upper.contains("LOAD") || upper.contains("BUNDLE") { return "MODEL LOAD" }
        if upper.contains("COMPILE") || upper.contains("METAL") || upper.contains("ANE") { return "METAL COMPILE" }
        if upper.contains("WARMUP") || upper.contains("PLAN") { return "PLAN WARMUP" }
        if upper.contains("PREFILL") { return "PREFILL" }
        if upper.contains("DECOD") || upper.contains("GENERAT") { return "DECODING" }
        if upper.contains("TOOL") { return "TOOL" }
        if upper.contains("READY") || upper.contains("IDLE") { return "READY" }
        return "STARTING"
    }
}

public struct LocalGenerationOutput: Sendable {
    public let text: String
    public let cancelled: Bool
    public let tokensPerSecond: Double?
}

public protocol LocalChatModelProtocol: AnyObject {
    var isModelLoaded: Bool { get }
    var loadedModelLabel: String? { get }

    func renderChatPrompt(messagesJson: String, addGenerationPrompt: Bool) async throws -> String
    func generateStreaming(
        prompt: String,
        maxTokens: Int,
        temperature: Double,
        onChunk: @escaping @Sendable (String) -> Void,
        shouldCancel: @escaping @Sendable () -> Bool
    ) async throws -> LocalGenerationOutput
    func parseChatResult(requestJson: String, rawText: String) async throws -> String
}

/// Port of Kompile's iOS `SdxLlmService` supporting Metal/CoreML-ANE `.sdz` bundles,
/// on-device `.gguf` preparation, 512 MB disk KV prefix caching, and `ND4J_SDX_LIVE_PHASE_FILE`.
public final class SdxLlmService: LocalChatModelProtocol, @unchecked Sendable {
    public static let kvPrefixCacheMaxBytes: Int64 = 512 * 1024 * 1024
    public static let kvPrefixCacheMinTokens: Int = 64

    public let targetProfile: String
    public let cacheRoot: URL
    public let compilationCacheDir: URL
    public let kvPrefixCacheDir: URL
    public let livePhaseFile: URL

    private let executor = SdxAffineExecutor(name: "ai.elthoria.sdx.owner")
    private let cancelLock = NSLock()
    private var cancelFlag = false

    #if canImport(SdxLlm)
    private var runtime: OpaquePointer?
    private var model: OpaquePointer?
    #endif

    public private(set) var loadedModelLabel: String?

    public var isNativeFrameworkLinked: Bool {
        #if canImport(SdxLlm)
        return true
        #else
        return false
        #endif
    }

    public var isModelLoaded: Bool {
        #if canImport(SdxLlm)
        return runtime != nil && model != nil
        #else
        return false
        #endif
    }

    public init(targetProfile: String = "ios-arm64-metal") {
        self.targetProfile = targetProfile
        let base = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? FileManager.default.temporaryDirectory
        self.cacheRoot = base.appendingPathComponent("elthoria-sdx-cache", isDirectory: true)
        self.compilationCacheDir = cacheRoot.appendingPathComponent("metal-compile", isDirectory: true)
        self.kvPrefixCacheDir = cacheRoot.appendingPathComponent("kv-prefix-cache", isDirectory: true)
        self.livePhaseFile = FileManager.default.temporaryDirectory.appendingPathComponent("elthoria-sdx-phase.txt")
        try? FileManager.default.createDirectory(at: compilationCacheDir, withIntermediateDirectories: true)
        try? FileManager.default.createDirectory(at: kvPrefixCacheDir, withIntermediateDirectories: true)
    }

    public func requestCancel() {
        cancelLock.lock()
        cancelFlag = true
        cancelLock.unlock()
    }

    private func isCancelled() -> Bool {
        cancelLock.lock()
        defer { cancelLock.unlock() }
        return cancelFlag
    }

    private func clearCancel() {
        cancelLock.lock()
        cancelFlag = false
        cancelLock.unlock()
    }

    public func currentLivePhase() -> SdxLivePhase? {
        guard let content = try? String(contentsOf: livePhaseFile, encoding: .utf8) else { return nil }
        guard let last = content.split(separator: "\n").last else { return nil }
        return SdxLivePhase.parse(String(last))
    }

    public func loadModel(at path: String, tokenizerPath: String? = nil, maxSeqLen: Int = 4096) async throws {
        try await withCheckedThrowingContinuation { (cont: CheckedContinuation<Void, Error>) in
            DispatchQueue.global(qos: .userInitiated).async {
                do {
                    try self.executor.sync {
                        setenv("ND4J_SDX_LIVE_PHASE_FILE", self.livePhaseFile.path, 1)
                        #if canImport(SdxLlm)
                        if self.runtime == nil {
                            guard let rt = sdxLlmCreateRuntime() else {
                                throw NSError(domain: "ElthoriaSdx", code: 2, userInfo: [NSLocalizedDescriptionKey: "sdxLlmCreateRuntime returned null"])
                            }
                            self.runtime = rt
                        }
                        guard let rt = self.runtime else { return }
                        if let existing = self.model {
                            _ = sdxLlmUnloadModel(rt, existing)
                            self.model = nil
                        }
                        let optionsObj: [String: Any] = [
                            "targetProfile": self.targetProfile,
                            "maxSequenceLength": maxSeqLen,
                            "deviceCompilationCacheDirectory": self.compilationCacheDir.path,
                            "prefixCacheDiskEnabled": true,
                            "prefixCacheDiskDir": self.kvPrefixCacheDir.path,
                            "prefixCacheDiskMaxBytes": Self.kvPrefixCacheMaxBytes,
                            "prefixCacheDiskMinTokens": Self.kvPrefixCacheMinTokens
                        ]
                        let optionsData = try JSONSerialization.data(withJSONObject: optionsObj)
                        let optionsJson = String(data: optionsData, encoding: .utf8) ?? "{}"
                        let loaded = path.withCString { pPtr in
                            self.targetProfile.withCString { tPtr in
                                optionsJson.withCString { oPtr in
                                    if let tok = tokenizerPath {
                                        return tok.withCString { tokPtr in
                                            sdxLlmLoadCompiledModel(rt, pPtr, tokPtr, tPtr, oPtr)
                                        }
                                    }
                                    return sdxLlmLoadCompiledModel(rt, pPtr, nil, tPtr, oPtr)
                                }
                            }
                        }
                        guard let m = loaded else {
                            throw NSError(domain: "ElthoriaSdx", code: 3, userInfo: [NSLocalizedDescriptionKey: "sdxLlmLoadCompiledModel failed for \(path)"])
                        }
                        self.model = m
                        self.loadedModelLabel = "\(URL(fileURLWithPath: path).lastPathComponent) [\(self.targetProfile)]"
                        #else
                        throw NSError(
                            domain: "ElthoriaSdx",
                            code: 404,
                            userInfo: [NSLocalizedDescriptionKey: "SdxLlm.xcframework is not staged under mobile/ios/Frameworks/"]
                        )
                        #endif
                    }
                    cont.resume()
                } catch {
                    cont.resume(throwing: error)
                }
            }
        }
    }

    public func renderChatPrompt(messagesJson: String, addGenerationPrompt: Bool = true) async throws -> String {
        try executor.sync {
            #if canImport(SdxLlm)
            guard let rt = self.runtime, let m = self.model else {
                throw NSError(domain: "ElthoriaSdx", code: 4, userInfo: [NSLocalizedDescriptionKey: "Model not loaded"])
            }
            var outPtr: UnsafeMutablePointer<CChar>?
            let status = messagesJson.withCString { msgPtr in
                sdxLlmRenderChatPrompt(rt, m, msgPtr, addGenerationPrompt ? 1 : 0, &outPtr)
            }
            defer { if let p = outPtr { sdxLlmFree(rt, p) } }
            guard status == SDX_LLM_STATUS_OK, let p = outPtr else {
                throw NSError(domain: "ElthoriaSdx", code: Int(status.rawValue), userInfo: [NSLocalizedDescriptionKey: "sdxLlmRenderChatPrompt failed (\(status.rawValue))"])
            }
            return String(cString: p)
            #else
            throw NSError(domain: "ElthoriaSdx", code: 404, userInfo: [NSLocalizedDescriptionKey: "SdxLlm.xcframework not linked"])
            #endif
        }
    }

    public func generateStreaming(
        prompt: String,
        maxTokens: Int = 512,
        temperature: Double = 0.7,
        onChunk: @escaping @Sendable (String) -> Void,
        shouldCancel: @escaping @Sendable () -> Bool
    ) async throws -> LocalGenerationOutput {
        clearCancel()
        return try await withCheckedThrowingContinuation { cont in
            DispatchQueue.global(qos: .userInitiated).async {
                do {
                    let output: LocalGenerationOutput = try self.executor.sync {
                        #if canImport(SdxLlm)
                        guard let rt = self.runtime, let m = self.model else {
                            throw NSError(domain: "ElthoriaSdx", code: 4, userInfo: [NSLocalizedDescriptionKey: "Model not loaded"])
                        }
                        let optionsObj: [String: Any] = [
                            "maxNewTokens": maxTokens,
                            "temperature": temperature,
                            "topP": 0.9,
                            "repeatPenalty": 1.05
                        ]
                        let optionsData = try JSONSerialization.data(withJSONObject: optionsObj)
                        let optionsJson = String(data: optionsData, encoding: .utf8) ?? "{}"

                        var outPtr: UnsafeMutablePointer<CChar>?
                        let status = prompt.withCString { pPtr in
                            optionsJson.withCString { oPtr in
                                sdxLlmGenerateStreaming(rt, m, pPtr, oPtr, nil, nil, &outPtr)
                            }
                        }
                        defer { if let p = outPtr { sdxLlmFree(rt, p) } }
                        let text = outPtr.map { String(cString: $0) } ?? ""
                        if !text.isEmpty { onChunk(text) }
                        let cancelled = status.rawValue == 5 || self.isCancelled() || shouldCancel()
                        if !cancelled && status != SDX_LLM_STATUS_OK {
                            throw NSError(domain: "ElthoriaSdx", code: Int(status.rawValue), userInfo: [NSLocalizedDescriptionKey: "sdxLlmGenerateStreaming failed (\(status.rawValue))"])
                        }
                        return LocalGenerationOutput(text: text, cancelled: cancelled, tokensPerSecond: nil)
                        #else
                        throw NSError(domain: "ElthoriaSdx", code: 404, userInfo: [NSLocalizedDescriptionKey: "SdxLlm.xcframework not linked"])
                        #endif
                    }
                    cont.resume(returning: output)
                } catch {
                    cont.resume(throwing: error)
                }
            }
        }
    }

    public func parseChatResult(requestJson: String, rawText: String) async throws -> String {
        try executor.sync {
            #if canImport(SdxLlm)
            guard let rt = self.runtime, let m = self.model else {
                throw NSError(domain: "ElthoriaSdx", code: 4, userInfo: [NSLocalizedDescriptionKey: "Model not loaded"])
            }
            var outPtr: UnsafeMutablePointer<CChar>?
            let status = requestJson.withCString { reqPtr in
                rawText.withCString { rawPtr in
                    sdxLlmParseChatResult(rt, m, reqPtr, rawPtr, &outPtr)
                }
            }
            defer { if let p = outPtr { sdxLlmFree(rt, p) } }
            guard status == SDX_LLM_STATUS_OK, let p = outPtr else {
                throw NSError(domain: "ElthoriaSdx", code: Int(status.rawValue), userInfo: [NSLocalizedDescriptionKey: "sdxLlmParseChatResult failed (\(status.rawValue))"])
            }
            return String(cString: p)
            #else
            throw NSError(domain: "ElthoriaSdx", code: 404, userInfo: [NSLocalizedDescriptionKey: "SdxLlm.xcframework not linked"])
            #endif
        }
    }

    deinit {
        #if canImport(SdxLlm)
        try? executor.sync {
            if let rt = self.runtime {
                if let m = self.model {
                    _ = sdxLlmUnloadModel(rt, m)
                    self.model = nil
                }
                _ = sdxLlmDestroyRuntime(rt)
                self.runtime = nil
            }
        }
        #endif
        executor.stop()
    }
}
