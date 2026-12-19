package cafe.rdcafe.core.api

import cafe.rdcafe.core.http.HttpBody
import cafe.rdcafe.core.http.HttpEngine
import cafe.rdcafe.core.http.HttpRequest
import cafe.rdcafe.core.http.HttpResponse
import cafe.rdcafe.core.http.HttpUtil
import cafe.rdcafe.core.model.ApiKeyProps
import cafe.rdcafe.core.model.BlendConfigForm
import cafe.rdcafe.core.model.BlendConfigProps
import cafe.rdcafe.core.model.BlendPoolProps
import cafe.rdcafe.core.model.BlendPoolsProps
import cafe.rdcafe.core.model.BlendResponse
import cafe.rdcafe.core.model.BlendScheduleProps
import cafe.rdcafe.core.model.ClubLevelAction
import cafe.rdcafe.core.model.ClubRole
import cafe.rdcafe.core.model.ClubSettingsProps
import cafe.rdcafe.core.model.ConnectDiscordProps
import cafe.rdcafe.core.model.DeleteAccountProps
import cafe.rdcafe.core.model.DeleteClubProps
import cafe.rdcafe.core.model.DeleteLevelHandling
import cafe.rdcafe.core.model.DiscordConnectionProps
import cafe.rdcafe.core.model.EditLevelProps
import cafe.rdcafe.core.model.EmptyProps
import cafe.rdcafe.core.model.FacetField
import cafe.rdcafe.core.model.FacetQueryResponse
import cafe.rdcafe.core.model.FacetValue
import cafe.rdcafe.core.model.GroupsProps
import cafe.rdcafe.core.model.HomeProps
import cafe.rdcafe.core.model.LevelPayload
import cafe.rdcafe.core.model.LevelSearchQuery
import cafe.rdcafe.core.model.LevelViewProps
import cafe.rdcafe.core.model.MakeWebhookProps
import cafe.rdcafe.core.model.MembersProps
import cafe.rdcafe.core.model.PeerReviewLevelProps
import cafe.rdcafe.core.model.PeerReviewListProps
import cafe.rdcafe.core.model.PrefillProps
import cafe.rdcafe.core.model.RDLevel
import cafe.rdcafe.core.model.RedeemInviteProps
import cafe.rdcafe.core.model.SearchProps
import cafe.rdcafe.core.model.SearchResponse
import cafe.rdcafe.core.model.SettingsForm
import cafe.rdcafe.core.model.WeightingSystem
import cafe.rdcafe.core.util.TextUtils
import kotlinx.serialization.json.Json
import java.nio.file.Path

data class DownloadInfo(
    val url: String,
    val filename: String,
)

data class DownloadedLevel(
    val path: Path,
    val filename: String,
    val bytes: Long,
)

/**
 * Complete Rhythm Cafe API surface from API.md: public JSON API, download flow,
 * Django-Bridge endpoints, allauth login/logout, and the encrypted webhook proxy.
 */
