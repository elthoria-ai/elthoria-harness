import Foundation

public struct HfModelCandidate: Identifiable, Equatable, Sendable {
    public var id: String { "\(repository)/\(filename)" }
    public let repository: String
    public let filename: String
    public let sizeBytes: Int64?
}

/// HuggingFace GGUF / SDZ browser and downloader for iOS, mirroring Android's `HuggingFaceModelDownloader.kt`.
public enum HuggingFaceModelDownloader {
    public static func modelsDirectory() -> URL {
        let docs = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first
            ?? FileManager.default.temporaryDirectory
        let dir = docs.appendingPathComponent("elthoria-models", isDirectory: true)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        return dir
    }

    public static func discoverLocalModels() -> [URL] {
        let dir = modelsDirectory()
        let entries = (try? FileManager.default.contentsOfDirectory(at: dir, includingPropertiesForKeys: nil)) ?? []
        return entries
            .filter { ["sdz", "gguf"].contains($0.pathExtension.lowercased()) }
            .sorted { $0.lastPathComponent < $1.lastPathComponent }
    }

    public static func listCandidates(repository: String) async throws -> [HfModelCandidate] {
        let clean = repository.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty,
              let encoded = clean.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed),
              let url = URL(string: "https://huggingface.co/api/models/\(encoded)") else {
            throw NSError(domain: "ElthoriaHF", code: 1, userInfo: [NSLocalizedDescriptionKey: "Invalid HuggingFace repository: \(repository)"])
        }
        let (data, response) = try await URLSession.shared.data(from: url)
        guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode) else {
            let code = (response as? HTTPURLResponse)?.statusCode ?? -1
            throw NSError(domain: "ElthoriaHF", code: code, userInfo: [NSLocalizedDescriptionKey: "HuggingFace API HTTP \(code)"])
        }
        let obj = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] ?? [:]
        let siblings = (obj["siblings"] as? [[String: Any]]) ?? []
        return siblings.compactMap { item in
            guard let name = item["rfilename"] as? String else { return nil }
            let lower = name.lowercased()
            guard lower.hasSuffix(".gguf") || lower.hasSuffix(".sdz") else { return nil }
            let size = (item["size"] as? NSNumber)?.int64Value
            return HfModelCandidate(repository: clean, filename: name, sizeBytes: size)
        }
    }

    public static func download(candidate: HfModelCandidate) async throws -> URL {
        guard let encodedRepo = candidate.repository.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed),
              let encodedFile = candidate.filename.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed),
              let url = URL(string: "https://huggingface.co/\(encodedRepo)/resolve/main/\(encodedFile)") else {
            throw NSError(domain: "ElthoriaHF", code: 2, userInfo: [NSLocalizedDescriptionKey: "Invalid download URL"])
        }
        let (tempUrl, response) = try await URLSession.shared.download(from: url)
        guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode) else {
            let code = (response as? HTTPURLResponse)?.statusCode ?? -1
            throw NSError(domain: "ElthoriaHF", code: code, userInfo: [NSLocalizedDescriptionKey: "Download HTTP \(code)"])
        }
        let safeName = (candidate.filename as NSString).lastPathComponent
        let dest = modelsDirectory().appendingPathComponent(safeName)
        if FileManager.default.fileExists(atPath: dest.path) {
            try? FileManager.default.removeItem(at: dest)
        }
        try FileManager.default.moveItem(at: tempUrl, to: dest)
        return dest
    }
}
