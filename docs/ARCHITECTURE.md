# Browsoclast Architecture

Browsoclast is a single-module Android application written in **Kotlin** and **Jetpack Compose (Material 3)** with zero third-party runtime dependencies beyond AndroidX Core, Lifecycle, Activity, and Compose.

---

## Package Structure

```text
app/src/main/kotlin/com/example/browsoclast/
├── MainActivity.kt                  # Entry point, ACTION_VIEW intent handling, Clear-on-Exit hooks
├── browser/
│   ├── ImageBlocker.kt              # 3-layer image blocker, Safe SVG allowlist, Reader Mode & Dark/Font CSS
│   ├── ContentBlocker.kt            # Adult content & custom user domain filter
│   ├── TrackerBlocker.kt            # Offline ad/analytics/tracker domain blocklist
│   ├── UrlHelper.kt                 # URL normalization, SearchEngine routing, tracking-param stripper
│   └── BrowsoclastWebView.kt        # WebViewClient, JS bridge, DownloadListener, long-press link handler
└── ui/
    ├── browser/
    │   ├── BrowserViewModel.kt      # Unidirectional StateFlow state for tabs, settings, history, downloads
    │   ├── BrowserScreen.kt         # Compose browser chrome, tabs, settings, Find, History, Downloads, Reader
    │   ├── BrowserPreferences.kt    # SharedPreferences persistence for settings & bookmarks
    │   ├── BookmarkCodec.kt         # Pure-Kotlin JSON serializer/merger for bookmark export & import
    │   ├── ReadingListStore.kt      # Local JSON file store for offline text snapshots
    │   ├── BrowserDownloadManager.kt# Android DownloadManager wrapper & local download record store
    │   └── HistoryStore.kt          # Local JSON file store for recent non-private history
    └── theme/
        ├── Color.kt                 # Editorial ink-and-paper, vermilion, and private-violet palettes
        ├── Theme.kt                 # Light & dark Material 3 color schemes
        └── Type.kt                  # Typography scale
```

---

## Core Engine Design

### 1. Three-Layer Zero-Image Pipeline (`ImageBlocker.kt` + `BrowsoclastWebView.kt`)
1. **WebView Settings**: `loadsImagesAutomatically = false`, `blockNetworkImage = true`, `mixedContentMode = MIXED_CONTENT_NEVER_ALLOW`, and `CookieManager.setAcceptThirdPartyCookies(view, false)` on every WebView.
2. **Network Interception (`shouldInterceptRequest`)**:
   - Evaluates `ContentBlocker` (adult + custom domains) → `403` blocked page/empty response.
   - Evaluates `TrackerBlocker` (subresource ad/tracker domains) → `204 No Content`.
   - Evaluates `ImageBlocker.isImageRequest` (`Sec-Fetch-Dest: image`, `Accept: image/*`, `data:image/*`, and 20+ image file extensions) → `204 No Content` for subresources or a text-only "Image Blocked" HTML page for direct main-frame image URLs.
3. **Live CSS & DOM Purge (`buildIconoclastScript`)**:
   - Injected at `onPageStarted`, `onPageCommitVisible`, and `onPageFinished`, backed by a `MutationObserver` for SPAs.
   - Hides `<img>`, `<picture>`, `<canvas>`, `<video>`, `input[type="image"]`, and strips `background-image`, `list-style-image`, `border-image`, and `mask-image`.
   - When **Safe UI Icons** is enabled, inline `<svg>` elements remain hidden by default until `isSafeUiIconSvg()` verifies zero embedded images/gradients/filters, `1–6` primitives, `≤ 900` path characters, `≤ 36px` explicit attributes, and UI context—then reveals them clamped in CSS to `max-width: 28px`, `max-height: 28px`, `transform: none`, and `filter: grayscale(1)`.

### 2. Local-Only Persistence
All user data stays strictly on-device with zero cloud accounts or telemetry:
- `SharedPreferences ("browsoclast_prefs")`: Browser settings, bookmarks, per-site JS overrides, custom blocked domains.
- `filesDir/reading_list.json`: Offline text-only article snapshots.
- `filesDir/history.json`: Up to 200 recent non-private visits (wiped by Burn and Clear-on-Exit).
- `filesDir/downloads.json`: Local index of `DownloadManager` IDs for live progress querying.

### 3. Release Optimization (`app/build.gradle.kts` & `app/proguard-rules.pro`)
- Release builds enable `isMinifyEnabled = true` and `isShrinkResources = true` (R8), keeping the signed APK around **1.4 MB**.
- `proguard-rules.pro` preserves `@JavascriptInterface` methods on `BrowsoclastJsBridge`.

---

## Testing

Pure-Kotlin logic is covered by fast JVM unit tests under `app/src/test/kotlin/com/example/browsoclast/`:
- `ImageBlockerTest.kt` — Image extensions, headers, `data:image/*`, safe SVG rules, Dark/Font CSS, Reader Mode.
- `ContentBlockerTest.kt` — Adult domains/TLDs/queries, legitimate domain false-positive checks, custom blocklist.
- `TrackerBlockerTest.kt` — Tracker subresource blocking and main-frame exclusions.
- `UrlHelperTest.kt` — Domain normalization, SearchEngine routing, tracking-parameter stripping, HTTP/HTTPS helpers.
- `BookmarkCodecTest.kt` — JSON export/import round-tripping and deduplicating merges.
- `BrowserViewModelTest.kt` — Tabs, private tabs, history exclusion, Burn, text zoom, per-site JS, downloads, and reading list.
