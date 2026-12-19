package cafe.rdcafe.core

import cafe.rdcafe.core.api.BridgeClient
import cafe.rdcafe.core.api.BridgeResult
import cafe.rdcafe.core.api.DiscordLoginStart
import cafe.rdcafe.core.api.RhythmCafeApi
import cafe.rdcafe.core.api.RhythmCafeException
import cafe.rdcafe.core.api.hasError
import cafe.rdcafe.core.api.hasSuccess
import cafe.rdcafe.core.api.messages
import cafe.rdcafe.core.auth.InMemoryAuthStore
import cafe.rdcafe.core.http.HttpResponse
import cafe.rdcafe.core.http.OkHttpEngine
import cafe.rdcafe.core.model.ApiKeyProps
import cafe.rdcafe.core.model.ClubRole
import cafe.rdcafe.core.model.DefaultPrPreference
import cafe.rdcafe.core.model.EmptyProps
import cafe.rdcafe.core.model.SettingsForm
import cafe.rdcafe.core.model.ThemePreference
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.net.URLDecoder

class BridgeClientTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun baseUrl(): String = server.url("/").toString().trimEnd('/')

    private fun client(store: InMemoryAuthStore = InMemoryAuthStore()): BridgeClient =
        BridgeClient(baseUrl = baseUrl(), engine = OkHttpEngine(), authStore = store)

    private fun api(client: BridgeClient): RhythmCafeApi =
        RhythmCafeApi(bridge = client, engine = client.engine, baseUrl = client.baseUrl, json = client.json)

    @Test
    fun `get render parses props context and captures cookies`(): Unit = runBlocking {
        val store = InMemoryAuthStore()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Set-Cookie", "csrftoken=cookieTok; Path=/")
                .addHeader("Set-Cookie", "sessionid=sess1; Path=/; HttpOnly")
                .setBody(
                    renderResponse(
                        propsJson = """{"daily_blend_level":{"id":"rBlend01","song":"Blend"}}""",
                        contextJson = authenticatedContextJson(userId = "u1", displayName = "Alice", csrf = "ctxTok", isReviewer = true),
                        messagesJson = """[{"level":"success","html":"Welcome"}]""",
                        view = "Home",
                    ).body,
                ),
        )
        val result = client(store).get("/", deserializer = cafe.rdcafe.core.model.HomeProps.serializer())
        val render = result as BridgeResult.Render
        assertEquals("Home", render.view)
        assertEquals("rBlend01", render.props.dailyBlendLevel?.id)
        assertEquals("u1", render.context?.user?.id)
        assertTrue(render.context?.user?.authenticated!!)
        assertTrue(render.context?.user?.isPeerReviewer!!)
        assertEquals("Welcome", render.messages.single().html)
        assertTrue(render.hasSuccess())
        // context.csrf_token wins over the cookie value
        assertEquals("ctxTok", store.csrfToken)
        assertEquals("sess1", store.sessionId)

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/?_bridge=1", request.path)
        assertEquals("application/json", request.getHeader("Accept"))
        assertNull(request.getHeader("Authorization"))
    }

    @Test
    fun `post fetches csrf from login page then sends header cookie and form`(): Unit = runBlocking {
        val store = InMemoryAuthStore()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Set-Cookie", "csrftoken=csrf123; Path=/")
                .setBody("""<form><input type="hidden" name="csrfmiddlewaretoken" value="csrf123"></form>"""),
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    renderResponse(
                        propsJson = "{}",
                        contextJson = authenticatedContextJson(csrf = "csrf123"),
                        messagesJson = """[{"level":"success","html":"Settings saved."}]""",
                        view = "Settings",
                    ).body,
                ),
        )
        val api = api(client(store))
        val form = SettingsForm(
            displayName = "Bob",
            themePreference = ThemePreference.DARK,
            defaultPrPreference = DefaultPrPreference.PENDING,
            showRdDirect = true,
            rdLaunchUrl = "steam://run/774181",
        )
        val result = api.updateSettings(form)
        assertTrue(result is BridgeResult.Render)
        assertTrue(result.hasSuccess())
        assertEquals("csrf123", store.csrfToken)

        val loginRequest = server.takeRequest()
        assertEquals("GET", loginRequest.method)
        assertEquals("/accounts/login/", loginRequest.path)

        val postRequest = server.takeRequest()
        assertEquals("POST", postRequest.method)
        assertEquals("/accounts/profile/settings/?_bridge=1", postRequest.path)
        assertEquals("csrf123", postRequest.getHeader("X-CSRFToken"))
        assertTrue(postRequest.getHeader("Cookie")!!.contains("csrftoken=csrf123"))
        assertTrue(postRequest.getHeader("Content-Type")!!.startsWith("application/x-www-form-urlencoded"))
        val fields = parseForm(postRequest.body.readUtf8())
        assertEquals("Bob", fields["display_name"])
        assertEquals("dark", fields["theme_preference"])
        assertEquals("pending", fields["default_pr_preference"])
        assertEquals("on", fields["show_rddirect"])
        assertEquals("steam://run/774181", fields["rd_launch_url"])
    }

    @Test
    fun `post uses cached csrf session cookie and api key bearer`(): Unit = runBlocking {
        val store = InMemoryAuthStore(sessionId = "sess", csrfToken = "cached", apiKey = "key123")
        server.enqueue(renderResponse(propsJson = "{}", contextJson = anonymousContextJson()).asMock())
        val api = api(client(store))
        val result = api.createInvite("c1", ClubRole.ADMIN)
        assertTrue(result is BridgeResult.Render)
        assertEquals(1, server.requestCount)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/groups/c1/settings/members/invite/?_bridge=1", request.path)
        assertEquals("cached", request.getHeader("X-CSRFToken"))
        assertEquals("Bearer key123", request.getHeader("Authorization"))
        val cookie = request.getHeader("Cookie")!!
        assertTrue(cookie.contains("sessionid=sess"))
        assertTrue(cookie.contains("csrftoken=cached"))
        val fields = parseForm(request.body.readUtf8())
        assertEquals("admin", fields["role"])
    }

    @Test
    fun `bridge redirect action is not an error and carries path`(): Unit = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody("""{"action":"redirect","path":"/accounts/login/?next=/accounts/profile/"}"""),
        )
        val result = api(client()).profile()
        assertEquals(BridgeResult.Redirect("/accounts/login/?next=/accounts/profile/"), result)
        assertTrue(result.messages().isEmpty())
        assertFalse(result.hasError())
        val request = server.takeRequest()
        assertEquals("/accounts/profile/?_bridge=1", request.path)
    }

    @Test
    fun `error statuses map to exceptions`(): Unit = runBlocking {
        val client = client(InMemoryAuthStore(csrfToken = "t"))

        server.enqueue(MockResponse().setResponseCode(403).setBody("<html>CSRF Failed</html>"))
        try {
            client.post("/accounts/profile/settings/", deserializer = EmptyProps.serializer())
            fail("expected Forbidden")
        } catch (e: RhythmCafeException.Forbidden) {
            assertEquals(403, e.status)
            assertEquals("/accounts/profile/settings/", e.path)
            assertTrue(e.bodySnippet.contains("CSRF"))
        }
        server.takeRequest()

        server.enqueue(MockResponse().setResponseCode(404).setBody("Not found"))
        try {
            client.get("/levels/r1/", deserializer = EmptyProps.serializer())
            fail("expected NotFound")
        } catch (e: RhythmCafeException.NotFound) {
            assertEquals(404, e.status)
        }
        server.takeRequest()

        server.enqueue(
            MockResponse().setResponseCode(503).setBody("Rhythm Cafe is currently under maintenance."),
        )
        try {
            client.get("/", deserializer = EmptyProps.serializer())
            fail("expected Maintenance")
        } catch (e: RhythmCafeException.Maintenance) {
            assertTrue(e.message!!.contains("maintenance"))
        }
        server.takeRequest()

        server.enqueue(MockResponse().setResponseCode(500).setBody("boom"))
        try {
            client.get("/", deserializer = EmptyProps.serializer())
            fail("expected Http")
        } catch (e: RhythmCafeException.Http) {
            assertEquals(500, e.status)
        }
        server.takeRequest()

        server.enqueue(MockResponse().setResponseCode(200).setBody("not json"))
        try {
            client.get("/", deserializer = EmptyProps.serializer())
            fail("expected InvalidResponse")
        } catch (e: RhythmCafeException.InvalidResponse) {
            assertEquals("/", e.path)
        }
        server.takeRequest()
    }

    @Test
    fun `api key endpoints and automatic storage`(): Unit = runBlocking {
        val store = InMemoryAuthStore(sessionId = "sess", csrfToken = "csrf")
        val api = api(client(store))
        server.enqueue(renderResponse(propsJson = """{"has_api_key":false,"api_key":null}""").asMock())
        val status = api.apiKeyStatus() as BridgeResult.Render
        assertFalse(status.props.hasApiKey)
        assertNull(status.props.apiKey)
        assertEquals("/accounts/profile/api-key/?_bridge=1", server.takeRequest().path)

        server.enqueue(renderResponse(propsJson = """{"has_api_key":true,"api_key":"secret-new-key"}""").asMock())
        val generated = api.generateApiKey() as BridgeResult.Render
        assertTrue(generated.props.hasApiKey)
        assertEquals("secret-new-key", generated.props.apiKey)
        assertEquals("secret-new-key", store.apiKey)
        val post = server.takeRequest()
        assertEquals("POST", post.method)
        assertEquals("/accounts/profile/api-key/?_bridge=1", post.path)
        assertEquals("csrf", post.getHeader("X-CSRFToken"))
        assertEquals("", post.body.readUtf8())

        // Subsequent request uses the freshly generated key.
        server.enqueue(renderResponse(propsJson = """{"has_api_key":true,"api_key":null}""").asMock())
        api.apiKeyStatus()
        assertEquals("Bearer secret-new-key", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `discord login flow returns authorize url and captures cookies`(): Unit = runBlocking {
        val store = InMemoryAuthStore()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Set-Cookie", "csrftoken=loginCsrf; Path=/")
                .setBody("""<input name="csrfmiddlewaretoken" value="loginCsrf">"""),
        )
        val authorizeUrl =
            "https://discord.com/api/oauth2/authorize?client_id=123&redirect_uri=https%3A%2F%2Frhythm.cafe%2Faccounts%2Fdiscord%2Flogin%2Fcallback%2F&scope=identify"
        server.enqueue(
            MockResponse()
                .setResponseCode(302)
                .addHeader("Location", authorizeUrl),
        )
        val client = client(store)
        val result = client.startDiscordLogin(next = "/levels/")
        assertEquals(DiscordLoginStart.Authorize(authorizeUrl), result)
        assertEquals("loginCsrf", store.csrfToken)

        val loginPage = server.takeRequest()
        assertEquals("GET", loginPage.method)
        assertEquals("/accounts/login/?next=%2Flevels%2F", loginPage.path)

        val post = server.takeRequest()
        assertEquals("POST", post.method)
        assertEquals("/accounts/discord/login/", post.path)
        assertEquals("loginCsrf", post.getHeader("X-CSRFToken"))
        assertTrue(post.getHeader("Cookie")!!.contains("csrftoken=loginCsrf"))
        val fields = parseForm(post.body.readUtf8())
        assertEquals("loginCsrf", fields["csrfmiddlewaretoken"])
        assertEquals("/levels/", fields["next"])
    }

    @Test
    fun `discord login detects already authenticated redirect`(): Unit = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(302)
                .addHeader("Location", "/accounts/profile/"),
        )
        val result = client().startDiscordLogin(next = "/accounts/profile/")
        assertEquals(DiscordLoginStart.AlreadyAuthenticated("/accounts/profile/"), result)
        assertEquals(1, server.requestCount)
        server.takeRequest()
    }

    @Test
    fun `webview callback cookies can be captured`() {
        val store = InMemoryAuthStore()
        val client = client(store)
        client.captureCookies(
            listOf(
                "sessionid=webSession; Path=/; HttpOnly",
                "csrftoken=webCsrf; Path=/",
            ),
        )
        assertEquals("webSession", store.sessionId)
        assertEquals("webCsrf", store.csrfToken)
    }

    @Test
    fun `logout posts with csrf and clears session`(): Unit = runBlocking {
        val store = InMemoryAuthStore(sessionId = "sess", csrfToken = "csrf", apiKey = "key")
        server.enqueue(MockResponse().setResponseCode(302).addHeader("Location", "/"))
        client(store).logout()
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/accounts/logout/", request.path)
        assertEquals("csrf", request.getHeader("X-CSRFToken"))
        assertTrue(request.getHeader("Cookie")!!.contains("sessionid=sess"))
        assertNull(store.sessionId)
        assertEquals("csrf", store.csrfToken)
        assertEquals("key", store.apiKey)
    }

    @Test
    fun `login html csrf fallback parses hidden input`(): Unit = runBlocking {
        val store = InMemoryAuthStore()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""<form><input type="hidden" name="csrfmiddlewaretoken" value="fromHtml"></form>"""),
        )
        server.enqueue(renderResponse(propsJson = "{}", contextJson = anonymousContextJson()).asMock())
        val client = client(store)
        client.post("/accounts/profile/settings/", listOf("display_name" to "x"), deserializer = EmptyProps.serializer())
        assertEquals("fromHtml", store.csrfToken)
        val login = server.takeRequest()
        assertEquals("/accounts/login/", login.path)
        val post = server.takeRequest()
        assertEquals("fromHtml", post.getHeader("X-CSRFToken"))
    }

    private fun okhttp3.mockwebserver.RecordedRequest.bodyString(): String = body.readUtf8()

    private fun parseForm(body: String): Map<String, String> =
        body.split('&')
            .filter { it.isNotEmpty() }
            .associate { part ->
                val idx = part.indexOf('=')
                val key = URLDecoder.decode(part.substring(0, idx), "UTF-8")
                val value = URLDecoder.decode(part.substring(idx + 1), "UTF-8")
                key to value
            }

    private fun HttpResponse.asMock(): MockResponse {
        val mock = MockResponse().setResponseCode(status)
        headers.forEach { (key, values) -> values.forEach { mock.addHeader(key, it) } }
        return mock.setBody(body)
    }
}
