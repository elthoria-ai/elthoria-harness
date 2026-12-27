import Foundation

public enum InferenceRouteMode: String, CaseIterable, Identifiable, Sendable {
    case localSdx = "LOCAL_SDX"
    case remoteServer = "REMOTE_SERVER"

    public var id: String { rawValue }
    public var displayName: String {
        switch self {
        case .localSdx: return "On-Device (Metal)"
        case .remoteServer: return "Remote Server"
        }
    }
}

/// Unified inference router mirroring Android's `ElthoriaInferenceRouter.kt`, switching
/// transparently between on-device `SdxLlmService` (Metal / CoreML-ANE) and `RemoteChatClient`.
public final class ElthoriaInferenceRouter: LocalChatModelProtocol, @unchecked Sendable {
    public let localService: SdxLlmService
    public let remoteClient: RemoteChatClient
    public var routeMode: InferenceRouteMode

    public init(
        localService: SdxLlmService,
        remoteClient: RemoteChatClient,
        routeMode: InferenceRouteMode = .localSdx
    ) {
        self.localService = localService
        self.remoteClient = remoteClient
        self.routeMode = routeMode
    }

    private var activeModel: LocalChatModelProtocol {
        switch routeMode {
        case .localSdx: return localService
        case .remoteServer: return remoteClient
        }
    }

    public var isModelLoaded: Bool { activeModel.isModelLoaded }
    public var loadedModelLabel: String? { activeModel.loadedModelLabel }

    public func renderChatPrompt(messagesJson: String, addGenerationPrompt: Bool) async throws -> String {
        try await activeModel.renderChatPrompt(messagesJson: messagesJson, addGenerationPrompt: addGenerationPrompt)
    }

    public func generateStreaming(
        prompt: String,
        maxTokens: Int,
        temperature: Double,
        onChunk: @escaping @Sendable (String) -> Void,
        shouldCancel: @escaping @Sendable () -> Bool
    ) async throws -> LocalGenerationOutput {
        try await activeModel.generateStreaming(
            prompt: prompt,
            maxTokens: maxTokens,
            temperature: temperature,
            onChunk: onChunk,
            shouldCancel: shouldCancel
        )
    }

    public func parseChatResult(requestJson: String, rawText: String) async throws -> String {
        try await activeModel.parseChatResult(requestJson: requestJson, rawText: rawText)
    }
}
