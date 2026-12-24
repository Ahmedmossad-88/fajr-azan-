package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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
        private val KEY_TOTAL_WAKES = intPreferencesKey("total_fajr_wakes")
        private val KEY_AVG_DISMISS_SEC = intPreferencesKey("avg_dismiss_seconds")
        private val KEY_PUNCTUALITY_SCORE = intPreferencesKey("punctuality_score")
        private val KEY_LAST_WAKE_LABEL = stringPreferencesKey("last_wake_time_label")
        private val KEY_FRIEND_CIRCLE_CODE = stringPreferencesKey("friend_circle_code")
        private val KEY_LAST_WAKE_DAY = longPreferencesKey("last_wake_epoch_day")
        private val KEY_AI_WALLPAPER_USED = intPreferencesKey("ai_wallpaper_used")
        private val KEY_AI_COACH_USED = intPreferencesKey("ai_coach_used")
        private val KEY_AI_QUOTA_DAY = longPreferencesKey("ai_quota_epoch_day")
        private val KEY_ACTIVE_WALLPAPER = stringPreferencesKey("active_wallpaper_path")
        private val KEY_EXTRA_LOUD = booleanPreferencesKey("extra_loud_boost")
        private val KEY_SPOKEN_GREETING = booleanPreferencesKey("spoken_greeting")
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        private val KEY_LEADERBOARD_OPT_IN = booleanPreferencesKey("leaderboard_opt_in")
        private val KEY_AUTO_MARK_FAJR = booleanPreferencesKey("auto_mark_fajr_on_wake")
        private val KEY_THEME_PRESET_ID = stringPreferencesKey("theme_preset_id")
        private val KEY_CUSTOM_PRIMARY_ARGB = intPreferencesKey("custom_primary_argb")
        private val KEY_CUSTOM_ACCENT_ARGB = intPreferencesKey("custom_accent_argb")
        private val KEY_CUSTOM_SURFACE_ARGB = intPreferencesKey("custom_surface_argb")
        private val KEY_PAGE_COLOR_HOME = intPreferencesKey("page_color_home")
        private val KEY_PAGE_COLOR_TRACKER = intPreferencesKey("page_color_tracker")
        private val KEY_PAGE_COLOR_QIBLA = intPreferencesKey("page_color_qibla")
        private val KEY_PAGE_COLOR_QURAN = intPreferencesKey("page_color_quran")

        private fun keyForPage(page: AppPageThemeKey) = when (page) {
            AppPageThemeKey.HOME -> KEY_PAGE_COLOR_HOME
            AppPageThemeKey.TRACKER -> KEY_PAGE_COLOR_TRACKER
            AppPageThemeKey.QIBLA -> KEY_PAGE_COLOR_QIBLA
            AppPageThemeKey.QURAN -> KEY_PAGE_COLOR_QURAN
        }
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { p ->
        val today = currentEpochDay()
        val storedQuotaDay = p[KEY_AI_QUOTA_DAY] ?: -1L
        val resetQuota = storedQuotaDay != today
        val pageOverrides = buildMap<AppPageThemeKey, Int> {
            AppPageThemeKey.entries.forEach { key ->
                p[keyForPage(key)]?.let { put(key, it) }
            }
        }
        UserPrefs(
            themeMode = ThemeModePref.entries.firstOrNull { it.name == p[KEY_THEME] } ?: ThemeModePref.SYSTEM,
            language = LanguagePref.safeValueOf(p[KEY_LANG]),
            calcMethod = FajrCalcMethod.fromId(p[KEY_CALC_METHOD]),
            latitude = p[KEY_LAT] ?: 30.0444,
            longitude = p[KEY_LON] ?: 31.2357,
            cityName = p[KEY_CITY] ?: "Cairo, Egypt",
            currentStreak = p[KEY_STREAK] ?: 0,
            bestStreak = p[KEY_BEST_STREAK] ?: 0,
            totalFajrWakes = p[KEY_TOTAL_WAKES] ?: 0,
            avgDismissSeconds = p[KEY_AVG_DISMISS_SEC] ?: 0,
            punctualityScore = p[KEY_PUNCTUALITY_SCORE] ?: computePunctualityScore(
                currentStreak = p[KEY_STREAK] ?: 0,
                bestStreak = p[KEY_BEST_STREAK] ?: 0,
                totalWakes = p[KEY_TOTAL_WAKES] ?: 0,
                avgDismissSeconds = p[KEY_AVG_DISMISS_SEC] ?: 0,
                snoozePenalty = 0
            ),
            lastWakeTimeLabel = p[KEY_LAST_WAKE_LABEL] ?: "",
            friendCircleCode = p[KEY_FRIEND_CIRCLE_CODE] ?: "",
            lastWakeEpochDay = p[KEY_LAST_WAKE_DAY] ?: -1L,
            aiWallpaperUsedToday = if (resetQuota) 0 else (p[KEY_AI_WALLPAPER_USED] ?: 0),
            aiCoachUsedToday = if (resetQuota) 0 else (p[KEY_AI_COACH_USED] ?: 0),
            aiQuotaEpochDay = today,
            activeWallpaperPath = p[KEY_ACTIVE_WALLPAPER],
            extraLoudBoost = p[KEY_EXTRA_LOUD] ?: false,
            spokenGreeting = p[KEY_SPOKEN_GREETING] ?: true,
            onboardingCompleted = p[KEY_ONBOARDING_DONE] ?: false,
            leaderboardOptIn = p[KEY_LEADERBOARD_OPT_IN] ?: true,
            autoMarkFajrOnWake = p[KEY_AUTO_MARK_FAJR] ?: true,
            customTheme = CustomThemeConfig(
                presetId = p[KEY_THEME_PRESET_ID] ?: "emerald_gold",
                customPrimaryArgb = p[KEY_CUSTOM_PRIMARY_ARGB],
                customAccentArgb = p[KEY_CUSTOM_ACCENT_ARGB],
                customSurfaceTintArgb = p[KEY_CUSTOM_SURFACE_ARGB],
                pageAccentOverrides = pageOverrides
            )
        )
    }

    suspend fun getSnapshot(): UserPrefs = prefsFlow.first()

    suspend fun setThemeMode(mode: ThemeModePref) {
        context.dataStore.edit { it[KEY_THEME] = mode.name }
    }

    suspend fun setThemePreset(presetId: String) {
        context.dataStore.edit { p ->
            p[KEY_THEME_PRESET_ID] = presetId
            if (presetId != "custom") {
                p.remove(KEY_CUSTOM_PRIMARY_ARGB)
                p.remove(KEY_CUSTOM_ACCENT_ARGB)
                p.remove(KEY_CUSTOM_SURFACE_ARGB)
            }
        }
    }

    suspend fun setCustomGlobalColors(
        primaryArgb: Int?,
        accentArgb: Int?,
        surfaceTintArgb: Int?
    ) {
        context.dataStore.edit { p ->
            p[KEY_THEME_PRESET_ID] = "custom"
            if (primaryArgb != null) p[KEY_CUSTOM_PRIMARY_ARGB] = primaryArgb else p.remove(KEY_CUSTOM_PRIMARY_ARGB)
            if (accentArgb != null) p[KEY_CUSTOM_ACCENT_ARGB] = accentArgb else p.remove(KEY_CUSTOM_ACCENT_ARGB)
            if (surfaceTintArgb != null) p[KEY_CUSTOM_SURFACE_ARGB] = surfaceTintArgb else p.remove(KEY_CUSTOM_SURFACE_ARGB)
        }
    }

    suspend fun setPageAccentColor(page: AppPageThemeKey, argb: Int?) {
        context.dataStore.edit { p ->
            val key = keyForPage(page)
            if (argb != null) p[key] = argb else p.remove(key)
        }
    }

    suspend fun resetCustomTheme() {
        context.dataStore.edit { p ->
            p[KEY_THEME_PRESET_ID] = "emerald_gold"
            p.remove(KEY_CUSTOM_PRIMARY_ARGB)
            p.remove(KEY_CUSTOM_ACCENT_ARGB)
            p.remove(KEY_CUSTOM_SURFACE_ARGB)
            AppPageThemeKey.entries.forEach { p.remove(keyForPage(it)) }
        }
    }

    suspend fun setAutoMarkFajrOnWake(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_MARK_FAJR] = enabled }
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

    suspend fun setExtraLoudBoost(enabled: Boolean) {
        context.dataStore.edit { it[KEY_EXTRA_LOUD] = enabled }
    }

    suspend fun setSpokenGreeting(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SPOKEN_GREETING] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[KEY_ONBOARDING_DONE] = completed }
    }

    suspend fun setLeaderboardOptIn(enabled: Boolean) {
        context.dataStore.edit { it[KEY_LEADERBOARD_OPT_IN] = enabled }
    }

    suspend fun setFriendCircleCode(code: String) {
        val sanitized = code.uppercase().replace(Regex("[^A-Z0-9]"), "").take(6)
        context.dataStore.edit {
            it[KEY_FRIEND_CIRCLE_CODE] = if (sanitized.length == 6) sanitized else ""
        }
    }

    suspend fun recordWakeCompletion(
        dismissDurationSeconds: Int = 30,
        snoozeCount: Int = 0,
        wakeTimeLabel: String = ""
    ): Pair<Int, Int> {
        val today = currentEpochDay()
        var newStreak = 1
        var newBest = 1
        context.dataStore.edit { p ->
            val lastDay = p[KEY_LAST_WAKE_DAY] ?: -1L
            val cur = p[KEY_STREAK] ?: 0
            val best = p[KEY_BEST_STREAK] ?: 0
            val total = p[KEY_TOTAL_WAKES] ?: 0
            val prevAvg = p[KEY_AVG_DISMISS_SEC] ?: 0
            newStreak = when {
                lastDay == today -> cur.coerceAtLeast(1)
                lastDay == today - 1L -> cur + 1
                else -> 1
            }
            newBest = maxOf(best, newStreak)
            val newTotal = total + 1
            val safeDismiss = dismissDurationSeconds.coerceIn(1, 3600)
            val newAvgDismiss = if (total <= 0) {
                safeDismiss
            } else {
                ((prevAvg * total) + safeDismiss) / newTotal
            }
            val newScore = computePunctualityScore(
                currentStreak = newStreak,
                bestStreak = newBest,
                totalWakes = newTotal,
                avgDismissSeconds = newAvgDismiss,
                snoozePenalty = snoozeCount.coerceIn(0, 10) * 15
            )
            p[KEY_STREAK] = newStreak
            p[KEY_BEST_STREAK] = newBest
            p[KEY_TOTAL_WAKES] = newTotal
            p[KEY_AVG_DISMISS_SEC] = newAvgDismiss
            p[KEY_PUNCTUALITY_SCORE] = newScore
            if (wakeTimeLabel.isNotBlank()) {
                p[KEY_LAST_WAKE_LABEL] = wakeTimeLabel.take(24)
            }
            p[KEY_LAST_WAKE_DAY] = today
        }
        return Pair(newStreak, newBest)
    }

    private fun computePunctualityScore(
        currentStreak: Int,
        bestStreak: Int,
        totalWakes: Int,
        avgDismissSeconds: Int,
        snoozePenalty: Int
    ): Int {
        if (totalWakes <= 0 && currentStreak <= 0) return 0
        // Reward daily streak momentum, overall consistency, and fast zero-snooze wake-ups
        val streakPts = currentStreak * 120
        val bestPts = bestStreak * 30
        val wakesPts = totalWakes * 25
        val speedBonus = if (avgDismissSeconds > 0) {
            (120 - avgDismissSeconds.coerceAtMost(120))
        } else 0
        return (streakPts + bestPts + wakesPts + speedBonus - snoozePenalty).coerceIn(0, 100_000)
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
