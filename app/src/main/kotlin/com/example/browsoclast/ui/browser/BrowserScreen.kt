package com.example.browsoclast.ui.browser

import android.app.Activity
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebStorage
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.browsoclast.R
import com.example.browsoclast.browser.BrowsoclastWebViewFactory
import com.example.browsoclast.browser.ContentBlocker
import com.example.browsoclast.browser.ImageBlocker
import com.example.browsoclast.browser.PageCallbacks
import com.example.browsoclast.browser.PageFont
import com.example.browsoclast.browser.SearchEngine
import com.example.browsoclast.browser.UpdateCheckResult
import com.example.browsoclast.browser.UpdateChecker
import com.example.browsoclast.browser.UrlHelper
import com.example.browsoclast.browser.WebViewSecurity
import com.example.browsoclast.ui.theme.ObsidianBg
import com.example.browsoclast.ui.theme.PrivateAccent
import com.example.browsoclast.ui.theme.PrivateMuted
import com.example.browsoclast.ui.theme.PrivateOnSurface
import com.example.browsoclast.ui.theme.PrivateSurface
import com.example.browsoclast.ui.theme.PrivateSurfaceVariant
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONTokener

private data class PendingDownloadRequest(
    val url: String,
    val fileName: String,
    val userAgent: String?,
    val contentDisposition: String?,
    val mimeType: String?,
    val isPrivate: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val activeTab = uiState.activeTab
    val isPrivate = activeTab.isPrivate
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val webViewPool = remember { mutableMapOf<String, WebView>() }
    val preferences = remember(context) { BrowserPreferences(context) }
    val readingListStore = remember(context) { ReadingListStore(context) }
    val downloadManager = remember(context) { BrowserDownloadManager(context) }
    val historyStore = remember(context) { HistoryStore(context) }
    var prefsLoaded by remember { mutableStateOf(false) }

    var addressField by remember(activeTab.id) { mutableStateOf(TextFieldValue(activeTab.url)) }
    var isAddressFocused by remember { mutableStateOf(false) }
    var pendingSelectAll by remember { mutableStateOf(false) }
    var showTabsSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showReadingListSheet by remember { mutableStateOf(false) }
    var showDownloadsSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var historyFilter by remember { mutableStateOf("") }
    var downloadStatuses by remember { mutableStateOf<List<DownloadItemStatus>>(emptyList()) }
    var openedOfflineArticle by remember { mutableStateOf<SavedArticle?>(null) }
    var customDomainInput by remember { mutableStateOf("") }
    var showShieldDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var longPressedLinkUrl by remember { mutableStateOf<String?>(null) }
    var pendingDownload by remember { mutableStateOf<PendingDownloadRequest?>(null) }

    // Manual Check for Updates state (zero background requests)
    val appVersionName = remember(context) {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
    }
    var isCheckingUpdates by remember { mutableStateOf(false) }
    var updateStatusText by remember { mutableStateOf<String?>(null) }
    var availableUpdate by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }

    // Bookmark Export / Import launchers (Storage Access Framework, zero permissions needed)
    val exportBookmarksLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val json = BookmarkCodec.toJson(viewModel.uiState.value.bookmarks)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                scope.launch {
                    snackbarHostState.showSnackbar("Exported ${viewModel.uiState.value.bookmarks.size} bookmarks")
                }
            } catch (_: Exception) {
                scope.launch {
                    snackbarHostState.showSnackbar("Failed to export bookmarks")
                }
            }
        }
    }

    val importBookmarksLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val parsed = BookmarkCodec.fromJson(raw)
                val added = viewModel.importBookmarks(parsed)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (parsed.isEmpty()) "No valid bookmarks found in file"
                        else "Imported $added new bookmark(s)"
                    )
                }
            } catch (_: Exception) {
                scope.launch {
                    snackbarHostState.showSnackbar("Failed to import bookmarks")
                }
            }
        }
    }

    // Find in Page state
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findActiveIndex by remember { mutableIntStateOf(0) }
    var findTotalMatches by remember { mutableIntStateOf(0) }
    val findFocusRequester = remember { FocusRequester() }

    // Load saved settings, bookmarks, offline reading list, downloads, and history once on startup
    LaunchedEffect(Unit) {
        viewModel.applySavedSettings(preferences.load())
        viewModel.setReadingList(readingListStore.load())
        viewModel.setDownloads(downloadManager.loadRecords())
        viewModel.setHistory(historyStore.load())
        prefsLoaded = true
    }

    // Persist settings whenever they change
    LaunchedEffect(
        prefsLoaded,
        uiState.textZoom,
        uiState.allowUiIcons,
        uiState.showAltText,
        uiState.darkWebPages,
        uiState.pageFont,
        uiState.searchEngine,
        uiState.customBlockedDomains,
        uiState.trackerBlockingEnabled,
        uiState.stripTrackingParams,
        uiState.httpsOnlyMode,
        uiState.clearOnExit,
        uiState.blockScreenshots,
        uiState.javaScriptEnabled,
        uiState.jsDisabledHosts,
        uiState.jsEnabledHosts
    ) {
        if (prefsLoaded) {
            preferences.saveSettings(uiState)
        }
    }

    // Dynamically enforce FLAG_SECURE on Private Tabs or whenever "Block Screenshots" is enabled
    LaunchedEffect(activeTab.isPrivate, uiState.blockScreenshots) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        if (activeTab.isPrivate || uiState.blockScreenshots) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // Persist offline reading list whenever it changes
    LaunchedEffect(prefsLoaded, uiState.readingList) {
        if (prefsLoaded) {
            readingListStore.save(uiState.readingList)
        }
    }

    // Persist download records whenever they change
    LaunchedEffect(prefsLoaded, uiState.downloads) {
        if (prefsLoaded) {
            downloadManager.saveRecords(uiState.downloads)
        }
    }

    // Persist browsing history whenever it changes
    LaunchedEffect(prefsLoaded, uiState.history) {
        if (prefsLoaded) {
            historyStore.save(uiState.history)
        }
    }

    // Refresh live DownloadManager statuses while the Downloads sheet is open
    LaunchedEffect(showDownloadsSheet, uiState.downloads) {
        if (showDownloadsSheet) {
            while (true) {
                val statuses = downloadManager.queryStatuses(viewModel.uiState.value.downloads)
                downloadStatuses = statuses
                val hasActive = statuses.any {
                    it.status == DownloadStatus.PENDING || it.status == DownloadStatus.RUNNING
                }
                if (!hasActive) break
                delay(1000L)
            }
        }
    }

    // Apply algorithmic darkening setting live on API 33+
    LaunchedEffect(uiState.darkWebPages) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            webViewPool.values.forEach { wv ->
                wv.settings.isAlgorithmicDarkeningAllowed = uiState.darkWebPages
            }
        }
    }

    // Persist bookmarks whenever they change
    LaunchedEffect(prefsLoaded, uiState.bookmarks) {
        if (prefsLoaded) {
            preferences.saveBookmarks(uiState.bookmarks)
        }
    }

    // Apply text zoom live across all tabs
    LaunchedEffect(uiState.textZoom) {
        webViewPool.values.forEach { wv ->
            wv.settings.textZoom = uiState.textZoom
        }
    }

    // Close find bar when switching tabs or returning to Home
    LaunchedEffect(activeTab.id, activeTab.url.isBlank()) {
        if (showFindBar) {
            webViewPool[activeTab.id]?.clearMatches()
            showFindBar = false
            findQuery = ""
            findActiveIndex = 0
            findTotalMatches = 0
        }
    }

    // Focus Find bar input when opened
    LaunchedEffect(showFindBar) {
        if (showFindBar) {
            findFocusRequester.requestFocus()
        }
    }

    // Keep address bar synced when not actively typing
    LaunchedEffect(activeTab.id, activeTab.url, isAddressFocused) {
        if (!isAddressFocused) {
            val display = if (activeTab.url.isBlank()) "" else UrlHelper.displayHost(activeTab.url)
            addressField = TextFieldValue(text = display, selection = TextRange(display.length))
        }
    }

    // Re-apply full selection one frame after focus so Android's tap cursor placement doesn't clear it
    LaunchedEffect(pendingSelectAll) {
        if (pendingSelectAll) {
            withFrameNanos { }
            if (isAddressFocused) {
                addressField = addressField.copy(
                    selection = TextRange(0, addressField.text.length)
                )
            }
            pendingSelectAll = false
        }
    }

    fun getOrCreateWebView(tab: BrowserTab): WebView {
        return webViewPool.getOrPut(tab.id) {
            val host = UrlHelper.extractHost(tab.url)
            BrowsoclastWebViewFactory.create(
                context = context,
                isPrivate = tab.isPrivate,
                initialTextZoom = viewModel.uiState.value.textZoom,
                initialJsEnabled = viewModel.uiState.value.isJavaScriptEnabledForHost(host),
                initialDarkWebPages = viewModel.uiState.value.darkWebPages,
                callbacks = PageCallbacks(
                    onPageStarted = { url -> viewModel.onPageStarted(tab.id, url) },
                    onPageFinished = { url, title, back, forward ->
                        viewModel.onPageFinished(tab.id, url, title, back, forward)
                    },
                    onProgressChanged = { progress -> viewModel.onProgressChanged(tab.id, progress) },
                    onTitleChanged = { title -> viewModel.onTitleChanged(tab.id, title) },
                    onImageBlocked = { count -> viewModel.onImagesBlocked(tab.id, count) },
                    onTrackerBlocked = { count -> viewModel.onTrackersBlocked(tab.id, count) },
                    onHttpNavigationBlocked = { httpUrl ->
                        viewModel.requestHttpWarning(httpUrl)
                    },
                    onSslError = { host ->
                        scope.launch {
                            snackbarHostState.showSnackbar("Blocked insecure TLS certificate on $host")
                        }
                    },
                    onLinkLongPressed = { url ->
                        if (ContentBlocker.isBlockedUrl(url, viewModel.uiState.value.customBlockedDomains)) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Website blocked by content filter")
                            }
                        } else {
                            val clean = if (viewModel.uiState.value.stripTrackingParams) {
                                UrlHelper.stripTrackingParameters(url)
                            } else {
                                url
                            }
                            longPressedLinkUrl = clean
                        }
                    },
                    onDownloadRequested = { url, userAgent, contentDisposition, mimeType ->
                        val state = viewModel.uiState.value
                        if (!WebViewSecurity.isAllowedNavigationScheme(url)) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Blocked unsupported download scheme")
                            }
                        } else if (ContentBlocker.isBlockedUrl(url, state.customBlockedDomains)) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Download blocked by content filter")
                            }
                        } else {
                            val guessedName = BrowserDownloadManager.sanitizeFileName(
                                URLUtil.guessFileName(url, contentDisposition, mimeType)
                            )
                            pendingDownload = PendingDownloadRequest(
                                url = url,
                                fileName = guessedName,
                                userAgent = userAgent,
                                contentDisposition = contentDisposition,
                                mimeType = mimeType,
                                isPrivate = tab.isPrivate
                            )
                        }
                    },
                    isShowAltTextEnabled = { viewModel.uiState.value.showAltText },
                    isAllowUiIconsEnabled = { viewModel.uiState.value.allowUiIcons },
                    isDarkWebPagesEnabled = { viewModel.uiState.value.darkWebPages },
                    getPageFont = { viewModel.uiState.value.pageFont },
                    getCustomBlockedDomains = { viewModel.uiState.value.customBlockedDomains },
                    isTrackerBlockingEnabled = { viewModel.uiState.value.trackerBlockingEnabled },
                    isStripTrackingParamsEnabled = { viewModel.uiState.value.stripTrackingParams },
                    isHttpsOnlyEnabled = { viewModel.uiState.value.httpsOnlyMode },
                    isHttpHostAllowed = { h -> h.lowercase() in viewModel.uiState.value.allowedHttpHosts },
                    isJavaScriptEnabledForHost = { h -> viewModel.uiState.value.isJavaScriptEnabledForHost(h) }
                )
            ).apply {
                setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
                    findActiveIndex = activeMatchOrdinal
                    findTotalMatches = numberOfMatches
                }
            }
        }
    }

    fun navigateTo(rawInput: String, bypassHttpWarning: Boolean = false) {
        focusManager.clearFocus()
        val state = viewModel.uiState.value
        if (ContentBlocker.isBlockedInput(rawInput, state.customBlockedDomains)) {
            scope.launch {
                snackbarHostState.showSnackbar("Website blocked by content filter")
            }
            return
        }
        val candidate = UrlHelper.normalizeInput(
            rawInput = rawInput,
            stripTrackingParams = state.stripTrackingParams,
            searchEngine = state.searchEngine
        )
        if (candidate.isBlank()) return

        val host = UrlHelper.extractHost(candidate)
        if (!bypassHttpWarning &&
            state.httpsOnlyMode &&
            UrlHelper.isHttpUrl(candidate) &&
            host !in state.allowedHttpHosts
        ) {
            viewModel.requestHttpWarning(candidate)
            return
        }

        val normalized = viewModel.navigateActiveTab(candidate)
        if (normalized.isNotBlank()) {
            val currentTab = viewModel.uiState.value.activeTab
            val wv = getOrCreateWebView(currentTab)
            wv.settings.javaScriptEnabled = viewModel.uiState.value.isJavaScriptEnabledForHost(
                UrlHelper.extractHost(normalized)
            )
            wv.loadUrl(normalized)
        }
    }

    fun destroyTabWebView(tab: BrowserTab) {
        webViewPool.remove(tab.id)?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            if (tab.isPrivate) {
                wv.clearHistory()
                wv.clearCache(true)
                wv.clearFormData()
            }
            wv.destroy()
        }
        if (tab.isPrivate) {
            val remainingPrivate = viewModel.uiState.value.tabs.count { it.isPrivate && it.id != tab.id }
            if (remainingPrivate == 0) {
                BrowsoclastWebViewFactory.wipePrivateProfile()
            }
        }
    }

    fun burnAllBrowsingData() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        WebStorage.getInstance().deleteAllData()
        BrowsoclastWebViewFactory.wipePrivateProfile()
        webViewPool.values.forEach { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.clearHistory()
            wv.clearCache(true)
            wv.clearFormData()
            wv.destroy()
        }
        webViewPool.clear()
        historyStore.clear()
        viewModel.burnAllTabs()
        scope.launch {
            snackbarHostState.showSnackbar("All tabs, history, cookies, cache & storage burned")
        }
    }

    fun shareCleanLink(urlToShare: String = activeTab.url, subject: String = activeTab.title) {
        if (urlToShare.isBlank()) return
        val cleanUrl = UrlHelper.stripTrackingParameters(urlToShare)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, cleanUrl)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share clean link"))
    }

    fun copyCleanLink(urlToCopy: String) {
        if (urlToCopy.isBlank()) return
        val cleanUrl = UrlHelper.stripTrackingParameters(urlToCopy)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = ClipData.newPlainText("URL", cleanUrl).apply {
            if (activeTab.isPrivate && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                description.extras = PersistableBundle().apply {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
            }
        }
        clipboard?.setPrimaryClip(clip)
        scope.launch {
            snackbarHostState.showSnackbar("Clean link copied")
        }
    }

    fun openLinkInTab(url: String, privateTab: Boolean) {
        val state = viewModel.uiState.value
        if (ContentBlocker.isBlockedUrl(url, state.customBlockedDomains)) {
            scope.launch {
                snackbarHostState.showSnackbar("Website blocked by content filter")
            }
            return
        }
        val host = UrlHelper.extractHost(url)
        if (state.httpsOnlyMode && UrlHelper.isHttpUrl(url) && host !in state.allowedHttpHosts) {
            if (privateTab) {
                viewModel.newPrivateTab()
            } else {
                viewModel.newTab()
            }
            viewModel.requestHttpWarning(url)
            return
        }
        viewModel.openUrlInNewTab(url, isPrivate = privateTab)
    }

    fun toggleReaderMode() {
        val wv = webViewPool[activeTab.id] ?: return
        if (activeTab.isReaderMode) {
            viewModel.setActiveTabReaderMode(false)
            wv.reload()
        } else {
            val state = viewModel.uiState.value
            val prevJs = wv.settings.javaScriptEnabled
            if (!prevJs) wv.settings.javaScriptEnabled = true
            wv.evaluateJavascript(
                ImageBlocker.buildReaderModeScript(state.darkWebPages, state.pageFont)
            ) {
                if (!prevJs) wv.settings.javaScriptEnabled = false
            }
            viewModel.setActiveTabReaderMode(true)
        }
    }

    fun saveCurrentPageForOfflineReading() {
        val wv = webViewPool[activeTab.id] ?: return
        val pageTitle = activeTab.title
        val pageUrl = activeTab.url
        val prevJs = wv.settings.javaScriptEnabled
        if (!prevJs) wv.settings.javaScriptEnabled = true
        wv.evaluateJavascript(ImageBlocker.EXTRACT_ARTICLE_TEXT_SCRIPT) { rawResult ->
            if (!prevJs) wv.settings.javaScriptEnabled = false
            val extracted = try {
                if (rawResult.isNullOrBlank() || rawResult == "null") {
                    ""
                } else {
                    JSONTokener(rawResult).nextValue()?.toString().orEmpty()
                }
            } catch (_: Exception) {
                ""
            }
            val saved = viewModel.saveArticleToReadingList(pageTitle, pageUrl, extracted)
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (saved) "Saved to Offline Reading List" else "No readable text found to save"
                )
            }
        }
    }

    // If a tab already has a URL (e.g. opened from external VIEW intent) and its WebView hasn't loaded yet
    LaunchedEffect(activeTab.id, activeTab.url) {
        if (activeTab.url.isNotBlank()) {
            val wv = getOrCreateWebView(activeTab)
            if (wv.url.isNullOrBlank()) {
                wv.loadUrl(activeTab.url)
            }
        }
    }

    // Clean up all WebViews when leaving composition
    DisposableEffect(Unit) {
        onDispose {
            webViewPool.values.forEach { wv ->
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.stopLoading()
                wv.destroy()
            }
            webViewPool.clear()
        }
    }

    // System back button closes Find bar first, then navigates WebView history or returns to Home
    BackHandler(enabled = showFindBar || activeTab.url.isNotBlank()) {
        if (showFindBar) {
            webViewPool[activeTab.id]?.clearMatches()
            showFindBar = false
            findQuery = ""
        } else {
            val wv = webViewPool[activeTab.id]
            if (wv != null && wv.canGoBack()) {
                wv.goBack()
            } else {
                viewModel.goHomeActiveTab()
            }
        }
    }

    val chromeSurfaceColor = if (isPrivate) PrivateSurface else MaterialTheme.colorScheme.surface
    val chromeFieldColor = if (isPrivate) PrivateSurfaceVariant else MaterialTheme.colorScheme.surfaceVariant
    val chromeContentColor = if (isPrivate) PrivateOnSurface else MaterialTheme.colorScheme.onSurface
    val chromeMutedColor = if (isPrivate) PrivateMuted else MaterialTheme.colorScheme.onSurfaceVariant
    val chromeAccentColor = if (isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary
    val pageTotalBlocked = activeTab.blockedImagesCount + activeTab.blockedTrackersCount

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(chromeSurfaceColor)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Iconoclast Shield Counter Pill (images + trackers blocked)
                    Surface(
                        onClick = { showShieldDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isPrivate) PrivateSurfaceVariant else MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, chromeAccentColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_broken_image),
                                contentDescription = "Blocked items",
                                tint = chromeAccentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = pageTotalBlocked.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isPrivate) PrivateOnSurface else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    // Address / Search Field
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = chromeFieldColor,
                        border = if (isAddressFocused) {
                            BorderStroke(1.5.dp, chromeAccentColor)
                        } else {
                            BorderStroke(1.dp, chromeMutedColor.copy(alpha = 0.3f))
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isPrivate) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_private_tab),
                                    contentDescription = "Private tab",
                                    tint = PrivateAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = chromeMutedColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (addressField.text.isEmpty()) {
                                    Text(
                                        text = if (isPrivate) "Private search or URL" else "Search or enter URL",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = chromeMutedColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = addressField,
                                    onValueChange = { addressField = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = chromeContentColor
                                    ),
                                    cursorBrush = SolidColor(chromeAccentColor),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                    keyboardActions = KeyboardActions(
                                        onGo = { navigateTo(addressField.text) }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { focusState ->
                                            val wasFocused = isAddressFocused
                                            isAddressFocused = focusState.isFocused
                                            if (focusState.isFocused && !wasFocused) {
                                                val fullUrl = activeTab.url
                                                addressField = TextFieldValue(
                                                    text = fullUrl,
                                                    selection = TextRange(0, fullUrl.length)
                                                )
                                                pendingSelectAll = true
                                            }
                                        }
                                )
                            }
                            if (isAddressFocused && addressField.text.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear URL",
                                    tint = chromeMutedColor,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { addressField = TextFieldValue("") }
                                )
                            }
                        }
                    }

                    // Reload / Stop button
                    IconButton(
                        onClick = {
                            val wv = webViewPool[activeTab.id]
                            if (activeTab.isLoading) {
                                wv?.stopLoading()
                            } else if (activeTab.url.isNotBlank()) {
                                wv?.reload()
                            }
                        },
                        enabled = activeTab.url.isNotBlank(),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (activeTab.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                            contentDescription = if (activeTab.isLoading) "Stop" else "Reload",
                            tint = if (activeTab.url.isNotBlank()) chromeContentColor else chromeMutedColor.copy(alpha = 0.45f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Find in Page Bar
                if (showFindBar && activeTab.url.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(chromeFieldColor)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (findQuery.isEmpty()) {
                                Text(
                                    text = "Find in page...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = chromeMutedColor
                                )
                            }
                            BasicTextField(
                                value = findQuery,
                                onValueChange = { q ->
                                    findQuery = q
                                    val wv = webViewPool[activeTab.id]
                                    if (q.isBlank()) {
                                        wv?.clearMatches()
                                        findActiveIndex = 0
                                        findTotalMatches = 0
                                    } else {
                                        wv?.findAllAsync(q)
                                    }
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = chromeContentColor
                                ),
                                cursorBrush = SolidColor(chromeAccentColor),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { webViewPool[activeTab.id]?.findNext(true) }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(findFocusRequester)
                            )
                        }
                        if (findQuery.isNotEmpty()) {
                            Text(
                                text = if (findTotalMatches > 0) "${findActiveIndex + 1}/$findTotalMatches" else "0/0",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = chromeMutedColor
                            )
                        }
                        IconButton(
                            onClick = { webViewPool[activeTab.id]?.findNext(false) },
                            enabled = findTotalMatches > 0,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = "Previous match",
                                tint = chromeContentColor
                            )
                        }
                        IconButton(
                            onClick = { webViewPool[activeTab.id]?.findNext(true) },
                            enabled = findTotalMatches > 0,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Next match",
                                tint = chromeContentColor
                            )
                        }
                        IconButton(
                            onClick = {
                                webViewPool[activeTab.id]?.clearMatches()
                                showFindBar = false
                                findQuery = ""
                                findActiveIndex = 0
                                findTotalMatches = 0
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close find",
                                tint = chromeContentColor
                            )
                        }
                    }
                }

                if (activeTab.isLoading && activeTab.progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { activeTab.progress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = chromeAccentColor,
                        trackColor = chromeFieldColor
                    )
                } else {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = chromeMutedColor.copy(alpha = 0.25f)
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = chromeSurfaceColor,
                contentColor = chromeContentColor,
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = chromeMutedColor.copy(alpha = 0.25f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .pointerInput(uiState.tabs.size) {
                                var totalDrag = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { totalDrag = 0f },
                                    onHorizontalDrag = { _, dragAmount ->
                                        totalDrag += dragAmount
                                    },
                                    onDragEnd = {
                                        if (uiState.tabs.size > 1) {
                                            when {
                                                totalDrag < -72f -> viewModel.selectNextTab()
                                                totalDrag > 72f -> viewModel.selectPreviousTab()
                                            }
                                        }
                                        totalDrag = 0f
                                    },
                                    onDragCancel = { totalDrag = 0f }
                                )
                            }
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val wv = webViewPool[activeTab.id]
                                if (wv != null && wv.canGoBack()) {
                                    wv.goBack()
                                } else if (activeTab.url.isNotBlank()) {
                                    viewModel.goHomeActiveTab()
                                }
                            },
                            enabled = activeTab.canGoBack || activeTab.url.isNotBlank()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }

                        IconButton(
                            onClick = { webViewPool[activeTab.id]?.goForward() },
                            enabled = activeTab.canGoForward
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Forward"
                            )
                        }

                        IconButton(
                            onClick = { viewModel.goHomeActiveTab() }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = "Home"
                            )
                        }

                        // Tab Switcher Button
                        IconButton(onClick = { showTabsSheet = true }) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .border(
                                        width = 1.75.dp,
                                        color = if (isPrivate) PrivateAccent else chromeContentColor,
                                        shape = RoundedCornerShape(5.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = uiState.tabs.size.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = if (isPrivate) PrivateAccent else chromeContentColor
                                )
                            }
                        }

                        // Overflow Menu
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Menu"
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                // Inline Text Size Control Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Text Size",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        TextButton(
                                            onClick = { viewModel.decreaseTextZoom() },
                                            enabled = uiState.textZoom > BrowserUiState.MIN_TEXT_ZOOM,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                        ) {
                                            Text("A-", fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            text = "${uiState.textZoom}%",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { viewModel.resetTextZoom() }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                        TextButton(
                                            onClick = { viewModel.increaseTextZoom() },
                                            enabled = uiState.textZoom < BrowserUiState.MAX_TEXT_ZOOM,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                        ) {
                                            Text("A+", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("New Tab") },
                                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        viewModel.newTab()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("New Private Tab") },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_private_tab),
                                            contentDescription = null,
                                            tint = PrivateAccent
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        viewModel.newPrivateTab()
                                    }
                                )
                                if (activeTab.url.isNotBlank()) {
                                    val bookmarked = uiState.isCurrentPageBookmarked
                                    DropdownMenuItem(
                                        text = { Text(if (bookmarked) "Remove Bookmark" else "Bookmark Page") },
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(
                                                    id = if (bookmarked) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border
                                                ),
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            viewModel.toggleBookmarkCurrentPage()
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    if (bookmarked) "Bookmark removed" else "Bookmarked"
                                                )
                                            }
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(if (activeTab.isReaderMode) "Exit Reader Mode" else "Reader Mode")
                                        },
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_text_fields),
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            toggleReaderMode()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Save to Reading List") },
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_bookmark_border),
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            saveCurrentPageForOfflineReading()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Find in Page") },
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            showFindBar = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share Clean Link") },
                                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            shareCleanLink()
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (uiState.readingList.isEmpty()) "Reading List"
                                            else "Reading List (${uiState.readingList.size})"
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_bookmark),
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        showReadingListSheet = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (uiState.history.isEmpty()) "History"
                                            else "History (${uiState.history.size})"
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_history),
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        historyFilter = ""
                                        showHistorySheet = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (uiState.downloads.isEmpty()) "Downloads"
                                            else "Downloads (${uiState.downloads.size})"
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_download),
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        showDownloadsSheet = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Settings") },
                                    leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showSettingsSheet = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            if (activeTab.url.isBlank()) {
                BrowsoclastHomeScreen(
                    isPrivate = isPrivate,
                    bookmarks = uiState.bookmarks,
                    totalBlockedImages = uiState.totalBlockedImages,
                    totalBlockedTrackers = uiState.totalBlockedTrackers,
                    showAltText = uiState.showAltText,
                    onOpenUrl = { url -> navigateTo(url) },
                    onRemoveBookmark = { url -> viewModel.removeBookmark(url) }
                )
            } else {
                val activeWebView = remember(activeTab.id) { getOrCreateWebView(activeTab) }
                val refreshAccentArgb = chromeAccentColor.toArgb()
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val frame = FrameLayout(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                        SwipeRefreshLayout(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setColorSchemeColors(refreshAccentArgb)
                            addView(frame)
                            tag = frame
                        }
                    },
                    update = { swipeRefresh ->
                        swipeRefresh.setColorSchemeColors(refreshAccentArgb)
                        val container = swipeRefresh.tag as FrameLayout
                        if (container.childCount == 0 || container.getChildAt(0) !== activeWebView) {
                            container.removeAllViews()
                            (activeWebView.parent as? ViewGroup)?.removeView(activeWebView)
                            container.addView(
                                activeWebView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                        swipeRefresh.setOnChildScrollUpCallback { _, _ ->
                            activeWebView.scrollY > 0
                        }
                        swipeRefresh.setOnRefreshListener {
                            activeWebView.reload()
                        }
                        if (!activeTab.isLoading && swipeRefresh.isRefreshing) {
                            swipeRefresh.isRefreshing = false
                        }
                    }
                )
            }
        }
    }

    // Tabs Bottom Sheet
    if (showTabsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showTabsSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tabs (${uiState.tabs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                viewModel.newPrivateTab()
                                showTabsSheet = false
                            }
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_private_tab),
                                contentDescription = null,
                                tint = PrivateAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Private", color = PrivateAccent)
                        }
                        TextButton(
                            onClick = {
                                viewModel.newTab()
                                showTabsSheet = false
                            }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Tab")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(uiState.tabs, key = { it.id }) { tab ->
                        val isSelected = tab.id == uiState.activeTabId
                        val tabContainerColor = when {
                            tab.isPrivate && isSelected -> PrivateSurfaceVariant
                            tab.isPrivate -> PrivateSurface
                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val tabBorderColor = when {
                            tab.isPrivate && isSelected -> PrivateAccent
                            tab.isPrivate -> PrivateAccent.copy(alpha = 0.35f)
                            isSelected -> MaterialTheme.colorScheme.primary
                            else -> null
                        }
                        Surface(
                            onClick = {
                                viewModel.selectTab(tab.id)
                                showTabsSheet = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = tabContainerColor,
                            border = tabBorderColor?.let { BorderStroke(1.5.dp, it) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (tab.isPrivate) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_private_tab),
                                        contentDescription = "Private tab",
                                        tint = PrivateAccent,
                                        modifier = Modifier
                                            .padding(end = 10.dp)
                                            .size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tab.title.ifBlank { if (tab.isPrivate) "Private Tab" else "New Tab" },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (tab.isPrivate) PrivateOnSurface else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            tab.url.isBlank() && tab.isPrivate -> "Private · No cache or storage"
                                            tab.url.isBlank() -> "Browsoclast Home"
                                            else -> UrlHelper.displayHost(tab.url)
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        color = if (tab.isPrivate) PrivateMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val tabBlocked = tab.blockedImagesCount + tab.blockedTrackersCount
                                if (tabBlocked > 0) {
                                    Text(
                                        text = "$tabBlocked blocked",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        color = if (tab.isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        destroyTabWebView(tab)
                                        viewModel.closeTab(tab.id)
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close tab",
                                        tint = if (tab.isPrivate) PrivateOnSurface else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Settings Bottom Sheet (manages #3 Clear-on-Exit/Burn, #4 HTTPS-Only, #6 Global & Per-Site JS, etc.)
    if (showSettingsSheet) {
        val settingsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val currentHost = UrlHelper.extractHost(activeTab.url)
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = settingsSheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "PRIVACY & SECURITY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                SettingsSwitchRow(
                    title = "Block Trackers & Ad Networks",
                    subtitle = "Blocks major analytics and ad domains offline",
                    checked = uiState.trackerBlockingEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setTrackerBlocking(enabled)
                        if (activeTab.url.isNotBlank()) webViewPool[activeTab.id]?.reload()
                    }
                )

                SettingsSwitchRow(
                    title = "Strip Tracking Parameters",
                    subtitle = "Removes utm_*, fbclid, gclid, si, and similar params",
                    checked = uiState.stripTrackingParams,
                    onCheckedChange = { viewModel.setStripTrackingParams(it) }
                )

                SettingsSwitchRow(
                    title = "HTTPS-Only Warnings",
                    subtitle = "Warn before loading unencrypted http:// sites",
                    checked = uiState.httpsOnlyMode,
                    onCheckedChange = { viewModel.setHttpsOnlyMode(it) }
                )

                SettingsSwitchRow(
                    title = "Clear Data on Exit",
                    subtitle = "Automatically wipe cookies, cache & storage when leaving app",
                    checked = uiState.clearOnExit,
                    onCheckedChange = { viewModel.setClearOnExit(it) }
                )

                SettingsSwitchRow(
                    title = "Block Screenshots Everywhere",
                    subtitle = "Hides app in Recents & blocks captures (always on in Private Tabs)",
                    checked = uiState.blockScreenshots,
                    onCheckedChange = { viewModel.setBlockScreenshots(it) }
                )

                Button(
                    onClick = {
                        showSettingsSheet = false
                        burnAllBrowsingData()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_delete_sweep),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Burn All Data & Close Tabs")
                }

                HorizontalDivider()

                Text(
                    text = "SCRIPTS & RENDERING",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                SettingsSwitchRow(
                    title = "JavaScript (All Sites)",
                    subtitle = "Disable globally for maximum speed and privacy",
                    checked = uiState.javaScriptEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setJavaScriptEnabled(enabled)
                        if (activeTab.url.isNotBlank()) {
                            val wv = webViewPool[activeTab.id]
                            wv?.settings?.javaScriptEnabled =
                                viewModel.uiState.value.isJavaScriptEnabledForHost(currentHost)
                            wv?.reload()
                        }
                    }
                )

                if (currentHost.isNotBlank()) {
                    val hostJsEnabled = uiState.isJavaScriptEnabledForHost(currentHost)
                    SettingsSwitchRow(
                        title = "JavaScript for $currentHost",
                        subtitle = "Per-site override for the current page",
                        checked = hostJsEnabled,
                        onCheckedChange = {
                            viewModel.toggleJavaScriptForHost(currentHost)
                            val wv = webViewPool[activeTab.id]
                            wv?.settings?.javaScriptEnabled =
                                viewModel.uiState.value.isJavaScriptEnabledForHost(currentHost)
                            wv?.reload()
                        }
                    )
                }

                SettingsSwitchRow(
                    title = "Dark Mode for Web Pages",
                    subtitle = "Forces dark background and light text for night reading",
                    checked = uiState.darkWebPages,
                    onCheckedChange = { enabled ->
                        viewModel.setDarkWebPages(enabled)
                        if (activeTab.url.isNotBlank()) webViewPool[activeTab.id]?.reload()
                    }
                )

                SettingsSwitchRow(
                    title = "Safe UI Icons",
                    subtitle = "Allow tiny monochrome inline SVGs + button text fallback",
                    checked = uiState.allowUiIcons,
                    onCheckedChange = { enabled ->
                        viewModel.setAllowUiIcons(enabled)
                        if (activeTab.url.isNotBlank()) webViewPool[activeTab.id]?.reload()
                    }
                )

                SettingsSwitchRow(
                    title = "Show [alt] Placeholders",
                    subtitle = "Display text-only [img: alt] tags for blocked images",
                    checked = uiState.showAltText,
                    onCheckedChange = {
                        viewModel.toggleShowAltText()
                        if (activeTab.url.isNotBlank()) webViewPool[activeTab.id]?.reload()
                    }
                )

                HorizontalDivider()

                Text(
                    text = "PAGE FONT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                PageFont.entries.forEach { font ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                viewModel.setPageFont(font)
                                if (activeTab.url.isNotBlank()) webViewPool[activeTab.id]?.reload()
                            }
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = uiState.pageFont == font,
                            onClick = {
                                viewModel.setPageFont(font)
                                if (activeTab.url.isNotBlank()) webViewPool[activeTab.id]?.reload()
                            }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = font.displayName,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                HorizontalDivider()

                Text(
                    text = "SEARCH ENGINE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                SearchEngine.entries.forEach { engine ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.setSearchEngine(engine) }
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = uiState.searchEngine == engine,
                            onClick = { viewModel.setSearchEngine(engine) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = engine.displayName,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                HorizontalDivider()

                Text(
                    text = "CUSTOM BLOCKED DOMAINS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customDomainInput,
                        onValueChange = { customDomainInput = it },
                        placeholder = { Text("e.g. reddit.com") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val added = viewModel.addCustomBlockedDomain(customDomainInput)
                            if (added.isNotEmpty()) {
                                customDomainInput = ""
                                scope.launch {
                                    snackbarHostState.showSnackbar("Blocked $added")
                                }
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Enter a valid domain (e.g. example.com)")
                                }
                            }
                        }
                    ) {
                        Text("Block")
                    }
                }

                if (uiState.customBlockedDomains.isEmpty()) {
                    Text(
                        text = "No custom domains blocked yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    uiState.customBlockedDomains.sorted().forEach { domain ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = domain,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = FontFamily.Monospace
                                    )
                                )
                                IconButton(
                                    onClick = { viewModel.removeCustomBlockedDomain(domain) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Unblock $domain",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Text(
                    text = "BOOKMARKS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            showSettingsSheet = false
                            exportBookmarksLauncher.launch("browsoclast-bookmarks.json")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = {
                            showSettingsSheet = false
                            importBookmarksLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Import JSON")
                    }
                }

                HorizontalDivider()

                Text(
                    text = "ABOUT & UPDATES",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Browsoclast v$appVersionName",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = updateStatusText ?: "Manual check only · No background pings",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            isCheckingUpdates = true
                            updateStatusText = "Checking GitHub Releases..."
                            scope.launch {
                                when (val result = UpdateChecker.checkForUpdates(appVersionName)) {
                                    is UpdateCheckResult.UpdateAvailable -> {
                                        updateStatusText = "Update available: ${result.latestVersion}"
                                        showSettingsSheet = false
                                        availableUpdate = result
                                    }
                                    is UpdateCheckResult.UpToDate -> {
                                        updateStatusText = "You're up to date (v${result.currentVersion})"
                                    }
                                    is UpdateCheckResult.Error -> {
                                        updateStatusText = result.message
                                    }
                                }
                                isCheckingUpdates = false
                            }
                        },
                        enabled = !isCheckingUpdates
                    ) {
                        Text(if (isCheckingUpdates) "Checking..." else "Check for Updates")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Manual Update Available Dialog
    val update = availableUpdate
    if (update != null) {
        AlertDialog(
            onDismissRequest = { availableUpdate = null },
            title = { Text("Update Available (${update.latestVersion})") },
            text = {
                Text("A newer version of Browsoclast is available on GitHub Releases. You are currently running v$appVersionName.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val url = update.releaseUrl
                        availableUpdate = null
                        navigateTo(url)
                    }
                ) {
                    Text("Open Release Page")
                }
            },
            dismissButton = {
                TextButton(onClick = { availableUpdate = null }) {
                    Text("Later")
                }
            }
        )
    }

    // History Bottom Sheet
    if (showHistorySheet) {
        val histSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val query = historyFilter.trim().lowercase()
        val filteredHistory = if (query.isEmpty()) {
            uiState.history
        } else {
            uiState.history.filter {
                it.title.lowercase().contains(query) || it.url.lowercase().contains(query)
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = histSheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "History (${uiState.history.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (uiState.history.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                viewModel.clearHistory()
                                historyStore.clear()
                            }
                        ) {
                            Text("Clear All", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                if (uiState.history.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = historyFilter,
                        onValueChange = { historyFilter = it },
                        placeholder = { Text("Filter history...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (uiState.history.isEmpty()) {
                    Text(
                        text = "No recent history yet. Pages visited in Private Tabs are never recorded.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else if (filteredHistory.isEmpty()) {
                    Text(
                        text = "No history entries match \"$historyFilter\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredHistory, key = { it.id }) { entry ->
                            Surface(
                                onClick = {
                                    showHistorySheet = false
                                    navigateTo(entry.url)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val timeLabel = HistoryStore.formatRelativeTime(entry.visitedAtMillis)
                                        val hostLabel = UrlHelper.displayHost(entry.url)
                                        Text(
                                            text = if (timeLabel.isNotEmpty()) "$hostLabel · $timeLabel" else hostLabel,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.removeHistoryEntry(entry.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove from history",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Downloads Bottom Sheet
    if (showDownloadsSheet) {
        val dlSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDownloadsSheet = false },
            sheetState = dlSheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Downloads (${uiState.downloads.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                if (!downloadManager.openSystemDownloads()) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Could not open system Downloads app")
                                    }
                                }
                            }
                        ) {
                            Text("System Folder")
                        }
                        if (uiState.downloads.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    viewModel.clearDownloadRecords()
                                    downloadStatuses = emptyList()
                                }
                            ) {
                                Text("Clear", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (uiState.downloads.isEmpty()) {
                    Text(
                        text = "No downloads yet. Files you download from websites will appear here and in your device's Downloads folder.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    val itemsToShow = if (downloadStatuses.size == uiState.downloads.size) {
                        downloadStatuses
                    } else {
                        uiState.downloads.map { DownloadItemStatus(it, DownloadStatus.PENDING) }
                    }
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(itemsToShow, key = { it.record.downloadId }) { item ->
                            Surface(
                                onClick = {
                                    if (item.status == DownloadStatus.SUCCESSFUL) {
                                        if (!downloadManager.openDownload(item.record)) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("No app found to open ${item.record.fileName}")
                                            }
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.record.fileName,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val statusLabel = when (item.status) {
                                                DownloadStatus.PENDING -> "Pending..."
                                                DownloadStatus.RUNNING -> {
                                                    val dl = BrowserDownloadManager.formatBytes(item.bytesDownloaded)
                                                    if (item.totalBytes > 0L) {
                                                        "Downloading $dl / ${BrowserDownloadManager.formatBytes(item.totalBytes)}"
                                                    } else {
                                                        "Downloading $dl..."
                                                    }
                                                }
                                                DownloadStatus.PAUSED -> "Paused"
                                                DownloadStatus.SUCCESSFUL -> {
                                                    val size = if (item.totalBytes > 0L) {
                                                        " · ${BrowserDownloadManager.formatBytes(item.totalBytes)}"
                                                    } else ""
                                                    "Completed$size · Tap to open"
                                                }
                                                DownloadStatus.FAILED -> "Failed"
                                                DownloadStatus.REMOVED -> "File removed"
                                            }
                                            Text(
                                                text = statusLabel,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = FontFamily.Monospace
                                                ),
                                                color = if (item.status == DownloadStatus.FAILED) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                downloadManager.removeDownload(item.record.downloadId)
                                                viewModel.removeDownloadRecord(item.record.downloadId)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove download",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (item.status == DownloadStatus.RUNNING && item.totalBytes > 0L) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { (item.bytesDownloaded.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Offline Reading List Bottom Sheet (#6)
    if (showReadingListSheet) {
        val rlSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showReadingListSheet = false },
            sheetState = rlSheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = "Offline Reading List (${uiState.readingList.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (uiState.readingList.isEmpty()) {
                    Text(
                        text = "No saved articles yet. Open any page and tap Menu → Save to Reading List for offline reading.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(uiState.readingList, key = { it.id }) { article ->
                            Surface(
                                onClick = {
                                    showReadingListSheet = false
                                    openedOfflineArticle = article
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = article.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${UrlHelper.displayHost(article.url)} · ${(article.textContent.length / 1024).coerceAtLeast(1)} KB",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.removeFromReadingList(article.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Delete saved article",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Offline Article Reader Sheet (#6)
    val offlineArticle = openedOfflineArticle
    if (offlineArticle != null) {
        val readerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val readerFont = when (uiState.pageFont) {
            PageFont.SERIF -> FontFamily.Serif
            PageFont.SANS -> FontFamily.SansSerif
            PageFont.MONOSPACE -> FontFamily.Monospace
            PageFont.DEFAULT -> FontFamily.Serif
        }
        val bodyFontSize = (16f * (uiState.textZoom / 100f)).coerceIn(11f, 28f).sp
        ModalBottomSheet(
            onDismissRequest = { openedOfflineArticle = null },
            sheetState = readerSheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "OFFLINE SNAPSHOT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row {
                        if (offlineArticle.url.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    val liveUrl = offlineArticle.url
                                    openedOfflineArticle = null
                                    navigateTo(liveUrl)
                                }
                            ) {
                                Text("Open Live")
                            }
                        }
                        TextButton(
                            onClick = {
                                viewModel.removeFromReadingList(offlineArticle.id)
                                openedOfflineArticle = null
                            }
                        ) {
                            Text("Delete", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Text(
                    text = offlineArticle.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = readerFont,
                        fontWeight = FontWeight.Bold
                    )
                )
                if (offlineArticle.url.isNotBlank()) {
                    Text(
                        text = UrlHelper.displayHost(offlineArticle.url),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider()
                Text(
                    text = offlineArticle.textContent,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = readerFont,
                        fontSize = bodyFontSize,
                        lineHeight = (bodyFontSize.value * 1.6f).sp
                    )
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Long-Press Link Action Dialog (#1)
    val linkUrl = longPressedLinkUrl
    if (linkUrl != null) {
        AlertDialog(
            onDismissRequest = { longPressedLinkUrl = null },
            title = {
                Text(
                    text = UrlHelper.displayHost(linkUrl),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = linkUrl,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    HorizontalDivider()
                    LinkActionRow(
                        label = "Open in New Tab",
                        onClick = {
                            longPressedLinkUrl = null
                            openLinkInTab(linkUrl, privateTab = false)
                        }
                    )
                    LinkActionRow(
                        label = "Open in Private Tab",
                        accent = PrivateAccent,
                        onClick = {
                            longPressedLinkUrl = null
                            openLinkInTab(linkUrl, privateTab = true)
                        }
                    )
                    LinkActionRow(
                        label = "Copy Clean Link",
                        onClick = {
                            longPressedLinkUrl = null
                            copyCleanLink(linkUrl)
                        }
                    )
                    LinkActionRow(
                        label = "Share Clean Link",
                        onClick = {
                            longPressedLinkUrl = null
                            shareCleanLink(linkUrl, UrlHelper.displayHost(linkUrl))
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { longPressedLinkUrl = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Download Confirmation Dialog (prevents silent drive-by downloads)
    val dlRequest = pendingDownload
    if (dlRequest != null) {
        val isInsecureHttp = UrlHelper.isHttpUrl(dlRequest.url)
        AlertDialog(
            onDismissRequest = { pendingDownload = null },
            icon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_download),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Download File?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = dlRequest.fileName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "From: ${UrlHelper.displayHost(dlRequest.url)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isInsecureHttp) {
                        Text(
                            text = "Warning: This download uses unencrypted HTTP. Cookies will not be sent.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDownload = null
                        val record = downloadManager.enqueueDownload(
                            url = dlRequest.url,
                            userAgent = dlRequest.userAgent,
                            contentDisposition = dlRequest.contentDisposition,
                            mimeType = dlRequest.mimeType,
                            isPrivate = dlRequest.isPrivate
                        )
                        if (record != null) {
                            viewModel.addDownloadRecord(record)
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Downloading ${record.fileName}",
                                    actionLabel = "View",
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    showDownloadsSheet = true
                                }
                            }
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("Unable to download this file link")
                            }
                        }
                    }
                ) {
                    Text("Download")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDownload = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // HTTPS-Only Warning Dialog (#4: warn and allow loading HTTP anyway)
    val pendingHttpUrl = uiState.pendingHttpWarningUrl
    if (pendingHttpUrl != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissHttpWarning() },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Unencrypted Connection (HTTP)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This address uses unencrypted HTTP, so data sent to or from it could be viewed on your network.")
                    Text(
                        text = pendingHttpUrl,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissHttpWarning()
                        navigateTo(UrlHelper.upgradeToHttps(pendingHttpUrl), bypassHttpWarning = true)
                    }
                ) {
                    Text("Try HTTPS")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { viewModel.dismissHttpWarning() }) {
                        Text("Cancel")
                    }
                    TextButton(
                        onClick = {
                            viewModel.allowHttpHost(UrlHelper.extractHost(pendingHttpUrl))
                            navigateTo(pendingHttpUrl, bypassHttpWarning = true)
                        }
                    ) {
                        Text("Load HTTP Anyway", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        )
    }

    // Iconoclast Shield Dialog
    if (showShieldDialog) {
        AlertDialog(
            onDismissRequest = { showShieldDialog = false },
            icon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_shield),
                    contentDescription = null,
                    tint = chromeAccentColor
                )
            },
            title = {
                Text(if (isPrivate) "Iconoclast Shield · Private" else "Iconoclast Shield Active")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Browsoclast blocks raster images, third-party cookies, trackers, and adult sites while keeping browsing fast and text-first."
                    )
                    if (isPrivate) {
                        Text(
                            text = "Private tab active: disk cache, DOM storage, and geolocation are disabled, and tab history is wiped on close.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PrivateAccent
                        )
                    }
                    HorizontalDivider()
                    Text(
                        text = "This page: ${activeTab.blockedImagesCount} images smashed · ${activeTab.blockedTrackersCount} trackers blocked",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Session: ${uiState.totalBlockedImages} images smashed · ${uiState.totalBlockedTrackers} trackers blocked",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showShieldDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun LinkActionRow(
    label: String,
    accent: androidx.compose.ui.graphics.Color? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = accent ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun BrowsoclastHomeScreen(
    isPrivate: Boolean,
    bookmarks: List<Bookmark>,
    totalBlockedImages: Int,
    totalBlockedTrackers: Int,
    showAltText: Boolean,
    onOpenUrl: (String) -> Unit,
    onRemoveBookmark: (String) -> Unit
) {
    val bgColor = if (isPrivate) PrivateSurface else MaterialTheme.colorScheme.background
    val cardColor = if (isPrivate) PrivateSurfaceVariant else MaterialTheme.colorScheme.surface
    val titleColor = if (isPrivate) PrivateOnSurface else MaterialTheme.colorScheme.onBackground
    val mutedColor = if (isPrivate) PrivateMuted else MaterialTheme.colorScheme.onSurfaceVariant
    val accentColor = if (isPrivate) PrivateAccent else MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (isPrivate) PrivateSurfaceVariant else ObsidianBg)
                        .border(
                            width = 1.5.dp,
                            color = accentColor.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(22.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPrivate) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_private_tab),
                            contentDescription = "Private browsing",
                            tint = PrivateAccent,
                            modifier = Modifier.size(44.dp)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "Browsoclast icon",
                            modifier = Modifier.size(96.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = if (isPrivate) "Private Tab" else "Browsoclast",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isPrivate) {
                        "No cache, local storage, or third-party cookies. Wiped on close."
                    } else {
                        "Lightweight. Private. Zero images."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = mutedColor
                )
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = CircleShape,
                    color = if (isPrivate) PrivateSurfaceVariant else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_broken_image),
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "$totalBlockedImages images · $totalBlockedTrackers trackers blocked" +
                                if (showAltText) " · [alt]" else "",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            color = titleColor
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "BOOKMARKS",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                ),
                color = mutedColor
            )
        }

        items(bookmarks, key = { it.url }) { bookmark ->
            Surface(
                onClick = { onOpenUrl(bookmark.url) },
                shape = RoundedCornerShape(12.dp),
                color = cardColor,
                border = BorderStroke(1.dp, mutedColor.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bookmark.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = bookmark.subtitle.ifBlank { UrlHelper.displayHost(bookmark.url) },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            color = mutedColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onRemoveBookmark(bookmark.url) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Remove bookmark",
                            tint = mutedColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
