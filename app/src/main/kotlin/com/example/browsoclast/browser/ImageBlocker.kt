package com.example.browsoclast.browser

import java.net.URI
import java.util.Locale

enum class PageFont(
    val displayName: String,
    val cssFamily: String?
) {
    DEFAULT("Page Default", null),
    SERIF("Serif (Book)", "Georgia, 'Noto Serif', 'Times New Roman', serif"),
    SANS("Sans-Serif", "system-ui, -apple-system, 'Roboto', sans-serif"),
    MONOSPACE("Monospace", "ui-monospace, 'Roboto Mono', monospace");

    companion object {
        fun fromName(name: String?): PageFont {
            return entries.firstOrNull { it.name == name } ?: DEFAULT
        }
    }
}

/**
 * Core iconoclast filter that classifies and blocks every image format and delivery vector
 * (network requests, data URIs, inline SVGs, canvas, CSS background-image, etc.)
 * while preserving HTML, CSS, and JavaScript.
 */
object ImageBlocker {

    private val IMAGE_EXTENSIONS = setOf(
        "png", "jpg", "jpeg", "gif", "webp", "avif", "bmp", "ico",
        "svg", "svgz", "tif", "tiff", "heic", "heif", "jxl", "apng",
        "cur", "jfif", "pjpeg", "pjp"
    )

    private val NON_IMAGE_DESTINATIONS = setOf(
        "document", "script", "style", "font", "worker", "sharedworker",
        "serviceworker", "manifest"
    )

    /**
     * Returns true if the request should be blocked as an image.
     */
    fun isImageRequest(
        url: String,
        isForMainFrame: Boolean,
        requestHeaders: Map<String, String> = emptyMap()
    ): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false

        val lower = trimmed.lowercase(Locale.ROOT)

        // Block inline data:image/* URIs always (including main frame)
        if (lower.startsWith("data:image/")) {
            return true
        }

        val headersLower = requestHeaders.entries.associate {
            it.key.lowercase(Locale.ROOT) to it.value.lowercase(Locale.ROOT).trim()
        }

        val secFetchDest = headersLower["sec-fetch-dest"]
        val accept = headersLower["accept"]

        // If the browser explicitly declares this is an image fetch, block it.
        if (!isForMainFrame && secFetchDest == "image") {
            return true
        }

        // If the browser explicitly declares a non-image subresource (JS, CSS, font, etc.), allow it.
        if (!isForMainFrame && secFetchDest != null && secFetchDest in NON_IMAGE_DESTINATIONS) {
            return false
        }

        // Subresource requests whose Accept header starts with image/ (e.g. "image/avif,image/webp,*/*")
        if (!isForMainFrame && accept != null && accept.startsWith("image/")) {
            return true
        }

        // Inspect URL path extension
        val path = extractPath(trimmed).lowercase(Locale.ROOT)
        val ext = extractExtension(path)

        if (ext != null && ext in IMAGE_EXTENSIONS) {
            // Allow HTML wiki pages like /wiki/File:Example.png when navigating in the main frame
            if (isForMainFrame && (path.contains("/wiki/") || path.contains("file:") || path.contains("image:"))) {
                return false
            }
            return true
        }

