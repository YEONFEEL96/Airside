package dev.badalab.airside

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object ImageUtils {
    private const val MAX_EDGE = 1600
    private const val WEBP_QUALITY = 80
    private const val THUMB_MAX_EDGE = 64
    private const val THUMB_QUALITY = 35
    private const val THUMB_MAX_BASE64_CHARS = 8_000

    private fun webpCompressFormat(): Bitmap.CompressFormat =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

    fun compressToCache(context: Context, uri: Uri): File? = runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_EDGE) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        var bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val scale = MAX_EDGE.toFloat() / maxOf(bitmap.width, bitmap.height)
        if (scale < 1f) {
            bitmap = Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        }

        val rotation = resolver.openInputStream(uri)?.use {
            ExifInterface(it).rotationDegrees
        } ?: 0
        if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }

        val file = File(imagesDir(context), "out_${UUID.randomUUID()}.webp")
        FileOutputStream(file).use { out ->
            bitmap.compress(webpCompressFormat(), WEBP_QUALITY, out)
        }
        file
    }.getOrNull()

    /**
     * Generates a tiny (~1.5-3KB) WebP thumbnail Base64 string for instant preview
     * inside E2EE IMG metadata while the full-resolution file is transferring.
     */
    fun createTinyThumbnailBase64(file: File): String? = runCatching {
        if (!file.exists() || file.length() == 0L) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= THUMB_MAX_EDGE) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        var bitmap = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null

        val scale = THUMB_MAX_EDGE.toFloat() / maxOf(bitmap.width, bitmap.height)
        if (scale < 1f) {
            bitmap = Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        }

        val rotation = runCatching { ExifInterface(file.absolutePath).rotationDegrees }.getOrDefault(0)
        if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }

        val baos = ByteArrayOutputStream()
        bitmap.compress(webpCompressFormat(), THUMB_QUALITY, baos)
        val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        if (encoded.length > THUMB_MAX_BASE64_CHARS) null else encoded
    }.getOrNull()

    fun decodeThumbnailBytes(base64: String?): ByteArray? = runCatching {
        if (base64.isNullOrEmpty()) return null
        Base64.decode(base64, Base64.NO_WRAP)
    }.getOrNull()

    fun copyOriginal(context: Context, uri: Uri): File? = runCatching {
        val file = File(imagesDir(context), "orig_${UUID.randomUUID()}.img")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file).use { output ->
                input.copyTo(output)
            }
        } ?: return null
        file
    }.getOrNull()

    fun copyIncoming(context: Context, uri: Uri, msgId: String): File? = runCatching {
        val file = File(imagesDir(context), "in_$msgId.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file).use { output ->
                input.copyTo(output)
            }
        } ?: return null
        runCatching { context.contentResolver.delete(uri, null, null) }
        file
    }.getOrNull()

    /**
     * Saves a cached image file to the device gallery (`Pictures/Airside`).
     * Uses MediaStore on Android 10+ (zero runtime storage permissions required).
     */
    fun saveToGallery(context: Context, sourceFile: File): Boolean = runCatching {
        if (!sourceFile.exists() || sourceFile.length() == 0L) return false
        val (ext, mimeType) = detectImageFormat(sourceFile)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val displayName = "Airside_${stamp}_${UUID.randomUUID().toString().take(4)}.$ext"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Airside")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out)
                    }
                } ?: run {
                    resolver.delete(uri, null, null)
                    return false
                }
                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
                true
            } catch (e: Throwable) {
                resolver.delete(uri, null, null)
                throw e
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "Airside",
            ).apply { mkdirs() }
            val dest = File(dir, displayName)
            sourceFile.copyTo(dest, overwrite = true)
            MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf(mimeType), null)
            true
        }
    }.getOrDefault(false)

    private fun detectImageFormat(file: File): Pair<String, String> {
        val header = ByteArray(12)
        val n = runCatching {
            FileInputStream(file).use { it.read(header) }
        }.getOrDefault(0)
        return when {
            n >= 8 && header[0] == 0x89.toByte() && header[1] == 0x50.toByte() &&
                header[2] == 0x4E.toByte() && header[3] == 0x47.toByte() ->
                "png" to "image/png"
            n >= 12 && String(header, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                String(header, 8, 4, Charsets.US_ASCII) == "WEBP" ->
                "webp" to "image/webp"
            n >= 6 && String(header, 0, 3, Charsets.US_ASCII) == "GIF" ->
                "gif" to "image/gif"
            n >= 12 && String(header, 4, 4, Charsets.US_ASCII) == "ftyp" ->
                "heic" to "image/heic"
            else -> "jpg" to "image/jpeg"
        }
    }

    private fun imagesDir(context: Context): File =
        File(context.filesDir, "images").apply { mkdirs() }
}
