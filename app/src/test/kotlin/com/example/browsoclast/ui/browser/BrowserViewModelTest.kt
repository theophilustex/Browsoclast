package com.example.browsoclast.ui.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserViewModelTest {

    @Test
    fun managesTabsAndActiveSelection() {
        val vm = BrowserViewModel()
        assertEquals(1, vm.uiState.value.tabs.size)

        val secondTabId = vm.openUrlInNewTab("example.com")
        assertEquals(2, vm.uiState.value.tabs.size)
        assertEquals(secondTabId, vm.uiState.value.activeTabId)
        assertEquals("https://example.com", vm.uiState.value.activeTab.url)

        vm.closeTab(secondTabId)
        assertEquals(1, vm.uiState.value.tabs.size)
        assertEquals("", vm.uiState.value.activeTab.url)
    }

    @Test
    fun tracksBlockedImagesPerTabAndAcrossSession() {
        val vm = BrowserViewModel()
        val tabId = vm.uiState.value.activeTabId

        vm.onImagesBlocked(tabId, 3)
        vm.onImagesBlocked(tabId, 2)
        assertEquals(5, vm.uiState.value.activeTab.blockedImagesCount)
        assertEquals(5, vm.uiState.value.totalBlockedImages)

        // Starting a new page resets per-tab count while preserving session total
        vm.onPageStarted(tabId, "https://text.npr.org")
        assertEquals(0, vm.uiState.value.activeTab.blockedImagesCount)
        assertEquals(5, vm.uiState.value.totalBlockedImages)
    }

    @Test
    fun togglesBookmarksForActivePage() {
        val vm = BrowserViewModel()
        vm.navigateActiveTab("https://example.org/docs")
        assertFalse(vm.uiState.value.isCurrentPageBookmarked)

        vm.toggleBookmarkCurrentPage()
        assertTrue(vm.uiState.value.isCurrentPageBookmarked)

        vm.toggleBookmarkCurrentPage()
        assertFalse(vm.uiState.value.isCurrentPageBookmarked)
    }

    @Test
    fun createsAndNavigatesPrivateTabs() {
        val vm = BrowserViewModel()
        assertFalse(vm.uiState.value.activeTab.isPrivate)

        val privateId = vm.newPrivateTab()
        assertEquals(privateId, vm.uiState.value.activeTabId)
        assertTrue(vm.uiState.value.activeTab.isPrivate)
        assertEquals("Private Tab", vm.uiState.value.activeTab.title)

        vm.navigateActiveTab("example.com")
        assertTrue(vm.uiState.value.activeTab.isPrivate)
        assertEquals("https://example.com", vm.uiState.value.activeTab.url)

        vm.goHomeActiveTab()
        assertTrue(vm.uiState.value.activeTab.isPrivate)
        assertEquals("Private Tab", vm.uiState.value.activeTab.title)
        assertEquals("", vm.uiState.value.activeTab.url)
    }

    @Test
    fun adjustsAndClampsTextZoom() {
        val vm = BrowserViewModel()
        assertEquals(100, vm.uiState.value.textZoom)

        vm.decreaseTextZoom()
        assertEquals(90, vm.uiState.value.textZoom)

        vm.increaseTextZoom()
        vm.increaseTextZoom()
        assertEquals(110, vm.uiState.value.textZoom)

        vm.setTextZoom(20)
        assertEquals(BrowserUiState.MIN_TEXT_ZOOM, vm.uiState.value.textZoom)

        vm.setTextZoom(999)
        assertEquals(BrowserUiState.MAX_TEXT_ZOOM, vm.uiState.value.textZoom)

        vm.resetTextZoom()
        assertEquals(BrowserUiState.DEFAULT_TEXT_ZOOM, vm.uiState.value.textZoom)
    }

    @Test
    fun blocksAdultNavigationInViewModel() {
        val vm = BrowserViewModel()
        val result = vm.navigateActiveTab("pornhub.com")
        assertEquals("", result)
        assertEquals("", vm.uiState.value.activeTab.url)
    }

    @Test
    fun togglesAllowUiIcons() {
        val vm = BrowserViewModel()
        assertTrue(vm.uiState.value.allowUiIcons)

        vm.toggleAllowUiIcons()
        assertFalse(vm.uiState.value.allowUiIcons)

        vm.setAllowUiIcons(true)
        assertTrue(vm.uiState.value.allowUiIcons)
    }

    @Test
    fun managesGlobalAndPerSiteJavaScriptOverrides() {
        val vm = BrowserViewModel()
        assertTrue(vm.uiState.value.isJavaScriptEnabledForHost("example.com"))

        // Disable JS for one site while global JS is ON
        vm.toggleJavaScriptForHost("example.com")
        assertFalse(vm.uiState.value.isJavaScriptEnabledForHost("example.com"))
        assertTrue(vm.uiState.value.isJavaScriptEnabledForHost("other.org"))

        // Turn global JS OFF, then enable JS for other.org specifically
        vm.setJavaScriptEnabled(false)
        assertFalse(vm.uiState.value.isJavaScriptEnabledForHost("other.org"))
        vm.toggleJavaScriptForHost("other.org")
        assertTrue(vm.uiState.value.isJavaScriptEnabledForHost("other.org"))
    }

    @Test
    fun managesHttpWarningAndBurnAllTabs() {
        val vm = BrowserViewModel()
        vm.openUrlInNewTab("https://example.com")
        vm.onTrackersBlocked(vm.uiState.value.activeTabId, 4)
        vm.requestHttpWarning("http://insecure.example.com")
        assertEquals("http://insecure.example.com", vm.uiState.value.pendingHttpWarningUrl)

        vm.allowHttpHost("insecure.example.com")
        assertEquals(null, vm.uiState.value.pendingHttpWarningUrl)
        assertTrue("insecure.example.com" in vm.uiState.value.allowedHttpHosts)

        vm.burnAllTabs()
        assertEquals(1, vm.uiState.value.tabs.size)
        assertEquals("", vm.uiState.value.activeTab.url)
        assertEquals(0, vm.uiState.value.totalBlockedTrackers)
        assertTrue(vm.uiState.value.allowedHttpHosts.isEmpty())
    }

    @Test
    fun updatesDarkWebPagesAndSearchEngine() {
        val vm = BrowserViewModel()
        assertFalse(vm.uiState.value.darkWebPages)

        vm.setDarkWebPages(true)
        assertTrue(vm.uiState.value.darkWebPages)

        vm.setSearchEngine(com.example.browsoclast.browser.SearchEngine.BRAVE)
        val url = vm.navigateActiveTab("privacy browser")
        assertEquals("https://search.brave.com/search?safesearch=strict&q=privacy+browser", url)
    }

    @Test
    fun managesCustomBlocklistFontAndReadingList() {
        val vm = BrowserViewModel()
        assertEquals("reddit.com", vm.addCustomBlockedDomain("https://www.reddit.com/r/all"))
        assertEquals("", vm.navigateActiveTab("https://old.reddit.com"))
        vm.removeCustomBlockedDomain("reddit.com")
        assertEquals("https://old.reddit.com", vm.navigateActiveTab("https://old.reddit.com"))

        vm.setPageFont(com.example.browsoclast.browser.PageFont.SERIF)
        assertEquals(com.example.browsoclast.browser.PageFont.SERIF, vm.uiState.value.pageFont)

        assertTrue(vm.saveArticleToReadingList("Test Article", "https://example.com/a", "Offline text body"))
        assertEquals(1, vm.uiState.value.readingList.size)
        val id = vm.uiState.value.readingList.first().id
        vm.removeFromReadingList(id)
        assertTrue(vm.uiState.value.readingList.isEmpty())
    }

    @Test
    fun managesDownloadRecordsAndFormatting() {
        val vm = BrowserViewModel()
        val rec = DownloadRecord(
            downloadId = 42L,
            fileName = "report.pdf",
            url = "https://example.com/report.pdf",
            mimeType = "application/pdf"
        )
        vm.addDownloadRecord(rec)
        assertEquals(1, vm.uiState.value.downloads.size)
        assertEquals("report.pdf", vm.uiState.value.downloads.first().fileName)

        vm.removeDownloadRecord(42L)
        assertTrue(vm.uiState.value.downloads.isEmpty())

        assertEquals("my_file.pdf", BrowserDownloadManager.sanitizeFileName("my/file.pdf"))
        assertEquals("download.bin", BrowserDownloadManager.sanitizeFileName("   "))
        assertEquals("512 B", BrowserDownloadManager.formatBytes(512L))
        assertEquals("1.5 KB", BrowserDownloadManager.formatBytes(1536L))
    }

    @Test
    fun recordsNormalHistoryExcludesPrivateTabsAndClearsOnBurn() {
        val vm = BrowserViewModel()
        val normalTabId = vm.uiState.value.activeTabId

        vm.onPageFinished(normalTabId, "https://en.wikipedia.org/wiki/Iconoclasm", "Iconoclasm", false, false)
        vm.onPageFinished(normalTabId, "https://news.ycombinator.com", "Hacker News", true, false)
        // Revisit deduplicates and moves to top
        vm.onPageFinished(normalTabId, "https://en.wikipedia.org/wiki/Iconoclasm", "Iconoclasm - Wikipedia", true, false)

        assertEquals(2, vm.uiState.value.history.size)
        assertEquals("Iconoclasm - Wikipedia", vm.uiState.value.history.first().title)

        // Private tab visits must never be recorded
        val privateTabId = vm.newPrivateTab()
        vm.onPageFinished(privateTabId, "https://text.npr.org", "NPR Text", false, false)
        assertEquals(2, vm.uiState.value.history.size)

        // Removing single entry works
        val firstId = vm.uiState.value.history.first().id
        vm.removeHistoryEntry(firstId)
        assertEquals(1, vm.uiState.value.history.size)

        // Burn wipes history too
        vm.burnAllTabs()
        assertTrue(vm.uiState.value.history.isEmpty())

        val now = 1_700_000_000_000L
        assertEquals("Just now", HistoryStore.formatRelativeTime(now - 10_000L, now))
        assertEquals("5m ago", HistoryStore.formatRelativeTime(now - 300_000L, now))
        assertEquals("2h ago", HistoryStore.formatRelativeTime(now - 7_200_000L, now))
        assertEquals("Yesterday", HistoryStore.formatRelativeTime(now - 90_000_000L, now))
    }

    @Test
    fun cyclesTabsWithSwipeHelpers() {
        val vm = BrowserViewModel()
        val firstId = vm.uiState.value.activeTabId
        assertFalse(vm.selectNextTab())
        assertFalse(vm.selectPreviousTab())

        val secondId = vm.newTab()
        val thirdId = vm.newTab()
        assertEquals(thirdId, vm.uiState.value.activeTabId)

        assertTrue(vm.selectNextTab())
        assertEquals(firstId, vm.uiState.value.activeTabId)

        assertTrue(vm.selectNextTab())
        assertEquals(secondId, vm.uiState.value.activeTabId)

        assertTrue(vm.selectPreviousTab())
        assertEquals(firstId, vm.uiState.value.activeTabId)

        assertTrue(vm.selectPreviousTab())
        assertEquals(thirdId, vm.uiState.value.activeTabId)
    }
}
