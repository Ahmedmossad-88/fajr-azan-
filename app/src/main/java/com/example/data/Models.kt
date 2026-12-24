package com.example.data

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.example.fajr.FajrCalcMethod
import com.example.fajr.FajrCalculator
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.Locale

enum class AlarmMode {
    FIXED, FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA;
    companion object {
        fun safeValueOf(raw: String?): AlarmMode =
            entries.firstOrNull { it.name == raw } ?: FIXED
    }
}

enum class SoundSource {
    BUILTIN, CATALOG, FREESOUND, DEVICE;
    companion object {
        fun safeValueOf(raw: String?): SoundSource =
            entries.firstOrNull { it.name == raw } ?: BUILTIN
    }
}

enum class MissionType {
    MATH, SHAKE, MEMORY, TYPING, SQUAT, WALK, BARCODE, PHOTO;
    companion object {
        fun safeValueOf(raw: String?): MissionType =
            entries.firstOrNull { it.name == raw } ?: MATH
    }
}

enum class MissionDifficulty(val mathCount: Int, val shakeTarget: Int, val memoryRounds: Int, val squatTarget: Int, val walkSteps: Int) {
    EASY(mathCount = 3, shakeTarget = 15, memoryRounds = 2, squatTarget = 8, walkSteps = 15),
    MEDIUM(mathCount = 5, shakeTarget = 30, memoryRounds = 3, squatTarget = 15, walkSteps = 30),
    HARD(mathCount = 8, shakeTarget = 50, memoryRounds = 4, squatTarget = 25, walkSteps = 50);

