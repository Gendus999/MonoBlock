package com.example.blockblast.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URI
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

class AppUpdateManager(
    private val context: Context,
    private val versionManifestUrl: String = BuildConfig.GITHUB_VERSION_JSON_URL,
    private val currentVersionCode: Int = BuildConfig.VERSION_CODE
) {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Volatile
    private var activeDownloadCall: Call? = null

    private val updatesDir: File
        get() = File(context.cacheDir, UPDATES_DIR_NAME)

    fun cleanupStaleUpdates() {
        try {
            if (updatesDir.exists()) {
                updatesDir.listFiles()?.forEach { file ->
                    file.delete()
                }
            }
        } catch (_: Exception) {
            // Safe ignore on cache cleanup
        }
    }

    fun isConfigured(): Boolean {
        val url = versionManifestUrl.trim()
        return url.isNotEmpty() &&
            !url.contains("YOUR_GITHUB_USERNAME", ignoreCase = true) &&
            !url.contains("YOUR_REPO_NAME", ignoreCase = true) &&
            isAllowedGitHubUrl(url)
    }

    suspend fun checkForUpdate(): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("GitHub repo URL is not set yet. Update GITHUB_VERSION_JSON_URL first.")
            )
        }

        if (!isAllowedGitHubUrl(versionManifestUrl)) {
            return@withContext Result.failure(
                SecurityException("Update URL must use HTTPS on a trusted GitHub domain.")
            )
        }

        cleanupStaleUpdates()

        try {
            val request = Request.Builder()
                .url(versionManifestUrl)
                .header("Accept", "application/json")
                .header("Cache-Control", "no-cache")
                .build()

            client.newCall(request).execute().use { response ->
                if (!isAllowedGitHubUrl(response.request.url.toString())) {
                    return@withContext Result.failure(
                        SecurityException("Blocked redirect to untrusted host.")
                    )
                }

                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Could not reach GitHub (HTTP ${response.code}).")
                    )
                }

                val bodyString = response.body?.string().orEmpty()
                val info = parseUpdateManifest(bodyString)
                    ?: return@withContext Result.failure(
                        IllegalStateException("Invalid release/version.json format.")
                    )

                if (!isAllowedGitHubUrl(info.apkUrl)) {
                    return@withContext Result.failure(
                        SecurityException("APK download link must be an HTTPS GitHub URL.")
                    )
                }

                if (info.versionCode > currentVersionCode) {
                    Result.success(info)
                } else {
                    Result.success(null)
                }
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(e.message ?: "Failed to check for updates.")
            )
        }
    }

    suspend fun downloadUpdate(
        info: AppUpdateInfo,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!isAllowedGitHubUrl(info.apkUrl)) {
            return@withContext Result.failure(
                SecurityException("APK download URL must use HTTPS on GitHub.")
            )
        }

        val dir = updatesDir
        if (!dir.exists() && !dir.mkdirs()) {
            return@withContext Result.failure(
                IllegalStateException("Unable to create update cache directory.")
            )
        }

        val partFile = File(dir, "$APK_FILE_NAME.part")
        val targetFile = File(dir, APK_FILE_NAME)
        partFile.delete()
        targetFile.delete()

        val request = Request.Builder()
            .url(info.apkUrl)
            .header("Accept", "application/octet-stream")
            .build()

        val call = client.newCall(request)
        activeDownloadCall = call

        try {
            call.execute().use { response ->
                if (!isAllowedGitHubUrl(response.request.url.toString())) {
                    return@withContext Result.failure(
                        SecurityException("Blocked redirect to untrusted host.")
                    )
                }

                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Download failed (HTTP ${response.code}).")
                    )
                }

                val body = response.body
                    ?: return@withContext Result.failure(
                        IllegalStateException("Empty download response.")
                    )

                val totalBytes = body.contentLength()
                var bytesReadTotal = 0L
                var lastReportedPercent = -1
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        while (true) {
                            if (!coroutineContext.isActive) {
                                partFile.delete()
                                return@withContext Result.failure(
                                    IllegalStateException("Download cancelled.")
                                )
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            bytesReadTotal += read

                            if (totalBytes > 0L) {
                                val percent = ((bytesReadTotal * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (percent != lastReportedPercent) {
                                    lastReportedPercent = percent
                                    onProgress(percent)
                                }
                            }
                        }
                        output.flush()
                    }
                }

                if (!isValidApkFile(partFile)) {
                    partFile.delete()
                    return@withContext Result.failure(
                        IllegalStateException("Downloaded file is not a valid APK package.")
                    )
                }

                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }

                onProgress(100)
                Result.success(targetFile)
            }
        } catch (e: Exception) {
            partFile.delete()
            if (call.isCanceled()) {
                Result.failure(IllegalStateException("Download cancelled."))
            } else {
                Result.failure(IllegalStateException(e.message ?: "Download failed."))
            }
        } finally {
            if (activeDownloadCall === call) {
                activeDownloadCall = null
            }
        }
    }

    fun cancelDownload() {
        try {
            activeDownloadCall?.cancel()
        } catch (_: Exception) {
            // Ignore cancel errors
        }
    }

    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun launchApkInstaller(apkFile: File): Boolean {
        return try {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        private const val UPDATES_DIR_NAME = "updates"
        private const val APK_FILE_NAME = "MonoBlock.apk"

        private val ALLOWED_GITHUB_HOSTS = setOf(
            "github.com",
            "raw.githubusercontent.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com"
        )

        fun isAllowedGitHubUrl(rawUrl: String): Boolean {
            return try {
                val uri = URI(rawUrl.trim())
                val scheme = uri.scheme?.lowercase()
                val host = uri.host?.lowercase()
                scheme == "https" && host != null && host in ALLOWED_GITHUB_HOSTS
            } catch (_: Exception) {
                false
            }
        }

        fun parseUpdateManifest(jsonString: String): AppUpdateInfo? {
            return try {
                val obj = JSONObject(jsonString)
                val versionCode = obj.optInt("versionCode", -1)
                val versionName = obj.optString("versionName", "").trim()
                val apkUrl = obj.optString("apkUrl", "").trim()
                val notes = obj.optString("notes", "").trim()
                if (versionCode <= 0 || versionName.isEmpty() || apkUrl.isEmpty()) {
                    null
                } else {
                    AppUpdateInfo(
                        versionCode = versionCode,
                        versionName = versionName,
                        apkUrl = apkUrl,
                        notes = notes
                    )
                }
            } catch (_: Exception) {
                null
            }
        }

        fun isValidApkFile(file: File): Boolean {
            if (!file.exists() || file.length() < 4L) return false
            return try {
                FileInputStream(file).use { input ->
                    val header = ByteArray(4)
                    val read = input.read(header)
                    read == 4 &&
                        header[0] == 0x50.toByte() && // 'P'
                        header[1] == 0x4B.toByte() && // 'K'
                        header[2] == 0x03.toByte() &&
                        header[3] == 0x04.toByte()
                }
            } catch (_: Exception) {
                false
            }
        }
    }
}
