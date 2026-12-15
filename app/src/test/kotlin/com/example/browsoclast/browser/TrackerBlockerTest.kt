package com.example.browsoclast.browser

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackerBlockerTest {

    @Test
    fun blocksMajorTrackerSubrequests() {
        val trackers = listOf(
            "https://www.google-analytics.com/g/collect?v=2",
            "https://www.googletagmanager.com/gtm.js?id=GTM-123",
            "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js",
            "https://stats.g.doubleclick.net/r/collect",
            "https://connect.facebook.net/en_US/fbevents.js",
            "https://static.hotjar.com/c/hotjar-123.js",
            "https://cdn.taboola.com/libtrc/impl.js",
            "https://bat.bing.com/bat.js"
        )
        trackers.forEach { url ->
            assertTrue("Expected tracker to be blocked: $url", TrackerBlocker.isTrackerRequest(url, isForMainFrame = false))
        }
    }

    @Test
    fun doesNotBlockMainFrameOrLegitimateSubresources() {
        assertFalse(TrackerBlocker.isTrackerRequest("https://www.google-analytics.com/", isForMainFrame = true))
        assertFalse(TrackerBlocker.isTrackerRequest("https://en.wikipedia.org/w/load.php?modules=site", isForMainFrame = false))
        assertFalse(TrackerBlocker.isTrackerRequest("https://news.ycombinator.com/news.css", isForMainFrame = false))
    }
}
