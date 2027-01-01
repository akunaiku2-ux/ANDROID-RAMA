/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.settings

/**
 * Ngatur preferensi UI ringan lewat DataStore (tema, biometrik, pengingat, dll.) supaya pengaturan langsung keingat begitu app dibuka lagi.
 */

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import id.ac.unimal.unimalone.core.AppConstants
import id.ac.unimal.unimalone.domain.AppLanguage
import id.ac.unimal.unimalone.domain.AppSettings
import id.ac.unimal.unimalone.domain.ColorPalette
import id.ac.unimal.unimalone.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import java.io.IOException
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "unimal_one_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_PALETTE = stringPreferencesKey("color_palette")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast_enabled")
        val LANGUAGE = stringPreferencesKey("language")
        val APP_LOCK = booleanPreferencesKey("app_lock")
        val FLAG_SECURE = booleanPreferencesKey("flag_secure")
        val ALLOW_PORTAL_HTTP = booleanPreferencesKey("allow_portal_http")
        val RAMA_RATE_LIMIT_MS = longPreferencesKey("rama_rate_limit_ms")
        val PUBLISHED_ONLY_DEFAULT = booleanPreferencesKey("published_only_default")
        val WIFI_ONLY_SYNC = booleanPreferencesKey("wifi_only_sync")
        val CLASS_REMINDERS = booleanPreferencesKey("class_reminders")
        val REMINDER_LEAD_MINUTES = intPreferencesKey("reminder_lead_minutes")
        val CACHE_LIMIT_MB = intPreferencesKey("cache_limit_mb")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .map { prefs ->
        AppSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
            colorPalette = runCatching { ColorPalette.valueOf(prefs[Keys.COLOR_PALETTE] ?: "EMERALD") }.getOrDefault(ColorPalette.EMERALD),
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: false,
            highContrastEnabled = prefs[Keys.HIGH_CONTRAST] ?: false,
            language = AppLanguage.entries.firstOrNull { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.INDONESIAN,
            appLockEnabled = prefs[Keys.APP_LOCK] ?: false,
            flagSecureEnabled = prefs[Keys.FLAG_SECURE] ?: false,
            allowPortalHttp = prefs[Keys.ALLOW_PORTAL_HTTP] ?: false,
            ramaRateLimitMs = (prefs[Keys.RAMA_RATE_LIMIT_MS] ?: AppConstants.DEFAULT_SYNC_DELAY_MS)
                .coerceAtLeast(AppConstants.MIN_SYNC_DELAY_MS),
            publishedOnlyDefault = prefs[Keys.PUBLISHED_ONLY_DEFAULT] ?: true,
            wifiOnlySync = prefs[Keys.WIFI_ONLY_SYNC] ?: false,
            classRemindersEnabled = prefs[Keys.CLASS_REMINDERS] ?: false,
            reminderLeadMinutes = prefs[Keys.REMINDER_LEAD_MINUTES] ?: 15,
            cacheLimitMb = (prefs[Keys.CACHE_LIMIT_MB] ?: 512).coerceIn(256, 4096)
        )
        }
        // Corrupt DataStore file must degrade to defaults, never crash-loop the app (A-09/A-11).
        // NOTE: catch must stay DOWNSTREAM of map - upstream the flow still emits Preferences.
        .catch { e ->
            if (e is IOException) emit(AppSettings()) else throw e
        }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.settingsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = done }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setColorPalette(palette: ColorPalette) {
        context.settingsDataStore.edit {
            it[Keys.COLOR_PALETTE] = palette.name
            it[Keys.DYNAMIC_COLOR] = false
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setAppLock(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.APP_LOCK] = enabled }
    }

    suspend fun setFlagSecure(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.FLAG_SECURE] = enabled }
    }

    suspend fun setAllowPortalHttp(allowed: Boolean) {
        context.settingsDataStore.edit { it[Keys.ALLOW_PORTAL_HTTP] = allowed }
    }

    suspend fun setRamaRateLimitMs(delayMs: Long) {
        context.settingsDataStore.edit {
            it[Keys.RAMA_RATE_LIMIT_MS] = delayMs.coerceAtLeast(AppConstants.MIN_SYNC_DELAY_MS)
        }
    }

    suspend fun setPublishedOnlyDefault(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.PUBLISHED_ONLY_DEFAULT] = enabled }
    }

    suspend fun setWifiOnlySync(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.WIFI_ONLY_SYNC] = enabled }
    }

    suspend fun setClassRemindersEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.CLASS_REMINDERS] = enabled }
    }

    suspend fun setReminderLeadMinutes(minutes: Int) {
        context.settingsDataStore.edit { it[Keys.REMINDER_LEAD_MINUTES] = minutes.coerceIn(5, 60) }
    }

    suspend fun setCacheLimitMb(limitMb: Int) {
        context.settingsDataStore.edit { it[Keys.CACHE_LIMIT_MB] = limitMb.coerceIn(256, 4096) }
    }
}
