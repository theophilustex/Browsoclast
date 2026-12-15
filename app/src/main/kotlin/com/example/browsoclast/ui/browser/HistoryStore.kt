package com.example.browsoclast.ui.browser

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class HistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val visitedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Lightweight local file store for recent browsing history (non-private tabs only).
 */
class HistoryStore(context: Context) {

    private val file = File(context.filesDir, "history.json")

    fun load(): List<HistoryEntry> {
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val url = obj.optString("url", "")
                    if (url.isNotBlank()) {
                        add(
                            HistoryEntry(
                                id = obj.optString("id", UUID.randomUUID().toString()),
                                title = obj.optString("title", url),
                                url = url,
                                visitedAtMillis = obj.optLong("visitedAtMillis", 0L)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(entries: List<HistoryEntry>) {
        try {
            val array = JSONArray()
            entries.forEach { entry ->
                array.put(
                    JSONObject().apply {
                        put("id", entry.id)
                        put("title", entry.title)
                        put("url", entry.url)
                        put("visitedAtMillis", entry.visitedAtMillis)
                    }
                )
            }
            file.writeText(array.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
            // Ignore write errors gracefully
        }
    }

    fun clear() {
        try {
            if (file.exists()) file.delete()
        } catch (_: Exception) {
            // Ignore
        }
    }

    companion object {
        const val MAX_HISTORY_ENTRIES = 200

        fun formatRelativeTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
            if (timestampMillis <= 0L) return ""
            val diff = (nowMillis - timestampMillis).coerceAtLeast(0L)
            val minutes = diff / 60_000L
            val hours = diff / 3_600_000L
            val days = diff / 86_400_000L
            return when {
                minutes < 1L -> "Just now"
                minutes < 60L -> "${minutes}m ago"
                hours < 24L -> "${hours}h ago"
                days == 1L -> "Yesterday"
                days < 7L -> "${days}d ago"
                else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestampMillis))
            }
        }
    }
}
