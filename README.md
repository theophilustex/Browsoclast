<p align="center">
  <img src="docs/images/hero-banner.jpg" alt="Browsoclast — Text-Only, Privacy-First Android Browser" width="100%" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-API%2026%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android API 26+" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin & Jetpack Compose" />
  <img src="https://img.shields.io/badge/Release%20APK-~1.4%20MB-E0473C?style=flat-square" alt="Release APK ~1.4 MB" />
  <img src="https://img.shields.io/badge/Raster%20Images-0%25%20Allowed-14171F?style=flat-square" alt="Zero Raster Images" />
</p>

**Browsoclast** (*Browser* + *Iconoclast*) is a lightweight (~1.4 MB), privacy-first, **text-only Android browser**. It keeps modern **JavaScript and CSS** working so pages lay out properly, while smashing every raster image (`.png`, `.jpg`, `.jpeg`, `.webp`, `.gif`, `.avif`, `<canvas>`, `<video>`, CSS `background-image`, and `data:image/*`) before it can ever be downloaded or displayed.

---

## Visual Overview

<p align="center">
  <img src="docs/images/screens-showcase.jpg" alt="Browsoclast UI Showcase — Home, Reader Mode, and Private Tab" width="100%" />
</p>

| Mode | Highlights |
| :--- | :--- |
| **Home & Bookmarks** | Clean editorial start screen with persistent local bookmarks and live **images smashed · trackers blocked** counters. |
| **Reader Mode & Dark Pages** | One-tap clutter stripping with custom fonts, live text zoom (50%–200%), and high-contrast dark mode for night reading. |
| **Private Tabs** | Distinct deep-violet chrome with disk cache, DOM storage, geolocation, and third-party cookies disabled—wiped cleanly on close. |

---

## Key Features

### Zero-Image Engine (Full CSS & JS)
- **Three-Layer Image Blocking**: Blocks images at the WebView settings layer, network interception layer, and live CSS/DOM `MutationObserver` layer—so no raster image or broken-image icon ever appears, even on dynamic SPAs.
- **Hybrid Safe UI Icons** *(toggleable in Settings)*: Keeps 100% of raster images blocked while allowing tiny (`≤ 28px`), monochrome, low-complexity inline `<svg>` UI icons (menus, arrows, search) and falling back to `aria-label`/`title` text on icon-only buttons.
- **Optional `[img: alt]` Placeholders**: Toggle text-only alt descriptions in Settings when you want to see what a blocked image represented.

### Privacy & Content Filtering
- **Tracker & Ad Network Blocker**: Offline blocklist for major analytics, telemetry, and ad networks, with live per-page and session counts in the **Iconoclast Shield** popup.
- **Automatic URL Tracking-Parameter Stripping**: Strips `utm_*`, `fbclid`, `gclid`, `si`, `igsh`, `mc_cid`, and similar parameters before loading or sharing links.
- **HTTPS-Only Warnings & Global 3rd-Party Cookie Blocking**: Third-party cookies are blocked across all tabs; unencrypted `http://` links trigger a warning dialog with **Try HTTPS** and **Load HTTP Anyway** options.
- **Built-In Adult Content Filter & Custom Domain Blocklist**: Blocks pornographic/adult domains, TLDs, and explicit search queries across the URL bar, links, redirects, and intents—plus lets you add your own custom blocked domains locally in Settings.
- **Private Tabs, Clear on Exit & Burn All Data**: One-tap **Burn All Data & Close Tabs** and optional **Clear Data on Exit** wipe cookies, cache, storage, and history.
- **Global & Per-Site JavaScript Controls**: Keep JS enabled globally or disable it globally/per-host inside Settings.

### Text-First Reading & Daily Ergonomics
- **Reader Mode**: Strips navbars, sidebars, footers, and cookie banners into a clean centered reading column.
- **Offline Reading List**: Save text-only snapshots of articles locally (~10–30 KB each) to read completely offline.
- **Typography Controls**: Live **Text Size** (`50%`–`200%`), **Page Font** override (*Page Default*, *Serif*, *Sans-Serif*, *Monospace*), and **Dark Mode for Web Pages**.
- **Configurable Search Engine**: Choose between *DuckDuckGo HTML* (default), *DuckDuckGo Lite*, *Brave Search*, *Startpage*, and *Wikipedia*.
- **Daily Browser Essentials**: Multi-tab switcher, auto-highlight URL bar on tap, **Find in Page**, long-press link menu (*Open in New Tab / Private Tab / Copy or Share Clean Link*), searchable **History** (excluding private tabs), **Downloads** via Android `DownloadManager` with live progress, and **Export / Import Bookmarks (JSON)**.

---

## How the 3-Layer Iconoclast Shield Works

<p align="center">
  <img src="docs/images/shield-architecture.jpg" alt="Browsoclast 3-Layer Iconoclast Shield Architecture" width="100%" />
</p>

```mermaid
flowchart LR
    A["URL / Clicked Link"] --> B["ContentBlocker & URL Cleaner\n(Adult + Custom Domains + Strip utm_*)"]
    B --> C{"HTTPS-Only Check"}
    C -- "http:// unapproved" --> W["HTTP Warning Dialog\n(Try HTTPS / Load Anyway)"]
    C -- "https:// or approved" --> D["Layer 1: WebView Settings\n(blockNetworkImage, No 3P Cookies)"]
    D --> E["Layer 2: shouldInterceptRequest\n(Block Images, Trackers, Adult Hosts)"]
    E --> F["Layer 3: CSS + MutationObserver\n(Purge DOM Images, Safe UI SVGs, Dark/Font CSS)"]
    F --> G["Pure Text Page · Full CSS & JS"]
```

---

## Building & Installing

### Prerequisites
- Android SDK (API 36 installed, `minSdk = 26`, `targetSdk = 35`)
- JDK 17

### Build Commands
```bash
# Run all unit tests
./gradlew testDebugUnitTest

# Build the R8-minified, resource-shrunk release APK (~1.4 MB)
./gradlew assembleRelease

# Build the debug APK
./gradlew assembleDebug
```

Built APKs are output to:
- Release: `app/build/outputs/apk/release/app-release.apk`
- Debug: `app/build/outputs/apk/debug/app-debug.apk`

To install on a connected Android device via `adb`:
```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

---

## Documentation

- **[User Guide](docs/USER_GUIDE.md)** — Walkthrough of every feature, setting, and privacy control.
- **[Architecture Guide](docs/ARCHITECTURE.md)** — Deep dive into the 3-layer image/tracker blocker, state management, local storage, and test suite.

<p align="center">
  <img src="docs/images/icon.svg" alt="Browsoclast App Icon" width="72" />
  <br />
  <sub><strong>Browsoclast</strong> — Pure text. Zero images. Lightweight & private.</sub>
</p>
