package com.example.browsoclast.ui.browser

import androidx.lifecycle.ViewModel
import com.example.browsoclast.browser.ContentBlocker
import com.example.browsoclast.browser.PageFont
import com.example.browsoclast.browser.SearchEngine
import com.example.browsoclast.browser.UrlHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val url: String = "",
    val title: String = "New Tab",
    val isPrivate: Boolean = false,
    val isReaderMode: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val blockedImagesCount: Int = 0,
    val blockedTrackersCount: Int = 0
)

data class Bookmark(
    val title: String,
    val url: String,
    val subtitle: String = ""
)

data class BrowserUiState(
    val tabs: List<BrowserTab> = listOf(BrowserTab()),
    val activeTabId: String = "",
    val showAltText: Boolean = false,
    val allowUiIcons: Boolean = true,
    val darkWebPages: Boolean = false,
    val pageFont: PageFont = PageFont.DEFAULT,
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO_HTML,
    val customBlockedDomains: Set<String> = emptySet(),
    val textZoom: Int = DEFAULT_TEXT_ZOOM,
    val trackerBlockingEnabled: Boolean = true,
    val stripTrackingParams: Boolean = true,
    val httpsOnlyMode: Boolean = true,
    val clearOnExit: Boolean = false,
    val blockScreenshots: Boolean = false,
    val javaScriptEnabled: Boolean = true,
    val jsDisabledHosts: Set<String> = emptySet(),
    val jsEnabledHosts: Set<String> = emptySet(),
    val allowedHttpHosts: Set<String> = emptySet(),
    val pendingHttpWarningUrl: String? = null,
    val totalBlockedImages: Int = 0,
    val totalBlockedTrackers: Int = 0,
    val bookmarks: List<Bookmark> = defaultBookmarks(),
    val readingList: List<SavedArticle> = emptyList(),
    val downloads: List<DownloadRecord> = emptyList(),
    val history: List<HistoryEntry> = emptyList()
) {
    val activeTab: BrowserTab
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()

    val isCurrentPageBookmarked: Boolean
        get() {
            val currentUrl = activeTab.url
            return currentUrl.isNotBlank() && bookmarks.any { it.url == currentUrl }
        }

    fun isJavaScriptEnabledForHost(host: String): Boolean {
        val normalized = host.lowercase().trim()
        if (normalized.isEmpty()) return javaScriptEnabled
        if (normalized in jsDisabledHosts) return false
        if (normalized in jsEnabledHosts) return true
        return javaScriptEnabled
    }

    companion object {
        const val MIN_TEXT_ZOOM = 50
        const val MAX_TEXT_ZOOM = 200
        const val DEFAULT_TEXT_ZOOM = 100
        const val TEXT_ZOOM_STEP = 10
    }
}

fun defaultBookmarks(): List<Bookmark> = listOf(
    Bookmark("Wikipedia", "https://en.wikipedia.org", "The free encyclopedia"),
    Bookmark("Hacker News", "https://news.ycombinator.com", "Tech & startup links"),
    Bookmark("NPR Text", "https://text.npr.org", "Lightweight news"),
    Bookmark("CNN Lite", "https://lite.cnn.com", "Text-first headlines"),
    Bookmark("Lobsters", "https://lobste.rs", "Computing-focused links"),
    Bookmark("DuckDuckGo", "https://html.duckduckgo.com/html/", "Private text search")
)

class BrowserViewModel : ViewModel() {

    private val initialTab = BrowserTab()

