package com.example.browsoclast

import android.content.Intent
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.browsoclast.browser.BrowsoclastWebViewFactory
import com.example.browsoclast.browser.ContentBlocker
import com.example.browsoclast.browser.UrlHelper
import com.example.browsoclast.browser.WebViewSecurity
import com.example.browsoclast.ui.browser.BrowserPreferences
import com.example.browsoclast.ui.browser.BrowserScreen
import com.example.browsoclast.ui.browser.BrowserViewModel
import com.example.browsoclast.ui.browser.HistoryStore
import com.example.browsoclast.ui.theme.BrowsoclastTheme

class MainActivity : ComponentActivity() {

    private val browserViewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Load saved preferences BEFORE handling incoming intents so custom blocklists
        // and HTTPS-Only rules are enforced even on cold-start ACTION_VIEW launches.
        browserViewModel.applySavedSettings(BrowserPreferences(this).load())
        handleIncomingIntent(intent)

        enableEdgeToEdge()
        setContent {
            BrowsoclastTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BrowserScreen(viewModel = browserViewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && browserViewModel.uiState.value.clearOnExit) {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
            BrowsoclastWebViewFactory.wipePrivateProfile()
            HistoryStore(this).clear()
            browserViewModel.clearHistory()
            cacheDir?.deleteRecursively()
        }
    }

    override fun onDestroy() {
        if (isFinishing && browserViewModel.uiState.value.clearOnExit) {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
            BrowsoclastWebViewFactory.wipePrivateProfile()
            HistoryStore(this).clear()
            browserViewModel.burnAllTabs()
        }
        super.onDestroy()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val rawUrl = intent.dataString
            val state = browserViewModel.uiState.value
            if (!rawUrl.isNullOrBlank() &&
                WebViewSecurity.isAllowedNavigationScheme(rawUrl) &&
                !ContentBlocker.isBlockedUrl(rawUrl, state.customBlockedDomains)
            ) {
                val url = if (state.stripTrackingParams) {
                    UrlHelper.stripTrackingParameters(rawUrl)
                } else {
                    rawUrl
                }
                if (state.httpsOnlyMode &&
                    UrlHelper.isHttpUrl(url) &&
                    UrlHelper.extractHost(url) !in state.allowedHttpHosts
                ) {
                    browserViewModel.requestHttpWarning(url)
                    return
                }
                val activeTab = state.activeTab
                if (activeTab.url.isBlank()) {
                    browserViewModel.navigateActiveTab(url)
                } else {
                    browserViewModel.openUrlInNewTab(url)
                }
            }
        }
    }
}
