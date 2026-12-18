package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val version: String,
    val notes: String,
    val apkUrl: String?,
    val pageUrl: String
)

sealed interface UpdateCheck {
    data class Available(val release: ReleaseInfo) : UpdateCheck
    data object UpToDate : UpdateCheck
    data object Failed : UpdateCheck
}

object UpdateManager {
    private const val LATEST_URL = "https://api.github.com/repos/%s/releases/latest"

    private fun open(url: String): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 30000
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", "BlickCamera")
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        return conn
    }

    suspend fun check(): UpdateCheck = withContext(Dispatchers.IO) {
        try {
            val conn = open(LATEST_URL.format(BuildConfig.UPDATE_REPO))
            try {
                val code = conn.responseCode
                if (code == 404) return@withContext UpdateCheck.UpToDate
                if (code !in 200..299) return@withContext UpdateCheck.Failed
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name")
                if (tag.isBlank()) return@withContext UpdateCheck.UpToDate
                if (!isNewer(tag, BuildConfig.VERSION_NAME)) return@withContext UpdateCheck.UpToDate
                var apk: String? = null
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                            apk = asset.optString("browser_download_url")
                            break
                        }
                    }
                }
                UpdateCheck.Available(
                    ReleaseInfo(
                        version = tag.removePrefix("v"),
                        notes = json.optString("body").trim(),
                        apkUrl = apk,
                        pageUrl = json.optString("html_url")
                    )
                )
            } finally {
                conn.disconnect()
            }
        } catch (_: Exception) {
            UpdateCheck.Failed
        }
    }

    fun isNewer(remote: String, local: String): Boolean {
        val a = Regex("\\d+").findAll(remote).map { it.value.toLong() }.toList()
        val b = Regex("\\d+").findAll(local).map { it.value.toLong() }.toList()
        val size = maxOf(a.size, b.size)
        for (i in 0 until size) {
            val x = a.getOrElse(i) { 0L }
            val y = b.getOrElse(i) { 0L }
            if (x != y) return x > y
        }
        return false
    }

    suspend fun download(context: Context, url: String, onProgress: (Int) -> Unit): File? =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.cacheDir, "updates")
                dir.mkdirs()
                dir.listFiles()?.forEach { it.delete() }
                val file = File(dir, "blick-camera.apk")
                val conn = open(url)
                try {
                    if (conn.responseCode !in 200..299) return@withContext null
                    val total = conn.contentLengthLong
                    conn.inputStream.use { input ->
                        file.outputStream().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var read = 0L
                            var last = -1
                            while (true) {
                                val n = input.read(buffer)
                                if (n < 0) break
                                output.write(buffer, 0, n)
                                read += n
                                if (total > 0) {
                                    val percent = (read * 100 / total).toInt()
                                    if (percent != last) {
                                        last = percent
                                        onProgress(percent)
                                    }
                                }
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }
                file
            } catch (_: Exception) {
                null
            }
        }

    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun install(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
