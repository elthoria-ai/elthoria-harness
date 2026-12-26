package ai.elthoria.mobile.model

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class LocalModelEntry(
    val file: File,
    val tokenizerFile: File?,
    val format: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
) {
    val displayName: String get() = file.name
    val sizeLabel: String get() = formatBytes(sizeBytes)
}

data class MobileStorageBreakdown(
    val modelsBytes: Long,
    val resolvedBundlesBytes: Long,
    val compileCacheBytes: Long,
    val kvPrefixCacheBytes: Long,
    val elthoriaDataBytes: Long,
) {
    val totalBytes: Long
        get() = modelsBytes + resolvedBundlesBytes + compileCacheBytes + kvPrefixCacheBytes + elthoriaDataBytes
}

/**
 * Manages app-owned local models, imported documents, companion tokenizers, compiled `.sdz`
 * bundles, device compilation cache, and the 512 MB KV prefix disk cache.
 */
class OptimizedModelCacheRepository(context: Context) {

    private val appContext = context.applicationContext

    val modelsDir: File = File(appContext.filesDir, "models").apply { mkdirs() }
    val sdxCacheRoot: File = File(appContext.filesDir, "sdx-cache").apply { mkdirs() }
    val compileCacheDir: File = File(sdxCacheRoot, "device-compile").apply { mkdirs() }
    val kvPrefixCacheDir: File = File(sdxCacheRoot, "kv-prefix-cache").apply { mkdirs() }
    val resolvedBundlesDir: File = File(sdxCacheRoot, "resolved-bundles").apply { mkdirs() }
    val elthoriaDataDir: File = File(appContext.filesDir, "elthoria-data").apply { mkdirs() }

    fun discoverModels(): List<LocalModelEntry> {
        val roots = listOfNotNull(modelsDir, appContext.getExternalFilesDir("models"))
        val found = mutableListOf<LocalModelEntry>()
        roots.forEach { root ->
            if (!root.isDirectory) return@forEach
            root.walkTopDown().maxDepth(3).forEach { file ->
                if (file.isFile && isSupportedModelFile(file.name)) {
                    val siblingTokenizer = File(file.parentFile, "tokenizer.json")
                        .takeIf { it.isFile && it.length() > 0L }
                    found.add(
                        LocalModelEntry(
                            file = file,
                            tokenizerFile = siblingTokenizer,
                            format = file.extension.uppercase(),
                            sizeBytes = file.length(),
                            lastModifiedMs = file.lastModified(),
                        ),
                    )
                }
            }
        }
        return found.distinctBy { it.file.absolutePath }.sortedByDescending { it.lastModifiedMs }
    }

    suspend fun importDocumentUri(uri: Uri): LocalModelEntry = withContext(Dispatchers.IO) {
        val filename = queryDisplayName(uri) ?: "imported-${System.currentTimeMillis()}.sdz"
        require(isSupportedModelFile(filename)) {
            "Unsupported file '$filename'. Select a .sdz, .gguf, or .ggml model file."
        }
        val safeName = File(filename).name
        val destDir = File(modelsDir, safeName.substringBeforeLast('.')).apply { mkdirs() }
        val destFile = File(destDir, safeName)
        val input = appContext.contentResolver.openInputStream(uri)
            ?: error("Could not open selected file URI: $uri")
        input.use { src ->
            FileOutputStream(destFile).use { out ->
                val buf = ByteArray(128 * 1024)
                while (true) {
                    val n = src.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                }
            }
        }
        val tok = File(destDir, "tokenizer.json").takeIf { it.isFile && it.length() > 0L }
        LocalModelEntry(
            file = destFile,
            tokenizerFile = tok,
            format = destFile.extension.uppercase(),
            sizeBytes = destFile.length(),
            lastModifiedMs = destFile.lastModified(),
        )
    }

    fun deleteModel(entry: LocalModelEntry): Boolean {
        val parent = entry.file.parentFile
        val deleted = entry.file.delete()
        if (parent != null && parent != modelsDir && parent.listFiles().isNullOrEmpty()) {
            parent.delete()
        }
        return deleted
    }

    fun clearKvPrefixCache(): Long {
        val freed = directorySize(kvPrefixCacheDir)
        kvPrefixCacheDir.listFiles()?.forEach { it.deleteRecursively() }
        return freed
    }

    fun clearDeviceCompileCache(): Long {
        val freed = directorySize(compileCacheDir)
        compileCacheDir.listFiles()?.forEach { it.deleteRecursively() }
        return freed
    }

    fun storageBreakdown(): MobileStorageBreakdown = MobileStorageBreakdown(
        modelsBytes = directorySize(modelsDir),
        resolvedBundlesBytes = directorySize(resolvedBundlesDir),
        compileCacheBytes = directorySize(compileCacheDir),
        kvPrefixCacheBytes = directorySize(kvPrefixCacheDir),
        elthoriaDataBytes = directorySize(elthoriaDataDir),
    )

    private fun queryDisplayName(uri: Uri): String? {
        appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun directorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    companion object {
        fun isSupportedModelFile(name: String): Boolean {
            val lower = name.lowercase()
            return lower.endsWith(".sdz") || lower.endsWith(".gguf") || lower.endsWith(".ggml")
        }
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "%.1f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return "%.1f MB".format(mb)
    return "%.2f GB".format(mb / 1024.0)
}