        return false
    }

    internal fun extractPath(url: String): String {
        return try {
            URI(url).path ?: ""
        } catch (_: Exception) {
            // Fallback for URLs with unencoded characters
            val withoutScheme = url.substringAfter("://", url)
            val afterHost = if (url.contains("://")) withoutScheme.substringAfter("/", "") else withoutScheme
            afterHost.substringBefore("?").substringBefore("#")
        }
    }

    internal fun extractExtension(path: String): String? {
        val lastSegment = path.substringAfterLast('/')
        if (lastSegment.isEmpty() || !lastSegment.contains('.')) return null
        return lastSegment.substringAfterLast('.').ifEmpty { null }
    }

    /**
     * CSS injected into every page to guarantee zero raster images, broken-image icons,
     * canvases, or CSS background images are ever displayed.
     * When UI Icons mode is enabled, only vetted, tiny, low-complexity inline SVGs
     * marked with data-browsoclast-icon="1" are allowed, clamped to <= 28px and monochrome.
     */
    const val ICONOCLAST_CSS: String = """
        img, picture, source, svg:not([data-browsoclast-icon="1"]), canvas, video,
        input[type="image"],
        object[type^="image/"],
        embed[type^="image/"],
        [role="img"]:not([data-browsoclast-icon="1"]) {
            display: none !important;
            visibility: hidden !important;
            width: 0 !important;
            height: 0 !important;
            max-width: 0 !important;
            max-height: 0 !important;
            min-width: 0 !important;
            min-height: 0 !important;
            opacity: 0 !important;
            pointer-events: none !important;
        }
        svg[data-browsoclast-icon="1"] {
            display: inline-block !important;
            visibility: visible !important;
            opacity: 1 !important;
            max-width: 28px !important;
            max-height: 28px !important;
            transform: none !important;
            filter: grayscale(1) !important;
        }
        *, *::before, *::after {
            background-image: none !important;
            list-style-image: none !important;
            border-image: none !important;
            border-image-source: none !important;
            mask-image: none !important;
            -webkit-mask-image: none !important;
        }
        .browsoclast-alt, .browsoclast-btn-label {
            display: inline-block !important;
            font-family: monospace !important;
            font-size: 0.78em !important;
            line-height: 1.3 !important;
            padding: 1px 5px !important;
            margin: 2px !important;
            border: 1px dashed currentColor !important;
            border-radius: 3px !important;
            opacity: 0.8 !important;
            text-decoration: none !important;
        }
    """

    /**
     * Optional high-contrast dark stylesheet for text-only night reading.
     */
    const val DARK_PAGE_CSS: String = """
        html, body {
            background-color: #14171F !important;
            color: #E8E3DA !important;
            color-scheme: dark !important;
        }
        main, article, section, div, header, nav, footer, aside,
        table, tr, td, ul, ol, li, dl, dd, dt, p, blockquote, form, dialog {
            background-color: #14171F !important;
            color: #E8E3DA !important;
            border-color: #323A4B !important;
        }
        h1, h2, h3, h4, h5, h6, strong, b {
            color: #F4EFE6 !important;
        }
        a, a * {
            color: #82B1FF !important;
        }
        a:visited, a:visited * {
            color: #C5A3FF !important;
        }
        pre, code, kbd, samp, th, input, textarea, select, button {
            background-color: #1C212D !important;
            color: #F4EFE6 !important;
            border-color: #3A4357 !important;
        }
        hr {
            border-color: #323A4B !important;
        }
    """

    fun buildFontOverrideCss(pageFont: PageFont): String {
        val family = pageFont.cssFamily ?: return ""
        return """
            html, body, p, li, td, th, div, span, a, blockquote,
            h1, h2, h3, h4, h5, h6, article, section, main {
                font-family: $family !important;
            }
            pre, code, kbd, samp {
                font-family: ui-monospace, 'Roboto Mono', monospace !important;
            }
        """.trimIndent()
    }

    /**
     * JavaScript injected on page load & commit to:
     * 1. Inject ICONOCLAST_CSS (plus optional DARK_PAGE_CSS and PageFont override).
     * 2. Strip image sources and inline data:image styles from existing & dynamically added DOM nodes.
     * 3. When allowUiIcons is true, allow only tiny (<= 28px), low-complexity, monochrome inline SVGs
     *    with zero embedded raster data, and fall back to aria-label/title text on icon-only buttons.
     * 4. Optionally display text-only [alt] badges where images had alt text.
     * 5. Report blocked DOM image elements back to the Android bridge.
     */
    fun buildIconoclastScript(
        showAltText: Boolean,
        allowUiIcons: Boolean = true,
        forceDarkPages: Boolean = false,
        pageFont: PageFont = PageFont.DEFAULT
    ): String {
        val combinedCss = buildString {
            append(ICONOCLAST_CSS)
            if (forceDarkPages) {
                append("\n")
                append(DARK_PAGE_CSS)
            }
            val fontCss = buildFontOverrideCss(pageFont)
            if (fontCss.isNotEmpty()) {
                append("\n")
                append(fontCss)
            }
        }
        val escapedCss = combinedCss
            .replace("\\", "\\\\")
            .replace("`", "\\`")
            .replace("\$", "\\\$")
        val showAltLiteral = if (showAltText) "true" else "false"
        val allowIconsLiteral = if (allowUiIcons) "true" else "false"
        val forceDarkLiteral = if (forceDarkPages) "true" else "false"

        return """
            (function() {
                try {
                    window.__browsoclastShowAlt = $showAltLiteral;
                    window.__browsoclastAllowUiIcons = $allowIconsLiteral;
                    window.__browsoclastForceDark = $forceDarkLiteral;

                    function ensureStyle() {
                        var root = document.head || document.documentElement;
                        if (!root) return;
                        if (!document.getElementById('browsoclast-iconoclast-style')) {
                            var style = document.createElement('style');
                            style.id = 'browsoclast-iconoclast-style';
                            style.textContent = `$escapedCss`;
                            root.appendChild(style);
                        }
                    }

                    function reportBlocked(delta) {
                        if (delta > 0 && window.BrowsoclastBridge && window.BrowsoclastBridge.onDomImagesBlocked) {
                            window.BrowsoclastBridge.onDomImagesBlocked(delta);
                        }
                    }

                    function parsePxAttr(val) {
                        if (!val) return null;
                        var m = String(val).trim().match(/^(\d+(?:\.\d+)?)(px)?$/i);
                        return m ? parseFloat(m[1]) : null;
                    }

                    function isSafeUiIconSvg(svg) {
                        if (!window.__browsoclastAllowUiIcons) return false;
                        if (!svg || !svg.querySelectorAll) return false;

                        // 1. Reject embedded images, foreignObject, gradients, filters, patterns, scripts
                        if (svg.querySelector('image, foreignObject, script, linearGradient, radialGradient, pattern, filter, mask, feImage')) {
                            return false;
                        }
                        var html = svg.innerHTML || '';
                        if (html.toLowerCase().indexOf('data:image') !== -1) {
                            return false;
                        }
                        // Reject external <use href="http..."> or data:
                        var uses = svg.querySelectorAll('use');
                        for (var u = 0; u < uses.length; u++) {
                            var href = uses[u].getAttribute('href') || uses[u].getAttribute('xlink:href') || '';
                            if (href && href.charAt(0) !== '#') return false;
                        }

                        // 2. Reject large explicit dimensions (illustrations/banners)
                        var wAttr = parsePxAttr(svg.getAttribute('width'));
                        var hAttr = parsePxAttr(svg.getAttribute('height'));
                        if ((wAttr !== null && wAttr > 36) || (hAttr !== null && hAttr > 36)) {
                            return false;
                        }

                        // 3. Enforce low geometric complexity (<= 6 primitives, <= 900 chars of path data)
                        var primitives = svg.querySelectorAll('path, circle, ellipse, rect, line, polyline, polygon');
                        if (primitives.length === 0 || primitives.length > 6) {
                            return false;
                        }
                        var totalPathLen = 0;
                        var paths = svg.querySelectorAll('path');
                        for (var p = 0; p < paths.length; p++) {
                            var d = paths[p].getAttribute('d') || '';
                            totalPathLen += d.length;
                            if (totalPathLen > 900) return false;
                        }

                        // 4. Require UI context (inside button/link/nav/header/etc., aria-hidden, or explicitly <= 24px)
                        var inUiControl = !!(svg.closest && svg.closest('button, a, nav, header, footer, summary, label, [role="button"], [role="menuitem"], [role="tab"], [role="link"]'));
                        var isAriaHidden = svg.getAttribute('aria-hidden') === 'true';
                        var isTinyExplicit = (wAttr !== null && wAttr <= 24 && hAttr !== null && hAttr <= 24);
                        return inUiControl || isAriaHidden || isTinyExplicit;
                    }

                    function addSemanticFallbackIfIconOnlyButton(node) {
                        if (!window.__browsoclastAllowUiIcons || !node || !node.closest) return;
                        var ctrl = node.closest('button, a, [role="button"], [role="menuitem"]');
                        if (!ctrl || ctrl.dataset.browsoclastLabeled === '1') return;

                        // If the control already has visible text or an allowed SVG icon, skip fallback
                        var existingText = (ctrl.textContent || '').replace(/\s+/g, ' ').trim();
                        if (existingText.length > 0) return;
                        if (ctrl.querySelector && ctrl.querySelector('svg[data-browsoclast-icon="1"]')) return;

                        var label =
                            (ctrl.getAttribute('aria-label') || '').trim() ||
                            (ctrl.getAttribute('title') || '').trim() ||
                            (node.getAttribute && (node.getAttribute('alt') || node.getAttribute('aria-label') || node.getAttribute('title') || '').trim()) ||
                            '';

                        if (!label && node.tagName && node.tagName.toUpperCase() === 'SVG' && node.querySelector) {
                            var titleEl = node.querySelector('title');
                            if (titleEl && titleEl.textContent) {
                                label = titleEl.textContent.trim();
                            }
                        }

                        if (label.length > 0) {
                            ctrl.dataset.browsoclastLabeled = '1';
                            var span = document.createElement('span');
                            span.className = 'browsoclast-btn-label';
                            span.textContent = label.slice(0, 24);
                            ctrl.appendChild(span);
                        }
                    }

                    function purgeNode(node) {
                        if (!node || node.nodeType !== 1) return 0;
                        var count = 0;
                        var tag = node.tagName ? node.tagName.toUpperCase() : '';

                        if (tag === 'IMG' || (tag === 'INPUT' && (node.type || '').toLowerCase() === 'image')) {
                            if (!node.dataset.browsoclastPurged) {
                                node.dataset.browsoclastPurged = '1';
                                count++;
                                if (window.__browsoclastShowAlt && node.alt && node.alt.trim().length > 0 && node.parentNode) {
                                    var badge = document.createElement('span');
                                    badge.className = 'browsoclast-alt';
                                    badge.textContent = '[img: ' + node.alt.trim().slice(0, 80) + ']';
                                    node.parentNode.insertBefore(badge, node.nextSibling);
                                }
                                addSemanticFallbackIfIconOnlyButton(node);
                            }
                            if (node.hasAttribute('src')) node.removeAttribute('src');
                            if (node.hasAttribute('srcset')) node.removeAttribute('srcset');
                        } else if (tag === 'SOURCE') {
                            if (node.hasAttribute('srcset')) node.removeAttribute('srcset');
                            if (node.hasAttribute('src')) node.removeAttribute('src');
                        } else if (tag === 'SVG') {
                            if (isSafeUiIconSvg(node)) {
                                node.dataset.browsoclastIcon = '1';
                            } else {
                                if (node.dataset.browsoclastIcon) delete node.dataset.browsoclastIcon;
                                if (!node.dataset.browsoclastPurged) {
                                    node.dataset.browsoclastPurged = '1';
                                    count++;
                                    addSemanticFallbackIfIconOnlyButton(node);
                                }
                            }
                        } else if (tag === 'CANVAS' || tag === 'PICTURE') {
                            if (!node.dataset.browsoclastPurged) {
                                node.dataset.browsoclastPurged = '1';
                                count++;
                            }
                        } else if (tag === 'VIDEO') {
                            if (node.hasAttribute('poster')) node.removeAttribute('poster');
                            if (!node.dataset.browsoclastPurged) {
                                node.dataset.browsoclastPurged = '1';
                                count++;
                            }
                        }

                        if (node.style && node.style.backgroundImage && node.style.backgroundImage !== 'none') {
                            node.style.setProperty('background-image', 'none', 'important');
                            if (!node.dataset.browsoclastBgPurged) {
                                node.dataset.browsoclastBgPurged = '1';
                                count++;
                            }
                        }
                        return count;
                    }

                    function sweep(root) {
                        if (!root || !root.querySelectorAll) return;
                        var total = purgeNode(root);
                        var els = root.querySelectorAll('img, picture, source, svg, canvas, video, input[type="image"], [style*="background"]');
                        for (var i = 0; i < els.length; i++) {
                            total += purgeNode(els[i]);
                        }
                        reportBlocked(total);
                    }

                    ensureStyle();
                    sweep(document.documentElement);

                    if (!window.__browsoclastObserverInstalled && document.documentElement) {
                        window.__browsoclastObserverInstalled = true;
                        var observer = new MutationObserver(function(mutations) {
                            ensureStyle();
                            var delta = 0;
                            for (var i = 0; i < mutations.length; i++) {
                                var m = mutations[i];
                                if (m.type === 'childList') {
                                    for (var j = 0; j < m.addedNodes.length; j++) {
                                        var added = m.addedNodes[j];
                                        if (added && added.nodeType === 1) {
                                            delta += purgeNode(added);
                                            if (added.querySelectorAll) {
                                                var nested = added.querySelectorAll('img, picture, source, svg, canvas, video, input[type="image"], [style*="background"]');
                                                for (var k = 0; k < nested.length; k++) {
                                                    delta += purgeNode(nested[k]);
                                                }
                                            }
                                        }
                                    }
                                } else if (m.type === 'attributes') {
                                    delta += purgeNode(m.target);
                                }
                            }
                            reportBlocked(delta);
                        });
                        observer.observe(document.documentElement, {
                            childList: true,
                            subtree: true,
                            attributes: true,
                            attributeFilter: ['src', 'srcset', 'style', 'poster']
                        });
                    }
                } catch (e) {}
            })();
        """.trimIndent()
    }

    /**
     * Builds a pure-JS Reader Mode script that extracts the main readable article
     * and strips navbars, sidebars, footers, sticky overlays, and page clutter.
     */
    fun buildReaderModeScript(forceDarkPages: Boolean, pageFont: PageFont): String {
        val bg = if (forceDarkPages) "#14171F" else "#F7F4EE"
        val fg = if (forceDarkPages) "#E8E3DA" else "#161A23"
        val muted = if (forceDarkPages) "#9AA5B8" else "#535D6F"
        val link = if (forceDarkPages) "#82B1FF" else "#0B57D0"
        val codeBg = if (forceDarkPages) "#1C212D" else "#EDE8DF"
        val font = pageFont.cssFamily ?: "Georgia, 'Noto Serif', serif"

        return """
            (function() {
                try {
                    var title = '';
                    var h1 = document.querySelector('article h1, main h1, h1');
                    if (h1 && h1.innerText) title = h1.innerText.trim();
                    if (!title) title = (document.title || 'Article').trim();

                    var root = document.querySelector('article') ||
                               document.querySelector('main') ||
                               document.querySelector('[role="main"]');

                    if (!root) {
                        var best = null;
                        var bestScore = 0;
                        var candidates = document.querySelectorAll('div, section');
                        for (var i = 0; i < candidates.length; i++) {
                            var el = candidates[i];
                            var ps = el.querySelectorAll('p');
                            if (ps.length < 2) continue;
                            var len = 0;
                            for (var j = 0; j < ps.length; j++) {
                                len += (ps[j].innerText || '').trim().length;
                            }
                            if (len > bestScore) {
                                bestScore = len;
                                best = el;
                            }
                        }
                        root = best || document.body;
                    }

                    var clone = root.cloneNode(true);
                    var junk = clone.querySelectorAll('script, style, nav, header, footer, aside, form, button, iframe, noscript, img, picture, svg, canvas, video, [role="navigation"], [role="banner"], [role="complementary"], [class*="cookie"], [id*="cookie"], [class*="share"], [class*="social"], [class*="newsletter"], [class*="sidebar"], [class*="comment"]');
                    for (var k = 0; k < junk.length; k++) {
                        if (junk[k].parentNode) junk[k].parentNode.removeChild(junk[k]);
                    }

                    var html = clone.innerHTML || '';
                    document.head.innerHTML = '<meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">' +
                        '<style>' +
                        'html, body { background: $bg !important; color: $fg !important; margin: 0; padding: 0; font-family: $font !important; line-height: 1.7; }' +
                        '.bc-reader { max-width: 680px; margin: 0 auto; padding: 20px 18px 56px; }' +
                        '.bc-reader-tag { font-family: monospace; font-size: 0.76rem; color: $muted; letter-spacing: 0.06em; margin-bottom: 8px; }' +
                        '.bc-reader h1 { font-size: 1.55em; line-height: 1.28; margin: 0 0 18px; }' +
                        '.bc-reader h2, .bc-reader h3 { line-height: 1.35; margin-top: 1.4em; }' +
                        '.bc-reader p, .bc-reader li { font-size: 1.04em; margin: 0 0 0.95em; }' +
                        '.bc-reader a { color: $link !important; }' +
                        '.bc-reader blockquote { border-left: 3px solid $muted; margin: 1em 0; padding: 4px 14px; color: $muted; }' +
                        '.bc-reader pre, .bc-reader code { background: $codeBg !important; padding: 2px 5px; border-radius: 4px; font-family: monospace !important; overflow-x: auto; }' +
                        '.bc-reader pre { padding: 12px; display: block; }' +
                        '</style>';

                    var safeTitle = title.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
                    document.body.innerHTML = '<div class="bc-reader"><div class="bc-reader-tag">READER MODE</div><h1>' + safeTitle + '</h1>' + html + '</div>';
                    window.scrollTo(0, 0);
                } catch (e) {}
            })();
        """.trimIndent()
    }

    /**
     * Extracts clean plain text from the current page for offline Reading List snapshots.
     */
    const val EXTRACT_ARTICLE_TEXT_SCRIPT: String = """
        (function() {
            try {
                var root = document.querySelector('article') ||
                           document.querySelector('main') ||
                           document.querySelector('[role="main"]') ||
                           document.body;
                if (!root) return '';
                var clone = root.cloneNode(true);
                var junk = clone.querySelectorAll('script, style, nav, footer, aside, noscript, img, svg, canvas, video');
                for (var i = 0; i < junk.length; i++) {
                    if (junk[i].parentNode) junk[i].parentNode.removeChild(junk[i]);
                }
                var text = (clone.innerText || clone.textContent || '').replace(/\n{3,}/g, '\n\n').trim();
                return text.slice(0, 120000);
            } catch (e) {
                return '';
            }
        })();
    """

    /**
     * Builds a pure-text HTML notice when a user directly opens an image URL in the main frame.
     */
    fun buildBlockedMainFrameHtml(url: String): String {
        val safeUrl = url
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
        return """
            <!doctype html>
            <html lang="en">
            <head>
                <meta charset="utf-8" />
                <meta name="viewport" content="width=device-width, initial-scale=1" />
                <title>Image Blocked — Browsoclast</title>
                <style>
                    body {
                        font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                        background: #14171F;
                        color: #F4EFE6;
                        margin: 0;
                        padding: 32px 24px;
                        line-height: 1.5;
                    }
                    .card {
                        max-width: 560px;
                        margin: 24px auto;
                        padding: 24px;
                        border: 1px solid #323A4B;
                        border-left: 4px solid #E0473C;
                        border-radius: 8px;
                        background: #1C212D;
                    }
                    h1 {
                        margin: 0 0 8px 0;
                        font-size: 1.25rem;
                        letter-spacing: 0.02em;
                    }
                    .tag {
                        display: inline-block;
                        font-family: monospace;
                        font-size: 0.78rem;
                        color: #E0473C;
                        margin-bottom: 10px;
                    }
                    .url {
                        font-family: monospace;
                        font-size: 0.82rem;
                        word-break: break-all;
                        color: #A7B3C6;
                        background: #14171F;
                        padding: 10px 12px;
                        border-radius: 6px;
                        margin: 14px 0 18px 0;
                    }
                    button {
                        background: #E0473C;
                        color: #F4EFE6;
                        border: none;
                        padding: 10px 18px;
                        border-radius: 6px;
                        font-size: 0.92rem;
                        font-weight: 600;
                        cursor: pointer;
                    }
                </style>
            </head>
            <body>
                <div class="card">
                    <div class="tag">ICONOCLAST SHIELD</div>
                    <h1>Image Blocked</h1>
                    <p>Browsoclast never downloads or displays images. This direct image resource was intercepted.</p>
                    <div class="url">$safeUrl</div>
                    <button onclick="history.back()">Go Back</button>
                </div>
            </body>
            </html>
        """.trimIndent()
    }
}
