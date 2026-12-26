import Foundation

/// Port of Kompile's `ModelStagingHandoff.swift` for pulling target-prepared `.sdz`
/// bundles from a LAN Kompile Model Staging workstation (`http://workstation:8090`).
public enum ModelStagingHandoff {
    public enum Artifact: String {
        case model = "model"
        case worldArchive = "kproject"
    }

    public static func buildURL(
        baseURL: String,
        targetProfile: String = "ios-arm64-metal",
        artifact: Artifact = .model
    ) -> URL? {
        let trimmed = baseURL.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty, var components = URLComponents(string: trimmed) else { return nil }
        guard let scheme = components.scheme?.lowercased(), scheme == "http" || scheme == "https" else { return nil }
        guard let host = components.host, !host.isEmpty else { return nil }
        let root = components.path.trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        components.path = root.isEmpty ? "/download" : (root.hasSuffix("download") ? "/\(root)" : "/\(root)/download")
        components.queryItems = [
            URLQueryItem(name: "target", value: targetProfile),
            URLQueryItem(name: "artifact", value: artifact.rawValue)
        ]
        return components.url
    }
}
