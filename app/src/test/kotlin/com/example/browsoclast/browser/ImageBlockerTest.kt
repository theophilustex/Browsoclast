package com.example.browsoclast.browser

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageBlockerTest {

    @Test
    fun blocksCommonRasterAndVectorImageExtensions() {
        val urls = listOf(
            "https://example.com/photo.png",
            "https://example.com/photo.JPG",
            "https://example.com/photo.jpeg?w=800&q=80",
            "https://cdn.example.com/banner.webp#top",
            "https://cdn.example.com/hero.avif",
            "https://cdn.example.com/anim.gif",
            "https://cdn.example.com/logo.svg",
            "https://cdn.example.com/favicon.ico",
            "https://cdn.example.com/raw.bmp",
            "https://cdn.example.com/photo.heic"
        )
        urls.forEach { url ->
            assertTrue("Expected image URL to be blocked: $url", ImageBlocker.isImageRequest(url, isForMainFrame = false))
        }
    }

    @Test
    fun blocksDirectImageNavigationInMainFrame() {
        assertTrue(ImageBlocker.isImageRequest("https://example.com/cat.png", isForMainFrame = true))
        assertTrue(ImageBlocker.isImageRequest("https://example.com/cat.jpeg?size=large", isForMainFrame = true))
        assertTrue(ImageBlocker.isImageRequest("data:image/png;base64,iVBORw0KGgo=", isForMainFrame = true))
    }

    @Test
    fun allowsWikipediaFileArticleInMainFrame() {
        assertFalse(
            ImageBlocker.isImageRequest(
                "https://en.wikipedia.org/wiki/File:Example.png",
                isForMainFrame = true
            )
        )
    }

    @Test
    fun blocksBySecFetchDestAndAcceptHeaders() {
        assertTrue(
            ImageBlocker.isImageRequest(
                url = "https://cdn.example.com/media/12345",
                isForMainFrame = false,
                requestHeaders = mapOf("Sec-Fetch-Dest" to "image")
            )
        )
        assertTrue(
            ImageBlocker.isImageRequest(
                url = "https://cdn.example.com/media/12345",
                isForMainFrame = false,
                requestHeaders = mapOf("Accept" to "image/avif,image/webp,image/apng,*/*;q=0.8")
            )
        )
    }

    @Test
    fun allowsHtmlCssAndJavascriptResources() {
        assertFalse(
            ImageBlocker.isImageRequest(
                url = "https://example.com/article",
                isForMainFrame = true,
                requestHeaders = mapOf("Accept" to "text/html,application/xhtml+xml")
            )
        )
        assertFalse(
            ImageBlocker.isImageRequest(
                url = "https://example.com/app.js",
                isForMainFrame = false,
                requestHeaders = mapOf("Sec-Fetch-Dest" to "script", "Accept" to "*/*")
            )
        )
        assertFalse(
            ImageBlocker.isImageRequest(
                url = "https://example.com/styles.css",
                isForMainFrame = false,
                requestHeaders = mapOf("Sec-Fetch-Dest" to "style", "Accept" to "text/css,*/*;q=0.1")
            )
        )
        assertFalse(
            ImageBlocker.isImageRequest(
                url = "https://example.com/api/feed.json?thumb=photo.png",
                isForMainFrame = false,
                requestHeaders = mapOf("Accept" to "application/json")
            )
        )
    }

    @Test
    fun blocksDataImageUris() {
        assertTrue(ImageBlocker.isImageRequest("data:image/svg+xml;utf8,<svg></svg>", isForMainFrame = false))
        assertTrue(ImageBlocker.isImageRequest("data:image/webp;base64,UklGRh4AAABXRUJQ", isForMainFrame = false))
    }

    @Test
    fun iconoclastScriptContainsCssAndFlags() {
        val scriptOff = ImageBlocker.buildIconoclastScript(showAltText = false, allowUiIcons = false)
        assertTrue(scriptOff.contains("window.__browsoclastShowAlt = false;"))
        assertTrue(scriptOff.contains("window.__browsoclastAllowUiIcons = false;"))
        assertTrue(scriptOff.contains("background-image: none !important"))

        val scriptOn = ImageBlocker.buildIconoclastScript(
            showAltText = true,
            allowUiIcons = true,
            forceDarkPages = true,
            pageFont = PageFont.SERIF
        )
        assertTrue(scriptOn.contains("window.__browsoclastShowAlt = true;"))
        assertTrue(scriptOn.contains("window.__browsoclastAllowUiIcons = true;"))
        assertTrue(scriptOn.contains("window.__browsoclastForceDark = true;"))
        assertTrue(scriptOn.contains("color-scheme: dark !important"))
        assertTrue(scriptOn.contains("Georgia, 'Noto Serif'"))
        assertTrue(scriptOn.contains("isSafeUiIconSvg"))
        assertTrue(scriptOn.contains("addSemanticFallbackIfIconOnlyButton"))
        assertTrue(scriptOn.contains("max-width: 28px !important"))

        val readerScript = ImageBlocker.buildReaderModeScript(forceDarkPages = true, pageFont = PageFont.MONOSPACE)
        assertTrue(readerScript.contains("READER MODE"))
        assertTrue(readerScript.contains("ui-monospace"))
    }
}
