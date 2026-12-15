# Browsoclast User Guide

Welcome to **Browsoclast**—a lightweight, privacy-first, text-only Android browser.

---

## Navigation & Tabs

- **Address / Search Bar**: Tap the URL bar and everything inside is automatically highlighted so you can type a new domain or search query immediately. Tap again inside the text if you want to edit part of the existing URL.
- **Iconoclast Shield Pill** *(top-left of the address bar)*: Shows the live count of images smashed and trackers blocked on the current page. Tap it to open the **Iconoclast Shield Active** popup with page and session totals.
- **Bottom Bar**: Back, Forward, Home, **Tabs** counter button, and Overflow Menu (`⋮`).
- **Long-Press Any Link**: Press and hold any link on a page to **Open in New Tab**, **Open in Private Tab**, **Copy Clean Link**, or **Share Clean Link**.

---

## Private Browsing Tabs

Open a Private Tab from **Tabs → Private** or **`⋮ → New Private Tab`**:
- Chrome switches to a distinct **deep-violet** theme so you always know you are in private mode.
- Disk cache (`LOAD_NO_CACHE`), DOM storage, geolocation, and third-party cookies are disabled.
- Visits are **never recorded** in Browsing History.
- Closing a private tab clears its WebView history, cache, and form data, and wipes session cookies when the last private tab closes.

---

## Reading & Typography

- **Text Size**: Open `⋮` and tap **A-** / **100%** / **A+** at the top of the menu to adjust text zoom from `50%` to `200%` live across all tabs. Tap the percentage to reset to `100%`.
- **Reader Mode (`⋮ → Reader Mode`)**: Strips navbars, sidebars, footers, and cookie banners from articles and formats the text into a clean reading column. Tap `⋮ → Exit Reader Mode` to reload the original page.
- **Offline Reading List (`⋮ → Save to Reading List` / `⋮ → Reading List`)**: Saves a text-only snapshot of the current article locally so you can read it with zero internet connection.
- **Dark Mode for Web Pages (`⋮ → Settings → Scripts & Rendering`)**: Forces a dark obsidian background (`#14171F`) and warm ivory text (`#E8E3DA`) on bright websites for comfortable night reading.
- **Page Font (`⋮ → Settings → Page Font`)**: Override page fonts with **Page Default**, **Serif (Book)**, **Sans-Serif**, or **Monospace**.

---

## Privacy, Blocking & Settings (`⋮ → Settings`)

| Setting | What It Does |
| :--- | :--- |
| **Block Trackers & Ad Networks** | Blocks major analytics and ad domains offline via `shouldInterceptRequest`. |
| **Strip Tracking Parameters** | Removes `utm_*`, `fbclid`, `gclid`, `si`, `igsh`, `mc_cid`, and similar parameters from URLs and shared links. |
| **HTTPS-Only Warnings** | Warns before loading unencrypted `http://` addresses, offering **Try HTTPS** or **Load HTTP Anyway** (session exception). |
| **Clear Data on Exit** | Automatically wipes cookies, cache, WebStorage, and history when you leave or close Browsoclast. |
| **Burn All Data & Close Tabs** | One-tap immediate wipe of all open tabs, history, cookies, cache, and WebStorage. |
| **JavaScript (All Sites & Per-Site)** | Toggle JavaScript globally or override it for the currently open domain. |
| **Safe UI Icons** | Allows tiny (`≤ 28px`) monochrome inline `<svg>` UI icons and adds text labels to blocked icon-only buttons, while keeping all raster images blocked. |
| **Show `[alt]` Placeholders** | Shows text-only `[img: alt]` tags where images were removed. |
| **Search Engine** | Switch between DuckDuckGo HTML, DuckDuckGo Lite, Brave Search, Startpage, and Wikipedia. |
| **Custom Blocked Domains** | Add any domain (e.g. `reddit.com`) to block it across the URL bar, links, and redirects. |
| **Bookmarks Export / Import** | Export bookmarks to `browsoclast-bookmarks.json` or import and merge from a local JSON file. |

---

## History & Downloads

- **History (`⋮ → History`)**: View and filter your 200 most recent non-private visits, tap to reopen, delete individual entries, or **Clear All**.
- **Downloads (`⋮ → Downloads`)**: Tapping downloadable links saves files to your device's **Downloads** folder via Android's `DownloadManager`. Open `⋮ → Downloads` to watch live progress, tap completed files to open them, remove items, or jump to your **System Folder**.
