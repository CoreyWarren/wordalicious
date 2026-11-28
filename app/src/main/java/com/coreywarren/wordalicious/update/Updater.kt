package com.coreywarren.wordalicious.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import com.coreywarren.wordalicious.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Checks GitHub for a newer build, downloads it and opens Android's installer.
 * Every GitHub build is published as a release named build-<number> with one file,
 * wordalicious.apk.
 */
object Updater {
    private const val REPO = "CoreyWarren/wordalicious"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO/releases/latest"
    const val PERMANENT_LINK = "https://github.com/$REPO/releases/latest/download/wordalicious.apk"

    data class Release(val build: Int, val apkUrl: String)

    val currentBuild: Int get() = BuildConfig.VERSION_CODE

    suspend fun fetchLatest(): Release? = withContext(Dispatchers.IO) {
        runCatching<Release?> {
            val connection = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
            }
            try {
                if (connection.responseCode != 200) return@runCatching null
                val json = JSONObject(connection.inputStream.bufferedReader().readText())
                val build = json.getString("tag_name").substringAfter("build-").toIntOrNull()
                    ?: return@runCatching null
                val assets = json.getJSONArray("assets")
                val apkUrl = (0 until assets.length())
                    .map { assets.getJSONObject(it) }
                    .firstOrNull { it.getString("name").endsWith(".apk") }
                    ?.getString("browser_download_url")
                    ?: return@runCatching null
                Release(build, apkUrl)
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    /** Downloads the APK into the app's cache. Progress is 0..1 when the size is known. */
    suspend fun download(context: Context, url: String, onProgress: (Float) -> Unit): File? =
        withContext(Dispatchers.IO) {
            runCatching<File?> {
                val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                dir.listFiles()?.forEach { it.delete() }
                val file = File(dir, "wordalicious.apk")
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                }
                try {
                    if (connection.responseCode !in 200..299) return@runCatching null
                    val total = connection.contentLengthLong
                    connection.inputStream.use { input ->
                        file.outputStream().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var done = 0L
                            var lastReported = -1
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                                done += read
                                if (total > 0) {
                                    val percent = (done * 100 / total).toInt()
                                    if (percent != lastReported) {
                                        lastReported = percent
                                        withContext(Dispatchers.Main) { onProgress(percent / 100f) }
                                    }
                                }
                            }
                        }
                    }
                    file
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
        }

    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Opens the "Install unknown apps" switch for this app. */
    fun openInstallPermission(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}

/** Update state for the screens. */
class UpdateController(private val context: Context, private val scope: CoroutineScope) {
    var latest by mutableStateOf<Updater.Release?>(null)
        private set
    var checking by mutableStateOf(false)
        private set
    /** Download progress 0..1 while downloading, otherwise null. */
    var progress by mutableStateOf<Float?>(null)
        private set
    var message by mutableStateOf<String?>(null)

    val currentBuild: Int get() = Updater.currentBuild
    val updateAvailable: Boolean get() = (latest?.build ?: 0) > currentBuild

    fun check(manual: Boolean) {
        if (checking) return
        scope.launch {
            checking = true
            val release = Updater.fetchLatest()
            checking = false
            if (release == null) {
                if (manual) message = "Couldn't reach GitHub. Check your connection."
            } else {
                latest = release
                if (manual && release.build <= currentBuild) message = "You have the newest build."
            }
        }
    }

    fun downloadAndInstall() {
        val release = latest ?: return
        if (progress != null) return
        if (!Updater.canInstall(context)) {
            message = "Turn on \"Allow from this source\" for Wordalicious, then come back and tap Update again."
            Updater.openInstallPermission(context)
            return
        }
        scope.launch {
            progress = 0f
            val file = Updater.download(context, release.apkUrl) { progress = it }
            progress = null
            if (file == null) {
                message = "Download failed. Try again."
            } else {
                Updater.install(context, file)
            }
        }
    }
}
