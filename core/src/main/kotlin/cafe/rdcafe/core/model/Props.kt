package cafe.rdcafe.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HomeProps(
    @SerialName("daily_blend_level") val dailyBlendLevel: RDLevel? = null,
)

@Serializable
data class SearchProps(
    val results: SearchResults? = null,
    val facets: List<FacetValue>? = null,
)

@Serializable
data class LevelViewProps(
    val rdlevel: RDLevel,
    @SerialName("can_edit") val canEdit: Boolean = false,
    @SerialName("can_delete") val canDelete: Boolean = false,
)

@Serializable
data class EditLevelProps(
    val rdlevel: RDLevel,
)

@Serializable
data class PrefillProps(
    val prefill: Prefill,
    @SerialName("potential_matches") val potentialMatches: List<RDLevel> = emptyList(),
    @SerialName("existing_level") val existingLevel: RDLevel? = null,
)

@Serializable
data class GroupsProps(
    val clubs: List<ClubMembership> = emptyList(),
)

@Serializable
data class ApiKeyProps(
    @SerialName("has_api_key") val hasApiKey: Boolean = false,
    @SerialName("api_key") val apiKey: String? = null,
)

@Serializable
data class DeleteAccountProps(
    @SerialName("number_of_levels") val numberOfLevels: Int = 0,
    @SerialName("number_of_clubs") val numberOfClubs: Int = 0,
)

@Serializable
data class RedeemInviteProps(
    val invite: ClubInvite? = null,
    val code: String = "",
    val membership: ClubMembership? = null,
)

@Serializable
data class ConnectDiscordProps(
    @SerialName("guild_id") val guildId: String? = null,
    val clubs: List<Club> = emptyList(),
    @SerialName("existing_guild") val existingGuild: DiscordGuild? = null,
)

@Serializable
data class ClubSettingsProps(
    val club: Club,
    @SerialName("can_edit") val canEdit: Boolean = false,
)

@Serializable
data class DeleteClubProps(
    val club: Club,
    @SerialName("club_level_count") val clubLevelCount: Int = 0,
)

@Serializable
data class MembershipPermissions(
    @SerialName("can_change") val canChange: Boolean = false,
    @SerialName("can_delete") val canDelete: Boolean = false,
)

@Serializable
data class MembershipEntry(
    val membership: ClubMembership,
    val permissions: MembershipPermissions = MembershipPermissions(),
)

@Serializable
data class MembersProps(
    val memberships: List<MembershipEntry> = emptyList(),
    val club: Club,
    @SerialName("can_add") val canAdd: Boolean = false,
)

@Serializable
data class DiscordConnectionProps(
    val club: Club,
    @SerialName("discord_guild") val discordGuild: DiscordGuild? = null,
    @SerialName("did_check") val didCheck: Boolean = false,
)

@Serializable
data class PeerReviewListProps(
    val levels: List<RDLevel> = emptyList(),
)

@Serializable
data class PeerReviewLevelProps(
    val levels: List<RDLevel> = emptyList(),
    val rdlevel: RDLevel,
    @SerialName("is_first_level") val isFirstLevel: Boolean = false,
    @SerialName("discord_id") val discordId: String? = null,
    @SerialName("prev_notes") val prevNotes: String? = null,
)

@Serializable
data class MakeWebhookProps(
    val levels: List<RDLevel> = emptyList(),
    @SerialName("encrypted_url") val encryptedUrl: String? = null,
)

@Serializable
data class BlendConfigProps(
    val config: BlendConfiguration = BlendConfiguration(),
)

@Serializable
data class BlendPoolsProps(
    val pools: List<BlendPool> = emptyList(),
)

@Serializable
data class BlendPoolProps(
    val pool: BlendPool,
    @SerialName("pool_items") val poolItems: List<PoolItem> = emptyList(),
)

@Serializable
data class BlendScheduleProps(
    val blends: List<DailyBlend> = emptyList(),
    val year: Int = 0,
    val month: Int = 0,
)
