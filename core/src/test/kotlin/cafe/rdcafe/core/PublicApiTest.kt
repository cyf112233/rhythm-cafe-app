package cafe.rdcafe.core

import cafe.rdcafe.core.api.BridgeClient
import cafe.rdcafe.core.api.RhythmCafeApi
import cafe.rdcafe.core.api.RhythmCafeException
import cafe.rdcafe.core.auth.InMemoryAuthStore
import cafe.rdcafe.core.http.OkHttpEngine
import cafe.rdcafe.core.model.FacetField
import cafe.rdcafe.core.model.LevelSearchQuery
import cafe.rdcafe.core.model.PeerReviewFilter
import cafe.rdcafe.core.model.ShowHidden
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.nio.file.Files

class PublicApiTest {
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

    private fun api(store: InMemoryAuthStore = InMemoryAuthStore()): RhythmCafeApi {
        val bridge = BridgeClient(baseUrl = baseUrl(), engine = OkHttpEngine(), authStore = store)
        return RhythmCafeApi(bridge = bridge, engine = bridge.engine, baseUrl = baseUrl(), json = bridge.json)
    }

    @Test
    fun `searchLevels sends repeated params and auth headers and parses hits`(): Unit = runBlocking {
        val store = InMemoryAuthStore(sessionId = "sess", csrfToken = "csrf", apiKey = "key")
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {"results":{
                  "hits":[{"id":"rGSHpFBX","song":"Space Magic","artist":"meganeko"}],
                  "estimatedTotalHits":5485,"processingTimeMs":3,"limit":20,"offset":0,"query":"magic",
                  "facetDistribution":{"tags":[{"count":7,"highlighted":"<mark>magic</mark>","value":"magic"}]}
                }}
                """.trimIndent(),
            ),
        )
        val api = api(store)
        val query = LevelSearchQuery(
            q = "magic",
            page = 2,
            perPage = 50,
            minBpm = 120.0,
            maxBpm = 180.5,
            difficulty = setOf(2, 0),
            singlePlayer = true,
            twoPlayer = false,
            seizureWarning = true,
            tagsAll = listOf("oneshots", "freezeshots"),
            tagsAny = listOf("skipshots"),
            authorsAll = listOf("HexaCryonic"),
            artistsAll = listOf("meganeko"),
            submitterId = "u1",
            clubId = "c1",
            peerReview = PeerReviewFilter.PENDING,
            showHidden = ShowHidden.HIDDEN_ONLY,
        )
        val response = api.searchLevels(query)
        assertEquals(5485, response.results.estimatedTotalHits)
        assertEquals("rGSHpFBX", response.results.hits.single().id)
        assertEquals("magic", response.results.facetDistribution.tags.single().value)

        val request = server.takeRequest()
        assertEquals("/api/levels/", request.requestUrl!!.encodedPath)
        val url = request.requestUrl!!
        assertEquals("magic", url.queryParameter("q"))
        assertEquals("2", url.queryParameter("page"))
        assertEquals("50", url.queryParameter("per_page"))
        assertEquals("120", url.queryParameter("min_bpm"))
        assertEquals("180.5", url.queryParameter("max_bpm"))
        assertEquals(listOf("0", "2"), url.queryParameterValues("difficulty"))
        assertEquals("true", url.queryParameter("single_player"))
        assertEquals("false", url.queryParameter("two_player"))
        assertEquals("true", url.queryParameter("seizure_warning"))
        assertEquals(listOf("oneshots", "freezeshots"), url.queryParameterValues("tags_all"))
        assertEquals("skipshots", url.queryParameter("tags_any"))
        assertEquals("HexaCryonic", url.queryParameter("authors_all"))
        assertEquals("meganeko", url.queryParameter("artists_all"))
        assertEquals("u1", url.queryParameter("submitter_id"))
        assertEquals("c1", url.queryParameter("club_id"))
        assertEquals("pending", url.queryParameter("peer_review"))
        assertEquals("hidden_only", url.queryParameter("show_hidden"))
        assertEquals("Bearer key", request.getHeader("Authorization"))
        assertTrue(request.getHeader("Cookie")!!.contains("sessionid=sess"))
    }

    @Test
    fun `searchFacets sends facet query and field`(): Unit = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"facets":[{"count":5,"highlighted":"<mark>rock</mark>","value":"rock"}]}""",
            ),
        )
        val facets = api().searchFacets(
            field = FacetField.TAGS,
            facetQuery = "rock",
            baseQuery = LevelSearchQuery(q = "guitar", singlePlayer = true),
        )
        assertEquals(5, facets.single().count)
        assertEquals("rock", facets.single().value)
        val request = server.takeRequest()
        val url = request.requestUrl!!
        assertEquals("guitar", url.queryParameter("q"))
        assertEquals("true", url.queryParameter("single_player"))
        assertEquals("rock", url.queryParameter("facet_query"))
        assertEquals("tags", url.queryParameter("facet_query_field"))
    }

    @Test
    fun `getLevel returns null on 404 and decodes on 200`(): Unit = runBlocking {
        val api = api()
        server.enqueue(MockResponse().setResponseCode(404).setBody("Not found"))
        assertNull(api.getLevel("rMissing"))
        assertEquals("/api/levels/rMissing/", server.takeRequest().path)

        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"id":"r1","song":"S","artist":"A"}"""))
        val level = api.getLevel("r1")
        assertEquals("S", level?.song)
        assertEquals("/api/levels/r1/", server.takeRequest().path)
    }

    @Test
    fun `getTodaysBlend handles null and present`(): Unit = runBlocking {
        val api = api()
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"blend":null}"""))
        assertNull(api.getTodaysBlend())
        assertEquals("/api/levels/todays-blend/", server.takeRequest().path)

        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"blend":{"id":"rBlend01","song":"Daily"}}"""))
        assertEquals("Daily", api.getTodaysBlend()?.song)
        server.takeRequest()
    }

    @Test
    fun `public endpoints map maintenance and server errors`(): Unit = runBlocking {
        val api = api()
        server.enqueue(MockResponse().setResponseCode(503).setBody("maintenance"))
        try {
            api.searchLevels(LevelSearchQuery())
            fail("expected Maintenance")
        } catch (e: RhythmCafeException.Maintenance) {
            assertTrue(e.message!!.contains("maintenance"))
        }
        server.takeRequest()

        server.enqueue(MockResponse().setResponseCode(500).setBody("bad facet field"))
        try {
            api.searchLevels(LevelSearchQuery())
            fail("expected Http")
        } catch (e: RhythmCafeException.Http) {
            assertEquals(500, e.status)
        }
        server.takeRequest()

        server.enqueue(MockResponse().setResponseCode(200).setBody("{broken"))
        try {
            api.searchLevels(LevelSearchQuery())
            fail("expected InvalidResponse")
        } catch (e: RhythmCafeException.InvalidResponse) {
            assertEquals("/api/levels/", e.path)
        }
        server.takeRequest()
    }

    @Test
    fun `resolveDownload parses filename without following redirect`(): Unit = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(302)
                .addHeader(
                    "Location",
                    "https://c2.rhythm.cafe/rdzips/earlgrey/29/ee3933.rdzip?filename=Space%20Magic.rdzip",
                ),
        )
        val info = api().resolveDownload("rGSHpFBX")
        assertEquals("Space Magic.rdzip", info?.filename)
        assertEquals(
            "https://c2.rhythm.cafe/rdzips/earlgrey/29/ee3933.rdzip?filename=Space%20Magic.rdzip",
            info?.url,
        )
        val request = server.takeRequest()
        assertEquals("/levels/rGSHpFBX/download/", request.path)
        assertEquals(1, server.requestCount)

        server.enqueue(
            MockResponse()
                .setResponseCode(302)
                .addHeader("Location", "https://c2.rhythm.cafe/rdzips/x.rdzip"),
        )
        assertEquals("rGSHpFBX.rdzip", api().resolveDownload("rGSHpFBX")?.filename)
        server.takeRequest()

        server.enqueue(MockResponse().setResponseCode(404))
        assertNull(api().resolveDownload("rMissing"))
        server.takeRequest()
    }

    @Test
    fun `downloadLevel follows redirect and writes sanitized file`(): Unit = runBlocking {
        val tempDir = Files.createTempDirectory("rdcafe-download-test")
        try {
            val bytes = "PK-fake-rdzip-content".toByteArray()
            val fileUrl = server.url("/file.rdzip?filename=Space%20Magic.rdzip").toString()
            server.enqueue(
                MockResponse()
                    .setResponseCode(302)
                    .addHeader("Location", fileUrl),
            )
            server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(bytes)))

            val downloaded = api().downloadLevel("rGSHpFBX", tempDir)
            assertEquals("Space Magic.rdzip", downloaded?.filename)
            assertEquals(tempDir.resolve("Space Magic.rdzip"), downloaded?.path)
            assertEquals(bytes.size.toLong(), downloaded?.bytes)
            assertArrayEquals(bytes, Files.readAllBytes(downloaded!!.path))

            val downloadRequest = server.takeRequest()
            assertEquals("/levels/rGSHpFBX/download/", downloadRequest.path)
            val fileRequest = server.takeRequest()
            assertTrue(fileRequest.path!!.startsWith("/file.rdzip"))
        } finally {
            Files.list(tempDir).use { stream -> stream.forEach { Files.deleteIfExists(it) } }
            Files.deleteIfExists(tempDir)
        }
    }

    @Test
    fun `downloadLevel returns null on missing level`(): Unit = runBlocking {
        val tempDir = Files.createTempDirectory("rdcafe-download-missing")
        try {
            server.enqueue(MockResponse().setResponseCode(404))
            assertNull(api().downloadLevel("rMissing", tempDir))
            server.takeRequest()
        } finally {
            Files.deleteIfExists(tempDir)
        }
    }

    @Test
    fun `executeWebhook forwards method body headers and raw response`(): Unit = runBlocking {
        val store = InMemoryAuthStore(sessionId = "sess", csrfToken = "csrf", apiKey = "key")
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"ok":true}"""))
        val api = api(store)
        val payload = """{"content":"hi"}""".toByteArray()
        val response = api.executeWebhook(
            code = "tok+en=",
            method = "POST",
            body = payload,
            contentType = "application/json",
            userAgent = "RdCafe/0.1",
        )
        assertEquals(201, response.status)
        assertEquals("""{"ok":true}""", response.body)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/execute_webhook/tok%2Ben%3D/", request.requestUrl!!.encodedPath)
        assertEquals("Bearer key", request.getHeader("Authorization"))
        assertTrue(request.getHeader("Cookie")!!.contains("sessionid=sess"))
        assertEquals("application/json", request.getHeader("Content-Type"))
        assertEquals("RdCafe/0.1", request.getHeader("User-Agent"))
        assertArrayEquals(payload, request.body.readByteArray())
        assertNull(request.getHeader("X-CSRFToken"))
    }

    @Test
    fun `executeEncryptedWebhookPath keeps pre-encoded path`(): Unit = runBlocking {
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"error":"invalid"}"""))
        val response = api().executeEncryptedWebhookPath("/api/execute_webhook/abc%3D/?_bridge=1")
        assertEquals(400, response.status)
        val request = server.takeRequest()
        assertEquals("/api/execute_webhook/abc%3D/?_bridge=1", request.path)
        assertFalse(request.path!!.contains("%253D"))
    }
}