    companion object {
        fun safeValueOf(raw: String?): MissionDifficulty =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

@Immutable
data class MissionConfig(
    val type: MissionType,
    val difficulty: MissionDifficulty = MissionDifficulty.MEDIUM,
    val targetCount: Int = defaultTarget(type, difficulty)
) {
    fun encode(): String = "${type.name}:${difficulty.name}:$targetCount"

    companion object {
        fun defaultTarget(type: MissionType, difficulty: MissionDifficulty): Int = when (type) {
            MissionType.MATH -> difficulty.mathCount
            MissionType.SHAKE -> difficulty.shakeTarget
            MissionType.MEMORY -> difficulty.memoryRounds
            MissionType.TYPING -> 1
            MissionType.SQUAT -> difficulty.squatTarget
            MissionType.WALK -> difficulty.walkSteps
            MissionType.BARCODE -> 1
            MissionType.PHOTO -> 1
        }

        fun decode(raw: String): MissionConfig? {
            val parts = raw.split(":")
            if (parts.isEmpty()) return null
            val type = MissionType.safeValueOf(parts.getOrNull(0))
            val diff = MissionDifficulty.safeValueOf(parts.getOrNull(1))
            val count = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 200) ?: defaultTarget(type, diff)
            return MissionConfig(type, diff, count)
        }
    }
}

@Immutable
data class AlarmItem(
    val id: String,
    val label: String,
    val mode: AlarmMode = AlarmMode.FIXED,
    val hour: Int = 5,
    val minute: Int = 0,
    val offsetMinutes: Int = 0,
    val enabled: Boolean = true,
    val repeatDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7), // 1=Mon..7=Sun
    val soundSource: SoundSource = SoundSource.BUILTIN,
    val soundId: String = "athan_makkah",
    val soundTitle: String = "Makkah Athan",
    val soundUri: String = "https://www.islamcan.com/audio/adhan/azan1.mp3",
    val volumeRamp: Boolean = true,
    val volumeLock: Boolean = true,
    val snoozeLimit: Int = 1,
    val snoozeMinutes: Int = 5,
    val emergencyShutdownMinutes: Int = 5,
    val wakeUpCheckMinutes: Int = 0, // 0 = off, 3, 5, 10
    val barcodeValue: String = "",
    val photoRefPath: String = "",
    val missions: List<MissionConfig> = listOf(MissionConfig(MissionType.MATH, MissionDifficulty.EASY, 3)),
    val wallpaperPath: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun resolveNextTriggerMillis(
        latitude: Double,
        longitude: Double,
        method: FajrCalcMethod,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val activeDays = repeatDays.filter { it in 1..7 }.toSet()
        for (dayOffset in 0..8) {
            val candidate = (now.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (activeDays.isNotEmpty()) {
                val isoDay = calendarDayToIso(candidate.get(Calendar.DAY_OF_WEEK))
                if (isoDay !in activeDays) continue
            }
            when (mode) {
                AlarmMode.FIXED -> {
                    candidate.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                    candidate.set(Calendar.MINUTE, minute.coerceIn(0, 59))
                }
                AlarmMode.FAJR -> {
                    val times = FajrCalculator.calculateForDate(candidate, latitude, longitude, method)
                    candidate.timeInMillis = times.fajrTimeMillis + offsetMinutes * 60_000L
                }
                AlarmMode.SUNRISE -> {
                    val times = FajrCalculator.calculateForDate(candidate, latitude, longitude, method)
                    candidate.timeInMillis = times.sunriseTimeMillis + offsetMinutes * 60_000L
                }
                AlarmMode.DHUHR -> {
                    val times = FajrCalculator.calculateForDate(candidate, latitude, longitude, method)
                    candidate.timeInMillis = times.dhuhrTimeMillis + offsetMinutes * 60_000L
                }
                AlarmMode.ASR -> {
                    val times = FajrCalculator.calculateForDate(candidate, latitude, longitude, method)
                    candidate.timeInMillis = times.asrTimeMillis + offsetMinutes * 60_000L
                }
                AlarmMode.MAGHRIB -> {
                    val times = FajrCalculator.calculateForDate(candidate, latitude, longitude, method)
                    candidate.timeInMillis = times.maghribTimeMillis + offsetMinutes * 60_000L
                }
                AlarmMode.ISHA -> {
                    val times = FajrCalculator.calculateForDate(candidate, latitude, longitude, method)
                    candidate.timeInMillis = times.ishaTimeMillis + offsetMinutes * 60_000L
                }
            }
            if (candidate.timeInMillis > nowMillis + 2_000L) {
                return candidate.timeInMillis
            }
        }
        return nowMillis + 24 * 60 * 60_000L
    }

    fun formatResolvedTime(
        latitude: Double,
        longitude: Double,
        method: FajrCalcMethod,
        is24Hour: Boolean = false
    ): String {
        val millis = resolveNextTriggerMillis(latitude, longitude, method)
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        return if (is24Hour) {
            String.format(Locale.US, "%02d:%02d", h, m)
        } else {
            val amPm = if (h < 12) "AM" else "PM"
            val h12 = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
        }
    }

    companion object {
        fun calendarDayToIso(calDay: Int): Int = when (calDay) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }
}

@Immutable
data class WakeLogItem(
    val id: String,
    val alarmLabel: String,
    val scheduledTimeLabel: String,
    val dismissDurationSeconds: Int,
    val snoozeCount: Int,
    val missionsSummary: String,
    val usedEmergencyEscape: Boolean,
    val completedAtMillis: Long
)

@Immutable
data class SoundEntry(
    val id: String,
    val source: SoundSource,
    val title: String,
    val titleAr: String = title,
    val category: String,
    val durationSeconds: Int,
    val license: String,
    val attribution: String,
    val previewUrl: String = "",
    val localCachePath: String? = null,
    val isFavorite: Boolean = false
)

@Immutable
data class PhraseItem(
    val id: String,
    val text: String,
    val language: String = "EN",
    val category: String = "FAJR"
)

@Immutable
data class WallpaperMetaItem(
    val id: String,
    val prompt: String,
    val aspectRatio: String,
    val localFileName: String,
    val createdAtMillis: Long
)

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    val userId: String = "",
    val displayName: String = "",
    val themeMode: String = "SYSTEM",
    val languageCode: String = "SYSTEM",
    val calcMethod: String = "EGYPT",
    val latitude: Double = 30.0444,
    val longitude: Double = 31.2357,
    val cityName: String = "Cairo, Egypt",
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreAlarmDoc(
    @DocumentId val id: String = "",
    val label: String = "",
    val mode: String = "FIXED",
    val hour: Long = 5L,
    val minute: Long = 0L,
    val offsetMinutes: Long = 0L,
    val enabled: Boolean = true,
    val repeatDays: List<Long> = emptyList(),
    val soundSource: String = "BUILTIN",
    val soundId: String = "builtin_dawn_chime",
    val soundTitle: String = "Dawn Chime",
    val soundUri: String = "",
    val volumeRamp: Boolean = true,
    val volumeLock: Boolean = true,
    val snoozeLimit: Long = 1L,
    val snoozeMinutes: Long = 5L,
    val emergencyShutdownMinutes: Long = 5L,
    val wakeUpCheckMinutes: Long = 0L,
    val barcodeValue: String = "",
    val photoRefPath: String = "",
    val missions: List<String> = emptyList(),
    val wallpaperPath: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreCatalogSound(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "",
    val durationSeconds: Long = 15L,
    val license: String = "CC0",
    val attribution: String = "",
    val previewUrl: String = "",
    val published: Boolean = true
)

enum class ThemeModePref { SYSTEM, LIGHT, DARK }
enum class LanguagePref { SYSTEM, EN, AR }

@Immutable
data class LeaderboardEntry(
    val userId: String,
    val displayName: String,
    val cityName: String,
    val currentStreak: Int,
    val bestStreak: Int,
    val totalWakes: Int,
    val avgDismissSeconds: Int = 0,
    val punctualityScore: Int = 0,
    val circleCode: String = "",
    val lastWakeTimeLabel: String = ""
)

@Keep
@IgnoreExtraProperties
data class FirestoreLeaderboardDoc(
    @DocumentId val userId: String = "",
    val displayName: String = "",
    val cityName: String = "",
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    val totalWakes: Long = 0L,
    val avgDismissSeconds: Long = 0L,
    val punctualityScore: Long = 0L,
    val circleCode: String = "",
    val lastWakeTimeLabel: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
data class UserPrefs(
    val themeMode: ThemeModePref = ThemeModePref.SYSTEM,
    val language: LanguagePref = LanguagePref.SYSTEM,
    val calcMethod: FajrCalcMethod = FajrCalcMethod.EGYPT,
    val latitude: Double = 30.0444,
    val longitude: Double = 31.2357,
    val cityName: String = "Cairo, Egypt",
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val totalFajrWakes: Int = 0,
    val avgDismissSeconds: Int = 0,
    val punctualityScore: Int = 0,
    val lastWakeTimeLabel: String = "",
    val friendCircleCode: String = "",
    val lastWakeEpochDay: Long = -1L,
    val aiWallpaperUsedToday: Int = 0,
    val aiCoachUsedToday: Int = 0,
    val aiQuotaEpochDay: Long = -1L,
    val activeWallpaperPath: String? = null,
    val extraLoudBoost: Boolean = false,
    val spokenGreeting: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val leaderboardOptIn: Boolean = true
)
