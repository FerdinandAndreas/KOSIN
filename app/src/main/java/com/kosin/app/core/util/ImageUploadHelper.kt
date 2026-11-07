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
    private const val DEFAULT_IMGBB_API_KEY = "3a0c0b8f44d82f7e71f98d0fa4476087"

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
        try {
            // 1. Baca dan kompres gambar dari Uri
            val inputStream = context.contentResolver.openInputStream(imageUri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmap != null) {
                val outputStream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
                val imageBytes = outputStream.toByteArray()
                val base64Image = Base64.encodeToString(imageBytes, Base64.DEFAULT)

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
