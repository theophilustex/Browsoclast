package com.example.browsoclast.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebViewSecurityTest {

    @Test
    fun allowsOnlyHttpAndHttpsNavigationSchemes() {
        assertTrue(WebViewSecurity.isAllowedNavigationScheme("https://en.wikipedia.org"))
        assertTrue(WebViewSecurity.isAllowedNavigationScheme("http://example.com"))
        assertTrue(WebViewSecurity.isAllowedNavigationScheme("  HTTPS://EXAMPLE.COM/page "))

        assertFalse(WebViewSecurity.isAllowedNavigationScheme("file:///etc/passwd"))
        assertFalse(WebViewSecurity.isAllowedNavigationScheme("content://com.example.provider/secret"))
        assertFalse(WebViewSecurity.isAllowedNavigationScheme("intent://scan/#Intent;end"))
        assertFalse(WebViewSecurity.isAllowedNavigationScheme("javascript:alert(1)"))
        assertFalse(WebViewSecurity.isAllowedNavigationScheme("data:text/html,<script>alert(1)</script>"))
        assertFalse(WebViewSecurity.isAllowedNavigationScheme(""))
    }

    @Test
    fun clampsUntrustedJsBridgeCounts() {
        assertEquals(0, WebViewSecurity.clampBridgeCount(-10))
        assertEquals(0, WebViewSecurity.clampBridgeCount(0))
        assertEquals(12, WebViewSecurity.clampBridgeCount(12))
        assertEquals(50, WebViewSecurity.clampBridgeCount(50))
        assertEquals(50, WebViewSecurity.clampBridgeCount(Int.MAX_VALUE))
    }
}
