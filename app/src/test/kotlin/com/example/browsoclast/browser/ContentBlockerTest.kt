package com.example.browsoclast.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentBlockerTest {

    @Test
    fun blocksMajorAdultDomainsAndSubdomains() {
        val blocked = listOf(
            "https://pornhub.com",
            "https://www.pornhub.com/view_video.php?viewkey=123",
            "https://m.xvideos.com/video123",
            "https://xnxx.com",
            "https://xhamster.com/videos/test",
            "https://chaturbate.com",
            "https://onlyfans.com/user",
            "https://rule34.xxx",
            "https://nhentai.net/g/1",
            "https://example.porn/home",
            "https://video.example.xxx/watch",
            "https://free-porn-mirror.example.org"
        )
        blocked.forEach { url ->
            assertTrue("Expected adult URL to be blocked: $url", ContentBlocker.isBlockedUrl(url))
        }
    }

    @Test
    fun blocksExplicitAddressBarInputsAndQueries() {
        assertTrue(ContentBlocker.isBlockedInput("pornhub.com"))
        assertTrue(ContentBlocker.isBlockedInput("xvideos.com/best"))
        assertTrue(ContentBlocker.isBlockedInput("free porn videos"))
        assertTrue(ContentBlocker.isBlockedInput("hentai"))
    }

    @Test
    fun allowsNormalAndTrickyLegitimateDomains() {
        val allowed = listOf(
            "https://en.wikipedia.org/wiki/Iconoclasm",
            "https://news.ycombinator.com",
            "https://text.npr.org",
            "https://www.essex.ac.uk",
            "https://www.arsenal.com",
            "https://www.sussex.ac.uk",
            "https://developer.android.com/guide/webapps/webview"
        )
        allowed.forEach { url ->
            assertFalse("Expected legitimate URL to be allowed: $url", ContentBlocker.isBlockedUrl(url))
            assertFalse("Expected legitimate input to be allowed: $url", ContentBlocker.isBlockedInput(url))
        }
    }

    @Test
    fun blocksCustomDomainsAndSubdomains() {
        val custom = setOf("reddit.com", "x.com")
        assertTrue(ContentBlocker.isBlockedUrl("https://reddit.com/r/android", custom))
        assertTrue(ContentBlocker.isBlockedUrl("https://old.reddit.com/r/programming", custom))
        assertTrue(ContentBlocker.isBlockedInput("www.x.com/home", custom))
        assertFalse(ContentBlocker.isBlockedUrl("https://en.wikipedia.org", custom))
        assertEquals("reddit.com", ContentBlocker.normalizeCustomDomain("https://www.reddit.com/r/all"))
    }
}
