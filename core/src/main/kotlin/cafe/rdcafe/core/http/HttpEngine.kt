package cafe.rdcafe.core.http

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

sealed interface HttpBody {
    data class Form(val fields: List<Pair<String, String>>) : HttpBody
    data class Raw(val bytes: ByteArray, val contentType: String? = null) : HttpBody
}

data class HttpRequest(
    val method: String = "GET",
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val body: HttpBody? = null,
    val followRedirects: Boolean = true,
)

data class HttpResponse(
    val status: Int,
    val headers: Map<String, List<String>>,
    val body: String,
) {
    fun headerValues(name: String): List<String> =
        headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value.orEmpty()

    fun header(name: String): String? = headerValues(name).firstOrNull()
}

interface HttpEngine {
    suspend fun execute(request: HttpRequest): HttpResponse

    /** Streams [url] into [destination] (creating parent directories) and returns bytes written. */
    suspend fun download(url: String, destination: Path, headers: Map<String, String> = emptyMap()): Long
}

class OkHttpEngine(
    private val client: OkHttpClient = defaultClient(),
) : HttpEngine {

    override suspend fun execute(request: HttpRequest): HttpResponse = withContext(Dispatchers.IO) {
        val requestBuilder = Request.Builder().url(request.url)
        request.headers.forEach { (key, value) -> requestBuilder.header(key, value) }

        val method = request.method.uppercase()
        val body = when (val body = request.body) {
            is HttpBody.Form -> {
                val form = FormBody.Builder()
                body.fields.forEach { (key, value) -> form.add(key, value) }
                form.build()
            }

            is HttpBody.Raw -> body.bytes.toRequestBody(body.contentType?.toMediaTypeOrNull())
            null -> if (method in METHODS_REQUIRING_BODY) "".toRequestBody(null) else null
        }
        requestBuilder.method(method, body)

        val perRequestClient = client.newBuilder()
            .followRedirects(request.followRedirects)
            .followSslRedirects(request.followRedirects)
            .build()

        perRequestClient.newCall(requestBuilder.build()).execute().use { response ->
            val headers = response.headers.names().associate { name ->
                name.lowercase() to response.headers.values(name)
            }
            HttpResponse(
                status = response.code,
                headers = headers,
                body = response.body?.string().orEmpty(),
            )
        }
    }

    override suspend fun download(
        url: String,
        destination: Path,
        headers: Map<String, String>,
    ): Long = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(url)
        headers.forEach { (key, value) -> builder.header(key, value) }
        client.newCall(builder.get().build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw java.io.IOException("Download failed with HTTP ${response.code}")
            }
            destination.toAbsolutePath().parent?.let { Files.createDirectories(it) }
            val body = response.body ?: throw java.io.IOException("Empty response body")
            body.byteStream().use { input ->
                Files.newOutputStream(destination).use { output ->
                    input.copyTo(output)
                }
            }
        }
    }

    companion object {
        private val METHODS_REQUIRING_BODY = setOf("POST", "PUT", "PATCH")

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
