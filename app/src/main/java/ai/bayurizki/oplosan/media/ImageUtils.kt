package ai.bayurizki.oplosan.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Image pipeline: decode (with EXIF orientation), resize, compress to JPEG under a byte budget,
 * persist in app-private storage and expose Base64 data URLs.
 *
 * Attachments use a 1280 px / 1.5 MB budget; chat wallpapers use a larger 2000 px / 3 MB budget.
 */
object ImageUtils {
    const val MAX_DIMENSION = 1280
    const val MAX_FILE_BYTES = 1_500_000
    const val BACKGROUND_MAX_DIMENSION = 2000
    const val BACKGROUND_MAX_BYTES = 3_000_000
    private const val JPEG_QUALITY = 82
    private const val BACKGROUND_QUALITY = 86
    private const val ATTACHMENTS_DIR = "attachments"
    private const val BACKGROUNDS_DIR = "backgrounds"

    suspend fun compressToAttachment(context: Context, uri: Uri): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            importImage(
                context = context,
                uri = uri,
                directoryName = ATTACHMENTS_DIR,
                prefix = "img_",
                maxDimension = MAX_DIMENSION,
                maxBytes = MAX_FILE_BYTES,
                startQuality = JPEG_QUALITY,
                errorMessage = "Tidak dapat membuat folder lampiran"
            )
        }
    }

    /** Imports a gallery image as the custom chat wallpaper (max 2000 px, JPEG under 3 MB). */
    suspend fun importChatBackground(context: Context, uri: Uri): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            importImage(
                context = context,
                uri = uri,
                directoryName = BACKGROUNDS_DIR,
                prefix = "bg_",
                maxDimension = BACKGROUND_MAX_DIMENSION,
                maxBytes = BACKGROUND_MAX_BYTES,
                startQuality = BACKGROUND_QUALITY,
                errorMessage = "Tidak dapat membuat folder latar belakang"
            )
        }
    }

    private fun importImage(
        context: Context,
        uri: Uri,
        directoryName: String,
        prefix: String,
        maxDimension: Int,
        maxBytes: Int,
        startQuality: Int,
        errorMessage: String
    ): File {
        val decoded = decodeBitmap(context, uri, maxDimension)
            ?: throw IOException("Format gambar tidak didukung")
        val flattened = if (decoded.hasAlpha()) {
            flattenOntoWhite(decoded).also { decoded.recycle() }
        } else {
            decoded
        }
        val bytes = try {
            compressWithBudget(flattened, maxBytes, startQuality)
        } finally {
            flattened.recycle()
        }
        val dir = File(context.filesDir, directoryName)
        if (!dir.exists() && !dir.mkdirs()) throw IOException(errorMessage)
        val file = File(dir, "$prefix${UUID.randomUUID()}.jpg")
        file.outputStream().use { out -> out.write(bytes) }
        return file
    }

    /** Reads a compressed attachment as an OpenAI `image_url` data URL. Returns null if missing. */
    fun toDataUrl(file: File): String? {
        if (!file.exists() || file.length() == 0L) return null
        return runCatching {
            val bytes = file.readBytes()
            "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrNull()
    }

    /** Small bitmap for UI thumbnails, decoded off the main thread. */
    fun decodePreview(file: File, maxSize: Int = 512): Bitmap? {
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSize) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    fun createCameraTempFile(context: Context): File {
        val dir = File(context.cacheDir, "camera")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "capture_${System.currentTimeMillis()}.jpg")
    }

    fun uriForFile(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    private fun decodeBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val resolver = context.contentResolver
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(resolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val width = info.size.width
                val height = info.size.height
                val longest = max(width, height)
                if (longest > maxDimension) {
                    val scale = maxDimension.toFloat() / longest.toFloat()
                    decoder.setTargetSize(
                        max(1, (width * scale).roundToInt()),
                        max(1, (height * scale).roundToInt())
                    )
                }
            }
        } else {
            decodeLegacy(context, uri, maxDimension)
        }
    }

    @Suppress("DEPRECATION")
    private fun decodeLegacy(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        val longest = max(bounds.outWidth, bounds.outHeight)
        while (longest / (sample * 2) >= maxDimension) sample *= 2

        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        var bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null

        val currentLongest = max(bitmap.width, bitmap.height)
        if (currentLongest > maxDimension) {
            val scale = maxDimension.toFloat() / currentLongest.toFloat()
            val scaled = Bitmap.createScaledBitmap(
                bitmap,
                max(1, (bitmap.width * scale).roundToInt()),
                max(1, (bitmap.height * scale).roundToInt()),
                true
            )
            if (scaled !== bitmap) bitmap.recycle()
            bitmap = scaled
        }

        val orientation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        return applyExifOrientation(bitmap, orientation)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    private fun flattenOntoWhite(source: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(source, 0f, 0f, null)
        return out
    }

    private fun compressWithBudget(source: Bitmap, maxBytes: Int, startQuality: Int): ByteArray {
        var current = source
        var ownsCurrent = false
        var quality = startQuality
        while (true) {
            val out = ByteArrayOutputStream()
            current.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val bytes = out.toByteArray()
            if (bytes.size <= maxBytes) {
                if (ownsCurrent) current.recycle()
                return bytes
            }
            if (quality > 60) {
                quality -= 8
                continue
            }
            if (max(current.width, current.height) <= 640) {
                if (ownsCurrent) current.recycle()
                return bytes
            }
            val next = Bitmap.createScaledBitmap(
                current,
                max(1, (current.width * 0.75f).roundToInt()),
                max(1, (current.height * 0.75f).roundToInt()),
                true
            )
            if (ownsCurrent) current.recycle()
            current = next
            ownsCurrent = true
            quality = 78
        }
    }
}
