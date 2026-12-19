package cafe.rdcafe.core.http

import java.net.URLDecoder
import java.net.URLEncoder

object HttpUtil {
    fun encode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

    fun encodePathSegment(value: String): String = encode(value)

    fun buildUrl(baseUrl: String, path: String, query: List<Pair<String, String>> = emptyList()): String {
        val base = baseUrl.trimEnd('/')
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        if (query.isEmpty()) return base + normalizedPath
        val queryString = query.joinToString("&") { (key, value) -> "${encode(key)}=${encode(value)}" }
        return "$base$normalizedPath?$queryString"
    }

    /** Parses `Set-Cookie` header values into a `name -> value` map (first pair only). */
    fun parseSetCookies(setCookieHeaders: List<String>): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        for (header in setCookieHeaders) {
            val firstPart = header.substringBefore(';').trim()
            val eq = firstPart.indexOf('=')
            if (eq <= 0) continue
            val name = firstPart.substring(0, eq).trim()
            val value = firstPart.substring(eq + 1).trim()
            if (name.isNotEmpty()) result[name] = value
        }
        return result
    }

    fun decodeQueryValue(value: String): String = URLDecoder.decode(value, Charsets.UTF_8.name())

    fun buildCookieHeader(cookies: Map<String, String>): String? {
        val parts = cookies.filterValues { it.isNotEmpty() }.map { (k, v) -> "$k=$v" }
        return if (parts.isEmpty()) null else parts.joinToString("; ")
    }
}
