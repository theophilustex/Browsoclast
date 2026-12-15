package com.example.browsoclast.browser

import java.net.URI
import java.util.Locale

/**
 * Offline-first content filter that blocks pornographic/adult websites
 * across URL bar entries, clicked links, redirects, and subrequests.
 */
object ContentBlocker {

    private val BLOCKED_TLDS = setOf(
        "xxx", "porn", "sex", "adult"
    )

    private val BLOCKED_DOMAINS = setOf(
        "pornhub.com", "pornhubpremium.com",
        "xvideos.com", "xvideos2.com", "xvideos3.com",
        "xnxx.com", "xnxx2.com", "xnxx3.com",
        "xhamster.com", "xhamster2.com", "xhamster3.com", "xhamsterlive.com",
        "redtube.com", "youporn.com", "tube8.com",
        "spankbang.com", "eporner.com", "txxx.com", "hqporner.com",
        "beeg.com", "motherless.com", "youjizz.com", "jizzbunker.com",
        "brazzers.com", "bangbros.com", "naughtyamerica.com", "realitykings.com",
        "mofos.com", "digitalplayground.com", "evilangel.com", "vixen.com",
        "blacked.com", "tushy.com", "deeper.com", "slayed.com",
        "onlyfans.com", "fansly.com", "fancentro.com", "manyvids.com", "clips4sale.com",
        "chaturbate.com", "stripchat.com", "bongacams.com", "cam4.com",
        "livejasmin.com", "myfreecams.com", "camsoda.com", "flirt4free.com",
        "streamate.com", "imlive.com", "xlovecam.com",
        "rule34.xxx", "rule34.paheal.net", "rule34video.com",
        "e621.net", "nhentai.net", "hanime.tv", "hentaihaven.xxx", "hentaigasm.com",
        "tnaflix.com", "drtuber.com", "sunporno.com", "vporn.com",
        "porntrex.com", "pornone.com", "porndoe.com", "pornhd.com",
        "porntube.com", "pornerbros.com", "pornhits.com", "pornoxo.com",
        "pornzog.com", "porn300.com", "porn555.com", "pornid.xxx",
        "fuq.com", "fapello.com", "coomer.su", "coomer.party", "kemono.su",
        "literotica.com", "erome.com", "redgifs.com", "scrolller.com",
        "ixxx.com", "anyporn.com", "daftsex.com", "sxyprn.com", "efukt.com",
        "heavy-r.com", "javhd.com", "missav.com", "javguru.com", "supjav.com",
        "thisvid.com", "boyfriendtv.com", "gaymaletube.com", "ashemaletube.com",
        "cliphunter.com", "extremetube.com", "keezmovies.com", "moviefap.com",
        "nuvid.com", "sex.com", "slutload.com", "spankwire.com",
        "thumbzilla.com", "xtube.com", "4tube.com", "3movs.com",
        "alotporn.com", "analdin.com", "gotporn.com", "hdhole.com",
        "iceporn.com", "madthumbs.com", "nonktube.com", "ok.xxx",
        "realgfporn.com", "sexvid.xxx", "tubegalore.com", "vjav.com",
        "voyeurhit.com", "wetplace.com", "xbabe.com", "xozilla.com", "zbporn.com",
        "fapster.xxx", "fapvid.com", "hqporn.xxx", "inporn.com", "javbangers.com",
        "kink.com", "metart.com", "nubiles.net", "playboyplus.com", "penthouse.com",
        "hustler.com", "vivid.com", "wicked.com", "adultfriendfinder.com",
        "fling.com", "fetlife.com", "chaturbate.eu", "xhamster.desi"
    )

    // Unambiguous adult substrings inside hostnames (catches mirrors & niche adult domains)
    private val BLOCKED_HOST_SUBSTRINGS = listOf(
        "porn", "hentai", "xvideos", "xnxx", "xhamster", "redtube", "youporn",
        "chaturbate", "stripchat", "bongacams", "livejasmin", "myfreecams",
        "camsoda", "onlyfans", "spankbang", "brazzers", "bangbros", "rule34",
        "redgifs", "literotica", "nhentai", "hanime", "sexcam", "livecam",
        "camgirl", "camwhore", "nsfw", "erotica", "milf", "blowjob", "handjob",
        "creampie", "gangbang", "bukkake", "shemale", "cuckold", "dildo",
        "fapello", "javhd", "missav", "thisvid", "tnaflix", "drtuber", "xtube"
    )

    // Exact hostname labels (delimited by '.' or '-') that indicate adult sites
    private val BLOCKED_HOST_LABELS = setOf(
        "xxx", "sex", "sexy", "nude", "nudes", "naked", "boobs", "tits",
        "pussy", "cock", "dick", "anal", "bdsm", "fetish", "fap", "slut",
        "whore", "escort", "escorts", "hookup", "camgirls", "adult"
    )

