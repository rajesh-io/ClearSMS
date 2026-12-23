package com.clearsms.app.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.clearsms.app.domain.model.ThemeMode
import com.clearsms.app.domain.model.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "clearsms_prefs")

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_CATEGORIZE = booleanPreferencesKey("auto_categorize")
        val OTP_EXPIRY_MINUTES = intPreferencesKey("otp_expiry_minutes")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val OFFLINE_PASSBOOK = booleanPreferencesKey("offline_passbook")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        UserPreferences(
            themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM),
            autoCategorize = prefs[Keys.AUTO_CATEGORIZE] ?: true,
            otpExpiryMinutes = prefs[Keys.OTP_EXPIRY_MINUTES] ?: 15,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            offlinePassbookEnabled = prefs[Keys.OFFLINE_PASSBOOK] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "en"
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAutoCategorize(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CATEGORIZE] = enabled }
    }

    suspend fun setOtpExpiryMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.OTP_EXPIRY_MINUTES] = minutes.coerceIn(1, 1440) }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setOfflinePassbook(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OFFLINE_PASSBOOK] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setAppLanguage(langCode: String) {
        context.dataStore.edit { it[Keys.APP_LANGUAGE] = langCode }
    }
}
