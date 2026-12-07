package com.kosin.app.core.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Mengunduh gambar QRIS pemilik kos ke penyimpanan perangkat (Galeri/Pictures) agar dapat dibuka di e-Wallet.
 */
object PaymentMediaHelper {

    suspend fun saveQrisImageToDevice(
        context: Context,
        qrisUrl: String,
        qrisLabel: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanUrl = qrisUrl.trim()
        if (cleanUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Gambar kode QRIS belum tersedia."))
        }

        try {
            val bitmap = decodeBitmapFromSource(context, cleanUrl)
                ?: return@withContext Result.failure(IllegalStateException("Gagal memuat gambar QRIS untuk diunduh."))

            val safeSlug = qrisLabel.lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "kosin" }
            val fileName = "QRIS_${safeSlug}_${System.currentTimeMillis()}.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KOSIN")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("Gagal membuat berkas QRIS di Galeri."))

                try {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                            throw IllegalStateException("Gagal menulis gambar QRIS.")
                        }
                    } ?: throw IllegalStateException("Stream output tidak tersedia.")

                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)
                } catch (e: Exception) {
                    resolver.delete(itemUri, null, null)
                    throw e
                } finally {
                    bitmap.recycle()
                }
                return@withContext Result.success("Tersimpan di Pictures/KOSIN/$fileName")
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
                val targetDir = File(baseDir, "KOSIN").apply { mkdirs() }
                val targetFile = File(targetDir, fileName)
                FileOutputStream(targetFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                bitmap.recycle()
                return@withContext Result.success("Tersimpan di ${targetFile.absolutePath}")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun decodeBitmapFromSource(context: Context, source: String): Bitmap? {
        if (source.startsWith("data:image/", ignoreCase = true) && source.contains(";base64,")) {
            val b64 = source.substringAfter(";base64,", "")
            if (b64.isBlank()) return null
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
        if (source.startsWith("file:///android_asset/")) {
            val assetPath = source.removePrefix("file:///android_asset/")
            return context.assets.open(assetPath).use { BitmapFactory.decodeStream(it) }
        }
        if (source.startsWith("file://")) {
            val file = File(source.removePrefix("file://"))
            return if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        }
        if (source.startsWith("http://") || source.startsWith("https://")) {
            val conn = (URL(source).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                doInput = true
                connect()
            }
            return try {
                conn.inputStream.use { BitmapFactory.decodeStream(it) }
            } finally {
                conn.disconnect()
            }
        }
        return null
    }
}
