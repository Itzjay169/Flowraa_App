package com.flowra.flowra.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.flowra.flowra.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

data class AppUpdateInfo(
    val version: String,
    val tagName: String,
    val apkFileName: String,
    val sizeBytes: Long,
    val publishedDate: String,
    val downloadUrl: String,
    val releaseUrl: String,
    val sha256: String = "",
) {
    val sizeMbLabel: String
        get() = if (sizeBytes > 0L) {
            String.format(java.util.Locale.US, "%.1f MB", sizeBytes / (1024.0 * 1024.0))
        } else {
            "APK"
        }
}

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(val currentVersion: String) : AppUpdateState
    data class Available(val info: AppUpdateInfo) : AppUpdateState
    data class Downloading(
        val info: AppUpdateInfo,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : AppUpdateState

    data class NeedsInstallPermission(val info: AppUpdateInfo, val apkFile: File) : AppUpdateState
    data class ReadyToInstall(val info: AppUpdateInfo, val apkFile: File) : AppUpdateState
    data class Error(val message: String, val fallbackUrl: String? = null) : AppUpdateState
}

/**
 * Checks GitHub Releases for newer Flowraa APKs, downloads them with progress
 * tracking + optional SHA-256 verification, and launches the Android installer.
 */
@Singleton
class AppUpdateManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate.asStateFlow()

    private var hasCheckedThisSession = false
    private var dismissedVersion: String? = null
    private var downloadJob: Job? = null

    fun checkForUpdatesIfNeeded() {
        if (hasCheckedThisSession) return
        hasCheckedThisSession = true
        checkForUpdates(manual = false)
    }

    fun checkForUpdates(manual: Boolean) {
        if (_state.value is AppUpdateState.Downloading || _state.value is AppUpdateState.Checking) {
            return
        }
        if (manual) {
            _state.value = AppUpdateState.Checking
        }

        scope.launch {
            val result = fetchLatestUpdate(BuildConfig.VERSION_NAME)
            result.onSuccess { info ->
                if (info != null) {
                    _availableUpdate.value = info
                    if (manual || dismissedVersion != info.version) {
                        _state.value = AppUpdateState.Available(info)
                    }
                } else {
                    _availableUpdate.value = null
                    if (manual) {
                        _state.value = AppUpdateState.UpToDate(BuildConfig.VERSION_NAME)
                    }
                }
            }.onFailure { err ->
                if (manual) {
                    _state.value = AppUpdateState.Error(
                        message = err.message ?: "Unable to reach GitHub Releases. Check your connection.",
                        fallbackUrl = RELEASES_PAGE_URL,
                    )
                }
            }
        }
    }

    fun downloadAndInstall(info: AppUpdateInfo) {
        if (_state.value is AppUpdateState.Downloading) return
        downloadJob?.cancel()
        downloadJob = scope.launch {
            try {
                val updatesDir = context.getExternalFilesDir("updates")
                    ?: File(context.cacheDir, "updates")
                if (!updatesDir.exists()) updatesDir.mkdirs()

                // Remove stale APK files before downloading the new one
                updatesDir.listFiles()?.forEach { file ->
                    if (file.isFile && file.name.endsWith(".apk")) file.delete()
                }

                val safeName = info.apkFileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val targetFile = File(updatesDir, safeName.ifBlank { "Flowraa-${info.tagName}.apk" })
                val totalExpected = info.sizeBytes

                _state.value = AppUpdateState.Downloading(info, 0f, 0L, totalExpected)

                val conn = openRedirectAwareConnection(info.downloadUrl)
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        throw IllegalStateException("Download failed (HTTP $code).")
                    }
                    val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: totalExpected
                    val digest = MessageDigest.getInstance("SHA-256")
                    var downloaded = 0L
                    var lastEmitMs = 0L

                    conn.inputStream.use { input ->
                        FileOutputStream(targetFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                digest.update(buffer, 0, read)
                                downloaded += read

                                val now = System.currentTimeMillis()
                                if (now - lastEmitMs >= 120L || (totalBytes > 0 && downloaded >= totalBytes)) {
                                    lastEmitMs = now
                                    val progress = if (totalBytes > 0L) {
                                        (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }
                                    _state.value = AppUpdateState.Downloading(info, progress, downloaded, totalBytes)
                                }
                            }
                        }
                    }

                    if (info.sha256.length == 64) {
                        val computed = digest.digest().joinToString("") { "%02x".format(it) }
                        if (!computed.equals(info.sha256, ignoreCase = true)) {
                            targetFile.delete()
                            throw IllegalStateException("Downloaded APK failed SHA-256 integrity verification.")
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                        !context.packageManager.canRequestPackageInstalls()
                    ) {
                        _state.value = AppUpdateState.NeedsInstallPermission(info, targetFile)
                    } else {
                        _state.value = AppUpdateState.ReadyToInstall(info, targetFile)
                        launchInstaller(targetFile)
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (err: Exception) {
                _state.value = AppUpdateState.Error(
                    message = err.message ?: "Update download failed.",
                    fallbackUrl = info.downloadUrl,
                )
            }
        }
    }

    fun installDownloaded(info: AppUpdateInfo, apkFile: File) {
        if (!apkFile.exists()) {
            downloadAndInstall(info)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            _state.value = AppUpdateState.NeedsInstallPermission(info, apkFile)
            openUnknownSourcesSettings()
            return
        }
        _state.value = AppUpdateState.ReadyToInstall(info, apkFile)
        launchInstaller(apkFile)
    }

    fun onAppResumed() {
        val current = _state.value
        if (current is AppUpdateState.NeedsInstallPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            context.packageManager.canRequestPackageInstalls()
        ) {
            if (current.apkFile.exists()) {
                _state.value = AppUpdateState.ReadyToInstall(current.info, current.apkFile)
                launchInstaller(current.apkFile)
            } else {
                _state.value = AppUpdateState.Available(current.info)
            }
        }
    }

    fun openUnknownSourcesSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    fun openDownloadInBrowser(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun dismiss() {
        val current = _state.value
        if (current is AppUpdateState.Available) {
            dismissedVersion = current.info.version
        }
        if (current !is AppUpdateState.Downloading) {
            _state.value = AppUpdateState.Idle
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        val info = _availableUpdate.value
        _state.value = if (info != null) AppUpdateState.Available(info) else AppUpdateState.Idle
    }

    private fun launchInstaller(apkFile: File) {
        runCatching {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure { err ->
            _state.value = AppUpdateState.Error(
                message = "Could not open installer: ${err.message}",
                fallbackUrl = _availableUpdate.value?.downloadUrl,
            )
        }
    }

    private fun fetchLatestUpdate(currentVersion: String): Result<AppUpdateInfo?> = runCatching {
        val conn = (URL(RELEASES_API_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Flowraa-Android/$currentVersion")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("GitHub returned HTTP $code.")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parseNewerReleaseJson(body, currentVersion)
        } finally {
            conn.disconnect()
        }
    }

    private fun openRedirectAwareConnection(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 10_000
                readTimeout = 25_000
                setRequestProperty("User-Agent", "Flowraa-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) throw IllegalStateException("Invalid redirect from GitHub.")
                currentUrl = URL(URL(currentUrl), loc).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects while downloading APK.")
    }

    companion object {
        const val RELEASES_API_URL =
            "https://api.github.com/repos/Itzjay169/Flowraa_App/releases?per_page=10"
        const val RELEASES_PAGE_URL =
            "https://github.com/Itzjay169/Flowraa_App/releases/latest"

        fun parseNewerReleaseJson(rawJson: String, currentVersion: String): AppUpdateInfo? {
            val releases = JSONArray(rawJson)
            for (i in 0 until releases.length()) {
                val rel = releases.optJSONObject(i) ?: continue
                if (rel.optBoolean("draft", false) || rel.optBoolean("prerelease", false)) continue

                val assets = rel.optJSONArray("assets") ?: continue
                var matchedName = ""
                var matchedUrl = ""
                var matchedSize = 0L
                var matchedDigest = ""

                for (j in 0 until assets.length()) {
                    val asset = assets.optJSONObject(j) ?: continue
                    val name = asset.optString("name", "")
                    val url = asset.optString("browser_download_url", "")
                    if (name.lowercase(java.util.Locale.US).endsWith(".apk") && url.startsWith("https://")) {
                        matchedName = name
                        matchedUrl = url
                        matchedSize = asset.optLong("size", 0L)
                        matchedDigest = asset.optString("digest", "")
                        break
                    }
                }
                if (matchedUrl.isEmpty()) continue

                val tagName = rel.optString("tag_name", "").trim()
                val version = normalizeVersion(tagName)
                if (compareVersions(version, currentVersion) <= 0) return null

                val published = rel.optString("published_at", "").take(10)
                val htmlUrl = rel.optString("html_url", RELEASES_PAGE_URL)
                val sha256 = extractSha256(matchedDigest, rel.optString("body", ""))

                return AppUpdateInfo(
                    version = version,
                    tagName = tagName,
                    apkFileName = matchedName,
                    sizeBytes = matchedSize,
                    publishedDate = published,
                    downloadUrl = matchedUrl,
                    releaseUrl = htmlUrl,
                    sha256 = sha256,
                )
            }
            return null
        }

        fun normalizeVersion(raw: String): String =
            raw.trim().removePrefix("v").removePrefix("V").substringBefore("-").substringBefore("+")

        fun compareVersions(candidate: String, current: String): Int {
            val a = normalizeVersion(candidate).split(".").map { it.toIntOrNull() ?: 0 }
            val b = normalizeVersion(current).split(".").map { it.toIntOrNull() ?: 0 }
            val maxLen = maxOf(a.size, b.size)
            for (idx in 0 until maxLen) {
                val av = a.getOrElse(idx) { 0 }
                val bv = b.getOrElse(idx) { 0 }
                if (av != bv) return av.compareTo(bv)
            }
            return 0
        }

        fun extractSha256(digest: String, body: String): String {
            val cleaned = digest.removePrefix("sha256:").removePrefix("SHA256:").trim().lowercase(java.util.Locale.US)
            if (cleaned.matches(Regex("^[a-f0-9]{64}$"))) return cleaned
            val match = Regex("sha-?256[^\\da-f]{0,20}([a-f0-9]{64})", RegexOption.IGNORE_CASE).find(body)
            return match?.groupValues?.getOrNull(1)?.lowercase(java.util.Locale.US) ?: ""
        }
    }
}
