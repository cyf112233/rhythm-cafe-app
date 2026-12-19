package cafe.rdcafe.core

import cafe.rdcafe.core.api.DefaultJson
import cafe.rdcafe.core.model.BlendConfigForm
import cafe.rdcafe.core.model.BlendConfiguration
import cafe.rdcafe.core.model.BridgeUser
import cafe.rdcafe.core.model.DefaultPrPreference
import cafe.rdcafe.core.model.FacetField
import cafe.rdcafe.core.model.LevelPayload
import cafe.rdcafe.core.model.LevelSearchQuery
import cafe.rdcafe.core.model.PeerReviewFilter
import cafe.rdcafe.core.model.RDLevel
import cafe.rdcafe.core.model.SettingsForm
import cafe.rdcafe.core.model.ShowHidden
import cafe.rdcafe.core.model.ThemePreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QueryAndPayloadTest {
    @Test
    fun `normalizes pagination and difficulty like the server`() {
        val low = LevelSearchQuery(page = 0, perPage = 0).normalized()
        assertEquals(1, low.page)
        assertEquals(1, low.perPage)

        val high = LevelSearchQuery(page = -5, perPage = 101).normalized()
        assertEquals(1, high.page)
        assertEquals(20, high.perPage)

        val valid = LevelSearchQuery(page = 3, perPage = 100).normalized()
        assertEquals(3, valid.page)
        assertEquals(100, valid.perPage)
        assertEquals(200, valid.offset)

        val difficulty = LevelSearchQuery(difficulty = setOf(2, 0, 9, -1)).normalized()
        assertEquals(setOf(0, 2), difficulty.difficulty)
    }

    @Test
    fun `builds search params in documented wire format`() {
        val query = LevelSearchQuery(
            q = "space magic",
            page = 2,
            perPage = 50,
            minBpm = 120.0,
            maxBpm = 180.5,
            difficulty = setOf(2, 0),
            singlePlayer = true,
            twoPlayer = false,
            seizureWarning = true,
            tagsAll = listOf("oneshots", "freezeshots"),
            tagsAny = listOf("skipshots"),
            authorsAll = listOf("HexaCryonic"),
            artistsAll = listOf("meganeko"),
            submitterId = "u1",
            clubId = "c1",
            peerReview = PeerReviewFilter.PENDING,
            showHidden = ShowHidden.HIDDEN_ONLY,
            facetQuery = "rock",
            facetQueryField = FacetField.TAGS,
        )
        val params = query.toParams()
        assertEquals("space magic", params.single { it.first == "q" }.second)
        assertEquals("2", params.single { it.first == "page" }.second)
        assertEquals("50", params.single { it.first == "per_page" }.second)
        assertEquals("120", params.single { it.first == "min_bpm" }.second)
        assertEquals("180.5", params.single { it.first == "max_bpm" }.second)
        assertEquals(listOf("0", "2"), params.filter { it.first == "difficulty" }.map { it.second })
        assertEquals("true", params.single { it.first == "single_player" }.second)
        assertEquals("false", params.single { it.first == "two_player" }.second)
        assertEquals("true", params.single { it.first == "seizure_warning" }.second)
        assertEquals(listOf("oneshots", "freezeshots"), params.filter { it.first == "tags_all" }.map { it.second })
        assertEquals("skipshots", params.single { it.first == "tags_any" }.second)
        assertEquals("HexaCryonic", params.single { it.first == "authors_all" }.second)
        assertEquals("meganeko", params.single { it.first == "artists_all" }.second)
        assertEquals("u1", params.single { it.first == "submitter_id" }.second)
        assertEquals("c1", params.single { it.first == "club_id" }.second)
        assertEquals("pending", params.single { it.first == "peer_review" }.second)
        assertEquals("hidden_only", params.single { it.first == "show_hidden" }.second)
        assertEquals("rock", params.single { it.first == "facet_query" }.second)
        assertEquals("tags", params.single { it.first == "facet_query_field" }.second)
        // Facet field names differ from the search filter names.
        assertTrue(params.none { it.first == "submitter.id" || it.first == "club.id" })
    }

    @Test
    fun `omits unset filters and drops half-specified facet query`() {
        val params = LevelSearchQuery(q = "x").toParams()
        assertEquals(
            listOf("q", "page", "per_page"),
            params.map { it.first },
        )
        val halfFacet = LevelSearchQuery(facetQuery = "rock").normalized()
        assertEquals(null, halfFacet.facetQuery)
        assertEquals(null, halfFacet.facetQueryField)
        val halfFacet2 = LevelSearchQuery(facetQueryField = FacetField.TAGS).normalized()
        assertEquals(null, halfFacet2.facetQuery)
        assertEquals(null, halfFacet2.facetQueryField)
    }

    @Test
    fun `settings form is full-form with checkbox only when true`() {
        val form = SettingsForm(
            displayName = "Bob",
            themePreference = ThemePreference.DARK,
            defaultPrPreference = DefaultPrPreference.ALL,
            showRdDirect = true,
            rdLaunchUrl = "steam://run/774181",
        )
        val fields = form.toFormFields()
        assertEquals("Bob", fields.single { it.first == "display_name" }.second)
        assertEquals("dark", fields.single { it.first == "theme_preference" }.second)
        assertEquals("all", fields.single { it.first == "default_pr_preference" }.second)
        assertEquals("on", fields.single { it.first == "show_rddirect" }.second)
        assertEquals("steam://run/774181", fields.single { it.first == "rd_launch_url" }.second)

        val unchecked = form.copy(showRdDirect = false).toFormFields()
        assertTrue(unchecked.none { it.first == "show_rddirect" })
        // Text fields are still present even when empty so the ModelForm resets them.
        val empty = SettingsForm(showRdDirect = false).toFormFields()
        assertEquals("", empty.single { it.first == "display_name" }.second)
        assertEquals("", empty.single { it.first == "rd_launch_url" }.second)
        assertEquals("light", empty.single { it.first == "theme_preference" }.second)
    }

    @Test
    fun `settings validation and fromUser`() {
        assertTrue(SettingsForm(displayName = "a".repeat(150), rdLaunchUrl = "b".repeat(200)).validate().isEmpty())
        assertEquals(2, SettingsForm(displayName = "a".repeat(151), rdLaunchUrl = "b".repeat(201)).validate().size)
        val user = BridgeUser(
            authenticated = true,
            displayName = "Alice",
            themePreference = "dark",
            defaultPrPreference = "pending",
            showRdDirect = true,
            rdLaunchUrl = "steam://run/1",
        )
        val form = SettingsForm.fromUser(user)
        assertEquals("Alice", form.displayName)
        assertEquals(ThemePreference.DARK, form.themePreference)
        assertEquals(DefaultPrPreference.PENDING, form.defaultPrPreference)
        assertTrue(form.showRdDirect)
        assertEquals("steam://run/1", form.rdLaunchUrl)
        assertEquals(ThemePreference.LIGHT, SettingsForm.fromUser(BridgeUser(themePreference = "bogus")).themePreference)
    }

    @Test
    fun `blend config form checkbox and round trip`() {
        val config = BlendConfiguration(
            webhookUrls = "https://hook",
            jsonataScript = "$$",
            paused = true,
            reportingWebhookUrl = "https://report",
        )
        val form = BlendConfigForm.fromConfig(config)
        val fields = form.toFormFields()
        assertEquals("https://hook", fields.single { it.first == "webhook_urls" }.second)
        assertEquals("$$", fields.single { it.first == "jsonata_script" }.second)
        assertEquals("on", fields.single { it.first == "paused" }.second)
        assertEquals("https://report", fields.single { it.first == "reporting_webhook_url" }.second)
        assertTrue(form.copy(paused = false).toFormFields().none { it.first == "paused" })
    }

    @Test
    fun `level payload validates and serializes with exact field names`() {
        val payload = validPayload()
        assertTrue(payload.validate().isEmpty())
        val encoded = DefaultJson.encodeToString(LevelPayload.serializer(), payload)
        assertTrue(encoded.contains("\"artist_tokens\":[\"meganeko\"]"))
        assertTrue(encoded.contains("\"single_player\":true"))
        assertTrue(encoded.contains("\"has_rdcode\":true"))
        assertTrue(encoded.contains("\"total_hits_approx\":84"))
        assertTrue(encoded.contains("\"song_alt\":\"H-1\""))
        assertTrue(encoded.contains("\"is_private\":false"))
        assertFalse(encoded.contains("artistTokens"))

        val invalid = LevelPayload(
            artist = "",
            artistTokens = emptyList(),
            song = "",
            description = "",
            hue = 1.5,
            authors = emptyList(),
            maxBpm = 100,
            minBpm = 120,
            difficulty = 4,
            singlePlayer = false,
            twoPlayer = false,
            tags = emptyList(),
            hasClassics = false,
            hasOneshots = false,
            hasSquareshots = false,
            hasFreezeshots = false,
            hasBurnshots = false,
            hasHoldshots = false,
            hasTriangleshots = false,
            hasSkipshots = false,
            hasSubdivs = false,
            hasSynco = false,
            hasFreetimes = false,
            hasHolds = false,
            hasWindowDance = false,
            hasRdcode = false,
            hasCpuRows = false,
            totalHitsApprox = -1,
            songAlt = "",
        )
        val errors = invalid.validate()
        assertTrue(errors.any { it.contains("artist") })
        assertTrue(errors.any { it.contains("artist_tokens") })
        assertTrue(errors.any { it.contains("song") })
        assertTrue(errors.any { it.contains("description") })
        assertTrue(errors.any { it.contains("hue") })
        assertTrue(errors.any { it.contains("authors") })
        assertTrue(errors.any { it.contains("max_bpm") })
        assertTrue(errors.any { it.contains("difficulty") })
        assertTrue(errors.any { it.contains("total_hits_approx") })
        val form = payload.toFormFields(DefaultJson)
        assertEquals("prefill", form.single().first)
        assertTrue(form.single().second.startsWith("{"))
    }

    @Test
    fun `level round trips through payload`() {
        val level = DefaultJson.decodeFromString(
            RDLevel.serializer(),
            """{
              "id":"r1","artist":"A","artist_tokens":["A"],"song":"S","song_alt":"Alt",
              "description":"D","hue":0.25,"authors":["B"],"max_bpm":150,"min_bpm":100,
              "difficulty":1,"single_player":true,"two_player":false,"tags":["t"],
              "has_classics":true,"has_oneshots":true,"has_squareshots":false,
              "has_freezeshots":true,"has_burnshots":false,"has_holdshots":false,
              "has_triangleshots":false,"has_skipshots":false,"has_subdivs":true,
              "has_synco":false,"has_freetimes":false,"has_holds":false,
              "has_window_dance":false,"has_rdcode":true,"has_cpu_rows":false,
              "total_hits_approx":42,"is_private":true
            }""",
        )
        val payload = level.toPayload()
        assertTrue(payload.validate().isEmpty())
        assertEquals("A", payload.artist)
        assertEquals(listOf("A"), payload.artistTokens)
        assertEquals("Alt", payload.songAlt)
        assertEquals(0.25, payload.hue, 1e-9)
        assertTrue(payload.hasClassics)
        assertTrue(payload.hasFreezeshots)
        assertTrue(payload.hasSubdivs)
        assertTrue(payload.hasRdcode)
        assertEquals(42, payload.totalHitsApprox)
        assertTrue(payload.isPrivate)
        assertEquals(payload, LevelPayload.fromLevel(level))
    }

    private fun validPayload() = LevelPayload(
        artist = "meganeko",
        artistTokens = listOf("meganeko"),
        song = "Space Magic",
        description = "H-1: Space Magic",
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
}
