package cafe.rdcafe.core

import cafe.rdcafe.core.http.HttpUtil
import cafe.rdcafe.core.util.TextUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextUtilsTest {
    @Test
    fun `sanitizeHighlighted keeps mark tags and escapes everything else`() {
        val raw = "<script>alert(1)</script> <mark>Space</mark> & \"Magic\""
        val sanitized = TextUtils.sanitizeHighlighted(raw)
        assertEquals("&lt;script&gt;alert(1)&lt;/script&gt; <mark>Space</mark> &amp; \"Magic\"", sanitized)
        // Literal escaped mark text from user input must not become a real tag.
        assertEquals("&amp;lt;mark&amp;gt;", TextUtils.sanitizeHighlighted("&lt;mark&gt;"))
        assertEquals("<mark></mark>", TextUtils.sanitizeHighlighted("<mark></mark>"))
    }

    @Test
    fun `looksLikeLevelId matches server rule`() {
        assertTrue(TextUtils.looksLikeLevelId("rGSHpFBX"))
        assertTrue(TextUtils.looksLikeLevelId("  rGSHpFBX  "))
        assertTrue(TextUtils.looksLikeLevelId("r1234567"))
        assertFalse(TextUtils.looksLikeLevelId("r123456"))
        assertFalse(TextUtils.looksLikeLevelId("xGSHpFBX"))
        assertFalse(TextUtils.looksLikeLevelId("space magic"))
    }

    @Test
    fun `parses download filename from Location header`() {
        assertEquals(
            "Space Magic (Hard).rdzip",
            TextUtils.parseDownloadFilename(
                "https://c2.rhythm.cafe/rdzips/earlgrey/29/abc.rdzip?filename=Space%20Magic%20%28Hard%29.rdzip",
                "rGSHpFBX",
            ),
        )
        assertEquals(
            "A+B.rdzip",
            TextUtils.parseDownloadFilename("https://c2.rhythm.cafe/x.rdzip?foo=1&filename=A%2BB.rdzip", "r1"),
        )
        assertEquals(
            "fallback.rdzip",
            TextUtils.parseDownloadFilename("https://c2.rhythm.cafe/x.rdzip", "fallback"),
        )
        assertEquals(
            "evil.rdzip",
            TextUtils.parseDownloadFilename("https://c2.rhythm.cafe/x.rdzip?filename=..%2F..%2Fevil.rdzip", "r1"),
        )
        assertEquals(
            "r1.rdzip",
            TextUtils.parseDownloadFilename("https://c2.rhythm.cafe/x.rdzip?filename=..", "r1"),
        )
    }

    @Test
    fun `sanitizes file names`() {
        assertEquals("c.rdzip", TextUtils.sanitizeFilename("a/b\\c.rdzip", "fallback.rdzip"))
        assertEquals("fallback.rdzip", TextUtils.sanitizeFilename("", "fallback.rdzip"))
        assertEquals("fallback.rdzip", TextUtils.sanitizeFilename("..", "fallback.rdzip"))
        assertEquals("fallback.rdzip", TextUtils.sanitizeFilename("  ", "fallback.rdzip"))
        assertEquals("song.rdzip", TextUtils.sanitizeFilename(" song.rdzip ", "fallback.rdzip"))
    }

    @Test
    fun `extracts query params from redirect paths`() {
        assertEquals(
            "admin_abc+x",
            TextUtils.queryParam("/groups/c1/settings/members/?invite_code=admin_abc%2Bx", "invite_code"),
        )
        assertNull(TextUtils.queryParam("/groups/c1/settings/members/", "invite_code"))
        assertNull(TextUtils.queryParam("/groups/c1/?other=1", "invite_code"))
        assertEquals("1", TextUtils.queryParam("/x?other=2&page=1#frag", "page"))
    }

    @Test
    fun `url encoding helpers`() {
        assertEquals("space%20magic", HttpUtil.encode("space magic"))
        assertEquals(
            "https://example.com/a?q=space%20magic&x=a%2Bb",
            HttpUtil.buildUrl("https://example.com/", "/a", listOf("q" to "space magic", "x" to "a+b")),
        )
        assertEquals(
            "https://example.com/a",
            HttpUtil.buildUrl("https://example.com/", "/a"),
        )
        val cookies = HttpUtil.parseSetCookies(
            listOf(
                "sessionid=abc; Path=/; HttpOnly; SameSite=Lax",
                "csrftoken=tok=with=equals; Path=/; Max-Age=31449600",
                "malformed",
            ),
        )
        assertEquals("abc", cookies["sessionid"])
        assertEquals("tok=with=equals", cookies["csrftoken"])
        assertEquals(2, cookies.size)
        assertEquals(
            "sessionid=abc; csrftoken=tok",
            HttpUtil.buildCookieHeader(mapOf("sessionid" to "abc", "csrftoken" to "tok", "empty" to "")),
        )
    }
}
