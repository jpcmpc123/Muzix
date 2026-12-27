package com.maxrave.simpmusic.expect

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.maxrave.domain.data.model.update.ReleaseAsset
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.BuildKonfig
import com.maxrave.simpmusic.utils.ApkResumePlan
import com.maxrave.simpmusic.utils.isAllowedUpdateDownloadUrl
import com.maxrave.simpmusic.utils.isRetryableApkDownloadError
import com.maxrave.simpmusic.utils.resolveApkDownloadResumePlan
import com.maxrave.simpmusic.utils.versionedApkPartFileName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.koin.mp.KoinPlatform.getKoin
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private const val TAG = "InAppUpdater"
private const val UPDATES_SUBDIR = "updates"
private const val STREAM_BUFFER_BYTES = 32 * 1024
private const val PROGRESS_EMIT_INTERVAL_MS = 150L
private const val MAX_DOWNLOAD_ATTEMPTS = 4

private fun appContext(): Context = getKoin().get()

private fun activityOrAppContext(): Context =
    runCatching { getKoin().get<AppCompatActivity>() }.getOrElse { appContext() }

private fun updatesDirectory(context: Context): File =
    File(context.cacheDir, UPDATES_SUBDIR).apply {
        if (!exists()) mkdirs()
    }

private fun sanitizeApkFileName(rawName: String): String {
    val base = rawName.substringAfterLast('/').substringAfterLast('\\')
    return base.replace(Regex("[^A-Za-z0-9._-]"), "_")
}

