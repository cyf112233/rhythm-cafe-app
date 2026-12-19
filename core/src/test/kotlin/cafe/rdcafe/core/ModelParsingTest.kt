package cafe.rdcafe.core

import cafe.rdcafe.core.api.DefaultJson
import cafe.rdcafe.core.model.ApprovalStatus
import cafe.rdcafe.core.model.BlendPool
import cafe.rdcafe.core.model.BridgeEnvelope
import cafe.rdcafe.core.model.BridgeUser
import cafe.rdcafe.core.model.Club
import cafe.rdcafe.core.model.ClubInvite
import cafe.rdcafe.core.model.ClubMembership
import cafe.rdcafe.core.model.ClubRole
import cafe.rdcafe.core.model.DailyBlend
import cafe.rdcafe.core.model.Difficulty
import cafe.rdcafe.core.model.GroupsProps
import cafe.rdcafe.core.model.MembershipPermissions
import cafe.rdcafe.core.model.PeerReviewLevelProps
import cafe.rdcafe.core.model.Prefill
import cafe.rdcafe.core.model.PrefillProps
import cafe.rdcafe.core.model.RDLevel
import cafe.rdcafe.core.model.SearchResponse
import cafe.rdcafe.core.model.WeightingSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelParsingTest {
    @Test
    fun `parses RDLevel from real API shape`() {
        val json = """
            {
              "id": "rGSHpFBX",
              "artist": "meganeko",
              "artist_tokens": ["meganeko"],
              "artist_raw": "meganeko",
              "song": "Space Magic",
              "song_alt": "H-1",
              "song_raw": "Space Magic",
              "seizure_warning": false,
              "description": "H-1: Space Magic",
              "hue": 0.59,
              "authors": ["HexaCryonic"],
              "authors_raw": "HexaCryonic",
              "max_bpm": 135,
              "min_bpm": 135,
              "difficulty": 2,
              "single_player": true,
              "two_player": true,
              "last_updated": "2026-12-17T00:00:06+00:00",
              "tags": ["oneshots", "freezeshots"],
              "sha1": "e29ee393355de1320b4348248db6143a8f5ff7d3",
              "rdlevel_sha1": "aa5d0bb76b8d2299ec24da53363fdfdd8ba6bce5",
              "rd_md5": "e4824328918e058a2d4aaf1897acb4f9",
              "is_animated": false,
              "rdzip_url": "https://c2.rhythm.cafe/rdzips/earlgrey/29/ee.rdzip",
              "image_url": "https://c2.rhythm.cafe/images/a.png",
              "thumb_url": "https://c2.rhythm.cafe/thumbs/a.webp",
              "icon_url": "https://c2.rhythm.cafe/icons/a.png",
              "submitter": {"id": "uhFvhkhg", "displayName": "HexaCryonic"},
              "club": {"id": "c1QGJ3sR", "name": "RDL"},
              "approval": 10,
              "approval_notes_public": "",
              "is_private": false,
              "prefill_version": 2,
              "has_classics": false,
              "has_oneshots": true,
              "has_squareshots": false,
              "has_freezeshots": true,
              "has_burnshots": false,
              "has_holdshots": false,
              "has_triangleshots": false,
              "has_skipshots": true,
              "has_subdivs": false,
              "has_synco": false,
              "has_freetimes": true,
              "has_holds": false,
              "has_window_dance": false,
              "has_rdcode": true,
              "has_cpu_rows": false,
              "total_hits_approx": 84,
              "is_hidden": false
            }
        """.trimIndent()
        val level = DefaultJson.decodeFromString(RDLevel.serializer(), json)
        assertEquals("rGSHpFBX", level.id)
        assertEquals("meganeko", level.artist)
        assertEquals(listOf("meganeko"), level.artistTokens)
        assertEquals("Space Magic", level.song)
        assertEquals("H-1", level.songAlt)
        assertEquals(0.59, level.hue, 1e-9)
        assertEquals(2, level.difficulty)
        assertEquals(Difficulty.TOUGH, Difficulty.fromValue(level.difficulty))
        assertEquals(135, level.minBpm)
        assertEquals(135, level.maxBpm)
        assertTrue(level.singlePlayer)
        assertTrue(level.twoPlayer)
        assertTrue(level.hasOneshots)
        assertTrue(level.hasFreezeshots)
        assertTrue(level.hasRdcode)
        assertEquals(84, level.totalHitsApprox)
        assertEquals("uhFvhkhg", level.submitter.id)
        assertEquals("HexaCryonic", level.submitter.displayName)
        assertEquals("c1QGJ3sR", level.club.id)
        assertEquals(ApprovalStatus.APPROVED, level.approvalStatus)
        assertFalse(level.isHidden)
    }

    @Test
    fun `approval status thresholds`() {
        assertEquals(ApprovalStatus.APPROVED, ApprovalStatus.fromApproval(10))
        assertEquals(ApprovalStatus.APPROVED, ApprovalStatus.fromApproval(25))
        assertEquals(ApprovalStatus.PENDING, ApprovalStatus.fromApproval(0))
        assertEquals(ApprovalStatus.PENDING, ApprovalStatus.fromApproval(9))
        assertEquals(ApprovalStatus.REJECTED, ApprovalStatus.fromApproval(-1))
    }

    @Test
    fun `parses search response with facets`() {
        val json = """
            {
              "results": {
                "hits": [{"id": "rGSHpFBX", "song": "Space Magic"}],
                "estimatedTotalHits": 5485,
                "processingTimeMs": 3,
                "limit": 20,
                "offset": 0,
                "query": "magic",
                "facetDistribution": {
                  "artist_tokens": [{"count": 2, "highlighted": "<mark>magic</mark>", "value": "magic"}],
                  "tags": [{"count": 7, "highlighted": "oneshots", "value": "oneshots"}],
                  "authors": [],
                  "difficulty": [{"count": 3, "highlighted": "2", "value": "2"}],
                  "single_player": [{"count": 4, "highlighted": "true", "value": "true"}],
                  "two_player": [],
                  "submitter.id": [],
                  "club.id": []
                }
              }
            }
        """.trimIndent()
        val response = DefaultJson.decodeFromString(SearchResponse.serializer(), json)
        assertEquals(5485, response.results.estimatedTotalHits)
        assertEquals(3, response.results.processingTimeMs)
        assertEquals("magic", response.results.query)
        assertEquals(1, response.results.hits.size)
        assertEquals(2, response.results.facetDistribution.artistTokens.single().count)
        assertEquals("oneshots", response.results.facetDistribution.tags.single().value)
        assertEquals(3, response.results.facetDistribution.difficulty.single().count)
        assertEquals("true", response.results.facetDistribution.singlePlayer.single().value)
    }

    @Test
    fun `parses bridge envelope with anonymous and authenticated users`() {
        val anonymous = """
            {
              "action": "render",
              "view": "Home",
              "overlay": false,
              "metadata": {"title": "Rhythm Cafe", "og": {"title": "Rhythm Cafe"}},
              "props": {"daily_blend_level": {"id": "rBlend001", "song": "Blend Song"}},
              "context": {
                "csrf_token": "abc123",
                "user": {"authenticated": false, "theme_preference": "system", "show_rddirect": true},
                "flags": {"beta": true}
              },
              "messages": [{"level": "info", "html": "Hello"}]
            }
        """.trimIndent()
        val envelope = DefaultJson.decodeFromString(BridgeEnvelope.serializer(), anonymous)
        assertEquals("render", envelope.action)
        assertEquals("Home", envelope.view)
        assertEquals("abc123", envelope.context?.csrfToken)
        assertFalse(envelope.context?.user?.authenticated!!)
        assertEquals("system", envelope.context?.user?.themePreference)
        assertTrue(envelope.context?.user?.showRdDirect!!)
        assertEquals("Blend Song", envelope.props!!.let { DefaultJson.decodeFromJsonElement(cafe.rdcafe.core.model.HomeProps.serializer(), it).dailyBlendLevel?.song })
        assertEquals("Hello", envelope.messages.single().html)

        val user = DefaultJson.decodeFromString(BridgeUser.serializer(), """{"authenticated":true}""")
        assertTrue(user.authenticated)
        assertEquals("light", user.themePreference)
        assertEquals("approved", user.defaultPrPreference)
        assertFalse(user.isPeerReviewer)
    }

    @Test
    fun `parses null daily blend and pool models`() {
        assertNull(DefaultJson.decodeFromString(cafe.rdcafe.core.model.BlendResponse.serializer(), """{"blend":null}""").blend)
        val blend = DefaultJson.decodeFromString(
            DailyBlend.serializer(),
            """{"level":{"id":"r1"},"pool":{"id":"bdefault","name":"Default","weighting_system":"aging"},"featured_date":"2026-12-18","blended":true}""",
        )
        assertEquals("r1", blend.level?.id)
        assertEquals(WeightingSystem.AGING, blend.pool?.weightingSystem)
        assertEquals("2026-12-18", blend.featuredDate)
        assertTrue(blend.blended)
        val pool = DefaultJson.decodeFromString(BlendPool.serializer(), """{"id":"b1","name":"P","weighting_system":"flat"}""")
        assertEquals(WeightingSystem.FLAT, pool.weightingSystem)
    }

    @Test
    fun `parses groups members prefill and peer review props`() {
        val groups = DefaultJson.decodeFromString(
            GroupsProps.serializer(),
            """{"clubs":[{"club":{"id":"c1","name":"RDL"},"role":"owner"}]}""",
        )
        assertEquals(ClubRole.OWNER, groups.clubs.single().role)
        assertEquals("RDL", groups.clubs.single().club.name)

        val membership = DefaultJson.decodeFromString(
            ClubMembership.serializer(),
            """{"user":{"id":"u1","displayName":"A"},"club":{"id":"c1","name":"RDL"},"role":"admin"}""",
        )
        assertEquals(ClubRole.ADMIN, membership.role)

        val invite = DefaultJson.decodeFromString(
            ClubInvite.serializer(),
            """{"club":{"id":"c1","name":"RDL"},"role":"admin","expiry":"2026-12-20T00:00:00+00:00","code":"admin_x"}""",
        )
        assertEquals("admin_x", invite.code)

        val perms = DefaultJson.decodeFromString(
            MembershipPermissions.serializer(),
            """{"can_change":true,"can_delete":false}""",
        )
        assertTrue(perms.canChange)
        assertFalse(perms.canDelete)

        val prefill = DefaultJson.decodeFromString(
            Prefill.serializer(),
            """{"id":"p1","url":"https://x","created_at":"2026-12-18T00:00:00+00:00","version":2,"prefill_type":"new","go_to_prepost":true,"level_id":null,"ready":true,"data":{"song":"X"},"user":{"id":"u1"},"club":{"id":"c1"},"errors":"","overwrite_metadata":false}""",
        )
        assertEquals("new", prefill.prefillType)
        assertEquals("", prefill.errors)
        assertNull(prefill.levelId)

        val prefillProps = DefaultJson.decodeFromString(
            PrefillProps.serializer(),
            """{"prefill":{"id":"p1"},"potential_matches":[{"id":"rMatch01"}],"existing_level":{"id":"rExist01"}}""",
        )
        assertEquals("rExist01", prefillProps.existingLevel?.id)
        assertEquals(1, prefillProps.potentialMatches.size)

        val review = DefaultJson.decodeFromString(
            PeerReviewLevelProps.serializer(),
            """{"levels":[{"id":"r1"}],"rdlevel":{"id":"r1"},"is_first_level":true,"discord_id":"d1","prev_notes":"ok"}""",
        )
        assertTrue(review.isFirstLevel)
        assertEquals("d1", review.discordId)
        assertEquals(Club(id = "c1", name = "RDL"), Club("c1", "RDL"))
    }
}
