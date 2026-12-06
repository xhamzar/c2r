package id.web.c2r.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import id.web.c2r.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Pabrik client HTTP untuk API C2R asli.
 *
 * Base URL: https://c2r.web.id/api/v1/ — semua path di [C2rApi] relatif ke sini.
 * URL tampilan media: [SITE_URL] + path hasil upload (mis. "/media/<sha256>.jpg").
 *
 * [firebaseAuthOrNull] mengembalikan null bila Firebase belum terkonfigurasi
 * (mis. google-services.json masih memakai App ID placeholder). Dalam keadaan
 * itu aplikasi tetap bisa menjelajah konten publik (feed & Pos Jaga); semua
 * aksi yang butuh login gagal dengan pesan yang jelas, bukan crash.
 */
object C2rRemote {
    const val BASE_URL = "https://c2r.web.id/api/v1/"
    const val SITE_URL = "https://c2r.web.id"

    val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    fun firebaseAuthOrNull(): FirebaseAuth? =
        runCatching { FirebaseAuth.getInstance() }.getOrNull()

    fun createApi(auth: FirebaseAuth?): C2rApi {
        val clientBuilder = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
        if (auth != null) {
            clientBuilder.addInterceptor(FirebaseAuthInterceptor(auth))
            clientBuilder.authenticator(FirebaseAuthenticator(auth))
        }
        if (BuildConfig.DEBUG) {
            clientBuilder.addInterceptor(
                HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC)
            )
        }
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(clientBuilder.build())
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(C2rApi::class.java)
    }
}
