package cafe.rdcafe.core.state

import cafe.rdcafe.core.model.FacetDistribution
import cafe.rdcafe.core.model.FacetField
import cafe.rdcafe.core.model.FacetValue
import cafe.rdcafe.core.model.LevelSearchQuery
import cafe.rdcafe.core.model.PeerReviewFilter
import cafe.rdcafe.core.model.RDLevel
import cafe.rdcafe.core.model.ShowHidden
import cafe.rdcafe.core.repo.LevelSearchSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchFilters(
    val minBpm: Double? = null,
    val maxBpm: Double? = null,
    val difficulty: Set<Int> = emptySet(),
    val singlePlayer: Boolean? = null,
    val twoPlayer: Boolean? = null,
    val seizureWarning: Boolean? = null,
    val tagsAll: List<String> = emptyList(),
    val tagsAny: List<String> = emptyList(),
    val authorsAll: List<String> = emptyList(),
    val artistsAll: List<String> = emptyList(),
    val submitterId: String? = null,
    val clubId: String? = null,
    val peerReview: PeerReviewFilter = PeerReviewFilter.APPROVED,
    val showHidden: ShowHidden = ShowHidden.VISIBLE_ONLY,
) {
    fun toQuery(q: String, page: Int, perPage: Int): LevelSearchQuery = LevelSearchQuery(
        q = q,
        page = page,
        perPage = perPage,
        minBpm = minBpm,
        maxBpm = maxBpm,
        difficulty = difficulty,
        singlePlayer = singlePlayer,
        twoPlayer = twoPlayer,
        seizureWarning = seizureWarning,
        tagsAll = tagsAll,
        tagsAny = tagsAny,
        authorsAll = authorsAll,
        artistsAll = artistsAll,
        submitterId = submitterId,
        clubId = clubId,
        peerReview = peerReview,
        showHidden = showHidden,
    )
}

data class SearchState(
    val query: String = "",
    val filters: SearchFilters = SearchFilters(),
    val items: List<RDLevel> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val perPage: Int = 20,
    val hasMore: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val errorCause: Throwable? = null,
    val processingTimeMs: Int? = null,
    val facetDistribution: FacetDistribution? = null,
)

/**
 * Pure-logic search state holder (no Android dependencies). UI binds to [state]
 * and calls [search], [refresh], [loadMore], and filter mutators.
 */
class LevelSearchController(
    private val source: LevelSearchSource,
    private val scope: CoroutineScope,
    private val perPage: Int = 20,
) {
    private val _state = MutableStateFlow(SearchState(perPage = perPage))
    val state: StateFlow<SearchState> = _state.asStateFlow()

    private var searchJob: Job? = null

    fun updateQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun updateFilters(transform: (SearchFilters) -> SearchFilters) {
        _state.update { it.copy(filters = transform(it.filters)) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun search() = startSearch(page = 1, append = false)

    fun refresh() = startSearch(page = 1, append = false)

    fun loadMore() {
        val current = _state.value
        if (current.isLoading || current.isLoadingMore || !current.hasMore) return
        startSearch(page = current.page + 1, append = true)
    }

    private fun startSearch(page: Int, append: Boolean) {
        val current = _state.value
        searchJob?.cancel()
        val query = current.filters.toQuery(current.query, page, perPage)
        _state.update {
            if (append) {
                it.copy(isLoadingMore = true, error = null, errorCause = null)
            } else {
                it.copy(isLoading = true, isLoadingMore = false, error = null, errorCause = null)
            }
        }
        searchJob = scope.launch {
            try {
                val result = source.search(query)
                _state.update { prev ->
                    val merged = if (append) {
                        (prev.items + result.items).distinctBy { it.id }
                    } else {
                        result.items
                    }
                    prev.copy(
                        items = merged,
                        total = result.total,
                        page = result.page,
                        perPage = query.normalized().perPage,
                        hasMore = result.hasMore,
                        isLoading = false,
                        isLoadingMore = false,
                        error = null,
                        errorCause = null,
                        processingTimeMs = result.processingTimeMs,
                        facetDistribution = result.facetDistribution,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        error = e.message ?: e::class.simpleName ?: "Search failed",
                        errorCause = e,
                    )
                }
            }
        }
    }

    suspend fun facetSearch(field: FacetField, text: String): List<FacetValue> {
        val current = _state.value
        val query = current.filters.toQuery(current.query, page = 1, perPage = perPage)
        return source.facets(field, text, query)
    }

    fun close() {
        searchJob?.cancel()
    }
}
