package com.kosin.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object ImageUploadHelper {
    private const val TAG = "ImageUploadHelper"
    // API key ImgBB gratis (pengguna dapat memasukkan key mereka sendiri kapan saja)
    private const val DEFAULT_IMGBB_API_KEY = "6a54ab52fedfc5849092302e83f7881d"

    /**
     * Mengunggah gambar ke hosting gratis ImgBB (tanpa kartu kredit).
     * Jika gagal atau tanpa internet, otomatis menyimpan ke penyimpanan internal HP (Local Fallback)
     * sehingga aplikasi 100% aman dan tidak pernah crash.
     */
    suspend fun uploadImage(
        context: Context,
        imageUri: Uri,
        apiKey: String = DEFAULT_IMGBB_API_KEY
    ): String = withContext(Dispatchers.IO) {
        val uriStr = imageUri.toString()
        // Jika sudah merupakan link internet atau kosong, langsung kembalikan
        if (uriStr.startsWith("http://") || uriStr.startsWith("https://") || uriStr.isBlank()) {
            return@withContext uriStr
        }

        try {
            // 1. Baca dan kompres gambar dari Uri (mendukung content://, file://, dan asset://)
            val originalBitmap = try {
                if (uriStr.startsWith("file:///android_asset/")) {
                    val assetPath = uriStr.removePrefix("file:///android_asset/")
                    context.assets.open(assetPath).use { BitmapFactory.decodeStream(it) }
                } else {
                    context.contentResolver.openInputStream(imageUri)?.use { BitmapFactory.decodeStream(it) }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Gagal membaca stream gambar dari URI: ${e.message}")
                null
            }

            if (originalBitmap != null) {
                // Resize gambar jika terlalu besar agar upload instan (< 1 detik)
                val maxDim = 1280
                val bitmap = if (originalBitmap.width > maxDim || originalBitmap.height > maxDim) {
                    val ratio = originalBitmap.width.toFloat() / originalBitmap.height.toFloat()
                    val targetW: Int
                    val targetH: Int
                    if (ratio > 1) {
                        targetW = maxDim
                        targetH = (maxDim / ratio).toInt()
                    } else {
                        targetH = maxDim
                        targetW = (maxDim * ratio).toInt()
                    }
                    Bitmap.createScaledBitmap(originalBitmap, targetW, targetH, true)
                } else {
                    originalBitmap
                }

                val outputStream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
                val imageBytes = outputStream.toByteArray()
                val base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP)

                // 2. Coba upload ke ImgBB API
                if (apiKey.isNotBlank()) {
                    try {
                        val postData = "key=" + URLEncoder.encode(apiKey, "UTF-8") +
                                "&image=" + URLEncoder.encode(base64Image, "UTF-8")

                        val url = URL("https://api.imgbb.com/1/upload")
                        val conn = url.openConnection() as HttpURLConnection
                        conn.requestMethod = "POST"
                        conn.doOutput = true
                        conn.connectTimeout = 10000
                        conn.readTimeout = 15000
                        conn.outputStream.use { os ->
                            os.write(postData.toByteArray(Charsets.UTF_8))
                        }

                        if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                            val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                            val json = JSONObject(responseText)
                            if (json.getBoolean("success")) {
                                val directUrl = json.getJSONObject("data").getString("url")
                                Log.i(TAG, "Berhasil upload gambar ke ImgBB: $directUrl")
                                return@withContext directUrl
                            }
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "ImgBB upload gagal, menggunakan penyimpanan lokal: ${e.message}")
                    }
                }

                // 3. Fallback: Simpan ke cache/files internal HP secara aman ($0, 100% offline ready)
                val localFile = File(context.filesDir, "img_${System.currentTimeMillis()}.jpg")
                FileOutputStream(localFile).use { fos ->
                    fos.write(imageBytes)
                }
                return@withContext Uri.fromFile(localFile).toString()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gagal memproses gambar: ${e.message}")
        }

        // Kembalikan Uri asli jika semua alur gagal
        imageUri.toString()
    }
}