class RhythmCafeApi(
    val bridge: BridgeClient,
    val engine: HttpEngine = bridge.engine,
    val baseUrl: String = bridge.baseUrl,
    val json: Json = bridge.json,
) {
    // ---------------------------------------------------------------------
    // Public JSON API
    // ---------------------------------------------------------------------

    suspend fun searchLevels(query: LevelSearchQuery): SearchResponse {
        val sanitized = query.normalized().copy(facetQuery = null, facetQueryField = null)
        val response = publicGet("/api/levels/", sanitized.toParams())
        ensureSuccess(response, "/api/levels/")
        return decode(response.body, "/api/levels/", SearchResponse.serializer())
    }

    suspend fun searchFacets(
        field: FacetField,
        facetQuery: String,
        baseQuery: LevelSearchQuery = LevelSearchQuery(),
    ): List<FacetValue> {
        val query = baseQuery.normalized().copy(facetQuery = facetQuery, facetQueryField = field)
        val response = publicGet("/api/levels/", query.toParams())
        ensureSuccess(response, "/api/levels/")
        return decode(response.body, "/api/levels/", FacetQueryResponse.serializer()).facets
    }

    suspend fun getLevel(levelId: String): RDLevel? {
        val path = "/api/levels/${HttpUtil.encodePathSegment(levelId)}/"
        val response = publicGet(path, emptyList())
        if (response.status == 404) return null
        ensureSuccess(response, path)
        return decode(response.body, path, RDLevel.serializer())
    }

    suspend fun getTodaysBlend(): RDLevel? {
        val path = "/api/levels/todays-blend/"
        val response = publicGet(path, emptyList())
        ensureSuccess(response, path)
        return decode(response.body, path, BlendResponse.serializer()).blend
    }

    /** Resolves the 302 redirect and its `filename=` parameter without following it. */
    suspend fun resolveDownload(levelId: String): DownloadInfo? {
        val path = "/levels/${HttpUtil.encodePathSegment(levelId)}/download/"
        val response = executeSafely(
            HttpRequest(
                method = "GET",
                url = HttpUtil.buildUrl(baseUrl, path),
                headers = buildMap {
                    put("Accept", "*/*")
                    addAuthHeaders(this)
                },
                followRedirects = false,
            ),
            path,
        )
        when (response.status) {
            404 -> return null
            503 -> throw RhythmCafeException.Maintenance()
            403 -> throw RhythmCafeException.Forbidden(path, bodySnippet(response.body))
        }
        if (response.status !in 300..399) {
            if (response.status !in 200..299) {
                throw RhythmCafeException.Http(response.status, path, bodySnippet(response.body))
            }
            throw RhythmCafeException.InvalidResponse(path, "Expected redirect, got HTTP ${response.status}")
        }
        val location = response.header("Location")
            ?: throw RhythmCafeException.InvalidResponse(path, "Missing Location header")
        val filename = TextUtils.parseDownloadFilename(location, levelId)
        return DownloadInfo(url = location, filename = filename)
    }

    suspend fun downloadLevel(levelId: String, destinationDir: Path): DownloadedLevel? {
        val info = resolveDownload(levelId) ?: return null
        return downloadUrl(info.url, info.filename, destinationDir, fallbackName = "$levelId.rdzip")
    }

    suspend fun downloadUrl(
        url: String,
        filename: String,
        destinationDir: Path,
        fallbackName: String = "level.rdzip",
    ): DownloadedLevel {
        val safeName = TextUtils.sanitizeFilename(filename, fallbackName)
        val destination = destinationDir.resolve(safeName)
        val bytes = try {
            engine.download(url, destination)
        } catch (e: RhythmCafeException) {
            throw e
        } catch (e: Exception) {
            throw RhythmCafeException.Network("Download failed: ${e.message}", e)
        }
        return DownloadedLevel(destination, safeName, bytes)
    }

    // ---------------------------------------------------------------------
    // Home / level pages (Bridge)
    // ---------------------------------------------------------------------

    suspend fun home(): BridgeResult<HomeProps> =
        bridge.get("/", deserializer = HomeProps.serializer())

    suspend fun searchPage(query: LevelSearchQuery): BridgeResult<SearchProps> =
        bridge.get("/levels/", query.normalized().toParams(), SearchProps.serializer())

    suspend fun levelView(levelId: String): BridgeResult<LevelViewProps> =
        bridge.get("/levels/${HttpUtil.encodePathSegment(levelId)}/", deserializer = LevelViewProps.serializer())

    // ---------------------------------------------------------------------
    // Account / profile
    // ---------------------------------------------------------------------

    suspend fun profile(): BridgeResult<EmptyProps> =
        bridge.get("/accounts/profile/", deserializer = EmptyProps.serializer())

    suspend fun getSettings(): BridgeResult<EmptyProps> =
        bridge.get("/accounts/profile/settings/", deserializer = EmptyProps.serializer())

    suspend fun updateSettings(form: SettingsForm): BridgeResult<EmptyProps> =
        bridge.post("/accounts/profile/settings/", form.toFormFields(), deserializer = EmptyProps.serializer())

    suspend fun myGroups(): BridgeResult<GroupsProps> =
        bridge.get("/accounts/profile/groups/", deserializer = GroupsProps.serializer())

    suspend fun myLevels(): BridgeResult<EmptyProps> =
        bridge.get("/accounts/profile/levels/", deserializer = EmptyProps.serializer())

    suspend fun apiKeyStatus(): BridgeResult<ApiKeyProps> =
        bridge.get("/accounts/profile/api-key/", deserializer = ApiKeyProps.serializer())

    suspend fun generateApiKey(): BridgeResult<ApiKeyProps> {
        val result = bridge.post(
            "/accounts/profile/api-key/",
            deserializer = ApiKeyProps.serializer(),
        )
        if (result is BridgeResult.Render && !result.props.apiKey.isNullOrBlank()) {
            bridge.authStore.apiKey = result.props.apiKey
        }
        return result
    }

    suspend fun deleteAccountInfo(): BridgeResult<DeleteAccountProps> =
        bridge.get("/accounts/profile/delete/", deserializer = DeleteAccountProps.serializer())

    suspend fun deleteAccount(handling: DeleteLevelHandling): BridgeResult<DeleteAccountProps> =
        bridge.post(
            "/accounts/profile/delete/",
            listOf("level_handling" to handling.param),
            deserializer = DeleteAccountProps.serializer(),
        )

    suspend fun startDiscordLogin(next: String? = null): DiscordLoginStart = bridge.startDiscordLogin(next)

    suspend fun logout() = bridge.logout()

    // ---------------------------------------------------------------------
    // Level management
    // ---------------------------------------------------------------------

    suspend fun editLevel(levelId: String): BridgeResult<EditLevelProps> =
        bridge.get(
            "/levels/${HttpUtil.encodePathSegment(levelId)}/edit/",
            deserializer = EditLevelProps.serializer(),
        )

    suspend fun updateLevel(levelId: String, payload: LevelPayload): BridgeResult<EditLevelProps> =
        bridge.post(
            "/levels/${HttpUtil.encodePathSegment(levelId)}/edit/",
            payload.toFormFields(json),
            deserializer = EditLevelProps.serializer(),
        )

    suspend fun deleteLevel(levelId: String): BridgeResult<EmptyProps> =
        bridge.post(
            "/levels/${HttpUtil.encodePathSegment(levelId)}/delete/",
            deserializer = EmptyProps.serializer(),
        )

    suspend fun prefill(prefillId: String): BridgeResult<PrefillProps> =
        bridge.get(
            "/levels/from_prefill/${HttpUtil.encodePathSegment(prefillId)}/",
            deserializer = PrefillProps.serializer(),
        )

    suspend fun submitPrefillNew(prefillId: String, payload: LevelPayload): BridgeResult<EmptyProps> =
        bridge.post(
            "/levels/from_prefill/${HttpUtil.encodePathSegment(prefillId)}/",
            payload.toFormFields(json),
            deserializer = EmptyProps.serializer(),
        )

    suspend fun submitPrefillUpdate(prefillId: String, targetLevelId: String): BridgeResult<EmptyProps> =
        bridge.post(
            "/levels/from_prefill/${HttpUtil.encodePathSegment(prefillId)}/",
            listOf("prefill" to targetLevelId),
            deserializer = EmptyProps.serializer(),
        )

    // ---------------------------------------------------------------------
    // Groups (clubs)
    // ---------------------------------------------------------------------

    suspend fun createGroup(name: String, redirect: String? = null): BridgeResult<EmptyProps> =
        bridge.post(
            "/groups/create/",
            buildList {
                add("name" to name)
                if (redirect != null) add("redirect" to redirect)
            },
            deserializer = EmptyProps.serializer(),
        )

    suspend fun redeemInviteInfo(code: String): BridgeResult<RedeemInviteProps> =
        bridge.get(
            "/groups/redeem_invite/${HttpUtil.encodePathSegment(code)}/",
            deserializer = RedeemInviteProps.serializer(),
        )

    suspend fun redeemInvite(code: String): BridgeResult<EmptyProps> =
        bridge.post(
            "/groups/redeem_invite/${HttpUtil.encodePathSegment(code)}/",
            deserializer = EmptyProps.serializer(),
        )

    suspend fun connectDiscordInfo(code: String): BridgeResult<ConnectDiscordProps> =
        bridge.get(
            "/groups/connect_discord/${HttpUtil.encodePathSegment(code)}/",
            deserializer = ConnectDiscordProps.serializer(),
        )

    suspend fun connectDiscord(code: String, clubId: String): BridgeResult<EmptyProps> =
        bridge.post(
            "/groups/connect_discord/${HttpUtil.encodePathSegment(code)}/",
            listOf("club_id" to clubId),
            deserializer = EmptyProps.serializer(),
        )

    suspend fun clubSettings(clubId: String): BridgeResult<ClubSettingsProps> =
        bridge.get(
            "/groups/${HttpUtil.encodePathSegment(clubId)}/settings/",
            deserializer = ClubSettingsProps.serializer(),
        )

    suspend fun updateClubSettings(clubId: String, name: String): BridgeResult<ClubSettingsProps> =
        bridge.post(
            "/groups/${HttpUtil.encodePathSegment(clubId)}/settings/",
            listOf("name" to name),
            deserializer = ClubSettingsProps.serializer(),
        )

    suspend fun deleteClubInfo(clubId: String): BridgeResult<DeleteClubProps> =
        bridge.get(
            "/groups/${HttpUtil.encodePathSegment(clubId)}/settings/delete/",
            deserializer = DeleteClubProps.serializer(),
        )

    suspend fun deleteClub(clubId: String, action: ClubLevelAction): BridgeResult<EmptyProps> =
        bridge.post(
            "/groups/${HttpUtil.encodePathSegment(clubId)}/settings/delete/",
            listOf("level_action" to action.param),
            deserializer = EmptyProps.serializer(),
        )

    suspend fun members(clubId: String, inviteCode: String? = null): BridgeResult<MembersProps> =
        bridge.get(
            "/groups/${HttpUtil.encodePathSegment(clubId)}/settings/members/",
            if (inviteCode != null) listOf("invite_code" to inviteCode) else emptyList(),
            MembersProps.serializer(),
        )

    suspend fun createInvite(clubId: String, role: ClubRole): BridgeResult<EmptyProps> =
        bridge.post(
            "/groups/${HttpUtil.encodePathSegment(clubId)}/settings/members/invite/",
            listOf("role" to role.param),
            deserializer = EmptyProps.serializer(),
        )

    suspend fun editMemberRole(clubId: String, userId: String, role: ClubRole): BridgeResult<EmptyProps> =
        bridge.post(
            "/groups/${HttpUtil.encodePathSegment(clubId)}/settings/members/${HttpUtil.encodePathSegment(userId)}/edit/",
            listOf("role" to role.param),
            deserializer = EmptyProps.serializer(),
        )

    suspend fun removeMember(clubId: String, userId: String): BridgeResult<EmptyProps> =
        bridge.post(
            "/groups/${HttpUtil.encodePathSegment(clubId)}/settings/members/${HttpUtil.encodePathSegment(userId)}/delete/",
            deserializer = EmptyProps.serializer(),
        )

    suspend fun discordConnection(clubId: String, guildId: String? = null): BridgeResult<DiscordConnectionProps> =
        bridge.get(
            "/groups/${HttpUtil.encodePathSegment(clubId)}/settings/connections/discord/",
            if (guildId != null) listOf("guild_id" to guildId) else emptyList(),
            DiscordConnectionProps.serializer(),
        )

    // ---------------------------------------------------------------------
    // Peer review
    // ---------------------------------------------------------------------

    suspend fun peerReviewLevels(): BridgeResult<PeerReviewListProps> =
        bridge.get("/peer-review/", deserializer = PeerReviewListProps.serializer())

    suspend fun peerReviewConfig(): BridgeResult<PeerReviewListProps> =
        bridge.get("/peer-review/config/", deserializer = PeerReviewListProps.serializer())

    suspend fun peerReviewLevel(levelId: String): BridgeResult<PeerReviewLevelProps> =
        bridge.get(
            "/peer-review/${HttpUtil.encodePathSegment(levelId)}/",
            deserializer = PeerReviewLevelProps.serializer(),
        )

    suspend fun submitPeerReview(
        levelId: String,
        approvalIntent: Int,
        publicComment: String? = null,
        privateComment: String? = null,
    ): BridgeResult<PeerReviewLevelProps> =
        bridge.post(
            "/peer-review/${HttpUtil.encodePathSegment(levelId)}/",
            buildList {
                add("approval_intent" to approvalIntent.toString())
                if (publicComment != null) add("public_comment" to publicComment)
                if (privateComment != null) add("private_comment" to privateComment)
            },
            deserializer = PeerReviewLevelProps.serializer(),
        )

    suspend fun makeWebhookInfo(): BridgeResult<MakeWebhookProps> =
        bridge.get("/peer-review/make-encrypted-webhook/", deserializer = MakeWebhookProps.serializer())

    suspend fun makeEncryptedWebhook(webhookUrl: String): BridgeResult<MakeWebhookProps> =
        bridge.post(
            "/peer-review/make-encrypted-webhook/",
            listOf("webhook_url" to webhookUrl),
            deserializer = MakeWebhookProps.serializer(),
        )

    // ---------------------------------------------------------------------
    // Pharmacy
    // ---------------------------------------------------------------------

    suspend fun pharmacy(): BridgeResult<EmptyProps> =
        bridge.get("/pharmacy/", deserializer = EmptyProps.serializer())

    suspend fun bulkTransfer(levelIds: List<String>, userId: String): BridgeResult<EmptyProps> =
        bulkTransferRaw(levelIds.joinToString("\n"), userId)

    suspend fun bulkTransferRaw(levelIdsText: String, userId: String): BridgeResult<EmptyProps> =
        bridge.post(
            "/pharmacy/bulk-transfer/",
            listOf("level_ids" to levelIdsText, "user_id" to userId),
            deserializer = EmptyProps.serializer(),
        )

    // ---------------------------------------------------------------------
    // Daily Blend administration
    // ---------------------------------------------------------------------

    suspend fun blendHome(): BridgeResult<EmptyProps> =
        bridge.get("/daily-blend/", deserializer = EmptyProps.serializer())

    suspend fun blendConfig(): BridgeResult<BlendConfigProps> =
        bridge.get("/daily-blend/config/", deserializer = BlendConfigProps.serializer())

    suspend fun updateBlendConfig(form: BlendConfigForm): BridgeResult<EmptyProps> =
        bridge.post(
            "/daily-blend/config/",
            form.toFormFields(),
            deserializer = EmptyProps.serializer(),
        )

    suspend fun randomPools(): BridgeResult<BlendPoolsProps> =
        bridge.get("/daily-blend/random-pools/", deserializer = BlendPoolsProps.serializer())

    suspend fun createRandomPool(name: String): BridgeResult<BlendPoolsProps> =
        bridge.post(
            "/daily-blend/random-pools/",
            listOf("name" to name),
            deserializer = BlendPoolsProps.serializer(),
        )

    suspend fun randomPool(poolId: String): BridgeResult<BlendPoolProps> =
        bridge.get(
            "/daily-blend/random-pools/${HttpUtil.encodePathSegment(poolId)}/",
            deserializer = BlendPoolProps.serializer(),
        )

    suspend fun poolAction(
        poolId: String,
        levelId: String,
        action: String,
        tickets: Int? = null,
    ): BridgeResult<BlendPoolProps> =
        bridge.post(
            "/daily-blend/random-pools/${HttpUtil.encodePathSegment(poolId)}/",
            buildList {
                add("level_id" to levelId)
                add("action" to action)
                if (tickets != null) add("tickets" to tickets.toString())
            },
            deserializer = BlendPoolProps.serializer(),
        )

    suspend fun addLevelToPool(poolId: String, levelId: String): BridgeResult<BlendPoolProps> =
        poolAction(poolId, levelId, "add")

    suspend fun removeLevelFromPool(poolId: String, levelId: String): BridgeResult<BlendPoolProps> =
        poolAction(poolId, levelId, "remove")

    suspend fun setPoolTickets(poolId: String, levelId: String, tickets: Int): BridgeResult<BlendPoolProps> =
        poolAction(poolId, levelId, "ticket", tickets)

    suspend fun editRandomPool(
        poolId: String,
        name: String,
        weightingSystem: WeightingSystem,
    ): BridgeResult<EmptyProps> =
        bridge.post(
            "/daily-blend/random-pools/${HttpUtil.encodePathSegment(poolId)}/edit/",
            listOf("name" to name, "weighting_system" to weightingSystem.param),
            deserializer = EmptyProps.serializer(),
        )

    suspend fun deleteRandomPool(poolId: String): BridgeResult<EmptyProps> =
        bridge.post(
            "/daily-blend/random-pools/${HttpUtil.encodePathSegment(poolId)}/delete/",
            deserializer = EmptyProps.serializer(),
        )

    suspend fun blendSchedule(year: Int? = null, month: Int? = null): BridgeResult<BlendScheduleProps> =
        bridge.get(
            "/daily-blend/schedule/",
            buildList {
                if (year != null) add("year" to year.toString())
                if (month != null) add("month" to month.toString())
            },
            BlendScheduleProps.serializer(),
        )

    suspend fun setBlendSchedule(
        featuredDate: String,
        levelOrPoolId: String,
        year: Int? = null,
        month: Int? = null,
    ): BridgeResult<BlendScheduleProps> =
        bridge.post(
            "/daily-blend/schedule/",
            listOf("featured_date" to featuredDate, "level_or_pool_id" to levelOrPoolId),
            query = buildList {
                if (year != null) add("year" to year.toString())
                if (month != null) add("month" to month.toString())
            },
            deserializer = BlendScheduleProps.serializer(),
        )

    suspend fun blendNow(): BridgeResult<EmptyProps> =
        bridge.post("/daily-blend/blend-now/", deserializer = EmptyProps.serializer())

    // ---------------------------------------------------------------------
    // Encrypted webhook proxy
    // ---------------------------------------------------------------------

    suspend fun executeWebhook(
        code: String,
        method: String = "GET",
        body: ByteArray? = null,
        contentType: String? = null,
        userAgent: String? = null,
    ): HttpResponse = executeWebhookAt(
        path = "/api/execute_webhook/${HttpUtil.encodePathSegment(code)}/",
        method = method,
        body = body,
        contentType = contentType,
        userAgent = userAgent,
    )

    /** Uses an already-encoded path such as the `encrypted_url` returned by make-encrypted-webhook. */
    suspend fun executeEncryptedWebhookPath(
        encryptedPath: String,
        method: String = "GET",
        body: ByteArray? = null,
        contentType: String? = null,
        userAgent: String? = null,
    ): HttpResponse {
        val path = if (encryptedPath.startsWith("/")) encryptedPath else "/$encryptedPath"
        return executeWebhookAt(path, method, body, contentType, userAgent)
    }

    private suspend fun executeWebhookAt(
        path: String,
        method: String,
        body: ByteArray?,
        contentType: String?,
        userAgent: String?,
    ): HttpResponse {
        val headers = buildMap {
            put("Accept", "*/*")
            addAuthHeaders(this)
            if (contentType != null) put("Content-Type", contentType)
            if (userAgent != null) put("User-Agent", userAgent)
        }
        val request = HttpRequest(
            method = method,
            url = HttpUtil.buildUrl(baseUrl, path),
            headers = headers,
            body = body?.let { HttpBody.Raw(it, contentType) },
        )
        return executeSafely(request, path)
    }

    // ---------------------------------------------------------------------
    // Internal helpers
    // ---------------------------------------------------------------------

    private suspend fun publicGet(path: String, query: List<Pair<String, String>>): HttpResponse {
        val headers = buildMap {
            put("Accept", "application/json")
            addAuthHeaders(this)
        }
        val request = HttpRequest(
            method = "GET",
            url = HttpUtil.buildUrl(baseUrl, path, query),
            headers = headers,
        )
        return executeSafely(request, path)
    }

    private fun addAuthHeaders(headers: MutableMap<String, String>) {
        bridge.authStore.apiKey?.takeIf { it.isNotBlank() }?.let {
            headers["Authorization"] = "Bearer $it"
        }
        HttpUtil.buildCookieHeader(
            mapOf(
                "sessionid" to bridge.authStore.sessionId.orEmpty(),
                "csrftoken" to bridge.authStore.csrfToken.orEmpty(),
            ),
        )?.let { headers["Cookie"] = it }
    }

    private suspend fun executeSafely(request: HttpRequest, path: String): HttpResponse =
        try {
            engine.execute(request)
        } catch (e: RhythmCafeException) {
            throw e
        } catch (e: Exception) {
            throw RhythmCafeException.Network("Network error for $path: ${e.message}", e)
        }

    private fun ensureSuccess(response: HttpResponse, path: String) {
        when (response.status) {
            503 -> throw RhythmCafeException.Maintenance()
            403 -> throw RhythmCafeException.Forbidden(path, bodySnippet(response.body))
            404 -> throw RhythmCafeException.NotFound(path)
        }
        if (response.status !in 200..299) {
            throw RhythmCafeException.Http(response.status, path, bodySnippet(response.body))
        }
    }

    private fun <T> decode(
        body: String,
        path: String,
        deserializer: kotlinx.serialization.DeserializationStrategy<T>,
    ): T = try {
        json.decodeFromString(deserializer, body)
    } catch (e: Exception) {
        throw RhythmCafeException.InvalidResponse(path, "Failed to decode JSON for $path: ${e.message}", e)
    }
}
