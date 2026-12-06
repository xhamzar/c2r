package id.web.c2r.data.remote

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Memasang `Authorization: Bearer <Firebase ID token>` di setiap request bila
 * ada user Firebase yang sedang masuk. Request baca tetap jalan tanpa token
 * (endpoint publik); server memakai token bila ada untuk filter blokir,
 * `myPollVote`, `reactions.mine`, `favs`, dan menaikkan `views`.
 *
 * Token diambil tanpa force-refresh di sini; bila server membalas 401,
 * [FirebaseAuthenticator] mengambil token baru (force-refresh) dan mencoba
 * ulang sekali. Keduanya berjalan di thread OkHttp (bukan main thread),
 * jadi pemakaian [Tasks.await] yang memblokir aman di sini.
 */
class FirebaseAuthInterceptor(
    private val auth: FirebaseAuth
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val token = currentIdToken(forceRefresh = false) ?: return chain.proceed(request)
        return chain.proceed(request.withBearer(token))
    }

    internal fun currentIdToken(forceRefresh: Boolean): String? {
        val user = auth.currentUser ?: return null
        return try {
            Tasks.await(user.getIdToken(forceRefresh))?.token
        } catch (_: Exception) {
            null
        }
    }
}

class FirebaseAuthenticator(
    private val auth: FirebaseAuth
) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        // Jangan retry tanpa batas: hanya sekali per rantai respons.
        if (response.responseCount() >= 2) return null
        // Jangan memasang token baru bila request aslinya tidak membawa token
        // (tamu) — 401 untuk tamu berarti endpoint itu memang butuh login.
        if (response.request.header("Authorization") == null) return null
        val user = auth.currentUser ?: return null
        val token = try {
            Tasks.await(user.getIdToken(true))?.token
        } catch (_: Exception) {
            null
        } ?: return null
        return response.request.withBearer(token)
    }
}

private fun Request.withBearer(token: String): Request =
    newBuilder().header("Authorization", "Bearer $token").build()

private fun Response.responseCount(): Int {
    var count = 1
    var prior = priorResponse
    while (prior != null) {
        count += 1
        prior = prior.priorResponse
    }
    return count
}
