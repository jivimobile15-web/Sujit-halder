package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.data.model.PendingAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object SecurityUtils {
    private val random = SecureRandom()

    fun generateSalt(): String {
        val bytes = ByteArray(12)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(password: String, salt: String, expectedHash: String): Boolean {
        if (password.isBlank() || salt.isBlank() || expectedHash.length != 64) return false
        val actual = hashPassword(password, salt)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun sanitizeIdSegment(raw: String): String {
        val cleaned = raw.trim()
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return cleaned.ifBlank { "id_${System.currentTimeMillis()}" }.take(64)
    }

    fun lookupKey(prefix: String, identifier: String): String {
        val norm = identifier.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9]+"), "_")
        return "${prefix}_$norm".take(100)
    }
}

object DateUtils {
    private const val PATTERN_KEY = "yyyy-MM-dd"
    private const val PATTERN_DISPLAY = "d MMMM yyyy"
    private const val PATTERN_SHORT = "dd MMM yyyy"

    private fun keyFormat() = SimpleDateFormat(PATTERN_KEY, Locale.US)
    private fun displayFormat() = SimpleDateFormat(PATTERN_DISPLAY, Locale.ENGLISH)
    private fun shortFormat() = SimpleDateFormat(PATTERN_SHORT, Locale.ENGLISH)

    fun todayKey(): String = keyFormat().format(Date())

    fun offsetDateKey(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return keyFormat().format(cal.time)
    }

    fun formatDisplay(dateKey: String): String {
        return try {
            val parsed = keyFormat().parse(dateKey)
            if (parsed != null) displayFormat().format(parsed) else dateKey
        } catch (_: Exception) {
            dateKey
        }
    }

    fun formatShort(dateKey: String): String {
        return try {
            val parsed = keyFormat().parse(dateKey)
            if (parsed != null) shortFormat().format(parsed) else dateKey
        } catch (_: Exception) {
            dateKey
        }
    }

    fun toDateKey(millis: Long): String = keyFormat().format(Date(millis))

    fun toMillis(dateKey: String): Long {
        return try {
            keyFormat().parse(dateKey)?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }
}

object FileHelper {
    private const val MAX_RAW_BYTES = 680 * 1024 // ~680 KB raw -> ~906 KB Base64 safely under 1MB Firestore limit
    private const val MAX_LOGO_BYTES = 160 * 1024

    suspend fun readAttachmentFromUriAsync(context: Context, uri: Uri): Result<PendingAttachment> =
        withContext(Dispatchers.IO) {
            readAttachmentFromUri(context, uri)
        }

    suspend fun readLogoBase64Async(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            readLogoBase64(context, uri)
        }

    suspend fun decodeBase64Async(base64: String): ByteArray? =
        withContext(Dispatchers.Default) {
            runCatching { decodeBase64Bytes(base64) }.getOrNull()
        }

    suspend fun decodeSampledBitmapAsync(bytes: ByteArray, maxDimension: Int = 1600): Bitmap? =
        withContext(Dispatchers.Default) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sampleSize = 1
                while ((bounds.outWidth / sampleSize) > maxDimension || (bounds.outHeight / sampleSize) > maxDimension) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            }.getOrNull()
        }

    suspend fun saveBytesToFileAsync(targetFile: File, rawBytes: ByteArray): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                targetFile.parentFile?.mkdirs()
                targetFile.writeBytes(rawBytes)
                targetFile
            }
        }

    fun readAttachmentFromUri(context: Context, uri: Uri): Result<PendingAttachment> {
        return try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            val fileName = queryFileName(context, uri) ?: "attachment_${System.currentTimeMillis()}"

            if (mimeType.startsWith("image/")) {
                val compressed = compressImageBytes(context, uri, maxDimension = 1200, maxBytes = MAX_RAW_BYTES)
                    ?: return Result.failure(IllegalArgumentException("Could not read image file."))
                val b64 = Base64.encodeToString(compressed, Base64.NO_WRAP)
                Result.success(
                    PendingAttachment(
                        fileName = if (fileName.contains('.')) fileName else "$fileName.jpg",
                        mimeType = "image/jpeg",
                        sizeBytes = compressed.size.toLong(),
                        dataBase64 = b64
                    )
                )
            } else {
                val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return Result.failure(IllegalArgumentException("Unable to open selected file."))
                if (rawBytes.size > MAX_RAW_BYTES) {
                    return Result.failure(
                        IllegalArgumentException("File is too large (${rawBytes.size / 1024} KB). Maximum allowed size is 680 KB.")
                    )
                }
                val b64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
                Result.success(
                    PendingAttachment(
                        fileName = fileName,
                        mimeType = mimeType,
                        sizeBytes = rawBytes.size.toLong(),
                        dataBase64 = b64
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun readLogoBase64(context: Context, uri: Uri): Result<String> {
        return try {
            val bytes = compressImageBytes(context, uri, maxDimension = 420, maxBytes = MAX_LOGO_BYTES)
                ?: return Result.failure(IllegalArgumentException("Could not read image."))
            Result.success(Base64.encodeToString(bytes, Base64.NO_WRAP))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeBase64Bytes(base64: String): ByteArray = Base64.decode(base64, Base64.DEFAULT)

    private fun compressImageBytes(
        context: Context,
        uri: Uri,
        maxDimension: Int,
        maxBytes: Int
    ): ByteArray? {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        var sampleSize = 1
        while ((bounds.outWidth / sampleSize) > maxDimension * 2 || (bounds.outHeight / sampleSize) > maxDimension * 2) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val original = BitmapFactory.decodeByteArray(raw, 0, raw.size, opts) ?: return null
        val scale = minOf(
            1f,
            maxDimension.toFloat() / maxOf(original.width, original.height).coerceAtLeast(1)
        )
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                original,
                (original.width * scale).toInt().coerceAtLeast(1),
                (original.height * scale).toInt().coerceAtLeast(1),
                true
            ).also {
                if (it !== original) original.recycle()
            }
        } else {
            original
        }
        var quality = 82
        var result: ByteArray
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            result = out.toByteArray()
            quality -= 12
        } while (result.size > maxBytes && quality >= 30)
        scaled.recycle()
        return result
    }

    private fun queryFileName(context: Context, uri: Uri): String? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIdx >= 0) cursor.getString(nameIdx) else null
        }
    }
}
