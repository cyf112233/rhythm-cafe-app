package cafe.rdcafe.core

import cafe.rdcafe.core.api.BridgeClient
import cafe.rdcafe.core.api.BridgeResult
import cafe.rdcafe.core.api.DefaultJson
import cafe.rdcafe.core.api.RhythmCafeApi
import cafe.rdcafe.core.auth.InMemoryAuthStore
import cafe.rdcafe.core.http.HttpBody
import cafe.rdcafe.core.http.HttpRequest
import cafe.rdcafe.core.http.HttpResponse
import cafe.rdcafe.core.model.BlendConfigForm
import cafe.rdcafe.core.model.ClubLevelAction
import cafe.rdcafe.core.model.ClubRole
import cafe.rdcafe.core.model.DeleteLevelHandling
import cafe.rdcafe.core.model.FacetField
import cafe.rdcafe.core.model.LevelPayload
import cafe.rdcafe.core.model.LevelSearchQuery
import cafe.rdcafe.core.model.WeightingSystem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLDecoder

class EndpointContractTest {
    private val baseUrl = "https://rhythm.cafe"

    private class Harness(val api: RhythmCafeApi, val engine: FakeHttpEngine)

    private fun harness(handler: suspend (HttpRequest) -> HttpResponse = { redirectResponse() }): Harness {
        val engine = FakeHttpEngine(handler)
        val store = InMemoryAuthStore(sessionId = "sess", csrfToken = "csrf")
        val bridge = BridgeClient(baseUrl = baseUrl, engine = engine, authStore = store)
        return Harness(RhythmCafeApi(bridge, engine, baseUrl, DefaultJson), engine)
    }

    private fun pathOf(request: HttpRequest): String = request.url.substringAfter(baseUrl).substringBefore('?')

    private fun queryOf(request: HttpRequest): Map<String, List<String>> {
        val query = request.url.substringAfter('?', "")
        if (query.isEmpty()) return emptyMap()
        return query.split('&').groupBy(
            { it.substringBefore('=') },
            { URLDecoder.decode(it.substringAfter('='), "UTF-8") },
        )
    }

    private fun formOf(request: HttpRequest): Map<String, String> {
        val body = request.body as HttpBody.Form
        return body.fields.toMap()
    }

    private fun assertRedirect(result: BridgeResult<*>, path: String = "/done") {
        assertEquals(BridgeResult.Redirect(path), result)
    }