    private val _uiState = MutableStateFlow(
        BrowserUiState(
            tabs = listOf(initialTab),
            activeTabId = initialTab.id
        )
    )
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    fun applySavedSettings(saved: SavedBrowserSettings) {
        _uiState.update { state ->
            state.copy(
                textZoom = saved.textZoom.coerceIn(BrowserUiState.MIN_TEXT_ZOOM, BrowserUiState.MAX_TEXT_ZOOM),
                allowUiIcons = saved.allowUiIcons,
                showAltText = saved.showAltText,
                darkWebPages = saved.darkWebPages,
                pageFont = saved.pageFont,
                searchEngine = saved.searchEngine,
                customBlockedDomains = saved.customBlockedDomains,
                trackerBlockingEnabled = saved.trackerBlockingEnabled,
                stripTrackingParams = saved.stripTrackingParams,
                httpsOnlyMode = saved.httpsOnlyMode,
                clearOnExit = saved.clearOnExit,
                blockScreenshots = saved.blockScreenshots,
                javaScriptEnabled = saved.javaScriptEnabled,
                jsDisabledHosts = saved.jsDisabledHosts,
                jsEnabledHosts = saved.jsEnabledHosts,
                bookmarks = saved.bookmarks ?: state.bookmarks
            )
        }
    }

