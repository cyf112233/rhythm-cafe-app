package cafe.rdcafe.core.repo

import cafe.rdcafe.core.api.BridgeResult
import cafe.rdcafe.core.api.RhythmCafeApi
import cafe.rdcafe.core.model.ClubLevelAction
import cafe.rdcafe.core.model.ClubRole
import cafe.rdcafe.core.model.ClubSettingsProps
import cafe.rdcafe.core.model.ConnectDiscordProps
import cafe.rdcafe.core.model.DeleteClubProps
import cafe.rdcafe.core.model.DiscordConnectionProps
import cafe.rdcafe.core.model.EmptyProps
import cafe.rdcafe.core.model.MembersProps
import cafe.rdcafe.core.model.RedeemInviteProps
import cafe.rdcafe.core.util.TextUtils

class GroupRepository(
    private val api: RhythmCafeApi,
) {
    suspend fun createGroup(name: String, redirect: String? = null): BridgeResult<EmptyProps> =
        api.createGroup(name, redirect)

    suspend fun redeemInviteInfo(code: String): BridgeResult<RedeemInviteProps> =
        api.redeemInviteInfo(code)

    suspend fun redeemInvite(code: String): BridgeResult<EmptyProps> = api.redeemInvite(code)

    suspend fun connectDiscordInfo(code: String): BridgeResult<ConnectDiscordProps> =
        api.connectDiscordInfo(code)

    suspend fun connectDiscord(code: String, clubId: String): BridgeResult<EmptyProps> =
        api.connectDiscord(code, clubId)

    suspend fun settings(clubId: String): BridgeResult<ClubSettingsProps> = api.clubSettings(clubId)

    suspend fun updateSettings(clubId: String, name: String): BridgeResult<ClubSettingsProps> =
        api.updateClubSettings(clubId, name)

    suspend fun deleteClubInfo(clubId: String): BridgeResult<DeleteClubProps> = api.deleteClubInfo(clubId)

    suspend fun deleteClub(clubId: String, action: ClubLevelAction): BridgeResult<EmptyProps> =
        api.deleteClub(clubId, action)

    suspend fun members(clubId: String, inviteCode: String? = null): BridgeResult<MembersProps> =
        api.members(clubId, inviteCode)

    suspend fun createInvite(clubId: String, role: ClubRole): BridgeResult<EmptyProps> =
        api.createInvite(clubId, role)

    /** Convenience for the redirect from createInvite: `/groups/<id>/settings/members/?invite_code=<code>`. */
    fun inviteCodeFromRedirect(redirectPath: String): String? =
        TextUtils.queryParam(redirectPath, "invite_code")

    suspend fun editMemberRole(clubId: String, userId: String, role: ClubRole): BridgeResult<EmptyProps> =
        api.editMemberRole(clubId, userId, role)

    suspend fun removeMember(clubId: String, userId: String): BridgeResult<EmptyProps> =
        api.removeMember(clubId, userId)

    suspend fun discordConnection(clubId: String, guildId: String? = null): BridgeResult<DiscordConnectionProps> =
        api.discordConnection(clubId, guildId)
}
