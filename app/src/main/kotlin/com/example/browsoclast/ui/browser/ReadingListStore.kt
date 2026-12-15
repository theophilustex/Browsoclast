package com.example.browsoclast.ui.browser

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class SavedArticle(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val savedAtMillis: Long = System.currentTimeMillis(),
    val textContent: String
)

/**
 * Lightweight local file store for text-only offline reading snapshots.
 */
class ReadingListStore(context: Context) {

    private val file = File(context.filesDir, "reading_list.json")

    fun load(): List<SavedArticle> {
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val title = obj.optString("title", "")
                    val url = obj.optString("url", "")
                    val text = obj.optString("textContent", "")
                    if (title.isNotBlank() && text.isNotBlank()) {
                        add(
                            SavedArticle(
                                id = obj.optString("id", UUID.randomUUID().toString()),
                                title = title,
                                url = url,
                                savedAtMillis = obj.optLong("savedAtMillis", 0L),
                                textContent = text
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(articles: List<SavedArticle>) {
        try {
            val array = JSONArray()
            articles.forEach { article ->
                array.put(
                    JSONObject().apply {
                        put("id", article.id)
                        put("title", article.title)
                        put("url", article.url)
                        put("savedAtMillis", article.savedAtMillis)
                        put("textContent", article.textContent)
                    }
                )
            }
            file.writeText(array.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
            // Ignore write errors gracefully
        }
    }
}
