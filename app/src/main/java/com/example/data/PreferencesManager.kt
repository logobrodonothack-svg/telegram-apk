package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "telegram_prefs")

class PreferencesManager(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode_enabled")
    private val notificationsKey = booleanPreferencesKey("notifications_enabled")
    private val guestModeKey = booleanPreferencesKey("guest_mode_active")

    val darkModeFlow: Flow<Boolean> = context.appDataStore.data.map { prefs ->
        prefs[darkModeKey] ?: false
    }

    val notificationsFlow: Flow<Boolean> = context.appDataStore.data.map { prefs ->
        prefs[notificationsKey] ?: true
    }

    val guestModeFlow: Flow<Boolean> = context.appDataStore.data.map { prefs ->
        prefs[guestModeKey] ?: false
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.appDataStore.edit { prefs -> prefs[darkModeKey] = enabled }
    }

    suspend fun setNotifications(enabled: Boolean) {
        context.appDataStore.edit { prefs -> prefs[notificationsKey] = enabled }
    }

    suspend fun setGuestMode(active: Boolean) {
        context.appDataStore.edit { prefs -> prefs[guestModeKey] = active }
    }
}
