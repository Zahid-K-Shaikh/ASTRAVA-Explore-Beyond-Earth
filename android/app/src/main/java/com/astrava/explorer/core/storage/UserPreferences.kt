package com.astrava.explorer.core.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.astravaDataStore: DataStore<Preferences> by preferencesDataStore(name = "astrava_prefs")

data class AstravaPrefsState(
    val onboardingCompleted: Boolean = false,
    val isGuestMode: Boolean = true,
    val userName: String = "Explorer",
    val userEmail: String = "",
    val nightVisionEnabled: Boolean = false,
    val eventAlertsEnabled: Boolean = true,
    val arConstellationLines: Boolean = true,
    val arShowCameraFeed: Boolean = true,
    val measurementUnits: String = "Metric (km / AU)",
    val language: String = "English",
    val manualLat: Double? = null,
    val manualLon: Double? = null,
    val manualLocationLabel: String? = null,
)

@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val IS_GUEST = booleanPreferencesKey("is_guest")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val NIGHT_VISION = booleanPreferencesKey("night_vision")
        val EVENT_ALERTS = booleanPreferencesKey("event_alerts")
        val AR_LINES = booleanPreferencesKey("ar_lines")
        val AR_CAMERA = booleanPreferencesKey("ar_camera")
        val UNITS = stringPreferencesKey("units")
        val LANGUAGE = stringPreferencesKey("language")
        val MANUAL_LAT = doublePreferencesKey("manual_lat")
        val MANUAL_LON = doublePreferencesKey("manual_lon")
        val MANUAL_LABEL = stringPreferencesKey("manual_label")
    }

    val state: Flow<AstravaPrefsState> = context.astravaDataStore.data.map { p ->
        AstravaPrefsState(
            onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
            isGuestMode = p[Keys.IS_GUEST] ?: true,
            userName = p[Keys.USER_NAME] ?: "Explorer",
            userEmail = p[Keys.USER_EMAIL] ?: "",
            nightVisionEnabled = p[Keys.NIGHT_VISION] ?: false,
            eventAlertsEnabled = p[Keys.EVENT_ALERTS] ?: true,
            arConstellationLines = p[Keys.AR_LINES] ?: true,
            arShowCameraFeed = p[Keys.AR_CAMERA] ?: true,
            measurementUnits = p[Keys.UNITS] ?: "Metric (km / AU)",
            language = p[Keys.LANGUAGE] ?: "English",
            manualLat = p[Keys.MANUAL_LAT],
            manualLon = p[Keys.MANUAL_LON],
            manualLocationLabel = p[Keys.MANUAL_LABEL],
        )
    }

    suspend fun setOnboardingDone() = context.astravaDataStore.edit { it[Keys.ONBOARDING_DONE] = true }

    suspend fun setAuthenticatedUser(name: String, email: String) = context.astravaDataStore.edit {
        it[Keys.IS_GUEST] = false
        it[Keys.USER_NAME] = name
        it[Keys.USER_EMAIL] = email
    }

    suspend fun setGuestMode() = context.astravaDataStore.edit {
        it[Keys.IS_GUEST] = true
        it[Keys.USER_NAME] = "Guest Explorer"
        it[Keys.USER_EMAIL] = ""
    }

    suspend fun setNightVision(enabled: Boolean) = context.astravaDataStore.edit { it[Keys.NIGHT_VISION] = enabled }
    suspend fun setEventAlerts(enabled: Boolean) = context.astravaDataStore.edit { it[Keys.EVENT_ALERTS] = enabled }
    suspend fun setArLines(enabled: Boolean) = context.astravaDataStore.edit { it[Keys.AR_LINES] = enabled }
    suspend fun setUnits(units: String) = context.astravaDataStore.edit { it[Keys.UNITS] = units }
    suspend fun setLanguage(language: String) = context.astravaDataStore.edit { it[Keys.LANGUAGE] = language }

    suspend fun setManualLocation(lat: Double, lon: Double, label: String) = context.astravaDataStore.edit {
        it[Keys.MANUAL_LAT] = lat
        it[Keys.MANUAL_LON] = lon
        it[Keys.MANUAL_LABEL] = label
    }
}
