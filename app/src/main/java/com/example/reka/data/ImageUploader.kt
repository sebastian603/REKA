package com.example.reka.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.example.reka.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.ByteArrayOutputStream
import java.util.UUID

/**
 * Mengunggah foto dari galeri ke Supabase Storage (bucket "journal-images").
 * Foto diperkecil dulu (maks 1280 px) dan disimpan sebagai JPEG supaya hemat kuota.
 */
class ImageUploader(private val context: Context) {
    private val api: SupabaseApi = ApiClient.api

    /** Unggah foto, lalu kembalikan URL publiknya untuk disimpan di kolom image_url */
    suspend fun upload(uri: Uri): String {
        val bytes = withContext(Dispatchers.IO) { compress(uri) }
        val name = "${UUID.randomUUID()}.jpg"
        try {
            api.uploadImage(name, bytes.toRequestBody("image/jpeg".toMediaType())).close()
        } catch (e: HttpException) {
            val detail = e.response()?.errorBody()?.string().orEmpty()
            throw IllegalStateException("Upload foto gagal (${e.code()}). $detail".trim())
        }
        return "${BuildConfig.SUPABASE_URL}storage/v1/object/public/$BUCKET/$name"
    }

    private fun compress(uri: Uri): ByteArray {
        val resolver = context.contentResolver

        // 1. Baca ukuran gambar saja, tanpa memuat ke memori
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Gambar tidak bisa dibaca" }

        // 2. Muat versi yang sudah diperkecil
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= MAX_SIDE && bounds.outHeight / (sample * 2) >= MAX_SIDE) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IllegalArgumentException("Gambar tidak bisa dibaca")

        // 3. Putar sesuai arah foto (EXIF), lalu perkecil sampai sisi terpanjang maksimal MAX_SIDE
        val orientation = runCatching {
            resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        }
        val longest = maxOf(decoded.width, decoded.height)
        if (longest > MAX_SIDE) {
            val scale = MAX_SIDE.toFloat() / longest
            matrix.postScale(scale, scale)
        }
        val result = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)

        // 4. Simpan sebagai JPEG kualitas 85
        return ByteArrayOutputStream().use { out ->
            result.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        }
    }

    companion object {
        private const val BUCKET = "journal-images"
        private const val MAX_SIDE = 1280
    }
}
