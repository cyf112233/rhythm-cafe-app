package cafe.rdcafe.core

import cafe.rdcafe.core.http.HttpEngine
import cafe.rdcafe.core.http.HttpRequest
import cafe.rdcafe.core.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path

class FakeHttpEngine(
    private val handler: suspend (HttpRequest) -> HttpResponse,
) : HttpEngine {
    val requests = mutableListOf<HttpRequest>()

    override suspend fun execute(request: HttpRequest): HttpResponse {
        requests += request
        return handler(request)
    }

    override suspend fun download(url: String, destination: Path, headers: Map<String, String>): Long {
        val bytes = "fake-rdzip-bytes".toByteArray()
        destination.toAbsolutePath().parent?.let { Files.createDirectories(it) }
        Files.write(destination, bytes)
        return bytes.size.toLong()
    }
}

fun redirectResponse(path: String = "/done"): HttpResponse =
    HttpResponse(200, emptyMap(), """{"action":"redirect","path":"$path"}""")

fun renderResponse(
    propsJson: String = "{}",
    contextJson: String? = null,
    messagesJson: String = "[]",
    view: String = "Test",
    overlay: Boolean = false,
    headers: Map<String, List<String>> = emptyMap(),
): HttpResponse {
    val contextPart = if (contextJson != null) ""","context":$contextJson""" else ""
    val body = """{"action":"render","view":"$view","overlay":$overlay,"metadata":{"title":"T"},"props":$propsJson,"messages":$messagesJson$contextPart}"""
    return HttpResponse(200, headers, body)
}

fun anonymousContextJson(csrf: String = ""): String =
    """{"csrf_token":"$csrf","user":{"authenticated":false}}"""

fun authenticatedContextJson(
    userId: String = "u1",
    displayName: String = "Alice",
    csrf: String = "",
    isReviewer: Boolean = false,
): String = """{"csrf_token":"$csrf","user":{"authenticated":true,"id":"$userId","displayName":"$displayName","theme_preference":"dark","default_pr_preference":"pending","is_peer_reviewer":$isReviewer}}"""
