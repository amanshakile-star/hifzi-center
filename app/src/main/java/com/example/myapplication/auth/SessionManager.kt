package com.example.myapplication.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hafzi_session_prefs")

class SessionManager(private val context: Context) {

    companion object {
        private val KEY_LOGGED_IN_USER_ID = stringPreferencesKey("logged_in_user_id")
        private val KEY_AUTH_TOKEN = stringPreferencesKey("auth_token")
    }

    val loggedInUserId: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[KEY_LOGGED_IN_USER_ID]
    }

    suspend fun saveSession(userId: String, token: String = "token_$userId") {
        context.dataStore.edit { preferences ->
            preferences[KEY_LOGGED_IN_USER_ID] = userId
            preferences[KEY_AUTH_TOKEN] = token
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { preferences ->
            preferences.remove(KEY_LOGGED_IN_USER_ID)
            preferences.remove(KEY_AUTH_TOKEN)
        }
    }
}
