package cafe.rdcafe.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class UserPublic(
    val id: String = "",
    val displayName: String = "",
)

@Serializable
data class Club(
    val id: String = "",
    val name: String = "",
)

@Serializable
data class RDLevel(
    val id: String,
    val artist: String = "",
    @SerialName("artist_tokens") val artistTokens: List<String> = emptyList(),
    @SerialName("artist_raw") val artistRaw: String = "",
    val song: String = "",
    @SerialName("song_alt") val songAlt: String = "",
    @SerialName("song_raw") val songRaw: String = "",
    @SerialName("seizure_warning") val seizureWarning: Boolean = false,
    val description: String = "",
    val hue: Double = 0.0,
    val authors: List<String> = emptyList(),
    @SerialName("authors_raw") val authorsRaw: String = "",
    @SerialName("max_bpm") val maxBpm: Int = 0,
    @SerialName("min_bpm") val minBpm: Int = 0,
    val difficulty: Int = 0,
    @SerialName("single_player") val singlePlayer: Boolean = false,
    @SerialName("two_player") val twoPlayer: Boolean = false,
    @SerialName("last_updated") val lastUpdated: String = "",
    val tags: List<String> = emptyList(),
    val sha1: String = "",
    @SerialName("rdlevel_sha1") val rdlevelSha1: String = "",
    @SerialName("rd_md5") val rdMd5: String = "",
    @SerialName("is_animated") val isAnimated: Boolean = false,
    @SerialName("rdzip_url") val rdzipUrl: String = "",
    @SerialName("image_url") val imageUrl: String = "",
    @SerialName("thumb_url") val thumbUrl: String = "",
    @SerialName("icon_url") val iconUrl: String = "",
    val submitter: UserPublic = UserPublic(),
    val club: Club = Club(),
    val approval: Int = 0,
    @SerialName("approval_notes_public") val approvalNotesPublic: String = "",
    @SerialName("is_private") val isPrivate: Boolean = false,
    @SerialName("prefill_version") val prefillVersion: Int = 0,
    @SerialName("has_classics") val hasClassics: Boolean = false,
    @SerialName("has_oneshots") val hasOneshots: Boolean = false,
    @SerialName("has_squareshots") val hasSquareshots: Boolean = false,
    @SerialName("has_freezeshots") val hasFreezeshots: Boolean = false,
    @SerialName("has_burnshots") val hasBurnshots: Boolean = false,
    @SerialName("has_holdshots") val hasHoldshots: Boolean = false,
    @SerialName("has_triangleshots") val hasTriangleshots: Boolean = false,
    @SerialName("has_skipshots") val hasSkipshots: Boolean = false,
    @SerialName("has_subdivs") val hasSubdivs: Boolean = false,
    @SerialName("has_synco") val hasSynco: Boolean = false,
    @SerialName("has_freetimes") val hasFreetimes: Boolean = false,
    @SerialName("has_holds") val hasHolds: Boolean = false,
    @SerialName("has_window_dance") val hasWindowDance: Boolean = false,
    @SerialName("has_rdcode") val hasRdcode: Boolean = false,
    @SerialName("has_cpu_rows") val hasCpuRows: Boolean = false,
    @SerialName("total_hits_approx") val totalHitsApprox: Int = 0,
    @SerialName("is_hidden") val isHidden: Boolean = false,
) {
    val approvalStatus: ApprovalStatus
        get() = ApprovalStatus.fromApproval(approval)

    fun toPayload(): LevelPayload = LevelPayload(
        artist = artist,
        artistTokens = artistTokens,
        song = song,
        description = description,
        hue = hue,
        authors = authors,
        maxBpm = maxBpm,
        minBpm = minBpm,
        difficulty = difficulty,
        singlePlayer = singlePlayer,
        twoPlayer = twoPlayer,
        tags = tags,
        hasClassics = hasClassics,
        hasOneshots = hasOneshots,
        hasSquareshots = hasSquareshots,
        hasFreezeshots = hasFreezeshots,
        hasBurnshots = hasBurnshots,
        hasHoldshots = hasHoldshots,
        hasTriangleshots = hasTriangleshots,
        hasSkipshots = hasSkipshots,
        hasSubdivs = hasSubdivs,
        hasSynco = hasSynco,
        hasFreetimes = hasFreetimes,
        hasHolds = hasHolds,
        hasWindowDance = hasWindowDance,
        hasRdcode = hasRdcode,
        hasCpuRows = hasCpuRows,
        totalHitsApprox = totalHitsApprox,
        songAlt = songAlt,
        isPrivate = isPrivate,
    )
}

enum class ApprovalStatus {
    APPROVED,
    PENDING,
    REJECTED,
    ;

