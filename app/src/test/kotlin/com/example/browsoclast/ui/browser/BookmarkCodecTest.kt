package com.example.browsoclast.ui.browser

import org.junit.Assert.assertEquals
import org.junit.Test

class BookmarkCodecTest {

    @Test
    fun roundTripsBookmarksThroughJson() {
        val original = listOf(
            Bookmark("Wikipedia", "https://en.wikipedia.org", "The \"free\" encyclopedia"),
            Bookmark("Hacker News", "https://news.ycombinator.com", "Tech & links")
        )
        val json = BookmarkCodec.toJson(original)
        val parsed = BookmarkCodec.fromJson(json)

        assertEquals(2, parsed.size)
        assertEquals("Wikipedia", parsed[0].title)
        assertEquals("https://en.wikipedia.org", parsed[0].url)
        assertEquals("The \"free\" encyclopedia", parsed[0].subtitle)
        assertEquals("https://news.ycombinator.com", parsed[1].url)
    }

    @Test
    fun mergesAndDeduplicatesImportedBookmarks() {
        val existing = listOf(
            Bookmark("Wikipedia", "https://en.wikipedia.org", "en.wikipedia.org")
        )
        val imported = listOf(
            Bookmark("Wikipedia Duplicate", "https://en.wikipedia.org", "en.wikipedia.org"),
            Bookmark("Lobsters", "https://lobste.rs", "lobste.rs")
        )
        val merged = BookmarkCodec.mergeBookmarks(existing, imported)
        assertEquals(2, merged.size)
        assertEquals("Wikipedia", merged[0].title)
        assertEquals("Lobsters", merged[1].title)
    }
}
