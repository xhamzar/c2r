package id.web.c2r.data.remote

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import retrofit2.HttpException
import java.io.IOException

/**
 * Menerjemahkan galat jaringan / HTTP / Firebase menjadi pesan Bahasa Indonesia
 * yang ramah user. Pesan `error` dari body JSON server dipakai apa adanya
 * bila tersedia (server sudah menulisnya dalam Bahasa Indonesia).
 */
object ApiError {
    const val FIREBASE_NOT_CONFIGURED =
        "Firebase belum dikonfigurasi: google-services.json masih memakai App ID Android placeholder. " +
            "Buat dulu aplikasi Android di Firebase Console, lalu ganti App ID-nya."

    fun message(e: Throwable): String {
        return when (e) {
            is HttpException -> parseServerError(e)
                ?: when (e.code()) {
                    401 -> "Sesi login berakhir. Silakan masuk lagi."
                    403 -> "Kamu belum bisa melakukan ini. Pastikan email sudah terverifikasi dan profil sudah dibuat."
                    404 -> "Data tidak ditemukan."
                    else -> "Server mengembalikan galat ${e.code()}."
                }
            is FirebaseAuthException -> mapFirebaseAuthError(e)
            is FirebaseNetworkException -> "Tidak ada koneksi internet. Periksa jaringanmu lalu coba lagi."
            is IOException -> "Tidak ada koneksi internet. Periksa jaringanmu lalu coba lagi."
            else -> e.message?.takeIf { it.isNotBlank() } ?: "Terjadi galat tak terduga."
        }
    }

    /** Ambil field `error` dari body `{"error": "..."}` bila ada. */
    private fun parseServerError(e: HttpException): String? {
        return try {
            val raw = e.response()?.errorBody()?.string() ?: return null
            C2rRemote.moshi.adapter(ErrorDto::class.java).fromJson(raw)
                ?.error?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    fun mapFirebaseAuthError(e: FirebaseAuthException): String = when (e.errorCode) {
        "ERROR_INVALID_CREDENTIAL", "ERROR_USER_NOT_FOUND", "ERROR_WRONG_PASSWORD" ->
            "Email atau kata sandi salah."
        "ERROR_INVALID_EMAIL" -> "Format email tidak valid."
        "ERROR_USER_DISABLED" -> "Akun ini dinonaktifkan. Hubungi admin."
        "ERROR_TOO_MANY_REQUESTS" -> "Terlalu banyak percobaan. Coba lagi beberapa saat lagi."
        "ERROR_NETWORK_REQUEST_FAILED" -> "Tidak ada koneksi internet. Periksa jaringanmu lalu coba lagi."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "Email sudah terdaftar. Silakan masuk."
        "ERROR_WEAK_PASSWORD" -> "Kata sandi terlalu lemah (minimal 6 karakter)."
        else -> e.message?.takeIf { it.isNotBlank() } ?: "Gagal masuk. Coba lagi."
    }
}
