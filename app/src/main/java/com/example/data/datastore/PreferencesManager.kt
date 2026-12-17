package com.example.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.design.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.idamDataStore: DataStore<Preferences> by preferencesDataStore(name = "idam_preferences")

data class AppPreferences(
    val onboardingCompleted: Boolean = false,
    val languageCode: String = "en",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val selectedDistrict: String? = null,
    val travelInterests: Set<String> = emptySet(),
    val migratedGuestForUid: String? = null
)

class PreferencesManager(context: Context) {
    private val dataStore = context.applicationContext.idamDataStore

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SELECTED_DISTRICT = stringPreferencesKey("selected_district")
        val TRAVEL_INTERESTS = stringSetPreferencesKey("travel_interests")
        val MIGRATED_GUEST_FOR_UID = stringPreferencesKey("migrated_guest_for_uid")
    }

    val preferences: Flow<AppPreferences> = dataStore.data.map { prefs ->
        AppPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
                ?: ThemeMode.SYSTEM,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            selectedDistrict = prefs[Keys.SELECTED_DISTRICT]?.takeIf { it.isNotBlank() },
            travelInterests = prefs[Keys.TRAVEL_INTERESTS] ?: emptySet(),
            migratedGuestForUid = prefs[Keys.MIGRATED_GUEST_FOR_UID]?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setLanguage(languageCode: String) {
        dataStore.edit { it[Keys.LANGUAGE_CODE] = if (languageCode == "ml") "ml" else "en" }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setSelectedDistrict(district: String?) {
        dataStore.edit { prefs ->
            if (district.isNullOrBlank()) prefs.remove(Keys.SELECTED_DISTRICT)
            else prefs[Keys.SELECTED_DISTRICT] = district
        }
    }

    suspend fun setTravelInterests(interests: Set<String>) {
        dataStore.edit { it[Keys.TRAVEL_INTERESTS] = interests }
    }

    suspend fun markGuestMigratedForUid(uid: String) {
        dataStore.edit { it[Keys.MIGRATED_GUEST_FOR_UID] = uid }
    }
}
