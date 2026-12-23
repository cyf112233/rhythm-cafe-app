package cafe.rdcafe.core.repo

import cafe.rdcafe.core.api.BridgeResult
import cafe.rdcafe.core.api.DownloadInfo
import cafe.rdcafe.core.api.DownloadedLevel
import cafe.rdcafe.core.api.RhythmCafeApi
import cafe.rdcafe.core.model.EditLevelProps
import cafe.rdcafe.core.model.EmptyProps
import cafe.rdcafe.core.model.FacetDistribution
import cafe.rdcafe.core.model.FacetField
import cafe.rdcafe.core.model.FacetValue
import cafe.rdcafe.core.model.HomeProps
import cafe.rdcafe.core.model.LevelPayload
import cafe.rdcafe.core.model.LevelSearchQuery
import cafe.rdcafe.core.model.LevelViewProps
import cafe.rdcafe.core.model.PeerReviewFilter
import cafe.rdcafe.core.model.RDLevel
import cafe.rdcafe.core.model.ShowHidden
import java.nio.file.Path

data class SearchPage(
    val items: List<RDLevel>,
    val total: Int,
    val limit: Int,
    val offset: Int,
    val page: Int,
    val query: String,
    val processingTimeMs: Int,
    val facetDistribution: FacetDistribution,
    val hasMore: Boolean,
)

interface LevelSearchSource {
    suspend fun search(query: LevelSearchQuery): SearchPage

    suspend fun facets(
        field: FacetField,
        facetQuery: String,
        baseQuery: LevelSearchQuery = LevelSearchQuery(),
    ): List<FacetValue> = emptyList()
}

class LevelRepository(
    private val api: RhythmCafeApi,
) : LevelSearchSource {

    override suspend fun search(query: LevelSearchQuery): SearchPage {
        val normalized = query.normalized()
        val response = api.searchLevels(normalized)
        val results = response.results
        // The backend fetches per_page + 2 hits as lookahead; only the first `limit` are shown.
        val items = results.hits.distinctBy { it.id }.take(results.limit.coerceAtLeast(0))
        val offset = results.offset
        val hasMore = items.isNotEmpty() && offset + items.size < results.estimatedTotalHits
        return SearchPage(
            items = items,
            total = results.estimatedTotalHits,
            limit = results.limit,
            offset = offset,
            page = normalized.page,
            query = results.query,
            processingTimeMs = results.processingTimeMs,
            facetDistribution = results.facetDistribution,
            hasMore = hasMore,
        )
    }

    override suspend fun facets(
        field: FacetField,
        facetQuery: String,
        baseQuery: LevelSearchQuery,
    ): List<FacetValue> = api.searchFacets(field, facetQuery, baseQuery)

    suspend fun searchFacets(
        field: FacetField,
        facetQuery: String,
        baseQuery: LevelSearchQuery = LevelSearchQuery(),
    ): List<FacetValue> = facets(field, facetQuery, baseQuery)

    suspend fun getLevel(levelId: String): RDLevel? = api.getLevel(levelId)

    suspend fun todaysBlend(): RDLevel? = api.getTodaysBlend()

    suspend fun home(): BridgeResult<HomeProps> = api.home()

    suspend fun levelView(levelId: String): BridgeResult<LevelViewProps> = api.levelView(levelId)

    suspend fun searchPage(query: LevelSearchQuery): BridgeResult<cafe.rdcafe.core.model.SearchProps> =
        api.searchPage(query)

    suspend fun resolveDownload(levelId: String): DownloadInfo? = api.resolveDownload(levelId)

    suspend fun downloadLevel(levelId: String, destinationDir: Path): DownloadedLevel? =
        api.downloadLevel(levelId, destinationDir)

    /** Lists all levels submitted by [userId], including pending/rejected and hidden ones. */
    suspend fun myLevels(userId: String, page: Int = 1, perPage: Int = 20): SearchPage =
        search(
            LevelSearchQuery(
                page = page,
                perPage = perPage,
                submitterId = userId,
                peerReview = PeerReviewFilter.ALL,
                showHidden = ShowHidden.ALL,
            ),
        )

    suspend fun editLevel(levelId: String): BridgeResult<EditLevelProps> = api.editLevel(levelId)

    suspend fun updateLevel(levelId: String, payload: LevelPayload): BridgeResult<EditLevelProps> =
        api.updateLevel(levelId, payload)

    suspend fun deleteLevel(levelId: String): BridgeResult<EmptyProps> = api.deleteLevel(levelId)
}
