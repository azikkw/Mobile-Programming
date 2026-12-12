package com.pickup.mobile.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

/** The signed-in user's token, kept on the device so the session survives app restarts. */
data class StoredSession(
    val token: String,
    val userId: Long,
    val fullName: String,
)

class SessionStore(context: Context) {
    private val dataStore = context.sessionDataStore

    val session: Flow<StoredSession?> = dataStore.data.map { prefs ->
        val token = prefs[TOKEN]
        val userId = prefs[USER_ID]
        if (token == null || userId == null) {
            null
        } else {
            StoredSession(token, userId, prefs[FULL_NAME].orEmpty())
        }
    }

    suspend fun current(): StoredSession? = session.first()

    suspend fun currentToken(): String? = current()?.token

    suspend fun save(session: StoredSession) {
        dataStore.edit { prefs ->
            prefs[TOKEN] = session.token
            prefs[USER_ID] = session.userId
            prefs[FULL_NAME] = session.fullName
        }
    }

    suspend fun updateName(fullName: String) {
        dataStore.edit { prefs ->
            if (prefs[TOKEN] != null) {
                prefs[FULL_NAME] = fullName
            }
        }
    }

    /** Clears the session only if it still holds [token], so a newer sign-in is never thrown away. */
    suspend fun clearIfToken(token: String): Boolean {
        var cleared = false
        dataStore.edit { prefs ->
            if (prefs[TOKEN] == token) {
                prefs.clear()
                cleared = true
            }
        }
        return cleared
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private companion object {
        val TOKEN = stringPreferencesKey("token")
        val USER_ID = longPreferencesKey("user_id")
        val FULL_NAME = stringPreferencesKey("full_name")
    }
}
