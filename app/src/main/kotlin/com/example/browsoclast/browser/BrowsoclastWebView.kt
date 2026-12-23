package com.example.browsoclast.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

object WebViewSecurity {
    /**
     * Only http:// and https:// navigations are permitted inside Browsoclast.
     * Blocks file://, content://, intent://, javascript:, etc.
     */
    fun isAllowedNavigationScheme(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
    }

    /**
     * Clamps untrusted JS bridge image-block counts to a safe range.
     */
    fun clampBridgeCount(count: Int): Int = count.coerceIn(0, 50)
}

data class PageCallbacks(
    val onPageStarted: (url: String) -> Unit,
    val onPageFinished: (url: String, title: String?, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    val onProgressChanged: (progress: Int) -> Unit,
    val onTitleChanged: (title: String) -> Unit,
    val onImageBlocked: (count: Int) -> Unit,
    val onTrackerBlocked: (count: Int) -> Unit,
    val onHttpNavigationBlocked: (httpUrl: String) -> Unit,
    val onSslError: (host: String) -> Unit,
    val onLinkLongPressed: (url: String) -> Unit,
    val onDownloadRequested: (url: String, userAgent: String?, contentDisposition: String?, mimeType: String?) -> Unit,
    val isShowAltTextEnabled: () -> Boolean,
    val isAllowUiIconsEnabled: () -> Boolean,
    val isDarkWebPagesEnabled: () -> Boolean,
    val getPageFont: () -> PageFont,
    val getCustomBlockedDomains: () -> Set<String>,
    val isTrackerBlockingEnabled: () -> Boolean,
    val isStripTrackingParamsEnabled: () -> Boolean,
    val isHttpsOnlyEnabled: () -> Boolean,
    val isHttpHostAllowed: (host: String) -> Boolean,
    val isJavaScriptEnabledForHost: (host: String) -> Boolean
)

/**
 * WebViewClient enforcing zero-image browsing, adult content filtering,
 * tracker blocking, URL tracking-parameter stripping, HTTPS-only warnings,
 * strict scheme restrictions, TLS error cancellation, and per-site JS controls.
 */
class BrowsoclastWebViewClient(
    private val callbacks: PageCallbacks
) : WebViewClient() {

    override fun shouldOverrideUrlLoading(
        view: WebView?,
        request: WebResourceRequest?
    ): Boolean {
        val url = request?.url?.toString().orEmpty()
        if (url.isEmpty()) return true

        // Strictly allow only http:// and https:// schemes (blocks file://, content://, intent://, etc.)
        if (!WebViewSecurity.isAllowedNavigationScheme(url)) {
            return true
        }

        if (ContentBlocker.isBlockedUrl(url, callbacks.getCustomBlockedDomains())) {
            view?.loadDataWithBaseURL(
                "about:blocked",
                ContentBlocker.buildBlockedSiteHtml(url),
                "text/html",
                "utf-8",
                null
            )
            return true
        }

        // Strip tracking parameters on clicked links
        if (callbacks.isStripTrackingParamsEnabled()) {
            val cleaned = UrlHelper.stripTrackingParameters(url)
            if (cleaned != url) {
                view?.loadUrl(cleaned)
                return true
            }
        }

        val host = UrlHelper.extractHost(url)

        // HTTPS-Only warning for unencrypted http:// navigations
        if (callbacks.isHttpsOnlyEnabled() &&
            UrlHelper.isHttpUrl(url) &&
            !callbacks.isHttpHostAllowed(host)
        ) {
            callbacks.onHttpNavigationBlocked(url)
            return true
        }

        // Apply per-site/global JavaScript setting before navigation
        view?.settings?.javaScriptEnabled = callbacks.isJavaScriptEnabledForHost(host)

        return super.shouldOverrideUrlLoading(view, request)
    }

    override fun shouldInterceptRequest(
        view: WebView?,
        request: WebResourceRequest?
    ): WebResourceResponse? {
        val req = request ?: return null
        val url = req.url?.toString().orEmpty()
        val headers = req.requestHeaders ?: emptyMap()

        if (ContentBlocker.isBlockedUrl(url, callbacks.getCustomBlockedDomains())) {
            return if (req.isForMainFrame) {
                val html = ContentBlocker.buildBlockedSiteHtml(url)
                WebResourceResponse(
                    "text/html",
                    "utf-8",
                    403,
                    "Forbidden",
                    mapOf("X-Browsoclast-Blocked" to "adult-content"),
                    ByteArrayInputStream(html.toByteArray(Charsets.UTF_8))
                )
            } else {
                WebResourceResponse(
                    "text/plain",
                    "utf-8",
                    403,
                    "Forbidden",
                    mapOf("X-Browsoclast-Blocked" to "adult-content"),
                    ByteArrayInputStream(ByteArray(0))
                )
            }
        }

        if (callbacks.isTrackerBlockingEnabled() &&
            TrackerBlocker.isTrackerRequest(url, req.isForMainFrame)
        ) {
            callbacks.onTrackerBlocked(1)
            return WebResourceResponse(
                "text/plain",
                "utf-8",
                204,
                "No Content",
                mapOf("X-Browsoclast-Blocked" to "tracker"),
                ByteArrayInputStream(ByteArray(0))
            )
        }

        if (ImageBlocker.isImageRequest(url, req.isForMainFrame, headers)) {
            callbacks.onImageBlocked(1)
            return if (req.isForMainFrame) {
                val html = ImageBlocker.buildBlockedMainFrameHtml(url)
                WebResourceResponse(
                    "text/html",
                    "utf-8",
                    200,
                    "OK",
                    mapOf("X-Browsoclast-Blocked" to "main-frame-image"),
                    ByteArrayInputStream(html.toByteArray(Charsets.UTF_8))
                )
            } else {
                WebResourceResponse(
                    "text/plain",
                    "utf-8",
                    204,
                    "No Content",
                    mapOf("X-Browsoclast-Blocked" to "image"),
                    ByteArrayInputStream(ByteArray(0))
                )
            }
        }

        return super.shouldInterceptRequest(view, request)
    }

    override fun onReceivedSslError(
        view: WebView?,
        handler: SslErrorHandler?,
        error: SslError?
    ) {
        // Never bypass TLS certificate errors
        handler?.cancel()
        val host = UrlHelper.displayHost(error?.url.orEmpty())
        callbacks.onSslError(host)
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        if (url != null) {
            val host = UrlHelper.extractHost(url)
            view?.settings?.javaScriptEnabled = callbacks.isJavaScriptEnabledForHost(host)
            callbacks.onPageStarted(url)
        }
        injectIconoclastScript(view)
    }

    override fun onPageCommitVisible(view: WebView?, url: String?) {
        super.onPageCommitVisible(view, url)
        injectIconoclastScript(view)
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        injectIconoclastScript(view)
        if (url != null) {
            callbacks.onPageFinished(
                url,
                view?.title,
                view?.canGoBack() == true,
                view?.canGoForward() == true
            )
        }
    }

    private fun injectIconoclastScript(view: WebView?) {
        view ?: return
        val script = ImageBlocker.buildIconoclastScript(
            showAltText = callbacks.isShowAltTextEnabled(),
            allowUiIcons = callbacks.isAllowUiIconsEnabled(),
            forceDarkPages = callbacks.isDarkWebPagesEnabled(),
            pageFont = callbacks.getPageFont()
        )
        view.evaluateJavascript(script, null)
    }
}

/**
 * Hardened JS bridge with clamped counts and rate-limiting so untrusted page scripts
 * cannot spam UI-thread updates or overflow counters.
 */
class BrowsoclastJsBridge(
    private val onDomImagesBlockedCallback: (Int) -> Unit
) {
    private val windowStartMs = AtomicLong(0L)
    private val callsInWindow = AtomicInteger(0)

    @JavascriptInterface
    fun onDomImagesBlocked(count: Int) {
        val clamped = WebViewSecurity.clampBridgeCount(count)
        if (clamped <= 0) return

        val now = System.currentTimeMillis()
        val start = windowStartMs.get()
        if (now - start > 1000L) {
            windowStartMs.set(now)
            callsInWindow.set(1)
        } else if (callsInWindow.incrementAndGet() > MAX_CALLS_PER_SECOND) {
            return
        }

        onDomImagesBlockedCallback(clamped)
    }

    companion object {
        private const val MAX_CALLS_PER_SECOND = 20
    }
}

object BrowsoclastWebViewFactory {

    private const val PRIVATE_PROFILE_NAME = "browsoclast_private"

    @Suppress("DEPRECATION")
    @SuppressLint("SetJavaScriptEnabled")
    fun create(
        context: Context,
        callbacks: PageCallbacks,
        isPrivate: Boolean = false,
        initialTextZoom: Int = 100,
        initialJsEnabled: Boolean = true,
        initialDarkWebPages: Boolean = false
    ): WebView {
        return WebView(context).apply {
            // True isolated WebView profile for Private Tabs when supported by device WebView
            val useIsolatedProfile = isPrivate && WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)
            if (useIsolatedProfile) {
                try {
                    WebViewCompat.setProfile(this, PRIVATE_PROFILE_NAME)
                } catch (_: Exception) {
                    // Fall back gracefully if profile setup fails
                }
            }

            settings.apply {
                javaScriptEnabled = initialJsEnabled
                domStorageEnabled = !isPrivate
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                textZoom = initialTextZoom
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                safeBrowsingEnabled = true

                // Lock down local file, content URI, and geolocation access across ALL tabs
                allowFileAccess = false
                allowContentAccess = false
                allowFileAccessFromFileURLs = false
                allowUniversalAccessFromFileURLs = false
                setGeolocationEnabled(false)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    isAlgorithmicDarkeningAllowed = initialDarkWebPages
                }

                if (isPrivate) {
                    cacheMode = WebSettings.LOAD_NO_CACHE
                }

                // Layer 1: Native WebView image blocking
                loadsImagesAutomatically = false
                blockNetworkImage = true
            }

            // Block third-party cookies across all tabs (normal & private profile)
            if (useIsolatedProfile) {
                try {
                    WebViewCompat.getProfile(this).cookieManager.setAcceptThirdPartyCookies(this, false)
                } catch (_: Exception) {
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                }
            } else {
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
            }

            // Route file downloads to Android DownloadManager (confirmed via dialog in UI)
            setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                if (!url.isNullOrBlank()) {
                    callbacks.onDownloadRequested(url, userAgent, contentDisposition, mimetype)
                }
            }

            // Long-press link menu without interfering with normal text selection
            setOnLongClickListener { view ->
                val wv = view as? WebView ?: return@setOnLongClickListener false
                val result = wv.hitTestResult
                when (result.type) {
                    WebView.HitTestResult.SRC_ANCHOR_TYPE -> {
                        val url = result.extra
                        if (!url.isNullOrBlank() && WebViewSecurity.isAllowedNavigationScheme(url)) {
                            callbacks.onLinkLongPressed(url)
                            true
                        } else {
                            false
                        }
                    }
                    WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                        val handler = Handler(Looper.getMainLooper()) { msg ->
                            val href = msg.data.getString("url")
                            if (!href.isNullOrBlank() && WebViewSecurity.isAllowedNavigationScheme(href)) {
                                callbacks.onLinkLongPressed(href)
                            }
                            true
                        }
                        wv.requestFocusNodeHref(Message.obtain(handler))
                        true
                    }
                    else -> false
                }
            }

            addJavascriptInterface(
                BrowsoclastJsBridge { count ->
                    post { callbacks.onImageBlocked(count) }
                },
                "BrowsoclastBridge"
            )

            webViewClient = BrowsoclastWebViewClient(callbacks)

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    callbacks.onProgressChanged(newProgress)
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) {
                        callbacks.onTitleChanged(title)
                    }
                }

                override fun onPermissionRequest(request: PermissionRequest?) {
                    // Explicitly deny camera, microphone, MIDI, and DRM requests
                    request?.deny()
                }

                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?
                ) {
                    // Explicitly deny geolocation access
                    callback?.invoke(origin, false, false)
                }
            }
        }
    }

    /**
     * Deletes the isolated Private Tab profile (cookies, cache, storage) when the last
     * private tab closes or when burning all data.
     */
    fun wipePrivateProfile() {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            try {
                val store = ProfileStore.getInstance()
                store.getProfile(PRIVATE_PROFILE_NAME)?.let { profile ->
                    profile.cookieManager.removeAllCookies(null)
                    profile.cookieManager.flush()
                    profile.webStorage.deleteAllData()
                }
                store.deleteProfile(PRIVATE_PROFILE_NAME)
                return
            } catch (_: Exception) {
                // Fall through to session cookie cleanup
            }
        }
        CookieManager.getInstance().removeSessionCookies(null)
    }
}
