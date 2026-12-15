package com.example.browsoclast.ui.browser

import com.example.browsoclast.browser.UrlHelper

/**
 * Pure-Kotlin JSON serializer/deserializer for exporting and importing bookmarks
 * without external dependencies or Android-only JSON stubs.
 */
object BookmarkCodec {

    fun toJson(bookmarks: List<Bookmark>): String {
        val sb = StringBuilder()
        sb.append("[\n")
        bookmarks.forEachIndexed { index, bm ->
            sb.append("  {\n")
            sb.append("    \"title\": \"").append(escapeJson(bm.title)).append("\",\n")
            sb.append("    \"url\": \"").append(escapeJson(bm.url)).append("\",\n")
            sb.append("    \"subtitle\": \"").append(escapeJson(bm.subtitle)).append("\"\n")
            sb.append("  }")
            if (index < bookmarks.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("]\n")
        return sb.toString()
    }

    fun fromJson(raw: String): List<Bookmark> {
        val objectRegex = Regex("\\{([^{}]*)\\}")
        val fieldRegex = Regex("\"([^\"]+)\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")

        val seenUrls = linkedSetOf<String>()
        val result = mutableListOf<Bookmark>()

        for (objMatch in objectRegex.findAll(raw)) {
            val fields = mutableMapOf<String, String>()
            for (fieldMatch in fieldRegex.findAll(objMatch.groupValues[1])) {
                val key = unescapeJson(fieldMatch.groupValues[1])
                val value = unescapeJson(fieldMatch.groupValues[2])
                fields[key] = value
            }
            val url = fields["url"]?.trim().orEmpty()
            if (url.isNotBlank() &&
                (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) &&
                seenUrls.add(url)
            ) {
                val title = fields["title"]?.trim().orEmpty().ifBlank { UrlHelper.displayHost(url) }
                val subtitle = fields["subtitle"]?.trim().orEmpty().ifBlank { UrlHelper.displayHost(url) }
                result.add(Bookmark(title = title, url = url, subtitle = subtitle))
            }
        }
        return result
    }

    fun mergeBookmarks(existing: List<Bookmark>, imported: List<Bookmark>): List<Bookmark> {
        val existingUrls = existing.map { it.url }.toHashSet()
        val additions = imported.filter { it.url !in existingUrls }
        return existing + additions
    }

    internal fun escapeJson(value: String): String {
        val sb = StringBuilder(value.length)
        for (c in value) {
            when (c) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    internal fun unescapeJson(value: String): String {
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    '\\' -> sb.append('\\')
                    '"' -> sb.append('"')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    '/' -> sb.append('/')
                    else -> sb.append(value[i + 1])
                }
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }
}
