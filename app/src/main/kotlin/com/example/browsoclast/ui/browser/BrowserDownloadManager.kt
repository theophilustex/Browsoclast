package com.example.browsoclast.ui.browser

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.URLUtil
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class DownloadRecord(
    val downloadId: Long,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val startedAtMillis: Long = System.currentTimeMillis()
)

enum class DownloadStatus {
    PENDING,
    RUNNING,
    PAUSED,
    SUCCESSFUL,
    FAILED,
    REMOVED
}

data class DownloadItemStatus(
    val record: DownloadRecord,
    val status: DownloadStatus,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L
)

/**
 * Lightweight local store + Android DownloadManager wrapper for initiating,
 * tracking, querying, and opening downloaded files.
 */
class BrowserDownloadManager(private val context: Context) {

    private val file = File(context.filesDir, "downloads.json")
    private val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

    fun loadRecords(): List<DownloadRecord> {
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val id = obj.optLong("downloadId", -1L)
                    val name = obj.optString("fileName", "")
                    if (id >= 0L && name.isNotBlank()) {
                        add(
                            DownloadRecord(
                                downloadId = id,
                                fileName = name,
                                url = obj.optString("url", ""),
                                mimeType = obj.optString("mimeType", "*/*"),
                                startedAtMillis = obj.optLong("startedAtMillis", 0L)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveRecords(records: List<DownloadRecord>) {
        try {
            val array = JSONArray()
            records.forEach { rec ->
                array.put(
                    JSONObject().apply {
                        put("downloadId", rec.downloadId)
                        put("fileName", rec.fileName)
                        put("url", rec.url)
                        put("mimeType", rec.mimeType)
                        put("startedAtMillis", rec.startedAtMillis)
                    }
                )
            }
            file.writeText(array.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
            // Ignore write errors gracefully
        }
    }

    fun enqueueDownload(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
        isPrivate: Boolean
    ): DownloadRecord? {
        val uri = try {
            Uri.parse(url)
        } catch (_: Exception) {
            return null
        }
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return null

        val guessedName = sanitizeFileName(
            URLUtil.guessFileName(url, contentDisposition, mimeType)
        )
        val resolvedMime = mimeType?.takeIf { it.isNotBlank() } ?: "application/octet-stream"

        val request = DownloadManager.Request(uri).apply {
            setTitle(guessedName)
            setDescription("Downloading via Browsoclast")
            setMimeType(resolvedMime)
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            if (!userAgent.isNullOrBlank()) {
                addRequestHeader("User-Agent", userAgent)
            }
            // Never attach cookies on Private Tabs or unencrypted http:// downloads
            if (!isPrivate && scheme == "https") {
                val cookies = CookieManager.getInstance().getCookie(url)
                if (!cookies.isNullOrBlank()) {
                    addRequestHeader("Cookie", cookies)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, guessedName)
            } else {
                setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, guessedName)
            }
        }

        val id = try {
            dm.enqueue(request)
        } catch (_: Exception) {
            return null
        }

        return DownloadRecord(
            downloadId = id,
            fileName = guessedName,
            url = url,
            mimeType = resolvedMime
        )
    }

    fun queryStatuses(records: List<DownloadRecord>): List<DownloadItemStatus> {
        if (records.isEmpty()) return emptyList()
        val ids = records.map { it.downloadId }.toLongArray()
        val statusMap = mutableMapOf<Long, Triple<DownloadStatus, Long, Long>>()

        try {
            val query = DownloadManager.Query().setFilterById(*ids)
            dm.query(query)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DownloadManager.COLUMN_ID)
                val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val downloadedIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)

                while (cursor.moveToNext()) {
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else -1L
                    val rawStatus = if (statusIdx >= 0) cursor.getInt(statusIdx) else -1
                    val downloaded = if (downloadedIdx >= 0) cursor.getLong(downloadedIdx) else 0L
                    val total = if (totalIdx >= 0) cursor.getLong(totalIdx) else -1L

                    val mapped = when (rawStatus) {
                        DownloadManager.STATUS_PENDING -> DownloadStatus.PENDING
                        DownloadManager.STATUS_RUNNING -> DownloadStatus.RUNNING
                        DownloadManager.STATUS_PAUSED -> DownloadStatus.PAUSED
                        DownloadManager.STATUS_SUCCESSFUL -> DownloadStatus.SUCCESSFUL
                        DownloadManager.STATUS_FAILED -> DownloadStatus.FAILED
                        else -> DownloadStatus.REMOVED
                    }
                    if (id >= 0L) {
                        statusMap[id] = Triple(mapped, downloaded, total)
                    }
                }
            }
        } catch (_: Exception) {
            // Fall back to unknown/removed status if query fails
        }

        return records.map { rec ->
            val info = statusMap[rec.downloadId]
            if (info != null) {
                DownloadItemStatus(
                    record = rec,
                    status = info.first,
                    bytesDownloaded = info.second,
                    totalBytes = info.third
                )
            } else {
                DownloadItemStatus(
                    record = rec,
                    status = DownloadStatus.REMOVED
                )
            }
        }
    }

    fun openDownload(record: DownloadRecord): Boolean {
        return try {
            val uri = dm.getUriForDownloadedFile(record.downloadId) ?: return false
            val mime = dm.getMimeTypeForDownloadedFile(record.downloadId) ?: record.mimeType
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open ${record.fileName}"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openSystemDownloads(): Boolean {
        return try {
            val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun removeDownload(downloadId: Long) {
        try {
            dm.remove(downloadId)
        } catch (_: Exception) {
            // Ignore if already removed
        }
    }

    companion object {
        fun sanitizeFileName(raw: String): String {
            val cleaned = raw.trim()
                .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                .trim('.')
            return cleaned.ifBlank { "download.bin" }
        }

        fun formatBytes(bytes: Long): String {
            if (bytes < 0L) return ""
            if (bytes < 1024L) return "$bytes B"
            val kb = bytes / 1024.0
            if (kb < 1024.0) return String.format("%.1f KB", kb)
            val mb = kb / 1024.0
            if (mb < 1024.0) return String.format("%.1f MB", mb)
            val gb = mb / 1024.0
            return String.format("%.2f GB", gb)
        }
    }
}
