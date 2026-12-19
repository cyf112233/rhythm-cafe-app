package cafe.rdcafe.core.api

sealed class RhythmCafeException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {

    class Network(message: String, cause: Throwable? = null) : RhythmCafeException(message, cause)

    open class Http(
        val status: Int,
        val path: String,
        val bodySnippet: String,
        message: String = "HTTP $status for $path",
    ) : RhythmCafeException(message)

    class Forbidden(
        path: String,
        bodySnippet: String,
        message: String = "Forbidden: $path",
    ) : Http(403, path, bodySnippet, message)

    class NotFound(
        path: String,
        message: String = "Not found: $path",
    ) : Http(404, path, "", message)

    class Maintenance(
        message: String = "Rhythm Cafe is currently under maintenance.",
    ) : RhythmCafeException(message)

    class InvalidResponse(
        val path: String,
        message: String,
        cause: Throwable? = null,
    ) : RhythmCafeException(message, cause)

    class ApiKeyUnavailable(
        message: String = "API key was not returned by the server",
    ) : RhythmCafeException(message)
}

internal fun bodySnippet(body: String, maxLength: Int = 500): String =
    body.trim().take(maxLength)
