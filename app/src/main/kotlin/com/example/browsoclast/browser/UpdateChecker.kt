package com.example.browsoclast.browser

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed class UpdateCheckResult {
    data class UpdateAvailable(
        val latestVersion: String,
        val releaseUrl: String
    ) : UpdateCheckResult()

    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

/**
 * Manual, on-demand update checker against GitHub Releases.
 * Never runs in the background—only executes when explicitly tapped in Settings.
 */
object UpdateChecker {

    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/theophilustex/Browsoclast/releases/latest"

    private const val FALLBACK_RELEASES_URL =
        "https://github.com/theophilustex/Browsoclast/releases/latest"

    suspend fun checkForUpdates(currentVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Browsoclast-Android")
            }

            val code = connection.responseCode
            if (code == 404) {
                return@withContext UpdateCheckResult.UpToDate(currentVersion)
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("GitHub returned HTTP $code")
            }

            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "").trim()
            val htmlUrl = json.optString("html_url", FALLBACK_RELEASES_URL).trim()
                .ifBlank { FALLBACK_RELEASES_URL }

            if (tagName.isEmpty()) {
                return@withContext UpdateCheckResult.Error("No release tag found")
            }

            if (isNewerVersion(currentVersion, tagName)) {
                UpdateCheckResult.UpdateAvailable(
                    latestVersion = tagName,
                    releaseUrl = htmlUrl
                )
            } else {
                UpdateCheckResult.UpToDate(currentVersion)
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("Could not reach GitHub")
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Compares dotted numeric version strings (e.g. "1.0" vs "v1.1.0").
     * Returns true strictly when [latestTag] is newer than [currentVersion].
     */
    fun isNewerVersion(currentVersion: String, latestTag: String): Boolean {
        val currentParts = parseVersionParts(currentVersion)
        val latestParts = parseVersionParts(latestTag)
        if (latestParts.isEmpty()) return false

        val maxLen = maxOf(currentParts.size, latestParts.size)
        for (i in 0 until maxLen) {
            val cur = currentParts.getOrElse(i) { 0 }
            val lat = latestParts.getOrElse(i) { 0 }
            if (lat > cur) return true
            if (lat < cur) return false
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split('.').mapNotNull { it.toIntOrNull() }
    }
}
