package ai.bayurizki.oplosan.update

import ai.bayurizki.oplosan.BuildConfig
import ai.bayurizki.oplosan.data.UpdateDefaults
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

data class UpdateCheckResult(
    val info: UpdateInfo,
    val updateAvailable: Boolean,
    val currentVersion: SemVer
)

/**
 * Checks the GitHub Releases API endpoint, downloads the `-release.apk` asset to
 * `cacheDir/updates` while reporting 0..100 progress, and validates the downloaded archive.
 */
class UpdateManager(
    context: android.content.Context,
    private val client: OkHttpClient = defaultClient()
) {
    private val appContext = context.applicationContext

    suspend fun checkForUpdate(endpoint: String, currentVersion: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            val url = endpoint.trim()
            if (url.isEmpty()) throw UpdateException("URL endpoint update belum diisi.")
            if (!url.startsWith("https://") && !url.startsWith("http://")) {
                throw UpdateException("URL endpoint harus diawali https:// atau http://.")
            }

            val request = try {
                Request.Builder()
                    .url(url)
                    .get()
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .header("User-Agent", "AI-Oplosan/${BuildConfig.VERSION_NAME} (Android)")
                    .build()
            } catch (e: IllegalArgumentException) {
                throw UpdateException("URL endpoint update tidak valid.")
            }

            try {
                client.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw UpdateException(friendlyHttpError(response.code, raw))
                    }
                    val info = UpdateParser.parseRelease(raw)
                    val current = SemVer.parse(currentVersion)
                        ?: throw UpdateException("Versi aplikasi tidak dapat dibaca: $currentVersion")
                    UpdateCheckResult(
                        info = info,
                        updateAvailable = UpdateParser.isNewer(info.version, current),
                        currentVersion = current
                    )
                }
            } catch (e: UpdateException) {
                throw e
            } catch (e: SocketTimeoutException) {
                throw UpdateException("Waktu koneksi habis saat memeriksa pembaruan.")
            } catch (e: UnknownHostException) {
                throw UpdateException("Host endpoint update tidak ditemukan. Periksa koneksi internet.")
            } catch (e: IOException) {
                if (!currentCoroutineContext().isActive) throw CancellationException("Dibatalkan", e)
                throw UpdateException("Gagal terhubung ke endpoint update: ${e.message?.take(120) ?: "gangguan jaringan"}")
            }
        }

    /**
     * Downloads the APK asset into `cacheDir/updates`. [onProgress] is invoked with
     * downloaded bytes, total bytes (0 when unknown) and percent in 0..100.
     */
    suspend fun downloadApk(
        info: UpdateInfo,
        onProgress: (downloaded: Long, total: Long, percent: Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val asset = info.asset
            ?: throw UpdateException("Rilis v${info.versionLabel} tidak menyertakan aset ${UpdateDefaults.APK_ASSET_SUFFIX}.")

        val dir = File(appContext.cacheDir, "updates")
        if (!dir.exists() && !dir.mkdirs()) {
            throw UpdateException("Tidak dapat membuat folder unduhan pembaruan.")
        }
        val target = File(dir, "AI-Oplosan-${info.versionLabel}-release.apk")
        val part = File(dir, target.name + ".part")
        if (part.exists()) part.delete()

        val request = try {
            Request.Builder()
                .url(asset.downloadUrl)
                .get()
                .header("Accept", "application/octet-stream")
                .header("User-Agent", "AI-Oplosan/${BuildConfig.VERSION_NAME} (Android)")
                .build()
        } catch (e: IllegalArgumentException) {
            throw UpdateException("URL unduhan APK tidak valid.")
        }

        val call = client.newCall(request)
        // Cancelling the coroutine cancels the blocking OkHttp read immediately.
        val watcher = launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                call.cancel()
            }
        }

        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val raw = runCatching { response.body?.string() }.getOrNull()
                    throw UpdateException(friendlyHttpError(response.code, raw))
                }
                val body = response.body ?: throw UpdateException("Server tidak mengirim file APK.")
                val headerLength = body.contentLength()
                val total = if (headerLength > 0L) headerLength else asset.sizeBytes
                var downloaded = 0L
                var lastPercent = -1
                onProgress(0L, total, 0)

                part.outputStream().use { output ->
                    body.byteStream().use { input ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val percent = if (total > 0L) {
                                ((downloaded * 100L) / total).toInt().coerceIn(0, 99)
                            } else {
                                0
                            }
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(downloaded, total, percent)
                            }
                        }
                        output.flush()
                    }
                }

                if (downloaded <= 0L) throw UpdateException("File APK yang diunduh kosong.")
                if (total > 0L && downloaded < total) {
                    throw UpdateException("Unduhan tidak lengkap ($downloaded dari $total byte).")
                }

                if (target.exists()) target.delete()
                if (!part.renameTo(target)) throw UpdateException("Gagal menyimpan file APK.")
                verifyDownloadedApk(target)
                onProgress(downloaded, total, 100)
                target
            }
        } catch (e: CancellationException) {
            part.delete()
            target.delete()
            throw e
        } catch (e: UpdateException) {
            part.delete()
            target.delete()
            throw e
        } catch (e: SocketTimeoutException) {
            part.delete()
            target.delete()
            throw UpdateException("Waktu koneksi habis saat mengunduh pembaruan.")
        } catch (e: IOException) {
            part.delete()
            target.delete()
            if (!currentCoroutineContext().isActive) throw CancellationException("Unduhan dibatalkan", e)
            throw UpdateException("Unduhan gagal: ${e.message?.take(120) ?: "gangguan jaringan"}")
        } finally {
            watcher.cancel()
        }
    }

    @Suppress("DEPRECATION")
    private fun verifyDownloadedApk(file: File) {
        val archive = runCatching {
            appContext.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
        }.getOrNull() ?: throw UpdateException("File APK tidak valid atau rusak.")
        if (archive.packageName != appContext.packageName) {
            throw UpdateException("APK yang diunduh bukan untuk aplikasi ini.")
        }
    }

    private fun friendlyHttpError(code: Int, rawBody: String?): String {
        val serverMessage = rawBody?.let { body ->
            runCatching { JSONObject(body.trim()).optString("message") }.getOrNull()
        }?.trim().orEmpty()
        return when (code) {
            401 -> "Akses ke endpoint update ditolak (HTTP 401)."
            403 -> "Akses ditolak atau batas permintaan endpoint tercapai (HTTP 403)."
            404 -> "Rilis terbaru tidak ditemukan di endpoint tersebut (HTTP 404)."
            in 500..599 -> "Server endpoint pembaruan sedang bermasalah (HTTP $code)."
            else -> if (serverMessage.isNotEmpty()) "HTTP $code: ${serverMessage.take(160)}" else "Permintaan gagal (HTTP $code)."
        }
    }

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
