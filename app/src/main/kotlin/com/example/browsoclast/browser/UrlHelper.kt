package com.example.browsoclast.browser

import java.net.URI
import java.net.URLEncoder
import java.util.Locale

enum class SearchEngine(
    val displayName: String,
    val queryUrlPrefix: String
) {
    DUCKDUCKGO_HTML("DuckDuckGo HTML", "https://html.duckduckgo.com/html/?kp=1&q="),
    DUCKDUCKGO_LITE("DuckDuckGo Lite", "https://lite.duckduckgo.com/lite/?kp=1&q="),
    BRAVE("Brave Search", "https://search.brave.com/search?safesearch=strict&q="),
    STARTPAGE("Startpage", "https://www.startpage.com/sp/search?q="),
    WIKIPEDIA("Wikipedia", "https://en.wikipedia.org/w/index.php?search=");

    companion object {
        fun fromName(name: String?): SearchEngine {
            return entries.firstOrNull { it.name == name } ?: DUCKDUCKGO_HTML
        }
    }
}

/**
 * Normalizes address-bar input into navigable URLs or search queries,
 * and strips common cross-site tracking query parameters.
 */
object UrlHelper {

    private val DOMAIN_REGEX = Regex(
        pattern = "^([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(:\\d+)?(/.*)?$"
    )

    private val LOCALHOST_OR_IP_REGEX = Regex(
        pattern = "^(localhost|\\d{1,3}(\\.\\d{1,3}){3})(:\\d+)?(/.*)?$",
        option = RegexOption.IGNORE_CASE
    )

    private val TRACKING_PARAM_PREFIXES = listOf(
        "utm_", "mtm_", "pk_", "hsa_", "oly_", "_hs"
    )

    private val TRACKING_PARAM_EXACT = setOf(
        "fbclid", "gclid", "dclid", "gbraid", "wbraid", "msclkid", "twclid",
        "yclid", "igshid", "igsh", "si", "mc_cid", "mc_eid", "mkt_tok",
        "ref_src", "ref_url", "vero_id", "s_cid", "spm", "icid",
        "ncid", "sr_share", "guccounter", "guce_referrer", "guce_referrer_sig",
        "_ga", "_gl", "trk", "trackingid"
    )

    fun normalizeInput(
        rawInput: String,
        stripTrackingParams: Boolean = true,
        searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO_HTML
    ): String {
        val input = rawInput.trim()
        if (input.isEmpty()) return ""

        val url = when {
            input.startsWith("http://", ignoreCase = true) ||
                input.startsWith("https://", ignoreCase = true) ||
                input.startsWith("about:", ignoreCase = true) -> input

            !input.contains(" ") && LOCALHOST_OR_IP_REGEX.matches(input) -> "http://$input"

            !input.contains(" ") && DOMAIN_REGEX.matches(input) -> "https://$input"

            else -> {
                val encoded = URLEncoder.encode(input, Charsets.UTF_8.name())
                return "${searchEngine.queryUrlPrefix}$encoded"
            }
        }

        return if (stripTrackingParams) stripTrackingParameters(url) else url
    }

    /**
     * Removes known tracking query parameters (utm_*, fbclid, gclid, si, etc.) while
     * preserving functional query parameters and fragments.
     */
    fun stripTrackingParameters(url: String): String {
        val trimmed = url.trim()
        val queryStart = trimmed.indexOf('?')
        if (queryStart == -1) return trimmed

        val fragmentStart = trimmed.indexOf('#', startIndex = queryStart)
        val base = trimmed.substring(0, queryStart)
        val query = if (fragmentStart == -1) {
            trimmed.substring(queryStart + 1)
        } else {
            trimmed.substring(queryStart + 1, fragmentStart)
        }
        val fragment = if (fragmentStart == -1) "" else trimmed.substring(fragmentStart)

        if (query.isEmpty()) return "$base$fragment"

        val kept = query.split('&').filter { pair ->
            if (pair.isEmpty()) return@filter false
            val key = pair.substringBefore('=').lowercase(Locale.ROOT)
            !isTrackingParam(key)
        }

        return if (kept.isEmpty()) {
            "$base$fragment"
        } else {
            "$base?${kept.joinToString("&")}$fragment"
        }
    }

    private fun isTrackingParam(keyLower: String): Boolean {
        if (keyLower in TRACKING_PARAM_EXACT) return true
        return TRACKING_PARAM_PREFIXES.any { keyLower.startsWith(it) }
    }

    fun isHttpUrl(url: String): Boolean = url.trim().startsWith("http://", ignoreCase = true)

    fun upgradeToHttps(url: String): String {
        val trimmed = url.trim()
        return if (trimmed.startsWith("http://", ignoreCase = true)) {
            "https://" + trimmed.substring(7)
        } else {
            trimmed
        }
    }

    fun extractHost(url: String): String {
        if (url.isBlank()) return ""
        return try {
            URI(url).host?.lowercase(Locale.ROOT).orEmpty()
        } catch (_: Exception) {
            val withoutScheme = url.substringAfter("://", url)
            withoutScheme.substringBefore("/").substringBefore("?").substringBefore(":")
                .lowercase(Locale.ROOT)
        }
    }

    fun displayHost(url: String): String {
        if (url.isBlank()) return "New Tab"
        return try {
            val uri = URI(url)
            val host = uri.host ?: return url
            host.removePrefix("www.")
        } catch (_: Exception) {
            url
        }
    }
}