    companion object {
        const val APPROVED_VALUE = 10

        fun fromApproval(approval: Int): ApprovalStatus = when {
            approval >= APPROVED_VALUE -> APPROVED
            approval < 0 -> REJECTED
            else -> PENDING
        }
    }
}

enum class Difficulty(val value: Int, val label: String) {
    EASY(0, "Easy"),
    MEDIUM(1, "Medium"),
    TOUGH(2, "Tough"),
    VERY_TOUGH(3, "Very Tough"),
    ;

    companion object {
        fun fromValue(value: Int): Difficulty? = entries.firstOrNull { it.value == value }
    }
}

@Serializable
enum class ClubRole(val param: String) {
    @SerialName("owner") OWNER("owner"),
    @SerialName("admin") ADMIN("admin"),
    ;

    companion object {
        fun fromParam(value: String): ClubRole? = entries.firstOrNull { it.param == value }
    }
}

enum class PeerReviewFilter(val param: String) {
    APPROVED("approved"),
    PENDING("pending"),
    REJECTED("rejected"),
    ALL("all"),
}

enum class ShowHidden(val param: String) {
    VISIBLE_ONLY("visible_only"),
    HIDDEN_ONLY("hidden_only"),
    ALL("all"),
}

enum class FacetField(val param: String) {
    ARTIST_TOKENS("artist_tokens"),
    TAGS("tags"),
    AUTHORS("authors"),
    DIFFICULTY("difficulty"),
    SINGLE_PLAYER("single_player"),
    TWO_PLAYER("two_player"),
    SUBMITTER_ID("submitter.id"),
    CLUB_ID("club.id"),
}

@Serializable
enum class ThemePreference(val param: String) {
    @SerialName("light") LIGHT("light"),
    @SerialName("dark") DARK("dark"),
    @SerialName("system") SYSTEM("system"),
}

@Serializable
enum class DefaultPrPreference(val param: String) {
    @SerialName("approved") APPROVED("approved"),
    @SerialName("pending") PENDING("pending"),
    @SerialName("rejected") REJECTED("rejected"),
    @SerialName("all") ALL("all"),
}

@Serializable
enum class WeightingSystem(val param: String) {
    @SerialName("flat") FLAT("flat"),
    @SerialName("aging") AGING("aging"),
}

@Serializable
enum class ClubLevelAction(val param: String) {
    @SerialName("delete") DELETE("delete"),
    @SerialName("disassociate") DISASSOCIATE("disassociate"),
}

@Serializable
enum class DeleteLevelHandling(val param: String) {
    @SerialName("delete") DELETE("delete"),
    @SerialName("transfer") TRANSFER("transfer"),
}

@Serializable
data class ClubMembership(
    val user: UserPublic = UserPublic(),
    val club: Club = Club(),
    val role: ClubRole = ClubRole.ADMIN,
)

@Serializable
data class ClubInvite(
    val club: Club = Club(),
    val role: ClubRole = ClubRole.ADMIN,
    val expiry: String = "",
    val code: String = "",
)

@Serializable
data class DiscordGuild(
    val id: String = "",
    val club: Club? = null,
)

@Serializable
data class Prefill(
    val id: String = "",
    val url: String = "",
    @SerialName("created_at") val createdAt: String = "",
    val version: Int = 0,
    @SerialName("prefill_type") val prefillType: String = "",
    @SerialName("go_to_prepost") val goToPrepost: Boolean = false,
    @SerialName("level_id") val levelId: String? = null,
    val ready: Boolean = false,
    val data: JsonObject = JsonObject(emptyMap()),
    val user: UserPublic = UserPublic(),
    val club: Club = Club(),
    val errors: String = "",
    @SerialName("overwrite_metadata") val overwriteMetadata: Boolean = false,
)

@Serializable
data class BlendPool(
    val id: String = "",
    val name: String = "",
    @SerialName("weighting_system") val weightingSystem: WeightingSystem = WeightingSystem.FLAT,
)

@Serializable
data class PoolItem(
    val level: RDLevel,
    val pool: BlendPool = BlendPool(),
    val tickets: Int = 0,
)

@Serializable
data class DailyBlend(
    val level: RDLevel? = null,
    val pool: BlendPool? = null,
    @SerialName("featured_date") val featuredDate: String = "",
    val blended: Boolean = false,
)

@Serializable
data class BlendConfiguration(
    @SerialName("webhook_urls") val webhookUrls: String = "",
    @SerialName("jsonata_script") val jsonataScript: String = "",
    val paused: Boolean = false,
    @SerialName("reporting_webhook_url") val reportingWebhookUrl: String = "",
)
