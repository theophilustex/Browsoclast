package com.example.browsoclast.browser

import org.junit.Assert.assertEquals
import org.junit.Test

class UrlHelperTest {

    @Test
    fun preservesExplicitHttpAndHttps() {
        assertEquals("https://en.wikipedia.org/wiki/Iconoclasm", UrlHelper.normalizeInput("https://en.wikipedia.org/wiki/Iconoclasm"))
        assertEquals("http://example.com", UrlHelper.normalizeInput("http://example.com"))
    }

    @Test
    fun addsHttpsToBareDomains() {
        assertEquals("https://example.com", UrlHelper.normalizeInput("example.com"))
        assertEquals("https://news.ycombinator.com/newest", UrlHelper.normalizeInput("news.ycombinator.com/newest"))
    }

    @Test
    fun addsHttpToLocalhostAndIpAddresses() {
        assertEquals("http://localhost:8080/test", UrlHelper.normalizeInput("localhost:8080/test"))
        assertEquals("http://192.168.1.1", UrlHelper.normalizeInput("192.168.1.1"))
    }

    @Test
    fun convertsSearchQueriesToDuckDuckGoHtml() {
        assertEquals(
            "https://html.duckduckgo.com/html/?kp=1&q=byzantine+iconoclasm",
            UrlHelper.normalizeInput("byzantine iconoclasm")
        )
    }

    @Test
    fun extractsCleanDisplayHost() {
        assertEquals("example.com", UrlHelper.displayHost("https://www.example.com/path"))
        assertEquals("New Tab", UrlHelper.displayHost(""))
    }

    @Test
    fun stripsTrackingParametersWhilePreservingFunctionalParams() {
        assertEquals(
            "https://example.com/article?id=42#section-2",
            UrlHelper.stripTrackingParameters(
                "https://example.com/article?utm_source=newsletter&id=42&fbclid=abc123&gclid=xyz#section-2"
            )
        )
        assertEquals(
            "https://youtu.be/dQw4w9WgXcQ",
            UrlHelper.stripTrackingParameters("https://youtu.be/dQw4w9WgXcQ?si=trackerToken")
        )
    }

    @Test
    fun detectsAndUpgradesHttpUrls() {
        assertEquals(true, UrlHelper.isHttpUrl("http://example.com/page"))
        assertEquals(false, UrlHelper.isHttpUrl("https://example.com/page"))
        assertEquals("https://example.com/page", UrlHelper.upgradeToHttps("http://example.com/page"))
    }

    @Test
    fun supportsConfigurableSearchEngines() {
        assertEquals(
            "https://lite.duckduckgo.com/lite/?kp=1&q=minimal+web",
            UrlHelper.normalizeInput("minimal web", searchEngine = SearchEngine.DUCKDUCKGO_LITE)
        )
        assertEquals(
            "https://search.brave.com/search?safesearch=strict&q=minimal+web",
            UrlHelper.normalizeInput("minimal web", searchEngine = SearchEngine.BRAVE)
        )
        assertEquals(
            "https://en.wikipedia.org/w/index.php?search=minimal+web",
            UrlHelper.normalizeInput("minimal web", searchEngine = SearchEngine.WIKIPEDIA)
        )
    }
}
