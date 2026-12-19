package cafe.rdcafe.core.api

import cafe.rdcafe.core.auth.AuthStore
import cafe.rdcafe.core.http.HttpBody
import cafe.rdcafe.core.http.HttpEngine
import cafe.rdcafe.core.http.HttpRequest
import cafe.rdcafe.core.http.HttpUtil
import cafe.rdcafe.core.model.BridgeContext
import cafe.rdcafe.core.model.BridgeEnvelope
import cafe.rdcafe.core.model.BridgeMessage
import cafe.rdcafe.core.model.BridgeMetadata
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

sealed interface BridgeResult<out T> {
    data class Render<T>(
        val view: String?,
        val overlay: Boolean,
        val metadata: BridgeMetadata?,
        val props: T,
        val context: BridgeContext?,
        val messages: List<BridgeMessage>,
    ) : BridgeResult<T>

    data class Redirect(val path: String) : BridgeResult<Nothing>
}

sealed interface DiscordLoginStart {
    data class Authorize(val url: String) : DiscordLoginStart
    data class AlreadyAuthenticated(val redirectPath: String) : DiscordLoginStart
}

fun BridgeResult<*>.messages(): List<BridgeMessage> = when (this) {
    is BridgeResult.Render -> messages
    is BridgeResult.Redirect -> emptyList()
}

fun BridgeResult<*>.hasError(): Boolean = messages().any { it.level == "error" }

fun BridgeResult<*>.hasWarning(): Boolean = messages().any { it.level == "warning" }

fun BridgeResult<*>.hasSuccess(): Boolean = messages().any { it.level == "success" }

/**
 * Client for Django-Bridge JSON endpoints (`?_bridge=1`).
 *
 * Handles:
 * - `_bridge=1` injection and form encoding (Bridge views only read `request.POST`),
 * - CSRF token bootstrap (`GET /accounts/login/` or Bridge `context.csrf_token`) and
 *   `Cookie: csrftoken` + `X-CSRFToken` on every unsafe request,
 * - Session cookie persistence and API Key `Authorization: Bearer` (which takes
 *   precedence over the session server-side),
 * - redirect actions (`action: "redirect"`, still HTTP 200),
 * - status mapping (403/404/503/other) to [RhythmCafeException].
 */
