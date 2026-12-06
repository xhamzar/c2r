package id.web.c2r.data.remote

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream

/**
 * Kompresi gambar di sisi client sebelum upload, sesuai kontrak API §2.6:
 * sisi terpanjang maks 1600px, JPEG kualitas ~0.82. Server TIDAK me-resize.
 * GIF dipertahankan apa adanya (maks 2,5 MB, sesuai perilaku web client);
 * format lain di-transcode ke JPEG.
 */
object MediaCompressor {
    const val MAX_SIDE_PX = 1600
    const val JPEG_QUALITY = 82
    const val MAX_BYTES = 5 * 1024 * 1024
    const val MAX_GIF_BYTES = 2_500_000

    data class CompressedImage(val bytes: ByteArray, val mimeType: String)

    fun compress(resolver: ContentResolver, uri: Uri): CompressedImage? {
        return try {
            val mime = resolver.getType(uri) ?: ""
            if (mime == "image/gif") {
                val raw = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
                if (raw.isEmpty() || raw.size > MAX_GIF_BYTES) return null
                return CompressedImage(raw, "image/gif")
            }
            // Baca dimensi dulu, lalu decode dengan inSampleSize secukupnya.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / sample > MAX_SIDE_PX) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            var bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null
            // Skala tepat ke batas bila masih kepanjangan setelah sampling.
            val w = bitmap.width
            val h = bitmap.height
            val longSide = maxOf(w, h)
            if (longSide > MAX_SIDE_PX) {
                val scale = MAX_SIDE_PX.toFloat() / longSide
                val scaled = Bitmap.createScaledBitmap(
                    bitmap, (w * scale).toInt(), (h * scale).toInt(), true
                )
                if (scaled != bitmap) bitmap.recycle()
                bitmap = scaled
            }
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            bitmap.recycle()
            val bytes = out.toByteArray()
            if (bytes.isEmpty() || bytes.size > MAX_BYTES) return null
            CompressedImage(bytes, "image/jpeg")
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }
}
