package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.fajr.FajrCalcMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fajr_alarm_prefs")

class PreferencesStore(private val context: Context) {

    companion object {
        const val DAILY_WALLPAPER_QUOTA = 3
        const val DAILY_COACH_QUOTA = 10

        private val KEY_THEME = stringPreferencesKey("theme_mode")
        private val KEY_LANG = stringPreferencesKey("language_code")
        private val KEY_CALC_METHOD = stringPreferencesKey("calc_method")
        private val KEY_LAT = doublePreferencesKey("latitude")
        private val KEY_LON = doublePreferencesKey("longitude")
        private val KEY_CITY = stringPreferencesKey("city_name")
        private val KEY_STREAK = intPreferencesKey("current_streak")
        private val KEY_BEST_STREAK = intPreferencesKey("best_streak")
        private val KEY_LAST_WAKE_DAY = longPreferencesKey("last_wake_epoch_day")
        private val KEY_AI_WALLPAPER_USED = intPreferencesKey("ai_wallpaper_used")
        private val KEY_AI_COACH_USED = intPreferencesKey("ai_coach_used")
        private val KEY_AI_QUOTA_DAY = longPreferencesKey("ai_quota_epoch_day")
        private val KEY_ACTIVE_WALLPAPER = stringPreferencesKey("active_wallpaper_path")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { p ->
        val today = currentEpochDay()
        val storedQuotaDay = p[KEY_AI_QUOTA_DAY] ?: -1L
        val resetQuota = storedQuotaDay != today
        UserPrefs(
            themeMode = ThemeModePref.entries.firstOrNull { it.name == p[KEY_THEME] } ?: ThemeModePref.SYSTEM,
            language = LanguagePref.entries.firstOrNull { it.name == p[KEY_LANG] } ?: LanguagePref.SYSTEM,
            calcMethod = FajrCalcMethod.fromId(p[KEY_CALC_METHOD]),
            latitude = p[KEY_LAT] ?: 30.0444,
            longitude = p[KEY_LON] ?: 31.2357,
            cityName = p[KEY_CITY] ?: "Cairo, Egypt",
            currentStreak = p[KEY_STREAK] ?: 0,
            bestStreak = p[KEY_BEST_STREAK] ?: 0,
            lastWakeEpochDay = p[KEY_LAST_WAKE_DAY] ?: -1L,
            aiWallpaperUsedToday = if (resetQuota) 0 else (p[KEY_AI_WALLPAPER_USED] ?: 0),
            aiCoachUsedToday = if (resetQuota) 0 else (p[KEY_AI_COACH_USED] ?: 0),
            aiQuotaEpochDay = today,
            activeWallpaperPath = p[KEY_ACTIVE_WALLPAPER]
        )
    }

    suspend fun getSnapshot(): UserPrefs = prefsFlow.first()

    suspend fun setThemeMode(mode: ThemeModePref) {
        context.dataStore.edit { it[KEY_THEME] = mode.name }
    }

    suspend fun setLanguage(lang: LanguagePref) {
        context.dataStore.edit { it[KEY_LANG] = lang.name }
    }

    suspend fun setLocation(cityName: String, latitude: Double, longitude: Double, method: FajrCalcMethod) {
        context.dataStore.edit {
            it[KEY_CITY] = cityName
            it[KEY_LAT] = latitude
            it[KEY_LON] = longitude
            it[KEY_CALC_METHOD] = method.id
        }
    }

    suspend fun setCalcMethod(method: FajrCalcMethod) {
        context.dataStore.edit { it[KEY_CALC_METHOD] = method.id }
    }

    suspend fun setActiveWallpaperPath(path: String?) {
        context.dataStore.edit {
            if (path.isNullOrBlank()) it.remove(KEY_ACTIVE_WALLPAPER)
            else it[KEY_ACTIVE_WALLPAPER] = path
        }
    }

    suspend fun recordWakeCompletion(): Pair<Int, Int> {
        val today = currentEpochDay()
        var newStreak = 1
        var newBest = 1
        context.dataStore.edit { p ->
            val lastDay = p[KEY_LAST_WAKE_DAY] ?: -1L
            val cur = p[KEY_STREAK] ?: 0
            val best = p[KEY_BEST_STREAK] ?: 0
            newStreak = when {
                lastDay == today -> cur.coerceAtLeast(1)
                lastDay == today - 1L -> cur + 1
                else -> 1
            }
            newBest = maxOf(best, newStreak)
            p[KEY_STREAK] = newStreak
            p[KEY_BEST_STREAK] = newBest
            p[KEY_LAST_WAKE_DAY] = today
        }
        return Pair(newStreak, newBest)
    }

    suspend fun applyCloudProfile(profile: FirestoreUserProfile) {
        context.dataStore.edit { p ->
            p[KEY_THEME] = profile.themeMode
            p[KEY_LANG] = profile.languageCode
            p[KEY_CALC_METHOD] = profile.calcMethod
            p[KEY_LAT] = profile.latitude
            p[KEY_LON] = profile.longitude
            p[KEY_CITY] = profile.cityName
            p[KEY_STREAK] = maxOf(p[KEY_STREAK] ?: 0, profile.currentStreak.toInt())
            p[KEY_BEST_STREAK] = maxOf(p[KEY_BEST_STREAK] ?: 0, profile.bestStreak.toInt())
        }
    }

    suspend fun tryConsumeWallpaperQuota(): Boolean {
        val today = currentEpochDay()
        var allowed = false
        context.dataStore.edit { p ->
            val day = p[KEY_AI_QUOTA_DAY] ?: -1L
            val used = if (day == today) (p[KEY_AI_WALLPAPER_USED] ?: 0) else 0
            val coachUsed = if (day == today) (p[KEY_AI_COACH_USED] ?: 0) else 0
            if (used < DAILY_WALLPAPER_QUOTA) {
                p[KEY_AI_QUOTA_DAY] = today
                p[KEY_AI_WALLPAPER_USED] = used + 1
                p[KEY_AI_COACH_USED] = coachUsed
                allowed = true
            }
        }
        return allowed
    }

    suspend fun tryConsumeCoachQuota(): Boolean {
        val today = currentEpochDay()
        var allowed = false
        context.dataStore.edit { p ->
            val day = p[KEY_AI_QUOTA_DAY] ?: -1L
            val used = if (day == today) (p[KEY_AI_COACH_USED] ?: 0) else 0
            val wallUsed = if (day == today) (p[KEY_AI_WALLPAPER_USED] ?: 0) else 0
            if (used < DAILY_COACH_QUOTA) {
                p[KEY_AI_QUOTA_DAY] = today
                p[KEY_AI_COACH_USED] = used + 1
                p[KEY_AI_WALLPAPER_USED] = wallUsed
                allowed = true
            }
        }
        return allowed
    }

    private fun currentEpochDay(): Long =
        TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
}