    // Explicit adult search terms blocked when entered directly as search queries
    private val BLOCKED_QUERY_TERMS = setOf(
        "porn", "porno", "pornhub", "xvideos", "xnxx", "xhamster", "redtube",
        "youporn", "hentai", "xxx", "nsfw", "rule34", "chaturbate", "stripchat",
        "onlyfans", "brazzers", "spankbang", "nhentai", "redgifs", "blowjob",
        "handjob", "creampie", "gangbang", "bukkake", "milf", "erotica"
    )

    /**
     * Returns true if the URL points to a blocked pornographic/adult website
     * or matches any user-configured custom blocked domain.
     */
    fun isBlockedUrl(url: String, customBlockedDomains: Set<String> = emptySet()): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false

        val host = extractHost(trimmed) ?: return false
        return isBlockedHost(host) || isBlockedByCustomList(host, customBlockedDomains)
    }

    /**
     * Returns true if raw address-bar input (URL or search query) should be blocked.
     */
    fun isBlockedInput(rawInput: String, customBlockedDomains: Set<String> = emptySet()): Boolean {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return false

        // First check normalized URL host
        val normalized = UrlHelper.normalizeInput(trimmed)
        if (isBlockedUrl(normalized, customBlockedDomains)) return true

        // Check if user entered an explicit adult search query
        val tokens = trimmed.lowercase(Locale.ROOT)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotEmpty() }

        return tokens.any { it in BLOCKED_QUERY_TERMS }
    }

    /**
     * Normalizes a user-entered domain (e.g. "https://www.reddit.com/r/all" -> "reddit.com").
     */
    fun normalizeCustomDomain(raw: String): String {
        val trimmed = raw.trim().lowercase(Locale.ROOT)
        if (trimmed.isEmpty()) return ""
        val host = extractHost(trimmed) ?: return ""
        return host.removePrefix("www.").trimEnd('.')
    }

    internal fun isBlockedByCustomList(rawHost: String, customBlockedDomains: Set<String>): Boolean {
        if (customBlockedDomains.isEmpty()) return false
        val host = rawHost.lowercase(Locale.ROOT).trim().trimEnd('.')
        if (host.isEmpty()) return false
        for (entry in customBlockedDomains) {
            val domain = entry.lowercase(Locale.ROOT).trim().removePrefix("www.").trimEnd('.')
            if (domain.isEmpty()) continue
            if (host == domain || host.endsWith(".$domain")) return true
        }
        return false
    }

    internal fun isBlockedHost(rawHost: String): Boolean {
        val host = rawHost.lowercase(Locale.ROOT).trim().trimEnd('.')
        if (host.isEmpty()) return false

        // 1. Check TLD
        val tld = host.substringAfterLast('.', "")
        if (tld in BLOCKED_TLDS) return true

        // 2. Check exact domain or subdomain match against known adult domains
        if (host in BLOCKED_DOMAINS) return true
        for (domain in BLOCKED_DOMAINS) {
            if (host.endsWith(".$domain")) return true
        }

        // 3. Check unambiguous adult substrings in hostname
        for (token in BLOCKED_HOST_SUBSTRINGS) {
            if (host.contains(token)) return true
        }

        // 4. Check exact dot/hyphen-delimited hostname labels
        val labels = host.split('.', '-', '_')
        if (labels.any { it in BLOCKED_HOST_LABELS }) return true

        return false
    }

    internal fun extractHost(url: String): String? {
        return try {
            val candidate = if (url.contains("://")) url else "https://$url"
            URI(candidate).host?.lowercase(Locale.ROOT)
        } catch (_: Exception) {
            val withoutScheme = url.substringAfter("://", url)
            withoutScheme.substringBefore("/").substringBefore("?").substringBefore(":").lowercase(Locale.ROOT)
                .ifBlank { null }
        }
    }

    fun buildBlockedSiteHtml(url: String): String {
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
                <title>Site Blocked — Browsoclast</title>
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
                    .tag {
                        display: inline-block;
                        font-family: monospace;
                        font-size: 0.78rem;
                        color: #E0473C;
                        margin-bottom: 10px;
                    }
                    h1 {
                        margin: 0 0 8px 0;
                        font-size: 1.25rem;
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
                    <div class="tag">CONTENT FILTER</div>
                    <h1>Website Blocked</h1>
                    <p>Browsoclast blocks access to pornographic and adult websites.</p>
                    <div class="url">$safeUrl</div>
                    <button onclick="history.back()">Go Back</button>
                </div>
            </body>
            </html>
        """.trimIndent()
    }
}
