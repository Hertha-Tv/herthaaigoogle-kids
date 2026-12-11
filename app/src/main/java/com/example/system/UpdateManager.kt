package com.example.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.network.HttpClientProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class ReleaseInfo(
    val versionName: String,
    val versionCode: Long,
    val changelog: String,
    val apkUrl: String,
    val apkFileName: String,
    val sizeBytes: Long,
    val expectedSha256: String = "",
    val isUpdateAvailable: Boolean,
    val sourceLabel: String
)

sealed class UpdateDownloadState {
    data object Idle : UpdateDownloadState()
    data class Downloading(val percent: Int, val downloadedMb: Float, val totalMb: Float) : UpdateDownloadState()
    data class ReadyToInstall(val apkFile: File, val sha256: String, val checksumVerified: Boolean) : UpdateDownloadState()
    data class Failed(val message: String) : UpdateDownloadState()
}

class UpdateManager(private val context: Context) {

    private val client = HttpClientProvider.client

    suspend fun checkForUpdate(
        githubRepo: String,
        customManifestUrl: String
    ): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            if (customManifestUrl.isNotBlank()) {
                fetchFromCustomManifest(customManifestUrl.trim())
            } else {
                fetchFromGitHubReleases(githubRepo.trim().ifBlank { "Hertha-Tv/herthaaigoogle-releases" })
            }
        }
    }

    private fun fetchFromCustomManifest(manifestUrl: String): ReleaseInfo {
        val req = Request.Builder().url(manifestUrl).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Update-Manifest HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string().orEmpty())
            val remoteName = json.optString("versionName", "1.5")
            val remoteCode = json.optLong("versionCode", 0L)
            val changelog = json.optString("changelog", "Keine Änderungsnotizen hinterlegt.")
            val abis = Build.SUPPORTED_ABIS.toList()
            val abiUrls = json.optJSONObject("abiUrls")
            val apkUrl = when {
                abiUrls != null && abis.contains("arm64-v8a") && abiUrls.has("arm64-v8a") ->
                    abiUrls.getString("arm64-v8a")
                abiUrls != null && abis.contains("armeabi-v7a") && abiUrls.has("armeabi-v7a") ->
                    abiUrls.getString("armeabi-v7a")
                else -> json.optString("apkUrl")
            }
            if (apkUrl.isBlank()) error("Manifest enthält keine APK-Downloadadresse.")

            val sha = json.optString("sha256")
            val size = json.optLong("sizeBytes", 0L)
            val isNewer = isNewerVersion(remoteName, remoteCode)
            return ReleaseInfo(
                versionName = remoteName,
                versionCode = remoteCode,
                changelog = changelog,
                apkUrl = apkUrl,
                apkFileName = apkUrl.substringAfterLast("/", "HomeTV-$remoteName.apk"),
                sizeBytes = size,
                expectedSha256 = sha,
                isUpdateAvailable = isNewer,
                sourceLabel = "Manifest-Kanal"
            )
        }
    }

    private fun fetchFromGitHubReleases(repo: String): ReleaseInfo {
        val cleanRepo = repo.removePrefix("https://github.com/").trim('/')
        val req = Request.Builder()
            .url("https://api.github.com/repos/$cleanRepo/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("GitHub-Release-Abfrage fehlgeschlagen (HTTP ${resp.code}). Repository öffentlich & Release vorhanden?")
            }
            val json = JSONObject(resp.body?.string().orEmpty())
            val tag = json.optString("tag_name", "").removePrefix("v").trim()
            val title = json.optString("name", tag)
            val body = json.optString("body", "Neue HomeTV-Version verfügbar.")
            val assets = json.optJSONArray("assets") ?: JSONArray()

            val abis = Build.SUPPORTED_ABIS.toList()
            var chosenUrl = ""
            var chosenName = "HomeTV.apk"
            var chosenSize = 0L

            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name")
                if (!name.endsWith(".apk", ignoreCase = true)) continue
                val url = asset.optString("browser_download_url")
                val size = asset.optLong("size", 0L)

                val matchesArm64 = abis.contains("arm64-v8a") && name.contains("arm64", ignoreCase = true)
                val matchesArm32 = abis.contains("armeabi-v7a") &&
                    (name.contains("armeabi", ignoreCase = true) || name.contains("arm32", ignoreCase = true))

                if (matchesArm64 || matchesArm32 || chosenUrl.isBlank()) {
                    chosenUrl = url
                    chosenName = name
                    chosenSize = size
                    if (matchesArm64 || matchesArm32) break
                }
            }

            if (chosenUrl.isBlank()) {
                error("Release $title enthält keine .apk-Datei in den GitHub-Assets.")
            }

            val remoteVersion = tag.ifBlank { title }
            // Per-ABI releases list two checksums; pick the one for the chosen APK.
            val shaRegex = Regex("""([a-fA-F0-9]{64})""")
            fun shaAfter(marker: String): String {
                val idx = body.indexOf(marker, ignoreCase = true)
                return if (idx >= 0) {
                    shaRegex.find(body, idx)?.groupValues?.getOrNull(1).orEmpty()
                } else {
                    shaRegex.find(body)?.groupValues?.getOrNull(1).orEmpty()
                }
            }
            val shaMatch = when {
                chosenName.contains("armeabi", ignoreCase = true) -> shaAfter("armeabi")
                chosenName.contains("arm64", ignoreCase = true) -> shaAfter("arm64")
                else -> shaRegex.find(body)?.groupValues?.getOrNull(1).orEmpty()
            }
            return ReleaseInfo(
                versionName = remoteVersion,
                versionCode = parseVersionToCode(remoteVersion),
                changelog = body,
                apkUrl = chosenUrl,
                apkFileName = chosenName,
                sizeBytes = chosenSize,
                expectedSha256 = shaMatch,
                isUpdateAvailable = isNewerVersion(remoteVersion, parseVersionToCode(remoteVersion)),
                sourceLabel = "GitHub Releases ($cleanRepo)"
            )
        }
    }

    fun downloadApk(release: ReleaseInfo): Flow<UpdateDownloadState> = flow {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val safeFileName = release.apkFileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .takeIf { it.endsWith(".apk", ignoreCase = true) && it != ".apk" }
            ?: "hometv-update.apk"
        val targetFile = File(updatesDir, safeFileName)
        if (targetFile.exists()) targetFile.delete()

        val req = Request.Builder().url(release.apkUrl).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                emit(UpdateDownloadState.Failed("APK-Download fehlgeschlagen (HTTP ${resp.code})"))
                return@flow
            }
            val body = resp.body ?: run {
                emit(UpdateDownloadState.Failed("Leere Download-Antwort"))
                return@flow
            }

            val totalBytes = body.contentLength().takeIf { it > 0 } ?: release.sizeBytes
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            val buffer = ByteArray(16 * 1024)
            var lastEmitPercent = -1

            body.byteStream().use { input ->
                FileOutputStream(targetFile).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        val pct = if (totalBytes > 0) ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 100) else 0
                        if (pct != lastEmitPercent) {
                            lastEmitPercent = pct
                            emit(
                                UpdateDownloadState.Downloading(
                                    percent = pct,
                                    downloadedMb = downloaded / (1024f * 1024f),
                                    totalMb = if (totalBytes > 0) totalBytes / (1024f * 1024f) else 0f
                                )
                            )
                        }
                    }
                }
            }

            val computedSha = digest.digest().joinToString("") { "%02x".format(it) }
            val verified = release.expectedSha256.isBlank() ||
                computedSha.equals(release.expectedSha256, ignoreCase = true)

            if (!verified) {
                targetFile.delete()
                emit(UpdateDownloadState.Failed("SHA-256-Prüfsumme stimmt nicht überein!"))
            } else {
                emit(UpdateDownloadState.ReadyToInstall(targetFile, computedSha, release.expectedSha256.isNotBlank()))
            }
        }
    }.flowOn(Dispatchers.IO)

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }

    fun launchApkInstaller(apkFile: File): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun isNewerVersion(remoteName: String, remoteCode: Long): Boolean {
        if (remoteCode > BuildConfig.VERSION_CODE) return true
        val remoteParts = remoteName.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val localParts = BuildConfig.VERSION_NAME.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    private fun parseVersionToCode(version: String): Long {
        val nums = version.split(".").mapNotNull { it.filter(Char::isDigit).toLongOrNull() }
        return when (nums.size) {
            0 -> 0L
            1 -> nums[0] * 100000L
            2 -> nums[0] * 100000L + nums[1]
            else -> nums[0] * 100000L + nums[1] * 100L + nums[2]
        }
    }
}
