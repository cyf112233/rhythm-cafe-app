package cafe.rdcafe.core

import cafe.rdcafe.core.api.BridgeClient
import cafe.rdcafe.core.api.DefaultJson
import cafe.rdcafe.core.api.RhythmCafeApi
import cafe.rdcafe.core.auth.InMemoryAuthStore
import cafe.rdcafe.core.model.FacetDistribution
import cafe.rdcafe.core.model.FacetField
import cafe.rdcafe.core.model.FacetValue
import cafe.rdcafe.core.model.LevelSearchQuery
import cafe.rdcafe.core.model.RDLevel
import cafe.rdcafe.core.repo.AccountRepository
import cafe.rdcafe.core.repo.LevelRepository
import cafe.rdcafe.core.repo.LevelSearchSource
import cafe.rdcafe.core.repo.SearchPage
import cafe.rdcafe.core.state.LevelSearchController
import cafe.rdcafe.core.state.SearchFilters
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepositoryControllerTest {
    private val baseUrl = "https://rhythm.cafe"

    private fun apiWith(engine: FakeHttpEngine, store: InMemoryAuthStore = InMemoryAuthStore(csrfToken = "csrf")): RhythmCafeApi {
        val bridge = BridgeClient(baseUrl = baseUrl, engine = engine, authStore = store)
        return RhythmCafeApi(bridge, engine, baseUrl, DefaultJson)
    }

    private fun searchJson(ids: List<String>, limit: Int, offset: Int, total: Int): String {
        val hits = ids.joinToString(",") { """{"id":"$it","song":"Song $it"}""" }
        return """{"results":{"hits":[$hits],"estimatedTotalHits":$total,"processingTimeMs":2,"limit":$limit,"offset":$offset,"query":"q"}}"""
    }

    @Test
    fun `LevelRepository truncates hits to limit dedupes and computes hasMore`(): Unit = runBlocking {
        var call = 0
        val engine = FakeHttpEngine {
            call++
            when (call) {
                1 -> cafe.rdcafe.core.http.HttpResponse(
                    200,
                    emptyMap(),
                    searchJson(listOf("a", "a", "b", "c"), limit = 2, offset = 0, total = 5),
                )
                else -> cafe.rdcafe.core.http.HttpResponse(
                    200,
                    emptyMap(),
                    searchJson(listOf("e"), limit = 2, offset = 4, total = 5),
                )
            }
        }
        val repository = LevelRepository(apiWith(engine))

        val first = repository.search(LevelSearchQuery(q = "q"))
        assertEquals(listOf("a", "b"), first.items.map { it.id })
        assertEquals(5, first.total)
        assertEquals(2, first.limit)
        assertEquals(0, first.offset)
        assertEquals(1, first.page)
        assertTrue(first.hasMore)
        assertEquals("q", first.query)
        assertEquals(2, first.processingTimeMs)

        val last = repository.search(LevelSearchQuery(q = "q", page = 3, perPage = 2))
        assertEquals(listOf("e"), last.items.map { it.id })
        assertEquals(3, last.page)
        assertFalse(last.hasMore)
    }

    @Test
    fun `LevelRepository hasMore is false for empty result`(): Unit = runBlocking {
        val engine = FakeHttpEngine {
            cafe.rdcafe.core.http.HttpResponse(200, emptyMap(), searchJson(emptyList(), limit = 20, offset = 0, total = 0))
        }
        val page = LevelRepository(apiWith(engine)).search(LevelSearchQuery())
        assertTrue(page.items.isEmpty())
        assertFalse(page.hasMore)
    }

    @Test
    fun `AccountRepository tracks user api key and clears state on logout`(): Unit = runBlocking {
        val store = InMemoryAuthStore(sessionId = "sess", csrfToken = "csrf")
        val engine = FakeHttpEngine { request ->
            when {
                request.url.endsWith("/accounts/profile/?_bridge=1") -> renderResponse(
                    propsJson = "{}",
                    contextJson = authenticatedContextJson(userId = "u1", displayName = "Alice", csrf = "csrf"),
                )
                request.url.endsWith("/accounts/profile/api-key/?_bridge=1") && request.method == "POST" ->
                    renderResponse(
                        propsJson = """{"has_api_key":true,"api_key":"fresh-key"}""",
                        contextJson = authenticatedContextJson(userId = "u1", displayName = "Alice", csrf = "csrf"),
                    )
                request.url.endsWith("/accounts/logout/") ->
                    cafe.rdcafe.core.http.HttpResponse(302, emptyMap(), "")
                else -> error("unexpected request ${request.method} ${request.url}")
            }
        }
        val account = AccountRepository(apiWith(engine, store), store)
        assertNull(account.user.value)
        assertFalse(account.isAuthenticated)

        account.refreshProfile()
        assertEquals("Alice", account.user.value?.displayName)
        assertTrue(account.isAuthenticated)

        val keyResult = account.generateApiKey()
        assertEquals("fresh-key", (keyResult as cafe.rdcafe.core.api.BridgeResult.Render).props.apiKey)
        assertEquals("fresh-key", store.apiKey)
        assertTrue(account.hasApiKey)

        account.logout()
        assertNull(account.user.value)
        assertNull(store.sessionId)
        assertNull(store.csrfToken)
        assertNull(store.apiKey)
        assertFalse(account.hasApiKey)
        assertTrue(engine.requests.last().url.endsWith("/accounts/logout/"))
    }

    @Test
    fun `AccountRepository delete account redirect clears local auth`(): Unit = runBlocking {
        val store = InMemoryAuthStore(sessionId = "sess", csrfToken = "csrf", apiKey = "key")
        val engine = FakeHttpEngine { redirectResponse("/") }
        val account = AccountRepository(apiWith(engine, store), store)
        val result = account.deleteAccount(cafe.rdcafe.core.model.DeleteLevelHandling.DELETE)
        assertEquals(cafe.rdcafe.core.api.BridgeResult.Redirect("/"), result)
        assertNull(store.sessionId)
        assertNull(store.apiKey)
        assertNull(store.csrfToken)
    }

    @Test
    fun `LevelRepository myLevels queries submitter with all review and hidden filters`(): Unit = runBlocking {
        val engine = FakeHttpEngine {
            cafe.rdcafe.core.http.HttpResponse(
                200,
                emptyMap(),
                searchJson(listOf("r1"), limit = 10, offset = 10, total = 1),
            )
        }
        val repository = LevelRepository(apiWith(engine))
        val result = repository.myLevels("u42", page = 2, perPage = 10)

        assertEquals(listOf("r1"), result.items.map { it.id })
        val url = engine.requests.single().url
        assertTrue(url.contains("submitter_id=u42"))
        assertTrue(url.contains("peer_review=all"))
        assertTrue(url.contains("show_hidden=all"))
        assertTrue(url.contains("page=2"))
        assertTrue(url.contains("per_page=10"))
    }

    private fun page(
        ids: List<String>,
        page: Int,
        total: Int,
        hasMore: Boolean,
    ) = SearchPage(
        items = ids.map { RDLevel(id = it, song = "Song $it") },
        total = total,
        limit = 20,
        offset = (page - 1) * 20,
        page = page,
        query = "",
        processingTimeMs = 1,
        facetDistribution = FacetDistribution(),
        hasMore = hasMore,
    )

    @Test
    fun `SearchController searches loads more and dedupes`(): Unit = runBlocking {
        val queries = mutableListOf<LevelSearchQuery>()
        val source = object : LevelSearchSource {
            override suspend fun search(query: LevelSearchQuery): SearchPage {
                queries += query
                return when (query.page) {
                    1 -> page(listOf("a", "b"), page = 1, total = 3, hasMore = true)
                    else -> page(listOf("b", "c"), page = 2, total = 3, hasMore = false)
                }
            }
        }
        val controller = LevelSearchController(source, CoroutineScope(Dispatchers.Unconfined), perPage = 20)
        controller.updateQuery("magic")
        controller.updateFilters { it.copy(difficulty = setOf(2), singlePlayer = true) }
        controller.search()

        var state = controller.state.value
        assertEquals(listOf("a", "b"), state.items.map { it.id })
        assertEquals(3, state.total)
        assertEquals(1, state.page)
        assertTrue(state.hasMore)
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals("magic", queries.last().q)
        assertEquals(setOf(2), queries.last().difficulty)
        assertEquals(true, queries.last().singlePlayer)
        assertEquals(1, queries.last().page)
        assertEquals(20, queries.last().perPage)

        controller.loadMore()
        state = controller.state.value
        assertEquals(listOf("a", "b", "c"), state.items.map { it.id })
        assertEquals(2, state.page)
        assertFalse(state.hasMore)
        assertEquals(2, queries.size)
        assertEquals(2, queries.last().page)

        controller.loadMore()
        assertEquals(2, queries.size)

        controller.search()
        state = controller.state.value
        assertEquals(listOf("a", "b"), state.items.map { it.id })
        assertEquals(1, state.page)
        assertEquals(3, queries.size)
    }

    @Test
    fun `SearchController exposes errors and recovers`(): Unit = runBlocking {
        var fail = true
        val source = object : LevelSearchSource {
            override suspend fun search(query: LevelSearchQuery): SearchPage {
                if (fail) throw cafe.rdcafe.core.api.RhythmCafeException.Network("offline")
                return page(listOf("a"), page = 1, total = 1, hasMore = false)
            }
        }
        val controller = LevelSearchController(source, CoroutineScope(Dispatchers.Unconfined))
        controller.search()
        assertEquals("offline", controller.state.value.error)
        assertFalse(controller.state.value.isLoading)

        controller.clearError()
        assertNull(controller.state.value.error)

        fail = false
        controller.search()
        assertEquals(listOf("a"), controller.state.value.items.map { it.id })
        assertNull(controller.state.value.error)
    }

    @Test
    fun `SearchController cancels superseded search and supports facet search`(): Unit = runBlocking {
        val slowGate = CompletableDeferred<SearchPage>()
        val queries = mutableListOf<LevelSearchQuery>()
        val facetCalls = mutableListOf<Triple<FacetField, String, LevelSearchQuery>>()
        val source = object : LevelSearchSource {
            override suspend fun search(query: LevelSearchQuery): SearchPage {
                queries += query
                if (query.q == "slow") return slowGate.await()
                return page(listOf("fast"), page = 1, total = 1, hasMore = false)
            }

            override suspend fun facets(
                field: FacetField,
                facetQuery: String,
                baseQuery: LevelSearchQuery,
            ): List<FacetValue> {
                facetCalls += Triple(field, facetQuery, baseQuery)
                return listOf(FacetValue(2, "<mark>rock</mark>", "rock"))
            }
        }
        val controller = LevelSearchController(source, CoroutineScope(Dispatchers.Unconfined))
        controller.updateQuery("slow")
        controller.search()
        assertTrue(controller.state.value.isLoading)

        controller.updateQuery("fast")
        controller.search()
        val state = controller.state.value
        assertFalse(state.isLoading)
        assertEquals(listOf("fast"), state.items.map { it.id })
        slowGate.complete(page(listOf("slow"), page = 1, total = 1, hasMore = false))
        assertEquals(listOf("fast"), controller.state.value.items.map { it.id })

        val facets = controller.facetSearch(FacetField.TAGS, "rock")
        assertEquals("rock", facets.single().value)
        assertEquals(FacetField.TAGS, facetCalls.single().first)
        assertEquals("fast", facetCalls.single().third.q)

        controller.updateFilters { it.copy(peerReview = cafe.rdcafe.core.model.PeerReviewFilter.ALL) }
        assertEquals(SearchFilters(peerReview = cafe.rdcafe.core.model.PeerReviewFilter.ALL), controller.state.value.filters)
        controller.close()
    }
}
