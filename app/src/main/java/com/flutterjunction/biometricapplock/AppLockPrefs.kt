package com.flutterjunction.biometricapplock


import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore("app_lock_prefs")

class AppLockPrefs(private val context: Context) {
    companion object {
        private val IS_APP_LOCK_ENABLED = booleanPreferencesKey("is_app_lock_enabled")
    }

    val isAppLockEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[IS_APP_LOCK_ENABLED] ?: false
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[IS_APP_LOCK_ENABLED] = enabled
        }
    }
}
