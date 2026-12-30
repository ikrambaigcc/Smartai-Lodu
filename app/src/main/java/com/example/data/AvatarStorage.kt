package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.model.AvatarImportResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * Validates MIME type & size before safely cropping/resizing avatars picked via
 * the zero-permission Android Photo Picker into app-internal storage.
 */
class AvatarStorage(private val context: Context) {
    private val allowedMimeTypes = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
    private val maxRawBytes = 8 * 1024 * 1024 // 8 MB safety limit

    private val avatarDir: File by lazy {
        File(context.filesDir, "avatars").apply { mkdirs() }
    }

    suspend fun importAvatarValidated(uri: Uri, keyPrefix: String): AvatarImportResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val mime = context.contentResolver.getType(uri)?.lowercase()
                if (mime != null && mime !in allowedMimeTypes) {
                    return@withContext AvatarImportResult.Error(
                        "Unsupported image type ($mime). Please select JPG, PNG, or WEBP."
                    )
                }

                val rawBytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                    val buffer = mutableListOf<Byte>()
                    val chunk = ByteArray(16 * 1024)
                    var total = 0
                    while (true) {
                        val read = stream.read(chunk)
                        if (read <= 0) break
                        total += read
                        if (total > maxRawBytes) {
                            return@withContext AvatarImportResult.Error(
                                "Image is too large (over 8 MB). Please choose a smaller photo."
                            )
                        }
                        for (i in 0 until read) buffer.add(chunk[i])
                    }
                    buffer.toByteArray()
                } ?: return@withContext AvatarImportResult.Error("Unable to read selected image.")

                if (rawBytes.isEmpty()) {
                    return@withContext AvatarImportResult.Error("Selected image file is empty.")
                }

                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
                if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                    return@withContext AvatarImportResult.Error("File is not a valid image.")
                }

                var sampleSize = 1
                val targetMax = 512
                while (boundsOpts.outWidth / sampleSize > targetMax ||
                    boundsOpts.outHeight / sampleSize > targetMax
                ) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                    ?: return@withContext AvatarImportResult.Error("Could not decode image data.")

                val cropSize = min(decoded.width, decoded.height)
                val cropX = (decoded.width - cropSize) / 2
                val cropY = (decoded.height - cropSize) / 2
                val squared = Bitmap.createBitmap(decoded, cropX, cropY, cropSize, cropSize)
                val resized = Bitmap.createScaledBitmap(squared, 256, 256, true)

                val file = File(avatarDir, "${keyPrefix}_${System.currentTimeMillis()}.jpg")
                FileOutputStream(file).use { out ->
                    resized.compress(Bitmap.CompressFormat.JPEG, 86, out)
                }

                if (squared !== decoded) squared.recycle()
                if (resized !== squared) resized.recycle()
                decoded.recycle()

                AvatarImportResult.Success(file.absolutePath)
            }.getOrElse {
                AvatarImportResult.Error("Failed to import avatar safely. Please try another photo.")
            }
        }

    fun deleteAvatar(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.canonicalPath.startsWith(avatarDir.canonicalPath)) {
                file.delete()
            }
        }
    }

    fun clearAll() {
        runCatching { avatarDir.listFiles()?.forEach { it.delete() } }
    }
}
