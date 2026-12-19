package cafe.rdcafe.core.util

import cafe.rdcafe.core.http.HttpUtil

object TextUtils {
    /**
     * Escapes everything in a Typesense `highlighted` value, then re-enables only
     * the `<mark>` / `</mark>` tags the search engine inserts.
     */
    fun sanitizeHighlighted(raw: String): String {
        val escaped = raw
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
        return escaped
            .replace("&lt;mark&gt;", "<mark>")
            .replace("&lt;/mark&gt;", "</mark>")
    }

    /** Server redirects `/levels/` searches whose `q` looks like a level ID. */
    fun looksLikeLevelId(query: String): Boolean {
        val trimmed = query.trim()
        return trimmed.length >= 8 && trimmed.startsWith("r")
    }

    /** Parses the `filename=` query parameter from a download redirect `Location`. */
    fun parseDownloadFilename(locationUrl: String, fallbackLevelId: String): String {
        val fallback = "$fallbackLevelId.rdzip"
        val queryStart = locationUrl.indexOf('?')
        if (queryStart < 0) return fallback
        val query = locationUrl.substring(queryStart + 1).substringBefore('#')
        val pair = query.split('&').firstOrNull { it.startsWith("filename=") } ?: return fallback
        val raw = pair.substringAfter("filename=")
        val decoded = try {
            HttpUtil.decodeQueryValue(raw)
        } catch (_: Exception) {
            raw
        }
        return sanitizeFilename(decoded, fallback)
    }

    fun sanitizeFilename(name: String, fallback: String): String {
        val cleaned = name.replace('\\', '/').substringAfterLast('/').trim()
        return if (cleaned.isEmpty() || cleaned == "." || cleaned == "..") fallback else cleaned
    }

    /** Extracts a decoded query parameter from a relative or absolute URL. */
    fun queryParam(url: String, name: String): String? {
        val queryStart = url.indexOf('?')
        if (queryStart < 0) return null
        val query = url.substring(queryStart + 1).substringBefore('#')
        val prefix = "$name="
        val pair = query.split('&').firstOrNull { it.startsWith(prefix) } ?: return null
        val raw = pair.substring(prefix.length)
        return try {
            HttpUtil.decodeQueryValue(raw)
        } catch (_: Exception) {
            raw
        }
    }
}
