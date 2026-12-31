package com.baiju13.attendx.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "auth")

class TokenStore(private val context: Context) {

    companion object {
        private val ACCESS = stringPreferencesKey("access_token")
        private val REFRESH = stringPreferencesKey("refresh_token")
        private val EMAIL = stringPreferencesKey("email")
        private val ROLE = stringPreferencesKey("role")
    }

    @Volatile
    var cachedAccessToken: String? = null
        private set

    @Volatile
    var cachedRefreshToken: String? = null
        private set

    val accessToken: Flow<String?> = context.dataStore.data.map {
        cachedAccessToken = it[ACCESS]
        cachedRefreshToken = it[REFRESH]
        it[ACCESS]
    }
    val refreshToken: Flow<String?> = context.dataStore.data.map {
        cachedRefreshToken = it[REFRESH]
        it[REFRESH]
    }
    val email: Flow<String?> = context.dataStore.data.map { it[EMAIL] }
    val role: Flow<String?> = context.dataStore.data.map { it[ROLE] }

    suspend fun save(response: LoginResponse) {
        cachedAccessToken = response.accessToken
        cachedRefreshToken = response.refreshToken
        context.dataStore.edit {
            it[ACCESS] = response.accessToken
            it[REFRESH] = response.refreshToken
            it[EMAIL] = response.email
            it[ROLE] = response.role
        }
    }

    suspend fun clear() {
        cachedAccessToken = null
        cachedRefreshToken = null
        context.dataStore.edit { it.clear() }
    }
}