    @Test
    fun `profile settings groups and account endpoints`(): Unit = runBlocking {
        val h = harness()
        assertRedirect(h.api.home())
        h.engine.requests.clear()

        h.api.searchPage(LevelSearchQuery(q = "magic", difficulty = setOf(1), perPage = 30))
        with(h.engine.requests.single()) {
            assertEquals("GET", method)
            assertEquals("/levels/", pathOf(this))
            assertEquals(mapOf("q" to listOf("magic"), "page" to listOf("1"), "per_page" to listOf("30"), "difficulty" to listOf("1"), "_bridge" to listOf("1")), queryOf(this))
        }
        h.engine.requests.clear()

        h.api.levelView("r1")
        with(h.engine.requests.single()) {
            assertEquals("/levels/r1/", pathOf(this))
            assertEquals(listOf("1"), queryOf(this)["_bridge"])
        }
        h.engine.requests.clear()

        h.api.profile()
        assertEquals("/accounts/profile/", pathOf(h.engine.requests.last()))

        h.api.getSettings()
        assertEquals("/accounts/profile/settings/", pathOf(h.engine.requests.last()))

        h.api.myGroups()
        assertEquals("/accounts/profile/groups/", pathOf(h.engine.requests.last()))

        h.api.myLevels()
        assertEquals("/accounts/profile/levels/", pathOf(h.engine.requests.last()))

        h.api.apiKeyStatus()
        assertEquals("/accounts/profile/api-key/", pathOf(h.engine.requests.last()))

        h.api.deleteAccountInfo()
        assertEquals("/accounts/profile/delete/", pathOf(h.engine.requests.last()))

        assertRedirect(h.api.deleteAccount(DeleteLevelHandling.TRANSFER))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/accounts/profile/delete/", pathOf(this))
            assertEquals(mapOf("level_handling" to "transfer"), formOf(this))
        }
    }

    @Test
    fun `level management endpoints and payload encoding`(): Unit = runBlocking {
        val h = harness()
        val payload = LevelPayload(
            artist = "meganeko",
            artistTokens = listOf("meganeko"),
            song = "Space Magic",
            description = "H-1",
            hue = 0.59,
            authors = listOf("HexaCryonic"),
            maxBpm = 135,
            minBpm = 135,
            difficulty = 2,
            singlePlayer = true,
            twoPlayer = true,
            tags = listOf("oneshots"),
            hasClassics = false,
            hasOneshots = true,
            hasSquareshots = false,
            hasFreezeshots = true,
            hasBurnshots = false,
            hasHoldshots = false,
            hasTriangleshots = false,
            hasSkipshots = true,
            hasSubdivs = false,
            hasSynco = false,
            hasFreetimes = true,
            hasHolds = false,
            hasWindowDance = false,
            hasRdcode = true,
            hasCpuRows = false,
            totalHitsApprox = 84,
            songAlt = "H-1",
        )

        h.api.editLevel("r1")
        with(h.engine.requests.last()) {
            assertEquals("GET", method)
            assertEquals("/levels/r1/edit/", pathOf(this))
        }

        assertRedirect(h.api.updateLevel("r1", payload))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/levels/r1/edit/", pathOf(this))
            val form = formOf(this)
            assertEquals(setOf("prefill"), form.keys)
            assertEquals(payload, DefaultJson.decodeFromString(LevelPayload.serializer(), form.getValue("prefill")))
        }

        assertRedirect(h.api.deleteLevel("r1"))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/levels/r1/delete/", pathOf(this))
            assertEquals(emptyMap<String, String>(), formOf(this))
        }

        h.api.prefill("p1")
        assertEquals("/levels/from_prefill/p1/", pathOf(h.engine.requests.last()))

        assertRedirect(h.api.submitPrefillNew("p1", payload))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/levels/from_prefill/p1/", pathOf(this))
            assertEquals(payload, DefaultJson.decodeFromString(LevelPayload.serializer(), formOf(this).getValue("prefill")))
        }

        assertRedirect(h.api.submitPrefillUpdate("p1", "rTarget1"))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/levels/from_prefill/p1/", pathOf(this))
            assertEquals(mapOf("prefill" to "rTarget1"), formOf(this))
        }
    }

    @Test
    fun `group endpoints paths and forms`(): Unit = runBlocking {
        val h = harness()

        assertRedirect(h.api.createGroup("RDL", redirect = "/groups/c1/settings"))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/groups/create/", pathOf(this))
            assertEquals(mapOf("name" to "RDL", "redirect" to "/groups/c1/settings"), formOf(this))
        }

        assertRedirect(h.api.createGroup("RDL"))
        assertEquals(mapOf("name" to "RDL"), formOf(h.engine.requests.last()))

        h.api.redeemInviteInfo("admin_x")
        assertEquals("/groups/redeem_invite/admin_x/", pathOf(h.engine.requests.last()))
        assertRedirect(h.api.redeemInvite("admin_x"))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/groups/redeem_invite/admin_x/", pathOf(this))
        }

        h.api.connectDiscordInfo("code1")
        assertEquals("/groups/connect_discord/code1/", pathOf(h.engine.requests.last()))
        assertRedirect(h.api.connectDiscord("code1", "c1"))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/groups/connect_discord/code1/", pathOf(this))
            assertEquals(mapOf("club_id" to "c1"), formOf(this))
        }

        h.api.clubSettings("c1")
        assertEquals("/groups/c1/settings/", pathOf(h.engine.requests.last()))
        assertRedirect(h.api.updateClubSettings("c1", "New Name"))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/groups/c1/settings/", pathOf(this))
            assertEquals(mapOf("name" to "New Name"), formOf(this))
        }

        h.api.deleteClubInfo("c1")
        assertEquals("/groups/c1/settings/delete/", pathOf(h.engine.requests.last()))
        assertRedirect(h.api.deleteClub("c1", ClubLevelAction.DISASSOCIATE))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/groups/c1/settings/delete/", pathOf(this))
            assertEquals(mapOf("level_action" to "disassociate"), formOf(this))
        }

        h.api.members("c1")
        assertEquals("/groups/c1/settings/members/", pathOf(h.engine.requests.last()))
        h.api.members("c1", inviteCode = "admin_abc")
        with(h.engine.requests.last()) {
            assertEquals("/groups/c1/settings/members/", pathOf(this))
            assertEquals(listOf("admin_abc"), queryOf(this)["invite_code"])
        }

        assertRedirect(h.api.createInvite("c1", ClubRole.OWNER))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/groups/c1/settings/members/invite/", pathOf(this))
            assertEquals(mapOf("role" to "owner"), formOf(this))
        }

        assertRedirect(h.api.editMemberRole("c1", "u2", ClubRole.ADMIN))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/groups/c1/settings/members/u2/edit/", pathOf(this))
            assertEquals(mapOf("role" to "admin"), formOf(this))
        }

        assertRedirect(h.api.removeMember("c1", "u2"))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/groups/c1/settings/members/u2/delete/", pathOf(this))
        }

        h.api.discordConnection("c1")
        assertEquals("/groups/c1/settings/connections/discord/", pathOf(h.engine.requests.last()))
        h.api.discordConnection("c1", guildId = "g1")
        with(h.engine.requests.last()) {
            assertEquals("/groups/c1/settings/connections/discord/", pathOf(this))
            assertEquals(listOf("g1"), queryOf(this)["guild_id"])
        }
    }

    @Test
    fun `peer review and pharmacy endpoints`(): Unit = runBlocking {
        val h = harness()

        h.api.peerReviewLevels()
        assertEquals("/peer-review/", pathOf(h.engine.requests.last()))
        h.api.peerReviewConfig()
        assertEquals("/peer-review/config/", pathOf(h.engine.requests.last()))
        h.api.peerReviewLevel("r1")
        assertEquals("/peer-review/r1/", pathOf(h.engine.requests.last()))

        assertRedirect(h.api.submitPeerReview("r1", 10))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/peer-review/r1/", pathOf(this))
            assertEquals(mapOf("approval_intent" to "10"), formOf(this))
        }
        assertRedirect(h.api.submitPeerReview("r1", -1, publicComment = "needs work", privateComment = ""))
        with(h.engine.requests.last()) {
            assertEquals(
                mapOf("approval_intent" to "-1", "public_comment" to "needs work", "private_comment" to ""),
                formOf(this),
            )
        }

        h.api.makeWebhookInfo()
        assertEquals("/peer-review/make-encrypted-webhook/", pathOf(h.engine.requests.last()))
        assertRedirect(h.api.makeEncryptedWebhook("https://discord.com/api/webhooks/1/2"))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/peer-review/make-encrypted-webhook/", pathOf(this))
            assertEquals(mapOf("webhook_url" to "https://discord.com/api/webhooks/1/2"), formOf(this))
        }

        h.api.pharmacy()
        assertEquals("/pharmacy/", pathOf(h.engine.requests.last()))
        assertRedirect(h.api.bulkTransfer(listOf("r1", "r2"), "uTarget"))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/pharmacy/bulk-transfer/", pathOf(this))
            assertEquals(mapOf("level_ids" to "r1\nr2", "user_id" to "uTarget"), formOf(this))
        }
    }

    @Test
    fun `daily blend endpoints`(): Unit = runBlocking {
        val h = harness()

        h.api.blendHome()
        assertEquals("/daily-blend/", pathOf(h.engine.requests.last()))
        h.api.blendConfig()
        assertEquals("/daily-blend/config/", pathOf(h.engine.requests.last()))

        assertRedirect(
            h.api.updateBlendConfig(
                BlendConfigForm(
                    webhookUrls = "https://hook",
                    jsonataScript = "script",
                    paused = true,
                    reportingWebhookUrl = "https://report",
                ),
            ),
        )
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/daily-blend/config/", pathOf(this))
            assertEquals(
                mapOf(
                    "webhook_urls" to "https://hook",
                    "jsonata_script" to "script",
                    "paused" to "on",
                    "reporting_webhook_url" to "https://report",
                ),
                formOf(this),
            )
        }

        h.api.randomPools()
        assertEquals("/daily-blend/random-pools/", pathOf(h.engine.requests.last()))
        assertRedirect(h.api.createRandomPool("My Pool"))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/daily-blend/random-pools/", pathOf(this))
            assertEquals(mapOf("name" to "My Pool"), formOf(this))
        }

        h.api.randomPool("b1")
        assertEquals("/daily-blend/random-pools/b1/", pathOf(h.engine.requests.last()))

        assertRedirect(h.api.addLevelToPool("b1", "r1"))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/daily-blend/random-pools/b1/", pathOf(this))
            assertEquals(mapOf("level_id" to "r1", "action" to "add"), formOf(this))
        }
        assertRedirect(h.api.removeLevelFromPool("b1", "r1"))
        assertEquals(mapOf("level_id" to "r1", "action" to "remove"), formOf(h.engine.requests.last()))
        assertRedirect(h.api.setPoolTickets("b1", "r1", 3))
        assertEquals(mapOf("level_id" to "r1", "action" to "ticket", "tickets" to "3"), formOf(h.engine.requests.last()))

        assertRedirect(h.api.editRandomPool("b1", "Renamed", WeightingSystem.AGING))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/daily-blend/random-pools/b1/edit/", pathOf(this))
            assertEquals(mapOf("name" to "Renamed", "weighting_system" to "aging"), formOf(this))
        }

        assertRedirect(h.api.deleteRandomPool("b1"))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/daily-blend/random-pools/b1/delete/", pathOf(this))
        }

        h.api.blendSchedule()
        with(h.engine.requests.last()) {
            assertEquals("/daily-blend/schedule/", pathOf(this))
            assertTrue(queryOf(this).keys.none { it == "year" || it == "month" })
        }
        h.api.blendSchedule(year = 2026, month = 12)
        with(h.engine.requests.last()) {
            assertEquals(listOf("2026"), queryOf(this)["year"])
            assertEquals(listOf("12"), queryOf(this)["month"])
        }

        assertRedirect(h.api.setBlendSchedule("2026-12-25", "b1", year = 2026, month = 12))
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/daily-blend/schedule/", pathOf(this))
            assertEquals(listOf("2026"), queryOf(this)["year"])
            assertEquals(listOf("12"), queryOf(this)["month"])
            assertEquals(listOf("1"), queryOf(this)["_bridge"])
            assertEquals(mapOf("featured_date" to "2026-12-25", "level_or_pool_id" to "b1"), formOf(this))
        }

        assertRedirect(h.api.blendNow())
        with(h.engine.requests.last()) {
            assertEquals("POST", method)
            assertEquals("/daily-blend/blend-now/", pathOf(this))
        }
    }

    @Test
    fun `facet field params are serialized correctly`() {
        val expected = mapOf(
            FacetField.ARTIST_TOKENS to "artist_tokens",
            FacetField.TAGS to "tags",
            FacetField.AUTHORS to "authors",
            FacetField.DIFFICULTY to "difficulty",
            FacetField.SINGLE_PLAYER to "single_player",
            FacetField.TWO_PLAYER to "two_player",
            FacetField.SUBMITTER_ID to "submitter.id",
            FacetField.CLUB_ID to "club.id",
        )
        assertEquals(expected, FacetField.entries.associateWith { it.param })
    }
}
