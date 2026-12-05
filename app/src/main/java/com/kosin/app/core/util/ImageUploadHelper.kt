package com.kosin.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.kosin.app.BuildConfig
import com.kosin.app.core.security.AndroidKeystoreCipher
import kotlinx.coroutines.CancellationException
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
    const val KYC_PRIVATE_MARKER = "kyc-private://stored-on-device"

    fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int = calculateInSampleSize(options.outWidth, options.outHeight, reqWidth, reqHeight)

    private fun decodeSampledBitmap(
        openStream: () -> java.io.InputStream?,
        maxDim: Int = 1280
    ): Bitmap? {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream()?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = if (boundsOptions.outWidth > 0 && boundsOptions.outHeight > 0) {
                calculateInSampleSize(boundsOptions, maxDim, maxDim)
            } else {
                1
            }
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return openStream()?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        }
    }

    fun isShareableImageUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return url.startsWith("https://") ||
            url.startsWith("http://") ||
            url.startsWith("file:///android_asset/")
    }

    /**
     * Mengunggah gambar publik (properti/kamar/keluhan) bila IMGBB_API_KEY dikonfigurasi di local.properties.
     *
     * Dokumen KYC sensitif (isSensitiveKyc = true) DILARANG diunggah ke layanan publik ImgBB
     * dan tidak pernah membocorkan path file:// lokal ke Firestore.
     * Bila requireShareableUrl = true, URI lokal (content:// / file:///data/...) ditolak agar tidak membuat kartu blank lintas perangkat.
     */
    suspend fun uploadImage(
        context: Context,
        imageUri: Uri,
        apiKey: String = BuildConfig.IMGBB_API_KEY,
        isSensitiveKyc: Boolean = false,
        requireShareableUrl: Boolean = false
    ): String = withContext(Dispatchers.IO) {
        val uriStr = imageUri.toString()
        if (uriStr.isBlank()) return@withContext ""
        if (!isSensitiveKyc && (uriStr.startsWith("http://") || uriStr.startsWith("https://"))) {
            return@withContext uriStr
        }
        if (!isSensitiveKyc && uriStr.startsWith("file:///android_asset/") && apiKey.isBlank()) {
            return@withContext uriStr
        }

        try {
            val originalBitmap = try {
                if (uriStr.startsWith("file:///android_asset/")) {
                    val assetPath = uriStr.removePrefix("file:///android_asset/")
                    decodeSampledBitmap({ context.assets.open(assetPath) })
                } else {
                    decodeSampledBitmap({ context.contentResolver.openInputStream(imageUri) })
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) {
                    Log.w(TAG, "Gagal membaca stream gambar dari URI: ${e.message}")
                }
                null
            }

            if (originalBitmap != null) {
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
                if (bitmap !== originalBitmap) originalBitmap.recycle()
                bitmap.recycle()

                // Dokumen KYC sensitif (KTP & Selfie) hanya disimpan terenkripsi di direktori non-backup privat.
                if (isSensitiveKyc) {
                    val kycDir = File(context.noBackupFilesDir, "kyc_private").apply { mkdirs() }
                    val kycFile = File(kycDir, "kyc_${System.currentTimeMillis()}.enc")
                    val encryptedPayload = AndroidKeystoreCipher.encrypt(
                        Base64.encodeToString(imageBytes, Base64.NO_WRAP)
                    )
                    if (encryptedPayload.isNotBlank()) {
                        kycFile.writeText(encryptedPayload, Charsets.UTF_8)
                    }
                    return@withContext KYC_PRIVATE_MARKER
                }

                if (apiKey.isNotBlank()) {
                    var conn: HttpURLConnection? = null
                    try {
                        val base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
                        val postData = "key=" + URLEncoder.encode(apiKey, "UTF-8") +
                            "&image=" + URLEncoder.encode(base64Image, "UTF-8")

                        val url = URL("https://api.imgbb.com/1/upload")
                        conn = url.openConnection() as HttpURLConnection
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
                            if (json.optBoolean("success", false)) {
                                val directUrl = json.getJSONObject("data").getString("url")
                                if (BuildConfig.DEBUG) {
                                    Log.i(TAG, "Upload gambar non-KYC berhasil.")
                                }
                                return@withContext directUrl
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (BuildConfig.DEBUG) {
                            Log.w(TAG, "Upload eksternal gagal, memakai penyimpanan lokal non-backup: ${e.message}")
                        }
                    } finally {
                        conn?.disconnect()
                    }
                }

                if (requireShareableUrl) {
                    return@withContext ""
                }

                val localDir = File(context.noBackupFilesDir, "media_cache").apply { mkdirs() }
                val localFile = File(localDir, "img_${System.currentTimeMillis()}.jpg")
                FileOutputStream(localFile).use { fos ->
                    fos.write(imageBytes)
                }
                return@withContext Uri.fromFile(localFile).toString()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Gagal memproses gambar: ${e.message}")
            }
        }

        when {
            isSensitiveKyc -> KYC_PRIVATE_MARKER
            requireShareableUrl -> if (isShareableImageUrl(uriStr)) uriStr else ""
            else -> uriStr
        }
    }

    /**
     * Mengunggah bukti pembayaran ke ImgBB bila API key tersedia; jika tidak tersedia/gagal,
     * mengonversi gambar terkompresi menjadi Data URI (data:image/jpeg;base64,...) berukuran ringkas
     * agar foto bukti tetap dapat dilihat oleh pemilik kos lintas perangkat melalui Firestore.
     */
    suspend fun uploadPaymentProof(
        context: Context,
        imageUri: Uri,
        apiKey: String = BuildConfig.IMGBB_API_KEY
    ): String = withContext(Dispatchers.IO) {
        val uriStr = imageUri.toString()
        if (uriStr.isBlank()) return@withContext ""
        if (uriStr.startsWith("http://") || uriStr.startsWith("https://") || uriStr.startsWith("data:image/")) {
            return@withContext uriStr
        }

        val remoteOrLocal = uploadImage(
            context = context,
            imageUri = imageUri,
            apiKey = apiKey,
            isSensitiveKyc = false,
            requireShareableUrl = true
        )
        if (remoteOrLocal.startsWith("http://") || remoteOrLocal.startsWith("https://")) {
            return@withContext remoteOrLocal
        }

        try {
            val sampled = decodeSampledBitmap({ context.contentResolver.openInputStream(imageUri) }, maxDim = 960)
                ?: return@withContext uploadImage(context, imageUri, apiKey = "")
            val maxDim = 960
            val scaled = if (sampled.width > maxDim || sampled.height > maxDim) {
                val ratio = sampled.width.toFloat() / sampled.height.toFloat()
                val (targetW, targetH) = if (ratio > 1f) {
                    maxDim to (maxDim / ratio).toInt().coerceAtLeast(1)
                } else {
                    (maxDim * ratio).toInt().coerceAtLeast(1) to maxDim
                }
                Bitmap.createScaledBitmap(sampled, targetW, targetH, true)
            } else {
                sampled
            }

            var encodedBytes = ByteArray(0)
            for (quality in listOf(72, 56, 42, 30)) {
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                encodedBytes = baos.toByteArray()
                if (encodedBytes.size <= 140_000) break
            }
            if (scaled !== sampled) sampled.recycle()
            sampled.recycle()

            if (encodedBytes.isNotEmpty()) {
                return@withContext "data:image/jpeg;base64," + Base64.encodeToString(encodedBytes, Base64.NO_WRAP)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Gagal membuat inline proof fallback: ${e.message}")
            }
        }

        uploadImage(context, imageUri, apiKey = "")
    }
}
