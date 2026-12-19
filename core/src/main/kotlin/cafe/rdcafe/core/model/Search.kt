package cafe.rdcafe.core.model

import kotlinx.serialization.Serializable

@Serializable
data class FacetValue(
    val count: Int = 0,
    val highlighted: String = "",
    val value: String = "",
)

@Serializable
data class FacetDistribution(
    @kotlinx.serialization.SerialName("artist_tokens") val artistTokens: List<FacetValue> = emptyList(),
    val tags: List<FacetValue> = emptyList(),
    val authors: List<FacetValue> = emptyList(),
    val difficulty: List<FacetValue> = emptyList(),
    @kotlinx.serialization.SerialName("single_player") val singlePlayer: List<FacetValue> = emptyList(),
    @kotlinx.serialization.SerialName("two_player") val twoPlayer: List<FacetValue> = emptyList(),
    @kotlinx.serialization.SerialName("submitter.id") val submitterId: List<FacetValue> = emptyList(),
    @kotlinx.serialization.SerialName("club.id") val clubId: List<FacetValue> = emptyList(),
) {
    fun forField(field: FacetField): List<FacetValue> = when (field) {
        FacetField.ARTIST_TOKENS -> artistTokens
        FacetField.TAGS -> tags
        FacetField.AUTHORS -> authors
        FacetField.DIFFICULTY -> difficulty
        FacetField.SINGLE_PLAYER -> singlePlayer
        FacetField.TWO_PLAYER -> twoPlayer
        FacetField.SUBMITTER_ID -> submitterId
        FacetField.CLUB_ID -> clubId
    }
}

@Serializable
data class SearchResults(
    val hits: List<RDLevel> = emptyList(),
    @kotlinx.serialization.SerialName("estimatedTotalHits") val estimatedTotalHits: Int = 0,
    @kotlinx.serialization.SerialName("processingTimeMs") val processingTimeMs: Int = 0,
    val limit: Int = 20,
    val offset: Int = 0,
    val query: String = "",
    @kotlinx.serialization.SerialName("facetDistribution") val facetDistribution: FacetDistribution = FacetDistribution(),
)

@Serializable
data class SearchResponse(
    val results: SearchResults = SearchResults(),
)

@Serializable
data class FacetQueryResponse(
    val facets: List<FacetValue> = emptyList(),
)

@Serializable
data class BlendResponse(
    val blend: RDLevel? = null,
)
