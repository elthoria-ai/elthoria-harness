package ai.elthoria.mobile.staging

import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Port of Kompile's `ModelStagingHandoff.kt` for pulling target-prepared `.sdz` model bundles
 * and `.kproject` packages from a LAN Kompile Model Staging workstation (`http://host:8090`).
 */
object ModelStagingHandoff {
    enum class Artifact(val queryValue: String, val fileExtension: String) {
        MODEL("model", ".sdz"),
        WORLD_ARCHIVE("kproject", ".kproject"),
    }

    fun baseUrlProblem(raw: String, allowBlank: Boolean): String? {
        val value = raw.trim()
        if (value.isEmpty()) {
            return if (allowBlank) null
            else "Configure a Kompile Model Staging server URL in Settings first."
        }
        if (value.any(Char::isWhitespace)) {
            return "The Model Staging URL must not contain spaces."
        }
        val uri = try {
            URI.create(value)
        } catch (_: IllegalArgumentException) {
            return "The Model Staging server URL is invalid."
        }
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if (scheme != "http" && scheme != "https") {
            return "The Model Staging URL must start with http:// or https://."
        }
        if (uri.host.isNullOrBlank()) {
            return "The Model Staging URL needs a host, for example http://workstation:8090."
        }
        if (uri.rawUserInfo != null || uri.rawQuery != null || uri.rawFragment != null) {
            return "The Model Staging URL must not include credentials, query parameters, or fragments."
        }
        val rawPath = uri.rawPath
        if (rawPath != null && ('%' in rawPath || '\\' in rawPath || "//" in rawPath ||
                rawPath.split('/').any { it == "." || it == ".." })) {
            return "The Model Staging URL must not contain path traversal."
        }
        return null
    }

    fun build(
        baseUrl: String,
        targetProfile: String,
        artifact: Artifact = Artifact.MODEL,
    ): URI {
        val trimmed = baseUrl.trim()
        val problem = baseUrlProblem(trimmed, allowBlank = false)
        require(problem == null) { problem.orEmpty() }
        require(targetProfile.isNotBlank()) { "A target profile is required." }

        val parsed = URI.create(trimmed)
        val root = parsed.path.orEmpty().trimEnd('/')
        val route = when {
            root.isEmpty() -> "/download"
            root.endsWith("/download") -> root
            else -> "$root/download"
        }
        val canonical = URI(
            parsed.scheme.lowercase(Locale.ROOT),
            null,
            parsed.host.lowercase(Locale.ROOT),
            parsed.port,
            route,
            null,
            null,
        )
        return URI.create(
            "${canonical.toASCIIString()}?target=${encode(targetProfile.trim())}&artifact=${artifact.queryValue}",
        )
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
}
