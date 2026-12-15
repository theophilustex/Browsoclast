package com.example.browsoclast.browser

import java.net.URI
import java.util.Locale

/**
 * Compact, offline-first blocker for major ad networks, analytics, and cross-site trackers.
 */
object TrackerBlocker {

    private val TRACKER_DOMAINS = setOf(
        // Google ads & analytics
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "google-analytics.com", "googletagmanager.com", "googletagservices.com",
        "adservice.google.com", "pagead2.googlesyndication.com",
        // Meta / Facebook / Instagram tracking
        "connect.facebook.net", "pixel.facebook.com", "an.facebook.com",
        // Analytics, session replay, telemetry
        "hotjar.com", "hotjar.io", "scorecardresearch.com", "quantserve.com",
        "mixpanel.com", "segment.io", "segment.com", "amplitude.com",
        "fullstory.com", "mouseflow.com", "crazyegg.com", "clarity.ms",
        "newrelic.com", "nr-data.net", "bugsnag.com", "sentry-cdn.com",
        "chartbeat.com", "chartbeat.net", "parsely.com", "omtrdc.net",
        "demdex.net", "2o7.net", "optimizely.com", "heapanalytics.com",
        "kissmetrics.com", "matomo.cloud", "plausible.io",
        // Ad networks & programmatic exchanges
        "amazon-adsystem.com", "adnxs.com", "rubiconproject.com", "pubmatic.com",
        "openx.net", "criteo.com", "criteo.net", "taboola.com", "outbrain.com",
        "zedo.com", "advertising.com", "adroll.com", "casalemedia.com",
        "indexww.com", "lijit.com", "sharethrough.com", "spotxchange.com",
        "smartadserver.com", "tapad.com", "teads.tv", "triplelift.com",
        "yieldmo.com", "33across.com", "bidswitch.net", "bluekai.com",
        "rlcdn.com", "krxd.net", "exelator.com", "agkn.com", "moatads.com",
        "adsafeprotected.com", "doubleverify.com", "mediavine.com",
        "adthrive.com", "ezoic.net", "revcontent.com", "mgid.com",
        // Social / cross-site pixels
        "ads-twitter.com", "analytics.twitter.com", "static.ads-twitter.com",
        "bat.bing.com", "ads.linkedin.com", "px.ads.linkedin.com",
        "snap.licdn.com", "ct.pinterest.com", "trk.pinterest.com",
        "analytics.tiktok.com", "ads.tiktok.com", "sc-static.net",
        "tr.snapchat.com", "ads.reddit.com", "alb.reddit.com",
        // Data brokers & fingerprinting
        "branch.io", "app.link", "adjust.com", "appsflyer.com",
        "onesignal.com", "braze.com", "appboycdn.com", "klaviyo.com",
        "marketo.net", "mktoresp.com", "hubspot.com", "hs-analytics.net",
        "hs-scripts.com", "hsadspixel.net", "pardot.com"
    )

    fun isTrackerRequest(url: String, isForMainFrame: Boolean): Boolean {
        if (isForMainFrame) return false
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        val host = extractHost(trimmed) ?: return false
        if (host in TRACKER_DOMAINS) return true
        for (domain in TRACKER_DOMAINS) {
            if (host.endsWith(".$domain")) return true
        }
        return false
    }

    private fun extractHost(url: String): String? {
        return try {
            URI(url).host?.lowercase(Locale.ROOT)
        } catch (_: Exception) {
            val withoutScheme = url.substringAfter("://", url)
            withoutScheme.substringBefore("/").substringBefore("?").substringBefore(":")
                .lowercase(Locale.ROOT).ifBlank { null }
        }
    }
}
