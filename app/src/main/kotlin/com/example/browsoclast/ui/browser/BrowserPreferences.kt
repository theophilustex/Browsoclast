package com.example.browsoclast.ui.browser

import android.content.Context
import android.content.SharedPreferences
import com.example.browsoclast.browser.PageFont
import com.example.browsoclast.browser.SearchEngine
import org.json.JSONArray
import org.json.JSONObject

data class SavedBrowserSettings(
    val textZoom: Int,
    val allowUiIcons: Boolean,
    val showAltText: Boolean,
    val darkWebPages: Boolean,
    val pageFont: PageFont,
    val searchEngine: SearchEngine,
    val customBlockedDomains: Set<String>,
    val trackerBlockingEnabled: Boolean,
    val stripTrackingParams: Boolean,
    val httpsOnlyMode: Boolean,
    val clearOnExit: Boolean,
    val blockScreenshots: Boolean,
    val javaScriptEnabled: Boolean,
    val jsDisabledHosts: Set<String>,
    val jsEnabledHosts: Set<String>,
    val bookmarks: List<Bookmark>?
)

/**
 * Lightweight SharedPreferences persistence for settings and bookmarks.
 */
class BrowserPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("browsoclast_prefs", Context.MODE_PRIVATE)

    fun load(): SavedBrowserSettings {
        return SavedBrowserSettings(
            textZoom = prefs.getInt(KEY_TEXT_ZOOM, BrowserUiState.DEFAULT_TEXT_ZOOM),
            allowUiIcons = prefs.getBoolean(KEY_ALLOW_UI_ICONS, true),
            showAltText = prefs.getBoolean(KEY_SHOW_ALT_TEXT, false),
            darkWebPages = prefs.getBoolean(KEY_DARK_WEB_PAGES, false),
            pageFont = PageFont.fromName(prefs.getString(KEY_PAGE_FONT, null)),
            searchEngine = SearchEngine.fromName(prefs.getString(KEY_SEARCH_ENGINE, null)),
            customBlockedDomains = prefs.getStringSet(KEY_CUSTOM_BLOCKED_DOMAINS, emptySet())?.toSet() ?: emptySet(),
            trackerBlockingEnabled = prefs.getBoolean(KEY_TRACKER_BLOCKING, true),
            stripTrackingParams = prefs.getBoolean(KEY_STRIP_TRACKING_PARAMS, true),
            httpsOnlyMode = prefs.getBoolean(KEY_HTTPS_ONLY, true),
            clearOnExit = prefs.getBoolean(KEY_CLEAR_ON_EXIT, false),
            blockScreenshots = prefs.getBoolean(KEY_BLOCK_SCREENSHOTS, false),
            javaScriptEnabled = prefs.getBoolean(KEY_JS_ENABLED, true),
            jsDisabledHosts = prefs.getStringSet(KEY_JS_DISABLED_HOSTS, emptySet())?.toSet() ?: emptySet(),
            jsEnabledHosts = prefs.getStringSet(KEY_JS_ENABLED_HOSTS, emptySet())?.toSet() ?: emptySet(),
            bookmarks = loadBookmarks()
        )
    }

    fun saveSettings(state: BrowserUiState) {
        prefs.edit()
            .putInt(KEY_TEXT_ZOOM, state.textZoom)
            .putBoolean(KEY_ALLOW_UI_ICONS, state.allowUiIcons)
            .putBoolean(KEY_SHOW_ALT_TEXT, state.showAltText)
            .putBoolean(KEY_DARK_WEB_PAGES, state.darkWebPages)
            .putString(KEY_PAGE_FONT, state.pageFont.name)
            .putString(KEY_SEARCH_ENGINE, state.searchEngine.name)
            .putStringSet(KEY_CUSTOM_BLOCKED_DOMAINS, state.customBlockedDomains)
            .putBoolean(KEY_TRACKER_BLOCKING, state.trackerBlockingEnabled)
            .putBoolean(KEY_STRIP_TRACKING_PARAMS, state.stripTrackingParams)
            .putBoolean(KEY_HTTPS_ONLY, state.httpsOnlyMode)
            .putBoolean(KEY_CLEAR_ON_EXIT, state.clearOnExit)
            .putBoolean(KEY_BLOCK_SCREENSHOTS, state.blockScreenshots)
            .putBoolean(KEY_JS_ENABLED, state.javaScriptEnabled)
            .putStringSet(KEY_JS_DISABLED_HOSTS, state.jsDisabledHosts)
            .putStringSet(KEY_JS_ENABLED_HOSTS, state.jsEnabledHosts)
            .apply()
    }

    fun saveBookmarks(bookmarks: List<Bookmark>) {
        val array = JSONArray()
        bookmarks.forEach { bm ->
            array.put(
                JSONObject().apply {
                    put("title", bm.title)
                    put("url", bm.url)
                    put("subtitle", bm.subtitle)
                }
            )
        }
        prefs.edit().putString(KEY_BOOKMARKS, array.toString()).apply()
    }

    private fun loadBookmarks(): List<Bookmark>? {
        val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return null
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val url = obj.optString("url", "")
                    if (url.isNotBlank()) {
                        add(
                            Bookmark(
                                title = obj.optString("title", url),
                                url = url,
                                subtitle = obj.optString("subtitle", "")
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val KEY_TEXT_ZOOM = "text_zoom"
        private const val KEY_ALLOW_UI_ICONS = "allow_ui_icons"
        private const val KEY_SHOW_ALT_TEXT = "show_alt_text"
        private const val KEY_DARK_WEB_PAGES = "dark_web_pages"
        private const val KEY_PAGE_FONT = "page_font"
        private const val KEY_SEARCH_ENGINE = "search_engine"
        private const val KEY_CUSTOM_BLOCKED_DOMAINS = "custom_blocked_domains"
        private const val KEY_TRACKER_BLOCKING = "tracker_blocking"
        private const val KEY_STRIP_TRACKING_PARAMS = "strip_tracking_params"
        private const val KEY_HTTPS_ONLY = "https_only"
        private const val KEY_CLEAR_ON_EXIT = "clear_on_exit"
        private const val KEY_BLOCK_SCREENSHOTS = "block_screenshots"
        private const val KEY_JS_ENABLED = "js_enabled"
        private const val KEY_JS_DISABLED_HOSTS = "js_disabled_hosts"
        private const val KEY_JS_ENABLED_HOSTS = "js_enabled_hosts"
        private const val KEY_BOOKMARKS = "bookmarks_json"
    }
}
