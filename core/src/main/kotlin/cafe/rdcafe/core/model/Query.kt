package cafe.rdcafe.core.model

import java.util.Locale

/**
 * Parameters for `GET /api/levels/` and the Bridge search page `GET /levels/`.
 *
 * [toParams] emits the query in the exact wire format documented in API.md §6.1:
 * repeated keys for multi-value filters, `"true"`/`"false"` for booleans and
 * `submitter_id` / `club_id` (not the facet field names) for id filters.
 */
data class LevelSearchQuery(
    val q: String = "",
    val page: Int = 1,
    val perPage: Int = 20,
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
    val peerReview: PeerReviewFilter? = null,
    val showHidden: ShowHidden? = null,
    val facetQuery: String? = null,
    val facetQueryField: FacetField? = null,
) {
    /** Mirrors the server-side clamping rules so the client requests predictable pages. */
    fun normalized(): LevelSearchQuery {
        val normalizedPage = page.coerceAtLeast(1)
        val normalizedPerPage = when {
            perPage <= 0 -> 1
            perPage > 100 -> 20
            else -> perPage
        }
        val validDifficulty = difficulty.filter { it in 0..3 }.toSet()
        val facetMode = facetQuery != null && facetQueryField != null
        return copy(
            page = normalizedPage,
            perPage = normalizedPerPage,
            difficulty = validDifficulty,
            facetQuery = if (facetMode) facetQuery else null,
            facetQueryField = if (facetMode) facetQueryField else null,
        )
    }

    val offset: Int
        get() = (normalized().page - 1) * normalized().perPage

    fun forPage(targetPage: Int): LevelSearchQuery = copy(page = targetPage)

    fun toParams(): List<Pair<String, String>> {
        val q = normalized()
        val params = mutableListOf<Pair<String, String>>()
        params += "q" to q.q
        params += "page" to q.page.toString()
        params += "per_page" to q.perPage.toString()
        q.minBpm?.let { params += "min_bpm" to formatDecimal(it) }
        q.maxBpm?.let { params += "max_bpm" to formatDecimal(it) }
        q.difficulty.sorted().forEach { params += "difficulty" to it.toString() }
        q.singlePlayer?.let { params += "single_player" to it.toString() }
        q.twoPlayer?.let { params += "two_player" to it.toString() }
        q.seizureWarning?.let { params += "seizure_warning" to it.toString() }
        q.tagsAll.forEach { params += "tags_all" to it }
        q.tagsAny.forEach { params += "tags_any" to it }
        q.authorsAll.forEach { params += "authors_all" to it }
        q.artistsAll.forEach { params += "artists_all" to it }
        q.submitterId?.let { params += "submitter_id" to it }
        q.clubId?.let { params += "club_id" to it }
        q.peerReview?.let { params += "peer_review" to it.param }
        q.showHidden?.let { params += "show_hidden" to it.param }
        if (q.facetQuery != null && q.facetQueryField != null) {
            params += "facet_query" to q.facetQuery
            params += "facet_query_field" to q.facetQueryField.param
        }
        return params
    }

    companion object {
        private fun formatDecimal(value: Double): String {
            if (value.isFinite() && value == value.toLong().toDouble()) {
                return value.toLong().toString()
            }
            return String.format(Locale.ROOT, "%.6f", value).trimEnd('0').trimEnd('.')
        }
    }
}
