package ai.elthoria.mobile.acquisition

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

data class CuratedLocalModelPreset(
    val id: String,
    val displayName: String,
    val repository: String,
    val filename: String,
    val baseTokenizerRepo: String,
    val approxSizeLabel: String,
    val recommendedRamGb: Int,
    val notes: String,
)

data class HuggingFaceFileCandidate(
    val repository: String,
    val filename: String,
    val sizeBytes: Long?,
    val downloadUrl: String,
)

data class ModelDownloadProgress(
    val filename: String,
    val downloadedBytes: Long,
    val totalBytes: Long?,
    val bytesPerSecond: Double,
    val stage: String,
) {
    val fraction: Float
        get() = if (totalBytes != null && totalBytes > 0L) {
            (downloadedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
}

data class DownloadedModelArtifact(
    val modelFile: File,
    val tokenizerFile: File?,
    val sha256: String,
    val sizeBytes: Long,
)

/**
 * Direct Hugging Face GGUF/GGML + companion tokenizer downloader mirroring Kompile's
 * `HuggingFaceGgmlAcquisition.kt`:
 * - Discovers `.gguf`/`.ggml` candidates via `https://huggingface.co/api/models/<repo>`
 * - Downloads companion `tokenizer.json`, `tokenizer_config.json`, `config.json` from the
 *   repository or explicit base model repo
 * - Resumes partial `.part` files via HTTP `Range: bytes=<offset>-`
 * - Computes SHA-256 and commits atomically on completion
 */
object HuggingFaceModelDownloader {

    val CURATED_GM_PRESETS: List<CuratedLocalModelPreset> = listOf(
        CuratedLocalModelPreset(
            id = "qwen2.5-1.5b-q4km",
            displayName = "Qwen2.5 1.5B Instruct (Q4_K_M)",
            repository = "Qwen/Qwen2.5-1.5B-Instruct-GGUF",
            filename = "qwen2.5-1.5b-instruct-q4_k_m.gguf",
            baseTokenizerRepo = "Qwen/Qwen2.5-1.5B-Instruct",
            approxSizeLabel = "~1.1 GB",
            recommendedRamGb = 6,
            notes = "Fastest local GM model for mobile Vulkan / Tensor G3 Edge TPU",
        ),
        CuratedLocalModelPreset(
            id = "qwen2.5-3b-q4km",
            displayName = "Qwen2.5 3B Instruct (Q4_K_M)",
            repository = "Qwen/Qwen2.5-3B-Instruct-GGUF",
            filename = "qwen2.5-3b-instruct-q4_k_m.gguf",
            baseTokenizerRepo = "Qwen/Qwen2.5-3B-Instruct",
            approxSizeLabel = "~2.0 GB",
            recommendedRamGb = 8,
            notes = "Strong tool calling for Elthoria world.create, graph.query, and board.*",
        ),
        CuratedLocalModelPreset(
            id = "llama3.2-3b-q4km",
            displayName = "Llama 3.2 3B Instruct (Q4_K_M)",
            repository = "bartowski/Llama-3.2-3B-Instruct-GGUF",
            filename = "Llama-3.2-3B-Instruct-Q4_K_M.gguf",
            baseTokenizerRepo = "unsloth/Llama-3.2-3B-Instruct",
            approxSizeLabel = "~2.0 GB",
            recommendedRamGb = 8,
            notes = "Vivid tabletop storytelling with compact context footprint",
        ),
        CuratedLocalModelPreset(
            id = "qwen3-4b-q4km",
            displayName = "Qwen3 4B (Q4_K_M)",
            repository = "Qwen/Qwen3-4B-GGUF",
            filename = "Qwen3-4B-Q4_K_M.gguf",
            baseTokenizerRepo = "Qwen/Qwen3-4B",
            approxSizeLabel = "~2.6 GB",
            recommendedRamGb = 12,
            notes = "High-accuracy GM rules adjudication & multi-round tool calls",
        ),
    )

    private val TOKENIZER_COMPANIONS = listOf(
        "tokenizer.json",
        "tokenizer_config.json",
        "config.json",
        "generation_config.json",
    )

    fun resolveDirectUrl(repository: String, filename: String): String {
        val cleanRepo = repository.trim().trim('/')
        val encodedFile = filename.trim().split('/').joinToString("/") { seg ->
            URLEncoder.encode(seg, StandardCharsets.UTF_8.name()).replace("+", "%20")
        }
        return "https://huggingface.co/$cleanRepo/resolve/main/$encodedFile?download=true"
    }

    suspend fun listRepositoryGgufFiles(
        repository: String,
        hfToken: String? = null,
    ): List<HuggingFaceFileCandidate> = withContext(Dispatchers.IO) {
        val cleanRepo = repository.trim().trim('/')
        require(cleanRepo.contains('/')) { "Repository must be in owner/name format (e.g. Qwen/Qwen2.5-3B-Instruct-GGUF)" }
        val apiUrl = "https://huggingface.co/api/models/$cleanRepo?blobs=true"
        val conn = openConnection(apiUrl, hfToken)
        try {
            val code = conn.responseCode
            check(code in 200..299) { "HuggingFace API returned HTTP $code for $cleanRepo" }
            val body = conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val siblings = json.optJSONArray("siblings") ?: JSONArray()
            val results = mutableListOf<HuggingFaceFileCandidate>()
            for (i in 0 until siblings.length()) {
                val entry = siblings.optJSONObject(i) ?: continue
                val rfilename = entry.optString("rfilename").trim()
                if (rfilename.endsWith(".gguf", ignoreCase = true) ||
                    rfilename.endsWith(".ggml", ignoreCase = true) ||
                    rfilename.endsWith(".sdz", ignoreCase = true)) {
                    val lfs = entry.optJSONObject("lfs")
                    val size = when {
                        lfs != null && lfs.has("size") -> lfs.optLong("size").takeIf { it > 0L }
                        entry.has("size") -> entry.optLong("size").takeIf { it > 0L }
                        else -> null
                    }
                    results.add(
                        HuggingFaceFileCandidate(
                            repository = cleanRepo,
                            filename = rfilename,
                            sizeBytes = size,
                            downloadUrl = resolveDirectUrl(cleanRepo, rfilename),
                        ),
                    )
                }
            }
            results.sortedBy { it.filename.lowercase() }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadModelWithTokenizer(
        repository: String,
        filename: String,
        baseTokenizerRepo: String?,
        destinationDir: File,
        hfToken: String? = null,
        onProgress: (ModelDownloadProgress) -> Unit = {},
        shouldCancel: () -> Boolean = { false },
    ): DownloadedModelArtifact = withContext(Dispatchers.IO) {
        destinationDir.mkdirs()
        val safeName = File(filename).name
        val modelSubdir = File(destinationDir, safeName.substringBeforeLast('.')).apply { mkdirs() }
        val finalFile = File(modelSubdir, safeName)
        val url = resolveDirectUrl(repository, filename)

        val downloaded = downloadResumable(
            url = url,
            finalFile = finalFile,
            hfToken = hfToken,
            onProgress = onProgress,
            shouldCancel = shouldCancel,
        )

        // Best-effort companion tokenizer download from repo or baseTokenizerRepo.
        var tokenizerJson: File? = File(modelSubdir, "tokenizer.json").takeIf { it.isFile && it.length() > 0L }
        val candidateRepos = listOfNotNull(repository.trim().takeIf { it.isNotEmpty() }, baseTokenizerRepo?.trim()?.takeIf { it.isNotEmpty() }).distinct()
        for (asset in TOKENIZER_COMPANIONS) {
            val target = File(modelSubdir, asset)
            if (target.isFile && target.length() > 0L) {
                if (asset == "tokenizer.json") tokenizerJson = target
                continue
            }
            for (repo in candidateRepos) {
                if (shouldCancel()) break
                val assetUrl = resolveDirectUrl(repo, asset)
                val ok = runCatching {
                    downloadResumable(
                        url = assetUrl,
                        finalFile = target,
                        hfToken = hfToken,
                        onProgress = { p ->
                            onProgress(p.copy(stage = "Downloading $asset"))
                        },
                        shouldCancel = shouldCancel,
                    )
                }.isSuccess
                if (ok && target.isFile && target.length() > 0L) {
                    if (asset == "tokenizer.json") tokenizerJson = target
                    break
                }
            }
        }

        DownloadedModelArtifact(
            modelFile = finalFile,
            tokenizerFile = tokenizerJson,
            sha256 = downloaded.first,
            sizeBytes = downloaded.second,
        )
    }

    suspend fun downloadResumable(
        url: String,
        finalFile: File,
        hfToken: String? = null,
        onProgress: (ModelDownloadProgress) -> Unit = {},
        shouldCancel: () -> Boolean = { false },
    ): Pair<String, Long> = withContext(Dispatchers.IO) {
        finalFile.parentFile?.mkdirs()
        val partFile = File(finalFile.parentFile, "${finalFile.name}.part")
        var existingBytes = if (partFile.isFile) partFile.length() else 0L

        val conn = openConnection(url, hfToken, rangeStart = existingBytes)
        try {
            val code = conn.responseCode
            val resumeAccepted = (code == HttpURLConnection.HTTP_PARTIAL && existingBytes > 0L)
            if (code !in 200..299 && code != HttpURLConnection.HTTP_PARTIAL) {
                error("Download failed with HTTP $code for $url")
            }
            if (!resumeAccepted) {
                existingBytes = 0L
            }
            val contentLength = conn.contentLengthLong.takeIf { it > 0L }
            val totalBytes = contentLength?.let { it + existingBytes }

            val startedMs = System.currentTimeMillis()
            var writtenThisSession = 0L
            var lastEmitMs = 0L
            val buffer = ByteArray(128 * 1024)

            conn.inputStream.use { input ->
                FileOutputStream(partFile, resumeAccepted).use { out ->
                    while (true) {
                        if (shouldCancel()) {
                            error("Download cancelled by user (partial bytes preserved for resume)")
                        }
                        val read = input.read(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        writtenThisSession += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmitMs >= 300L) {
                            lastEmitMs = now
                            val elapsedSec = ((now - startedMs).coerceAtLeast(1L)) / 1000.0
                            onProgress(
                                ModelDownloadProgress(
                                    filename = finalFile.name,
                                    downloadedBytes = existingBytes + writtenThisSession,
                                    totalBytes = totalBytes,
                                    bytesPerSecond = writtenThisSession / elapsedSec,
                                    stage = if (resumeAccepted) "Resuming download" else "Downloading",
                                ),
                            )
                        }
                    }
                }
            }
        } finally {
            conn.disconnect()
        }

        onProgress(
            ModelDownloadProgress(
                filename = finalFile.name,
                downloadedBytes = partFile.length(),
                totalBytes = partFile.length(),
                bytesPerSecond = 0.0,
                stage = "Verifying SHA-256",
            ),
        )
        val sha = sha256File(partFile)
        if (finalFile.exists()) finalFile.delete()
        check(partFile.renameTo(finalFile)) { "Failed to commit downloaded file to ${finalFile.absolutePath}" }
        sha to finalFile.length()
    }

    internal fun sha256File(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(128 * 1024)
        file.inputStream().use { input ->
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun openConnection(
        url: String,
        hfToken: String?,
        rangeStart: Long = 0L,
    ): HttpURLConnection {
        var current = url
        repeat(6) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 30_000
                readTimeout = 120_000
                setRequestProperty("User-Agent", "ElthoriaMobile/0.1.9")
                if (!hfToken.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer ${hfToken.trim()}")
                }
                if (rangeStart > 0L) {
                    setRequestProperty("Range", "bytes=$rangeStart-")
                }
            }
            val code = conn.responseCode
            if (code in setOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                check(!location.isNullOrBlank()) { "Redirect missing Location header" }
                current = URL(URL(current), location).toString()
            } else {
                return conn
            }
        }
        error("Too many redirects downloading $url")
    }
}