class BridgeClient(
    val baseUrl: String = DEFAULT_BASE_URL,
    val engine: HttpEngine,
    val authStore: AuthStore,
    val json: Json = DefaultJson,
) {
    private sealed interface RawBridge {
        data class Render(val envelope: BridgeEnvelope, val propsElement: JsonElement) : RawBridge
        data class Redirect(val path: String) : RawBridge
    }

    suspend fun <T> get(
        path: String,
        query: List<Pair<String, String>> = emptyList(),
        deserializer: DeserializationStrategy<T>,
    ): BridgeResult<T> = decode(sendBridge("GET", path, query, null), path, deserializer)

    suspend fun <T> post(
        path: String,
        fields: List<Pair<String, String>> = emptyList(),
        query: List<Pair<String, String>> = emptyList(),
        deserializer: DeserializationStrategy<T>,
    ): BridgeResult<T> = decode(sendBridge("POST", path, query, fields), path, deserializer)

    suspend fun getRawProps(
        path: String,
        query: List<Pair<String, String>> = emptyList(),
    ): BridgeResult<JsonElement?> = when (val result = sendBridge("GET", path, query, null)) {
        is RawBridge.Redirect -> BridgeResult.Redirect(result.path)
        is RawBridge.Render -> BridgeResult.Render(
            view = result.envelope.view,
            overlay = result.envelope.overlay,
            metadata = result.envelope.metadata,
            props = result.propsElement,
            context = result.envelope.context,
            messages = result.envelope.messages,
        )
    }

    suspend fun postRawProps(
        path: String,
        fields: List<Pair<String, String>> = emptyList(),
        query: List<Pair<String, String>> = emptyList(),
    ): BridgeResult<JsonElement?> = when (val result = sendBridge("POST", path, query, fields)) {
        is RawBridge.Redirect -> BridgeResult.Redirect(result.path)
        is RawBridge.Render -> BridgeResult.Render(
            view = result.envelope.view,
            overlay = result.envelope.overlay,
            metadata = result.envelope.metadata,
            props = result.propsElement,
            context = result.envelope.context,
            messages = result.envelope.messages,
        )
    }

    private fun <T> decode(
        result: RawBridge,
        path: String,
        deserializer: DeserializationStrategy<T>,
    ): BridgeResult<T> = when (result) {
        is RawBridge.Redirect -> BridgeResult.Redirect(result.path)
        is RawBridge.Render -> {
            val props = try {
                json.decodeFromJsonElement(deserializer, result.propsElement)
            } catch (e: Exception) {
                throw RhythmCafeException.InvalidResponse(path, "Failed to decode props for $path: ${e.message}", e)
            }
            BridgeResult.Render(
                view = result.envelope.view,
                overlay = result.envelope.overlay,
                metadata = result.envelope.metadata,
                props = props,
                context = result.envelope.context,
                messages = result.envelope.messages,
            )
        }
    }

    private suspend fun sendBridge(
        method: String,
        path: String,
        query: List<Pair<String, String>>,
        fields: List<Pair<String, String>>?,
    ): RawBridge {
        val unsafe = isUnsafeMethod(method)
        val csrf = if (unsafe) ensureCsrfToken(path) else authStore.csrfToken
        val headers = buildMap {
            put("Accept", "application/json")
            authStore.apiKey?.takeIf { it.isNotBlank() }?.let { put("Authorization", "Bearer $it") }
            if (unsafe && !csrf.isNullOrBlank()) put("X-CSRFToken", csrf)
            cookieHeader(sessionId = authStore.sessionId, csrfToken = csrf ?: authStore.csrfToken)?.let {
                put("Cookie", it)
            }
        }
        val url = HttpUtil.buildUrl(baseUrl, path, query + ("_bridge" to "1"))
        val request = HttpRequest(
            method = method,
            url = url,
            headers = headers,
            body = if (unsafe) HttpBody.Form(fields.orEmpty()) else null,
        )
        val response = executeSafely(request, path)
        captureCookies(response)
        checkCommonErrors(response, path)

        val envelope = try {
            json.decodeFromString(BridgeEnvelope.serializer(), response.body)
        } catch (e: Exception) {
            throw RhythmCafeException.InvalidResponse(path, "Invalid Bridge JSON for $path: ${e.message}", e)
        }
        envelope.context?.csrfToken?.takeIf { it.isNotBlank() }?.let { authStore.csrfToken = it }

        return when (envelope.action) {
            "redirect" -> RawBridge.Redirect(envelope.path.orEmpty())
            "render" -> {
                val props = envelope.props?.takeUnless { it is JsonNull } ?: JsonObject(emptyMap())
                RawBridge.Render(envelope, props)
            }
            else -> throw RhythmCafeException.InvalidResponse(
                path,
                "Unexpected Bridge action '${envelope.action}' for $path",
            )
        }
    }

    private suspend fun ensureCsrfToken(path: String): String {
        authStore.csrfToken?.takeIf { it.isNotBlank() }?.let { return it }
        fetchCsrfToken()
        return authStore.csrfToken?.takeIf { it.isNotBlank() }
            ?: throw RhythmCafeException.InvalidResponse(path, "Could not obtain a CSRF token")
    }

    private suspend fun fetchCsrfToken() {
        val headers = buildMap {
            put("Accept", "text/html")
            cookieHeader(authStore.sessionId, authStore.csrfToken)?.let { put("Cookie", it) }
        }
        val response = executeSafely(
            HttpRequest(
                method = "GET",
                url = HttpUtil.buildUrl(baseUrl, "/accounts/login/"),
                headers = headers,
                followRedirects = false,
            ),
            "/accounts/login/",
        )
        captureCookies(response)
        if (authStore.csrfToken.isNullOrBlank()) {
            // The HTML form also embeds the token as a fallback.
            val match = CSRF_INPUT_REGEX.find(response.body)
            if (match != null) {
                authStore.csrfToken = match.groupValues[1]
            }
        }
        if (authStore.csrfToken.isNullOrBlank()) {
            // Any Bridge response also yields context.csrf_token.
            runCatching { sendBridge("GET", "/", emptyList(), null) }
        }
    }

    suspend fun startDiscordLogin(next: String? = null): DiscordLoginStart {
        val loginQuery = if (next != null) listOf("next" to next) else emptyList()
        val loginPage = executeSafely(
            HttpRequest(
                method = "GET",
                url = HttpUtil.buildUrl(baseUrl, "/accounts/login/", loginQuery),
                headers = buildMap {
                    put("Accept", "text/html")
                    cookieHeader(authStore.sessionId, authStore.csrfToken)?.let { put("Cookie", it) }
                },
                followRedirects = false,
            ),
            "/accounts/login/",
        )
        captureCookies(loginPage)
        checkCommonErrors(loginPage, "/accounts/login/")
        if (loginPage.status in 300..399) {
            val location = loginPage.header("Location")
            if (!location.isNullOrBlank()) {
                return if (location.startsWith("http://") || location.startsWith("https://")) {
                    DiscordLoginStart.Authorize(location)
                } else {
                    DiscordLoginStart.AlreadyAuthenticated(location)
                }
            }
        }
        val csrf = authStore.csrfToken?.takeIf { it.isNotBlank() }
            ?: CSRF_INPUT_REGEX.find(loginPage.body)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
            ?: throw RhythmCafeException.InvalidResponse("/accounts/login/", "Could not obtain a CSRF token")
        authStore.csrfToken = csrf

        val fields = buildList {
            add("csrfmiddlewaretoken" to csrf)
            if (next != null) add("next" to next)
        }
        val authResponse = executeSafely(
            HttpRequest(
                method = "POST",
                url = HttpUtil.buildUrl(baseUrl, "/accounts/discord/login/"),
                headers = buildMap {
                    put("Accept", "text/html")
                    put("Content-Type", "application/x-www-form-urlencoded")
                    cookieHeader(authStore.sessionId, csrf)?.let { put("Cookie", it) }
                    put("X-CSRFToken", csrf)
                },
                body = HttpBody.Form(fields),
                followRedirects = false,
            ),
            "/accounts/discord/login/",
        )
        captureCookies(authResponse)
        checkCommonErrors(authResponse, "/accounts/discord/login/")
        if (authResponse.status !in 300..399) {
            throw RhythmCafeException.InvalidResponse(
                "/accounts/discord/login/",
                "Expected redirect from Discord login, got HTTP ${authResponse.status}",
            )
        }
        val location = authResponse.header("Location")
            ?: throw RhythmCafeException.InvalidResponse("/accounts/discord/login/", "Missing Location header")
        return DiscordLoginStart.Authorize(location)
    }

    suspend fun logout() {
        val path = "/accounts/logout/"
        val csrf = authStore.csrfToken?.takeIf { it.isNotBlank() } ?: run {
            fetchCsrfToken()
            authStore.csrfToken?.takeIf { it.isNotBlank() }
                ?: throw RhythmCafeException.InvalidResponse(path, "Could not obtain a CSRF token")
        }
        val headers = buildMap {
            put("Accept", "text/html")
            cookieHeader(authStore.sessionId, csrf)?.let { put("Cookie", it) }
            put("X-CSRFToken", csrf)
        }
        val response = executeSafely(
            HttpRequest(
                method = "POST",
                url = HttpUtil.buildUrl(baseUrl, path),
                headers = headers,
                body = HttpBody.Form(listOf("csrfmiddlewaretoken" to csrf)),
                followRedirects = false,
            ),
            path,
        )
        captureCookies(response)
        checkCommonErrors(response, path)
        if (response.status !in 200..399) {
            throw RhythmCafeException.Http(response.status, path, bodySnippet(response.body))
        }
        authStore.sessionId = null
    }

    /** Captures `sessionid` / `csrftoken` from `Set-Cookie` values (e.g. from an in-app WebView callback). */
    fun captureCookies(setCookieHeaders: List<String>) {
        val cookies = HttpUtil.parseSetCookies(setCookieHeaders)
        cookies["sessionid"]?.let { authStore.sessionId = it.takeIf(String::isNotEmpty) }
        cookies["csrftoken"]?.let { authStore.csrfToken = it.takeIf(String::isNotEmpty) }
    }

    private fun captureCookies(response: cafe.rdcafe.core.http.HttpResponse) {
        captureCookies(response.headerValues("Set-Cookie"))
    }

    private suspend fun executeSafely(request: HttpRequest, path: String): cafe.rdcafe.core.http.HttpResponse =
        try {
            engine.execute(request)
        } catch (e: RhythmCafeException) {
            throw e
        } catch (e: Exception) {
            throw RhythmCafeException.Network("Network error for $path: ${e.message}", e)
        }

    private fun checkCommonErrors(response: cafe.rdcafe.core.http.HttpResponse, path: String) {
        when (response.status) {
            503 -> throw RhythmCafeException.Maintenance()
            403 -> throw RhythmCafeException.Forbidden(path, bodySnippet(response.body))
            404 -> throw RhythmCafeException.NotFound(path)
        }
        if (response.status !in 200..399) {
            throw RhythmCafeException.Http(response.status, path, bodySnippet(response.body))
        }
    }

    private fun cookieHeader(sessionId: String?, csrfToken: String?): String? = HttpUtil.buildCookieHeader(
        mapOf(
            "sessionid" to sessionId.orEmpty(),
            "csrftoken" to csrfToken.orEmpty(),
        ),
    )

    private fun isUnsafeMethod(method: String): Boolean =
        method.uppercase() in setOf("POST", "PUT", "PATCH", "DELETE")

    companion object {
        const val DEFAULT_BASE_URL = "https://rhythm.cafe"
        private val CSRF_INPUT_REGEX =
            Regex("""name=["']csrfmiddlewaretoken["'][^>]*value=["']([^"']+)["']""")
    }
}