private fun File.sha256Hex(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(STREAM_BUFFER_BYTES)
    inputStream().use { input ->
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

actual fun supportsInAppApkUpdate(): Boolean = BuildKonfig.isFullBuild

actual fun deviceSupportedAbis(): List<String> = Build.SUPPORTED_ABIS.toList()

actual suspend fun downloadApkUpdate(
    asset: ReleaseAsset,
    onState: (InAppUpdateState) -> Unit,
): Result<String> =
    withContext(Dispatchers.IO) {
        if (!isAllowedUpdateDownloadUrl(asset.downloadUrl)) {
            Logger.e(TAG, "Rejected unsupported update URL for ${asset.name}")
            return@withContext Result.failure(IllegalArgumentException("Unsupported update URL"))
        }
        val context = appContext()
        val safeName = sanitizeApkFileName(asset.name)
        val dir = updatesDirectory(context)
        val targetFile = File(dir, safeName)
        val partFileName =
            versionedApkPartFileName(
                safeApkName = safeName,
                downloadUrl = asset.downloadUrl,
                expectedSha256 = asset.sha256,
                expectedSizeBytes = asset.sizeBytes,
            )
        val tempFile = File(dir, partFileName)

        cleanupOldUpdateApks(keepFileName = safeName)
        // Clean orphaned .part files from previous versions/URLs while keeping this version's .part.
        dir.listFiles()?.forEach { candidate ->
            if (candidate.isFile && candidate.name.endsWith(".part") && candidate.name != partFileName) {
                candidate.delete()
            }
        }

        // Reuse already verified APK if the user tapped download again or resumed after permission grant.
        if (targetFile.isFile && targetFile.length() > 0L) {
            val expectedSha = asset.sha256
            val reusable =
                if (!expectedSha.isNullOrBlank()) {
                    targetFile.sha256Hex().equals(expectedSha, ignoreCase = true)
                } else {
                    asset.sizeBytes <= 0L || targetFile.length() == asset.sizeBytes
                }
            if (reusable) {
                Logger.i(TAG, "Reusing cached verified APK: $safeName (${targetFile.length()} bytes)")
                return@withContext Result.success(targetFile.absolutePath)
            }
            targetFile.delete()
        }

        if (tempFile.isFile && asset.sizeBytes > 0L && tempFile.length() > asset.sizeBytes) {
            tempFile.delete()
        }

        // Dedicated OkHttpClient with callTimeout = 0 (unlimited total stream duration) and generous
        // readTimeout for ~45 MB APKs over mobile networks, combined with HTTP Range resumption.
        val client =
            OkHttpClient
                .Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .callTimeout(0, TimeUnit.MILLISECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .retryOnConnectionFailure(true)
                .build()

        var activeCall: Call? = null
        var retriedCleanAfterCorruptResume = false
        var lastError: Exception? = null
        try {
            var attempt = 1
            while (attempt <= MAX_DOWNLOAD_ATTEMPTS) {
                coroutineContext.ensureActive()
                val existingBytes = if (tempFile.isFile) tempFile.length().coerceAtLeast(0L) else 0L
                val requestBuilder =
                    Request
                        .Builder()
                        .url(asset.downloadUrl)
                        .header("User-Agent", "Muzix")
                        .header("Accept", "application/octet-stream")
                if (existingBytes > 0L) {
                    requestBuilder.header("Range", "bytes=$existingBytes-")
                }
                val call = client.newCall(requestBuilder.build())
                activeCall = call
                var usedResume = false
                try {
                    if (existingBytes > 0L) {
                        Logger.i(
                            TAG,
                            "Resuming APK download (attempt $attempt/$MAX_DOWNLOAD_ATTEMPTS): ${asset.name} from $existingBytes / ${asset.sizeBytes} bytes",
                        )
                    } else {
                        Logger.i(
                            TAG,
                            "Starting APK download (attempt $attempt/$MAX_DOWNLOAD_ATTEMPTS): ${asset.name} (${asset.sizeBytes} bytes)",
                        )
                    }

                    var totalBytes = asset.sizeBytes.coerceAtLeast(0L)
                    var downloadedBytes = existingBytes
                    var shouldResetAndRetry = false

                    call.execute().use { response ->
                        val code = response.code
                        if (code !in 200..299 && code != 416) {
                            if (code == 404 || code == 410) {
                                tempFile.delete()
                            }
                            throw IOException("HTTP $code")
                        }
                        val body = response.body
                        val contentLength = body?.contentLength() ?: -1L
                        val plan =
                            resolveApkDownloadResumePlan(
                                httpCode = code,
                                existingBytes = existingBytes,
                                contentLength = contentLength,
                                contentRange = response.header("Content-Range"),
                                expectedSizeBytes = asset.sizeBytes,
                            )
                        when (plan) {
                            is ApkResumePlan.AlreadyComplete -> {
                                totalBytes = plan.totalBytes
                                downloadedBytes = existingBytes
                                usedResume = true
                            }

                            ApkResumePlan.ResetAndRetry -> {
                                tempFile.delete()
                                shouldResetAndRetry = true
                            }

                            is ApkResumePlan.RestartFromZero,
                            is ApkResumePlan.ResumeAppend,
                            -> {
                                val append = plan is ApkResumePlan.ResumeAppend
                                usedResume = append
                                val startOffset =
                                    when (plan) {
                                        is ApkResumePlan.ResumeAppend -> plan.startOffsetBytes
                                        is ApkResumePlan.RestartFromZero -> 0L
                                        else -> 0L
                                    }
                                totalBytes =
                                    when (plan) {
                                        is ApkResumePlan.ResumeAppend -> plan.totalBytes
                                        is ApkResumePlan.RestartFromZero -> plan.totalBytes
                                        else -> totalBytes
                                    }
                                downloadedBytes = startOffset
                                val responseBody = body ?: throw IOException("Empty response body")
                                val buffer = ByteArray(STREAM_BUFFER_BYTES)
                                var lastEmitMs = 0L
                                var lastPercent = -1

                                onState(
                                    InAppUpdateState.Downloading(
                                        assetName = asset.name,
                                        downloadedBytes = downloadedBytes,
                                        totalBytes = totalBytes,
                                        progress =
                                            if (totalBytes > 0L) {
                                                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                            } else {
                                                null
                                            },
                                    ),
                                )

                                responseBody.byteStream().use { input ->
                                    FileOutputStream(tempFile, append).buffered(STREAM_BUFFER_BYTES).use { out ->
                                        while (true) {
                                            coroutineContext.ensureActive()
                                            val count = input.read(buffer)
                                            if (count == -1) break
                                            if (count == 0) continue
                                            out.write(buffer, 0, count)
                                            downloadedBytes += count

                                            val nowMs = System.currentTimeMillis()
                                            val percent =
                                                if (totalBytes > 0L) {
                                                    ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                                } else {
                                                    -1
                                                }
                                            val progressedEnough =
                                                percent != lastPercent || (nowMs - lastEmitMs) >= PROGRESS_EMIT_INTERVAL_MS
                                            if (progressedEnough) {
                                                lastEmitMs = nowMs
                                                lastPercent = percent
                                                onState(
                                                    InAppUpdateState.Downloading(
                                                        assetName = asset.name,
                                                        downloadedBytes = downloadedBytes,
                                                        totalBytes = totalBytes,
                                                        progress =
                                                            if (totalBytes > 0L) {
                                                                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                                            } else {
                                                                null
                                                            },
                                                    ),
                                                )
                                            }
                                        }
                                        out.flush()
                                    }
                                }
                            }
                        }
                    }

                    if (shouldResetAndRetry) {
                        attempt++
                        continue
                    }

                    val actualSize = tempFile.length()
                    if (actualSize <= 0L) {
                        throw IOException("Empty APK file")
                    }

                    onState(InAppUpdateState.Verifying(assetName = asset.name))

                    val expectedSha = asset.sha256
                    if (!expectedSha.isNullOrBlank()) {
                        val actualSha = tempFile.sha256Hex()
                        if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                            tempFile.delete()
                            if (usedResume && !retriedCleanAfterCorruptResume) {
                                retriedCleanAfterCorruptResume = true
                                Logger.w(
                                    TAG,
                                    "SHA-256 mismatch after resumed download for ${asset.name}; deleting .part and retrying cleanly from 0",
                                )
                                continue
                            }
                            throw IOException("SHA-256 mismatch")
                        }
                    } else if (totalBytes > 0L && actualSize != totalBytes) {
                        if (actualSize > totalBytes) {
                            tempFile.delete()
                        }
                        throw IOException("Incomplete download ($actualSize / $totalBytes)")
                    }

                    if (targetFile.exists()) {
                        targetFile.delete()
                    }
                    if (!tempFile.renameTo(targetFile)) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                    }
                    Logger.i(TAG, "APK verified and saved: $safeName ($actualSize bytes)")
                    return@withContext Result.success(targetFile.absolutePath)
                } catch (e: CancellationException) {
                    call.cancel()
                    tempFile.delete()
                    Logger.i(TAG, "APK download cancelled: ${asset.name}")
                    throw e
                } catch (e: Exception) {
                    call.cancel()
                    lastError = e
                    val retryable = isRetryableApkDownloadError(e) && attempt < MAX_DOWNLOAD_ATTEMPTS
                    if (retryable) {
                        val backoffMs = 1_000L shl (attempt - 1)
                        val detail = e.message?.takeIf { it.isNotBlank() } ?: e::class.simpleName ?: "Unknown error"
                        Logger.w(
                            TAG,
                            "APK download interrupted (attempt $attempt/$MAX_DOWNLOAD_ATTEMPTS) for ${asset.name}: ${e::class.simpleName}: $detail; retrying in ${backoffMs}ms (kept ${tempFile.length()} bytes)",
                        )
                        delay(backoffMs)
                        attempt++
                    } else {
                        if (!isRetryableApkDownloadError(e)) {
                            tempFile.delete()
                        }
                        break
                    }
                }
            }
            val finalErr = lastError ?: IOException("APK download failed")
            val detail = finalErr.message?.takeIf { it.isNotBlank() } ?: finalErr::class.simpleName ?: "Unknown error"
            Logger.e(TAG, "APK download failed for ${asset.name}: ${finalErr::class.simpleName}: $detail")
            Result.failure(IOException(detail, finalErr))
        } finally {
            activeCall?.cancel()
            client.dispatcher.executorService.shutdown()
            client.connectionPool.evictAll()
        }
    }

actual fun canInstallApkUpdates(): Boolean {
    val context = appContext()
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
}

actual fun openUnknownSourcesSettings(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    val context = activityOrAppContext()
    val intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            "package:${context.packageName}".toUri(),
        ).apply {
            if (context !is AppCompatActivity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    return runCatching {
        context.startActivity(intent)
        true
    }.onFailure { e ->
        Logger.e(TAG, "Failed to open unknown sources settings: ${e.message}")
    }.getOrDefault(false)
}

actual fun launchApkInstaller(filePath: String): Boolean {
    val context = activityOrAppContext()
    val file = File(filePath)
    if (!file.isFile) {
        Logger.e(TAG, "APK file missing at $filePath")
        return false
    }
    val uri =
        runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.FileProvider",
                file,
            )
        }.onFailure { e ->
            Logger.e(TAG, "FileProvider URI creation failed: ${e.message}")
        }.getOrNull() ?: return false
    val intent =
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is AppCompatActivity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    return runCatching {
        context.startActivity(intent)
        Logger.i(TAG, "Launched APK installer for ${file.name}")
        true
    }.onFailure { e ->
        Logger.e(TAG, "Failed to launch APK installer: ${e.message}")
    }.getOrDefault(false)
}

actual fun cleanupOldUpdateApks(keepFileName: String?) {
    val context = appContext()
    val dir = File(context.cacheDir, UPDATES_SUBDIR)
    if (!dir.isDirectory) return
    val keep = keepFileName?.let(::sanitizeApkFileName)
    dir.listFiles()?.forEach { entry ->
        if (keep == null || entry.name != keep) {
            entry.delete()
        }
    }
}
