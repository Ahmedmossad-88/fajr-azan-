package com.example.data

import android.content.Context
import com.example.alarm.AlarmScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * Offline-first repository for Fajr Alarm.
 * Always writes to Room immediately so Guest Mode and BootReceiver/AlarmReceiver
 * work 100% offline. Optionally mirrors changes to Firestore when signed in with Google.
 */
class FajrAlarmRepository(
    private val context: Context
) {
    private val appContext: Context = context.applicationContext
    private val db: FajrDatabase by lazy { FajrDatabase.getInstance(appContext) }
    private val dao: FajrDao by lazy { db.fajrDao() }
    val prefs: PreferencesStore by lazy { PreferencesStore(appContext) }
    val cloud: FirestoreSyncRepository by lazy { FirestoreSyncRepository(appContext) }

    val alarmsFlow: Flow<List<AlarmItem>> by lazy {
        dao.observeAlarms().map { list -> list.map { it.toDomain() } }
    }
    val wakeLogsFlow: Flow<List<WakeLogItem>> by lazy {
        dao.observeWakeLogs().map { list -> list.map { it.toDomain() } }
    }
    val favoritesFlow: Flow<List<FavoriteSoundEntity>> by lazy { dao.observeFavorites() }
    val phrasesFlow: Flow<List<PhraseItem>> by lazy {
        dao.observePhrases().map { list -> list.map { it.toDomain() } }
    }
    val wallpapersFlow: Flow<List<WallpaperMetaItem>> by lazy {
        dao.observeWallpapers().map { list -> list.map { it.toDomain() } }
    }
    val prayerLogsFlow: Flow<List<PrayerDayLog>> by lazy {
        dao.observePrayerLogs().map { list -> list.map { it.toDomain() } }
    }

    suspend fun saveAlarm(alarm: AlarmItem): Result<AlarmItem> {
        val id = alarm.id.ifBlank { "alm_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
        val updated = alarm.copy(id = id, updatedAtMillis = System.currentTimeMillis())
        dao.upsertAlarm(AlarmEntity.fromDomain(updated))
        val p = prefs.getSnapshot()
        AlarmScheduler.scheduleOrCancel(context, updated, p.latitude, p.longitude, p.calcMethod)
        return if (Firebase.auth.currentUser != null) {
            cloud.upsertAlarm(updated).map { updated }
        } else {
            Result.success(updated)
        }
    }

    suspend fun toggleAlarm(alarm: AlarmItem, enabled: Boolean): Result<Unit> {
        val updated = alarm.copy(enabled = enabled, updatedAtMillis = System.currentTimeMillis())
        dao.upsertAlarm(AlarmEntity.fromDomain(updated))
        val p = prefs.getSnapshot()
        AlarmScheduler.scheduleOrCancel(context, updated, p.latitude, p.longitude, p.calcMethod)
        return if (Firebase.auth.currentUser != null) {
            cloud.upsertAlarm(updated)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun deleteAlarm(alarmId: String): Result<Unit> {
        dao.deleteAlarm(alarmId)
        AlarmScheduler.cancel(context, alarmId)
        return if (Firebase.auth.currentUser != null) {
            cloud.deleteAlarm(alarmId)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun rescheduleAllAlarms() {
        val p = prefs.getSnapshot()
        val alarms = dao.getAllAlarms().map { it.toDomain() }
        alarms.forEach { alarm ->
            AlarmScheduler.scheduleOrCancel(context, alarm, p.latitude, p.longitude, p.calcMethod)
        }
    }

    suspend fun recordWakeCompletion(
        alarmLabel: String,
        scheduledTimeLabel: String,
        dismissDurationSeconds: Int,
        snoozeCount: Int,
        missionsSummary: String,
        usedEmergencyEscape: Boolean
    ): Result<Unit> {
        val log = WakeLogItem(
            id = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            alarmLabel = alarmLabel,
            scheduledTimeLabel = scheduledTimeLabel,
            dismissDurationSeconds = dismissDurationSeconds,
            snoozeCount = snoozeCount,
            missionsSummary = missionsSummary,
            usedEmergencyEscape = usedEmergencyEscape,
            completedAtMillis = System.currentTimeMillis()
        )
        dao.insertWakeLog(WakeLogEntity.fromDomain(log))
        prefs.recordWakeCompletion(
            dismissDurationSeconds = dismissDurationSeconds,
            snoozeCount = snoozeCount,
            wakeTimeLabel = scheduledTimeLabel
        )
        val latestPrefs = prefs.getSnapshot()
        if (latestPrefs.autoMarkFajrOnWake) {
            val todayKey = PrayerDayLog.dateKeyFor()
            val existingLog = dao.getPrayerLogByDate(todayKey)?.toDomain() ?: PrayerDayLog(dateKey = todayKey)
            if (existingLog.fajrStatus == PrayerStatus.PENDING) {
                val updatedPrayerLog = existingLog.withStatus(PrayerName.FAJR, PrayerStatus.ON_TIME)
                dao.upsertPrayerLog(PrayerDayLogEntity.fromDomain(updatedPrayerLog))
                if (Firebase.auth.currentUser != null) {
                    cloud.upsertPrayerLog(updatedPrayerLog)
                }
            }
        }
        return if (Firebase.auth.currentUser != null) {
            val displayName = Firebase.auth.currentUser?.displayName ?: "Fajr User"
            val profileRes = cloud.upsertUserProfile(latestPrefs, displayName)
            val logRes = cloud.addWakeLog(log)
            if (latestPrefs.leaderboardOptIn) {
                cloud.upsertLeaderboardEntry(latestPrefs, displayName)
            }
            if (logRes.isFailure) logRes else profileRes
        } else {
            Result.success(Unit)
        }
    }

    suspend fun setPrayerStatus(dateKey: String, prayer: PrayerName, status: PrayerStatus): Result<PrayerDayLog> {
        val current = dao.getPrayerLogByDate(dateKey)?.toDomain() ?: PrayerDayLog(dateKey = dateKey)
        val updated = current.withStatus(prayer, status)
        dao.upsertPrayerLog(PrayerDayLogEntity.fromDomain(updated))
        if (Firebase.auth.currentUser != null) {
            cloud.upsertPrayerLog(updated)
        }
        return Result.success(updated)
    }

    suspend fun cyclePrayerStatus(dateKey: String, prayer: PrayerName): Result<PrayerDayLog> {
        val current = dao.getPrayerLogByDate(dateKey)?.toDomain() ?: PrayerDayLog(dateKey = dateKey)
        val next = current.statusFor(prayer).nextCycle()
        return setPrayerStatus(dateKey, prayer, next)
    }

    suspend fun toggleSunnah(dateKey: String, habit: SunnahHabit): Result<PrayerDayLog> {
        val current = dao.getPrayerLogByDate(dateKey)?.toDomain() ?: PrayerDayLog(dateKey = dateKey)
        val updated = current.toggleSunnah(habit)
        dao.upsertPrayerLog(PrayerDayLogEntity.fromDomain(updated))
        if (Firebase.auth.currentUser != null) {
            cloud.upsertPrayerLog(updated)
        }
        return Result.success(updated)
    }

    suspend fun updateQuranWird(dateKey: String, done: Boolean, pagesRead: Int): Result<PrayerDayLog> {
        val current = dao.getPrayerLogByDate(dateKey)?.toDomain() ?: PrayerDayLog(dateKey = dateKey)
        val updated = current.copy(
            quranWirdDone = done,
            quranPagesRead = pagesRead.coerceIn(0, 604),
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertPrayerLog(PrayerDayLogEntity.fromDomain(updated))
        if (Firebase.auth.currentUser != null) {
            cloud.upsertPrayerLog(updated)
        }
        return Result.success(updated)
    }

    suspend fun toggleFavoriteSound(sound: SoundEntry, currentlyFavorite: Boolean): Result<Unit> {
        return if (currentlyFavorite) {
            dao.deleteFavorite(sound.id)
            if (Firebase.auth.currentUser != null) cloud.removeFavoriteSound(sound.id) else Result.success(Unit)
        } else {
            dao.upsertFavorite(
                FavoriteSoundEntity(
                    id = sound.id,
                    source = sound.source.name,
                    title = sound.title,
                    attribution = sound.attribution,
                    category = sound.category,
                    previewUrl = sound.previewUrl,
                    localCachePath = sound.localCachePath,
                    savedAtMillis = System.currentTimeMillis()
                )
            )
            if (Firebase.auth.currentUser != null) cloud.saveFavoriteSound(sound) else Result.success(Unit)
        }
    }

    suspend fun addPhrase(text: String, language: String, category: String): Result<Unit> {
        val clean = text.trim()
        if (clean.length !in 3..160) {
            return Result.failure(IllegalArgumentException("Phrase must be between 3 and 160 characters."))
        }
        val item = PhraseItem(
            id = "phr_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            text = clean,
            language = if (language == "AR") "AR" else "EN",
            category = category
        )
        dao.upsertPhrase(PhraseEntity(item.id, item.text, item.language, item.category))
        return if (Firebase.auth.currentUser != null) cloud.addPhrase(item) else Result.success(Unit)
    }

    suspend fun deletePhrase(phraseId: String): Result<Unit> {
        dao.deletePhrase(phraseId)
        return if (Firebase.auth.currentUser != null) cloud.deletePhrase(phraseId) else Result.success(Unit)
    }

    suspend fun getTypingPhrases(isArabic: Boolean): List<String> {
        val custom = dao.getAllPhrases()
            .filter { if (isArabic) it.language == "AR" else it.language == "EN" }
            .map { it.text }
        val defaults = if (isArabic) DEFAULT_ARABIC_PHRASES else DEFAULT_ENGLISH_PHRASES
        return (custom + defaults).distinct()
    }

    suspend fun saveWallpaperRecord(prompt: String, aspectRatio: String, localFileName: String): Result<Unit> {
        val meta = WallpaperMetaItem(
            id = "wlp_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            prompt = prompt.trim().take(300),
            aspectRatio = aspectRatio,
            localFileName = localFileName,
            createdAtMillis = System.currentTimeMillis()
        )
        dao.insertWallpaper(WallpaperEntity(meta.id, meta.prompt, meta.aspectRatio, meta.localFileName, meta.createdAtMillis))
        return if (Firebase.auth.currentUser != null) cloud.saveWallpaperMeta(meta) else Result.success(Unit)
    }

    suspend fun deleteWallpaperRecord(id: String) {
        dao.deleteWallpaper(id)
    }

    suspend fun syncWithCloudOnSignIn(): Result<Unit> {
        val user = Firebase.auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val localPrefs = prefs.getSnapshot()
            val remoteProfile = cloud.fetchUserProfile().getOrNull()
            if (remoteProfile != null) {
                prefs.applyCloudProfile(remoteProfile)
            } else {
                cloud.upsertUserProfile(localPrefs, user.displayName ?: "Fajr User")
            }
            val localAlarms = dao.getAllAlarms().map { it.toDomain() }
            localAlarms.forEach { cloud.upsertAlarm(it) }
            val localLogs = dao.getAllPrayerLogs().map { it.toDomain() }
            val remoteLogs = cloud.fetchPrayerLogs().getOrDefault(emptyList())
            val localByDate = localLogs.associateBy { it.dateKey }
            val remoteByDate = remoteLogs.associateBy { it.dateKey }
            val mergedDates = (localByDate.keys + remoteByDate.keys)
            val toSaveLocal = mutableListOf<PrayerDayLogEntity>()
            mergedDates.forEach { dateKey ->
                val loc = localByDate[dateKey]
                val rem = remoteByDate[dateKey]
                when {
                    loc != null && rem == null -> cloud.upsertPrayerLog(loc)
                    loc == null && rem != null -> toSaveLocal += PrayerDayLogEntity.fromDomain(rem)
                    loc != null && rem != null -> {
                        if (rem.updatedAtMillis > loc.updatedAtMillis) {
                            toSaveLocal += PrayerDayLogEntity.fromDomain(rem)
                        } else if (loc.updatedAtMillis > rem.updatedAtMillis) {
                            cloud.upsertPrayerLog(loc)
                        }
                    }
                }
            }
            if (toSaveLocal.isNotEmpty()) {
                dao.upsertPrayerLogs(toSaveLocal)
            }
            val updatedPrefs = prefs.getSnapshot()
            if (updatedPrefs.leaderboardOptIn) {
                cloud.upsertLeaderboardEntry(updatedPrefs, user.displayName)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncLeaderboardOptIn(optIn: Boolean): Result<Unit> {
        prefs.setLeaderboardOptIn(optIn)
        val user = Firebase.auth.currentUser ?: return Result.success(Unit)
        return if (optIn) {
            cloud.upsertLeaderboardEntry(prefs.getSnapshot(), user.displayName)
        } else {
            cloud.deleteLeaderboardEntry()
        }
    }

    suspend fun syncLeaderboardNow(): Result<Unit> {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        val snapshot = prefs.getSnapshot()
        if (!snapshot.leaderboardOptIn) {
            prefs.setLeaderboardOptIn(true)
        }
        return cloud.upsertLeaderboardEntry(prefs.getSnapshot(), user.displayName)
    }

    suspend fun setFriendCircleCode(code: String): Result<String> {
        val normalized = code.uppercase().replace(Regex("[^A-Z0-9]"), "")
        if (normalized.length != 6) {
            return Result.failure(IllegalArgumentException("Circle code must be 6 letters/numbers."))
        }
        prefs.setFriendCircleCode(normalized)
        val user = Firebase.auth.currentUser
        if (user != null) {
            val latest = prefs.getSnapshot()
            if (latest.leaderboardOptIn) {
                val res = cloud.upsertLeaderboardEntry(latest, user.displayName)
                if (res.isFailure) return Result.failure(res.exceptionOrNull() ?: Exception("Sync failed"))
            }
        }
        return Result.success(normalized)
    }

    suspend fun leaveFriendCircle(): Result<Unit> {
        prefs.setFriendCircleCode("")
        val user = Firebase.auth.currentUser ?: return Result.success(Unit)
        val latest = prefs.getSnapshot()
        return if (latest.leaderboardOptIn) {
            cloud.upsertLeaderboardEntry(latest, user.displayName)
        } else {
            Result.success(Unit)
        }
    }

    companion object {
        val DEFAULT_ENGLISH_PHRASES = listOf(
            "Prayer is better than sleep",
            "I rise with purpose and gratitude today",
            "Every sunrise is a fresh chance to grow",
            "Discipline at dawn builds strength all day",
            "My mind is awake and my heart is ready"
        )
        val DEFAULT_ARABIC_PHRASES = listOf(
            "الصلاة خير من النوم",
            "أصبحنا وأصبح الملك لله والحمد لله",
            "بداية الفجر بركة ونور ليومي كله",
            "الانضباط عند الفجر يصنع يوماً عظيماً",
            "استيقظت بعزيمة وشكر لبداية جديدة"
        )
    }
}