    fun navigateActiveTab(rawInput: String): String {
        val current = _uiState.value
        if (ContentBlocker.isBlockedInput(rawInput, current.customBlockedDomains)) return ""
        val targetUrl = UrlHelper.normalizeInput(
            rawInput = rawInput,
            stripTrackingParams = current.stripTrackingParams,
            searchEngine = current.searchEngine
        )
        if (targetUrl.isEmpty() || ContentBlocker.isBlockedUrl(targetUrl, current.customBlockedDomains)) return ""
        val tabId = _uiState.value.activeTab.id
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) {
                        tab.copy(
                            url = targetUrl,
                            title = UrlHelper.displayHost(targetUrl),
                            isReaderMode = false,
                            isLoading = true,
                            progress = 10,
                            blockedImagesCount = 0,
                            blockedTrackersCount = 0
                        )
                    } else {
                        tab
                    }
                }
            )
        }
        return targetUrl
    }

    fun openUrlInNewTab(rawUrl: String, isPrivate: Boolean = false): String {
        val current = _uiState.value
        val targetUrl = UrlHelper.normalizeInput(
            rawInput = rawUrl,
            stripTrackingParams = current.stripTrackingParams,
            searchEngine = current.searchEngine
        )
        val defaultTitle = if (isPrivate) "Private Tab" else "New Tab"
        val newTab = BrowserTab(
            url = targetUrl,
            title = if (targetUrl.isBlank()) defaultTitle else UrlHelper.displayHost(targetUrl),
            isPrivate = isPrivate,
            isLoading = targetUrl.isNotBlank()
        )
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs + newTab,
                activeTabId = newTab.id
            )
        }
        return newTab.id
    }

    fun newTab(): String = openUrlInNewTab("", isPrivate = false)

    fun newPrivateTab(): String = openUrlInNewTab("", isPrivate = true)

    fun selectTab(tabId: String) {
        _uiState.update { state ->
            if (state.tabs.any { it.id == tabId }) {
                state.copy(activeTabId = tabId)
            } else {
                state
            }
        }
    }

    fun selectNextTab(): Boolean {
        var switched = false
        _uiState.update { state ->
            if (state.tabs.size <= 1) return@update state
            val idx = state.tabs.indexOfFirst { it.id == state.activeTabId }.coerceAtLeast(0)
            val nextIdx = (idx + 1) % state.tabs.size
            switched = nextIdx != idx
            state.copy(activeTabId = state.tabs[nextIdx].id)
        }
        return switched
    }

    fun selectPreviousTab(): Boolean {
        var switched = false
        _uiState.update { state ->
            if (state.tabs.size <= 1) return@update state
            val idx = state.tabs.indexOfFirst { it.id == state.activeTabId }.coerceAtLeast(0)
            val prevIdx = (idx - 1 + state.tabs.size) % state.tabs.size
            switched = prevIdx != idx
            state.copy(activeTabId = state.tabs[prevIdx].id)
        }
        return switched
    }

    fun closeTab(tabId: String) {
        _uiState.update { state ->
            val remaining = state.tabs.filterNot { it.id == tabId }
            if (remaining.isEmpty()) {
                val fresh = BrowserTab()
                state.copy(tabs = listOf(fresh), activeTabId = fresh.id)
            } else {
                val nextActive = if (state.activeTabId == tabId) remaining.last().id else state.activeTabId
                state.copy(tabs = remaining, activeTabId = nextActive)
            }
        }
    }

    fun burnAllTabs() {
        val fresh = BrowserTab()
        _uiState.update { state ->
            state.copy(
                tabs = listOf(fresh),
                activeTabId = fresh.id,
                allowedHttpHosts = emptySet(),
                pendingHttpWarningUrl = null,
                totalBlockedImages = 0,
                totalBlockedTrackers = 0,
                history = emptyList()
            )
        }
    }

    fun goHomeActiveTab() {
        val tabId = _uiState.value.activeTab.id
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) {
                        tab.copy(
                            url = "",
                            title = if (tab.isPrivate) "Private Tab" else "New Tab",
                            isReaderMode = false,
                            isLoading = false,
                            progress = 0,
                            canGoBack = false,
                            canGoForward = false,
                            blockedImagesCount = 0,
                            blockedTrackersCount = 0
                        )
                    } else {
                        tab
                    }
                }
            )
        }
    }

    fun onPageStarted(tabId: String, url: String) {
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) {
                        tab.copy(
                            url = url,
                            isReaderMode = false,
                            isLoading = true,
                            progress = 15,
                            blockedImagesCount = 0,
                            blockedTrackersCount = 0
                        )
                    } else {
                        tab
                    }
                }
            )
        }
    }

    fun onPageFinished(
        tabId: String,
        url: String,
        title: String?,
        canGoBack: Boolean,
        canGoForward: Boolean
    ) {
        _uiState.update { state ->
            val targetTab = state.tabs.firstOrNull { it.id == tabId }
            val resolvedTitle = title?.takeIf { it.isNotBlank() } ?: UrlHelper.displayHost(url)
            val updatedTabs = state.tabs.map { tab ->
                if (tab.id == tabId) {
                    tab.copy(
                        url = url,
                        title = resolvedTitle,
                        isLoading = false,
                        progress = 100,
                        canGoBack = canGoBack,
                        canGoForward = canGoForward
                    )
                } else {
                    tab
                }
            }

            val shouldRecordHistory = targetTab != null &&
                !targetTab.isPrivate &&
                url.isNotBlank() &&
                (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) &&
                !ContentBlocker.isBlockedUrl(url, state.customBlockedDomains)

            val updatedHistory = if (shouldRecordHistory) {
                val entry = HistoryEntry(
                    title = resolvedTitle,
                    url = url
                )
                val deduped = state.history.filterNot { it.url == url }
                (listOf(entry) + deduped).take(HistoryStore.MAX_HISTORY_ENTRIES)
            } else {
                state.history
            }

            state.copy(
                tabs = updatedTabs,
                history = updatedHistory
            )
        }
    }

    fun onProgressChanged(tabId: String, progress: Int) {
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) {
                        tab.copy(
                            progress = progress,
                            isLoading = progress in 1..99
                        )
                    } else {
                        tab
                    }
                }
            )
        }
    }

    fun onTitleChanged(tabId: String, title: String) {
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) tab.copy(title = title) else tab
                }
            )
        }
    }

    fun onImagesBlocked(tabId: String, count: Int) {
        if (count <= 0) return
        _uiState.update { state ->
            state.copy(
                totalBlockedImages = state.totalBlockedImages + count,
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) {
                        tab.copy(blockedImagesCount = tab.blockedImagesCount + count)
                    } else {
                        tab
                    }
                }
            )
        }
    }

    fun onTrackersBlocked(tabId: String, count: Int) {
        if (count <= 0) return
        _uiState.update { state ->
            state.copy(
                totalBlockedTrackers = state.totalBlockedTrackers + count,
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) {
                        tab.copy(blockedTrackersCount = tab.blockedTrackersCount + count)
                    } else {
                        tab
                    }
                }
            )
        }
    }

    fun requestHttpWarning(url: String) {
        _uiState.update { it.copy(pendingHttpWarningUrl = url) }
    }

    fun dismissHttpWarning() {
        _uiState.update { it.copy(pendingHttpWarningUrl = null) }
    }

    fun allowHttpHost(host: String) {
        val normalized = host.lowercase().trim()
        if (normalized.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                allowedHttpHosts = state.allowedHttpHosts + normalized,
                pendingHttpWarningUrl = null
            )
        }
    }

    fun toggleShowAltText() {
        _uiState.update { it.copy(showAltText = !it.showAltText) }
    }

    fun toggleAllowUiIcons() {
        _uiState.update { it.copy(allowUiIcons = !it.allowUiIcons) }
    }

    fun setAllowUiIcons(enabled: Boolean) {
        _uiState.update { it.copy(allowUiIcons = enabled) }
    }

    fun setDarkWebPages(enabled: Boolean) {
        _uiState.update { it.copy(darkWebPages = enabled) }
    }

    fun setSearchEngine(engine: SearchEngine) {
        _uiState.update { it.copy(searchEngine = engine) }
    }

    fun setPageFont(font: PageFont) {
        _uiState.update { it.copy(pageFont = font) }
    }

    fun setActiveTabReaderMode(enabled: Boolean) {
        val tabId = _uiState.value.activeTab.id
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) tab.copy(isReaderMode = enabled) else tab
                }
            )
        }
    }

    fun addCustomBlockedDomain(raw: String): String {
        val normalized = ContentBlocker.normalizeCustomDomain(raw)
        if (normalized.isEmpty() || !normalized.contains('.')) return ""
        _uiState.update { state ->
            state.copy(customBlockedDomains = state.customBlockedDomains + normalized)
        }
        return normalized
    }

    fun removeCustomBlockedDomain(domain: String) {
        _uiState.update { state ->
            state.copy(customBlockedDomains = state.customBlockedDomains - domain)
        }
    }

    fun setReadingList(articles: List<SavedArticle>) {
        _uiState.update { it.copy(readingList = articles) }
    }

    fun saveArticleToReadingList(title: String, url: String, textContent: String): Boolean {
        val cleanText = textContent.trim()
        if (cleanText.isEmpty()) return false
        val cleanTitle = title.trim().ifBlank { UrlHelper.displayHost(url) }
        val article = SavedArticle(
            title = cleanTitle,
            url = url,
            textContent = cleanText
        )
        _uiState.update { state ->
            val deduped = state.readingList.filterNot { it.url == url && url.isNotBlank() }
            state.copy(readingList = listOf(article) + deduped)
        }
        return true
    }

    fun removeFromReadingList(articleId: String) {
        _uiState.update { state ->
            state.copy(readingList = state.readingList.filterNot { it.id == articleId })
        }
    }

    fun importBookmarks(imported: List<Bookmark>): Int {
        var addedCount = 0
        _uiState.update { state ->
            val merged = BookmarkCodec.mergeBookmarks(state.bookmarks, imported)
            addedCount = merged.size - state.bookmarks.size
            state.copy(bookmarks = merged)
        }
        return addedCount
    }

    fun setDownloads(records: List<DownloadRecord>) {
        _uiState.update { it.copy(downloads = records) }
    }

    fun addDownloadRecord(record: DownloadRecord) {
        _uiState.update { state ->
            state.copy(downloads = listOf(record) + state.downloads.filterNot { it.downloadId == record.downloadId })
        }
    }

    fun removeDownloadRecord(downloadId: Long) {
        _uiState.update { state ->
            state.copy(downloads = state.downloads.filterNot { it.downloadId == downloadId })
        }
    }

    fun clearDownloadRecords() {
        _uiState.update { it.copy(downloads = emptyList()) }
    }

    fun setHistory(entries: List<HistoryEntry>) {
        _uiState.update { it.copy(history = entries.take(HistoryStore.MAX_HISTORY_ENTRIES)) }
    }

    fun removeHistoryEntry(entryId: String) {
        _uiState.update { state ->
            state.copy(history = state.history.filterNot { it.id == entryId })
        }
    }

    fun clearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
    }

    fun setTrackerBlocking(enabled: Boolean) {
        _uiState.update { it.copy(trackerBlockingEnabled = enabled) }
    }

    fun setStripTrackingParams(enabled: Boolean) {
        _uiState.update { it.copy(stripTrackingParams = enabled) }
    }

    fun setHttpsOnlyMode(enabled: Boolean) {
        _uiState.update { it.copy(httpsOnlyMode = enabled) }
    }

    fun setClearOnExit(enabled: Boolean) {
        _uiState.update { it.copy(clearOnExit = enabled) }
    }

    fun setBlockScreenshots(enabled: Boolean) {
        _uiState.update { it.copy(blockScreenshots = enabled) }
    }

    fun setJavaScriptEnabled(enabled: Boolean) {
        _uiState.update { it.copy(javaScriptEnabled = enabled) }
    }

    fun toggleJavaScriptForHost(host: String) {
        val normalized = host.lowercase().trim()
        if (normalized.isEmpty()) return
        _uiState.update { state ->
            val currentlyEnabled = state.isJavaScriptEnabledForHost(normalized)
            if (currentlyEnabled) {
                state.copy(
                    jsDisabledHosts = state.jsDisabledHosts + normalized,
                    jsEnabledHosts = state.jsEnabledHosts - normalized
                )
            } else {
                state.copy(
                    jsDisabledHosts = state.jsDisabledHosts - normalized,
                    jsEnabledHosts = state.jsEnabledHosts + normalized
                )
            }
        }
    }

    fun setTextZoom(zoom: Int) {
        val clamped = zoom.coerceIn(BrowserUiState.MIN_TEXT_ZOOM, BrowserUiState.MAX_TEXT_ZOOM)
        _uiState.update { it.copy(textZoom = clamped) }
    }

    fun increaseTextZoom() {
        _uiState.update { state ->
            state.copy(
                textZoom = (state.textZoom + BrowserUiState.TEXT_ZOOM_STEP)
                    .coerceAtMost(BrowserUiState.MAX_TEXT_ZOOM)
            )
        }
    }

    fun decreaseTextZoom() {
        _uiState.update { state ->
            state.copy(
                textZoom = (state.textZoom - BrowserUiState.TEXT_ZOOM_STEP)
                    .coerceAtLeast(BrowserUiState.MIN_TEXT_ZOOM)
            )
        }
    }

    fun resetTextZoom() {
        _uiState.update { it.copy(textZoom = BrowserUiState.DEFAULT_TEXT_ZOOM) }
    }

    fun toggleBookmarkCurrentPage() {
        _uiState.update { state ->
            val current = state.activeTab
            if (current.url.isBlank()) return@update state
            val exists = state.bookmarks.any { it.url == current.url }
            val updated = if (exists) {
                state.bookmarks.filterNot { it.url == current.url }
            } else {
                listOf(
                    Bookmark(
                        title = current.title.ifBlank { UrlHelper.displayHost(current.url) },
                        url = current.url,
                        subtitle = UrlHelper.displayHost(current.url)
                    )
                ) + state.bookmarks
            }
            state.copy(bookmarks = updated)
        }
    }

    fun removeBookmark(url: String) {
        _uiState.update { state ->
            state.copy(bookmarks = state.bookmarks.filterNot { it.url == url })
        }
    }
}
