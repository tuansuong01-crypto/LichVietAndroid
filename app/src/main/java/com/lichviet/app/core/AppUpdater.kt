package com.lichviet.app.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.lichviet.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long
)

sealed class UpdateCheckResult {
    data class Available(val info: UpdateInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String, val latestVersion: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

object AppUpdater {
    const val REPO_OWNER = "tuansuong01-crypto"
    const val REPO_NAME = "LichVietAndroid"
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"

    fun currentVersion(): String = BuildConfig.VERSION_NAME

    /**
     * Compares two semver strings like "2.5.0" and "2.4.0".
     * Returns > 0 if [remote] is newer than [local].
     */
    fun compareVersions(remote: String, local: String): Int {
        val rParts = remote.trim().removePrefix("v").removePrefix("V")
            .split(".").map { it.toIntOrNull() ?: 0 }
        val lParts = local.trim().removePrefix("v").removePrefix("V")
            .split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    suspend fun checkForUpdate(): UpdateInfo? {
        return (checkForUpdateDetailed() as? UpdateCheckResult.Available)?.info
    }

    suspend fun checkForUpdateDetailed(): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "LichVietAndroid/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code != 200) {
                conn.disconnect()
                val hint = when (code) {
                    404 -> "HTTP 404 (repo đang Private hoặc chưa có Release)"
                    403 -> "HTTP 403 (vượt giới hạn GitHub API, thử lại sau)"
                    else -> "HTTP $code"
                }
                return@withContext UpdateCheckResult.Error(hint)
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "").trim()
            if (tagName.isEmpty()) {
                return@withContext UpdateCheckResult.Error("Không đọc được tag_name từ GitHub")
            }

            val remoteVersion = tagName.removePrefix("v").removePrefix("V")
            if (compareVersions(remoteVersion, BuildConfig.VERSION_NAME) <= 0) {
                return@withContext UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME, remoteVersion)
            }

            val assets = json.optJSONArray("assets")
                ?: return@withContext UpdateCheckResult.Error("Release $tagName chưa có file APK")
            var apkUrl = ""
            var apkName = "LichVietCaNhan-v$remoteVersion.apk"
            var apkSize = 0L
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "")
                    apkName = name
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
            if (apkUrl.isEmpty()) {
                return@withContext UpdateCheckResult.Error("Release $tagName không có file .apk")
            }

            UpdateCheckResult.Available(
                UpdateInfo(
                    versionName = remoteVersion,
                    tagName = tagName,
                    releaseNotes = json.optString("body", "").ifBlank { "Bản cập nhật mới sẵn sàng cài đặt." },
                    downloadUrl = apkUrl,
                    apkFileName = apkName,
                    apkSizeBytes = apkSize
                )
            )
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.localizedMessage ?: e.javaClass.simpleName)
        }
    }

    suspend fun downloadApk(
        context: Context,
        updateInfo: UpdateInfo,
        onProgress: (Int) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            // Clean up old downloaded APKs
            updatesDir.listFiles()?.forEach { it.delete() }
            val targetFile = File(updatesDir, updateInfo.apkFileName)

            var currentUrl = updateInfo.downloadUrl
            var conn: HttpURLConnection? = null
            var redirects = 0
            while (redirects < 5) {
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = true
                    connectTimeout = 12000
                    readTimeout = 30000
                    setRequestProperty("User-Agent", "LichVietAndroid/${BuildConfig.VERSION_NAME}")
                }
                val code = conn.responseCode
                if (code in 301..308) {
                    val loc = conn.getHeaderField("Location") ?: break
                    conn.disconnect()
                    currentUrl = loc
                    redirects++
                } else {
                    break
                }
            }

            if (conn == null || conn.responseCode != 200) return@runCatching null

            val totalBytes = if (conn.contentLengthLong > 0) conn.contentLengthLong else updateInfo.apkSizeBytes
            var downloaded = 0L
            var lastPercent = -1

            conn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        downloaded += bytesRead
                        if (totalBytes > 0) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastPercent) {
                                lastPercent = pct
                                withContext(Dispatchers.Main) { onProgress(pct) }
                            }
                        }
                    }
                    output.flush()
                }
            }
            conn.disconnect()
            if (targetFile.exists() && targetFile.length() > 100_000L) targetFile else null
        }.getOrNull()
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(permIntent)
            return false
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }
}
