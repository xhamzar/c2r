package id.web.c2r.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.c2rDataStore by preferencesDataStore(name = "c2r_session_prefs")

class SessionPreferences(private val context: Context) {

    private object Keys {
        val IS_AUTHENTICATED = booleanPreferencesKey("is_authenticated")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
        val ACTIVE_USERNAME = stringPreferencesKey("active_username")
        val ACTIVE_EMAIL = stringPreferencesKey("active_email")
    }

    val isAuthenticated: Flow<Boolean> =
        context.c2rDataStore.data.map { it[Keys.IS_AUTHENTICATED] ?: false }

    val activeUsername: Flow<String?> =
        context.c2rDataStore.data.map { it[Keys.ACTIVE_USERNAME] }

    val activeEmail: Flow<String?> =
        context.c2rDataStore.data.map { it[Keys.ACTIVE_EMAIL] }

    val onboardingDone: Flow<Boolean> =
        context.c2rDataStore.data.map { it[Keys.ONBOARDING_DONE] ?: false }

    val isOfflineMode: Flow<Boolean> =
        context.c2rDataStore.data.map { it[Keys.OFFLINE_MODE] ?: false }

    suspend fun setOnboardingDone(done: Boolean) {
        context.c2rDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setAuthenticated(authenticated: Boolean, username: String = "") {
        context.c2rDataStore.edit {
            it[Keys.IS_AUTHENTICATED] = authenticated
            if (username.isNotBlank()) {
                it[Keys.ACTIVE_USERNAME] = username
            }
        }
    }

    suspend fun setOfflineMode(offline: Boolean) {
        context.c2rDataStore.edit { it[Keys.OFFLINE_MODE] = offline }
    }

    suspend fun setActiveEmail(email: String) {
        context.c2rDataStore.edit { it[Keys.ACTIVE_EMAIL] = email }
    }
}
