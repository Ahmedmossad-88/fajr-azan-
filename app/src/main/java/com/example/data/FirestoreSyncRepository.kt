package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreSyncRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Google Sign-In required for cloud sync.")

    suspend fun upsertUserProfile(prefs: UserPrefs, displayName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Fajr User" }.take(80)
            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "themeMode" to prefs.themeMode.name,
                    "languageCode" to prefs.language.name,
                    "calcMethod" to prefs.calcMethod.id,
                    "latitude" to prefs.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to prefs.longitude.coerceIn(-180.0, 180.0),
                    "cityName" to prefs.cityName.trim().ifBlank { "Cairo, Egypt" }.take(80),
                    "currentStreak" to prefs.currentStreak.coerceAtLeast(0),
                    "bestStreak" to prefs.bestStreak.coerceAtLeast(0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "displayName" to safeName,
                    "themeMode" to prefs.themeMode.name,
                    "languageCode" to prefs.language.name,
                    "calcMethod" to prefs.calcMethod.id,
                    "latitude" to prefs.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to prefs.longitude.coerceIn(-180.0, 180.0),
                    "cityName" to prefs.cityName.trim().ifBlank { "Cairo, Egypt" }.take(80),
                    "currentStreak" to prefs.currentStreak.coerceAtLeast(0),
                    "bestStreak" to prefs.bestStreak.coerceAtLeast(0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchUserProfile(): Result<FirestoreUserProfile?> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val snap = db.collection("users").document(uid).get().await()
            val profile = if (snap.exists()) {
                snap.toObject(FirestoreUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observeAlarms(): Flow<List<AlarmItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/alarms"
        emitAll(
            db.collection("users").document(uid).collection("alarms")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FirestoreAlarmDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { doc ->
                            AlarmItem(
                                id = doc.id,
                                label = doc.label,
                                mode = AlarmMode.safeValueOf(doc.mode),
                                hour = doc.hour.toInt().coerceIn(0, 23),
                                minute = doc.minute.toInt().coerceIn(0, 59),
                                offsetMinutes = doc.offsetMinutes.toInt().coerceIn(-180, 180),
                                enabled = doc.enabled,
                                repeatDays = doc.repeatDays.map { it.toInt() }.filter { it in 1..7 },
                                soundSource = SoundSource.safeValueOf(doc.soundSource),
                                soundId = doc.soundId.ifBlank { "builtin_dawn_chime" },
                                soundTitle = doc.soundTitle.ifBlank { "Dawn Chime" },
                                soundUri = doc.soundUri,
                                volumeRamp = doc.volumeRamp,
                                volumeLock = doc.volumeLock,
                                snoozeLimit = doc.snoozeLimit.toInt().coerceIn(0, 10),
                                snoozeMinutes = doc.snoozeMinutes.toInt().coerceIn(1, 30),
                                emergencyShutdownMinutes = doc.emergencyShutdownMinutes.toInt().coerceIn(5, 10),
                                wakeUpCheckMinutes = doc.wakeUpCheckMinutes.toInt().coerceIn(0, 15),
                                barcodeValue = doc.barcodeValue,
                                photoRefPath = doc.photoRefPath,
                                missions = doc.missions.mapNotNull { MissionConfig.decode(it) },
                                wallpaperPath = doc.wallpaperPath,
                                createdAtMillis = doc.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                                updatedAtMillis = doc.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                            )
                        }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val exceptionToLog = fsError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertAlarm(alarm: AlarmItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/alarms/${alarm.id}"
        return try {
            val uid = requireUserId()
            val safeId = alarm.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128).ifBlank { "alarm_${System.currentTimeMillis()}" }
            val docRef = db.collection("users").document(uid).collection("alarms").document(safeId)
            docPath = docRef.path
            val existing = docRef.get().await()
            val baseMap = mutableMapOf<String, Any?>(
                "label" to alarm.label.trim().take(80),
                "mode" to alarm.mode.name,
                "hour" to alarm.hour.coerceIn(0, 23),
                "minute" to alarm.minute.coerceIn(0, 59),
                "offsetMinutes" to alarm.offsetMinutes.coerceIn(-180, 180),
                "enabled" to alarm.enabled,
                "repeatDays" to alarm.repeatDays.filter { it in 1..7 }.take(7),
                "soundSource" to alarm.soundSource.name,
                "soundId" to alarm.soundId.take(200).ifBlank { "builtin_dawn_chime" },
                "soundTitle" to alarm.soundTitle.take(120).ifBlank { "Dawn Chime" },
                "soundUri" to alarm.soundUri.take(500),
                "volumeRamp" to alarm.volumeRamp,
                "volumeLock" to alarm.volumeLock,
                "snoozeLimit" to alarm.snoozeLimit.coerceIn(0, 10),
                "snoozeMinutes" to alarm.snoozeMinutes.coerceIn(1, 30),
                "emergencyShutdownMinutes" to alarm.emergencyShutdownMinutes.coerceIn(5, 10),
                "wakeUpCheckMinutes" to alarm.wakeUpCheckMinutes.coerceIn(0, 15),
                "barcodeValue" to alarm.barcodeValue.take(200),
                "photoRefPath" to alarm.photoRefPath.take(300),
                "missions" to alarm.missions.take(8).map { it.encode() },
                "wallpaperPath" to alarm.wallpaperPath?.take(300)?.ifBlank { null },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseMap.filterValues { it != null }).await()
            } else {
                docRef.update(baseMap.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAlarm(alarmId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/alarms/$alarmId"
        return try {
            val uid = requireUserId()
            val safeId = alarmId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            val docRef = db.collection("users").document(uid).collection("alarms").document(safeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addWakeLog(log: WakeLogItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/wake_logs/${log.id}"
        return try {
            val uid = requireUserId()
            val safeId = log.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128).ifBlank { "log_${System.currentTimeMillis()}" }
            val docRef = db.collection("users").document(uid).collection("wake_logs").document(safeId)
            docPath = docRef.path
            val payload = mapOf(
                "alarmLabel" to log.alarmLabel.take(80),
                "scheduledTimeLabel" to log.scheduledTimeLabel.ifBlank { "05:00" }.take(40),
                "dismissDurationSeconds" to log.dismissDurationSeconds.coerceIn(0, 7200),
                "snoozeCount" to log.snoozeCount.coerceIn(0, 20),
                "missionsSummary" to log.missionsSummary.take(160),
                "usedEmergencyEscape" to log.usedEmergencyEscape,
                "completedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveFavoriteSound(sound: SoundEntry): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/favorite_sounds/${sound.id}"
        return try {
            val uid = requireUserId()
            val safeId = sound.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128).ifBlank { "snd_${System.currentTimeMillis()}" }
            val docRef = db.collection("users").document(uid).collection("favorite_sounds").document(safeId)
            docPath = docRef.path
            val payload = mapOf(
                "soundId" to sound.id.take(200),
                "soundSource" to sound.source.name,
                "title" to sound.title.ifBlank { "Alarm Tone" }.take(120),
                "attribution" to sound.attribution.take(120),
                "category" to sound.category.take(60),
                "previewUrl" to sound.previewUrl.take(500),
                "savedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFavoriteSound(soundId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/favorite_sounds/$soundId"
        return try {
            val uid = requireUserId()
            val safeId = soundId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            val docRef = db.collection("users").document(uid).collection("favorite_sounds").document(safeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPhrase(phrase: PhraseItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/phrases/${phrase.id}"
        return try {
            val uid = requireUserId()
            val safeText = phrase.text.trim()
            require(safeText.length in 3..160) { "Phrase must be 3 to 160 characters." }
            val safeId = phrase.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            val docRef = db.collection("users").document(uid).collection("phrases").document(safeId)
            docPath = docRef.path
            val lang = if (phrase.language == "AR") "AR" else "EN"
            val cat = if (phrase.category in listOf("FAJR", "DISCIPLINE", "GRATITUDE")) phrase.category else "FAJR"
            docRef.set(
                mapOf(
                    "text" to safeText,
                    "language" to lang,
                    "category" to cat,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePhrase(phraseId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/phrases/$phraseId"
        return try {
            val uid = requireUserId()
            val safeId = phraseId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            val docRef = db.collection("users").document(uid).collection("phrases").document(safeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveWallpaperMeta(meta: WallpaperMetaItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/wallpapers/${meta.id}"
        return try {
            val uid = requireUserId()
            val safeId = meta.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            val docRef = db.collection("users").document(uid).collection("wallpapers").document(safeId)
            docPath = docRef.path
            val allowedRatios = setOf("1:1", "2:3", "3:2", "3:4", "4:3", "9:16", "16:9", "21:9")
            val ratio = if (meta.aspectRatio in allowedRatios) meta.aspectRatio else "9:16"
            docRef.set(
                mapOf(
                    "prompt" to meta.prompt.trim().take(300).ifBlank { "Dawn sky" },
                    "aspectRatio" to ratio,
                    "localFileName" to meta.localFileName.take(120).ifBlank { "wallpaper.png" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertPrayerLog(log: PrayerDayLog): Result<Unit> {
        val safeDate = log.dateKey.trim()
        if (!Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(safeDate)) {
            return Result.failure(IllegalArgumentException("Invalid prayer log dateKey"))
        }
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/prayer_logs/$safeDate"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("prayer_logs").document(safeDate)
            docPath = docRef.path
            val payload = mapOf(
                "fajrStatus" to log.fajrStatus.name,
                "dhuhrStatus" to log.dhuhrStatus.name,
                "asrStatus" to log.asrStatus.name,
                "maghribStatus" to log.maghribStatus.name,
                "ishaStatus" to log.ishaStatus.name,
                "sunnahMask" to (log.sunnahMask and 0x3F),
                "quranWirdDone" to log.quranWirdDone,
                "quranPagesRead" to log.quranPagesRead.coerceIn(0, 604),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchPrayerLogs(limit: Long = 90L): Result<List<PrayerDayLog>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/prayer_logs"
        return try {
            val snap = db.collection("users").document(uid)
                .collection("prayer_logs")
                .limit(limit)
                .get()
                .await()
            val items = snap.toObjects(
                FirestorePrayerLogDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).mapNotNull { doc ->
                if (!Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(doc.dateKey)) return@mapNotNull null
                PrayerDayLog(
                    dateKey = doc.dateKey,
                    fajrStatus = PrayerStatus.safeValueOf(doc.fajrStatus),
                    dhuhrStatus = PrayerStatus.safeValueOf(doc.dhuhrStatus),
                    asrStatus = PrayerStatus.safeValueOf(doc.asrStatus),
                    maghribStatus = PrayerStatus.safeValueOf(doc.maghribStatus),
                    ishaStatus = PrayerStatus.safeValueOf(doc.ishaStatus),
                    sunnahMask = doc.sunnahMask.toInt() and 0x3F,
                    quranWirdDone = doc.quranWirdDone,
                    quranPagesRead = doc.quranPagesRead.toInt().coerceIn(0, 604),
                    updatedAtMillis = doc.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /** Matches `allow list: if isSignedIn() && resource.data.published == true;` strictly. */
    suspend fun fetchPublishedSoundCatalog(): Result<List<SoundEntry>> {
        val path = "sound_catalog"
        return try {
            requireUserId()
            val snap = db.collection("sound_catalog")
                .whereEqualTo("published", true)
                .get()
                .await()
            val items = snap.toObjects(FirestoreCatalogSound::class.java).map { doc ->
                SoundEntry(
                    id = doc.id,
                    source = SoundSource.CATALOG,
                    title = doc.title.ifBlank { "Catalog Tone" },
                    category = doc.category.ifBlank { "Alarm" },
                    durationSeconds = doc.durationSeconds.toInt().coerceAtLeast(1),
                    license = doc.license.ifBlank { "CC0" },
                    attribution = doc.attribution,
                    previewUrl = doc.previewUrl
                )
            }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * Upserts the signed-in user's public Fajr streak & morning punctuality entry
     * (display name + city + optional friend circle code only, zero PII/email).
     */
    suspend fun upsertLeaderboardEntry(prefs: UserPrefs, rawDisplayName: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "fajr_leaderboard/$uid"
        return try {
            val cleanName = rawDisplayName
                ?.substringBefore("@")
                ?.trim()
                ?.ifBlank { "Fajr Champion" }
                ?.take(50)
                ?: "Fajr Champion"
            val safeCircle = prefs.friendCircleCode
                .uppercase()
                .replace(Regex("[^A-Z0-9]"), "")
                .let { if (it.length == 6) it else "" }
            val payload = mapOf(
                "displayName" to cleanName,
                "cityName" to prefs.cityName.trim().take(80),
                "currentStreak" to prefs.currentStreak.coerceIn(0, 5000),
                "bestStreak" to prefs.bestStreak.coerceIn(0, 5000),
                "totalWakes" to prefs.totalFajrWakes.coerceIn(0, 50000),
                "avgDismissSeconds" to prefs.avgDismissSeconds.coerceIn(0, 3600),
                "punctualityScore" to prefs.punctualityScore.coerceIn(0, 100000),
                "circleCode" to safeCircle,
                "lastWakeTimeLabel" to prefs.lastWakeTimeLabel.trim().take(24),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("fajr_leaderboard").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLeaderboardEntry(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "fajr_leaderboard/$uid"
        return try {
            db.collection("fajr_leaderboard").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun mapLeaderboardDocs(docs: List<FirestoreLeaderboardDoc>): List<LeaderboardEntry> =
        docs.map { doc ->
            LeaderboardEntry(
                userId = doc.userId,
                displayName = doc.displayName.ifBlank { "Fajr Champion" },
                cityName = doc.cityName,
                currentStreak = doc.currentStreak.toInt().coerceAtLeast(0),
                bestStreak = doc.bestStreak.toInt().coerceAtLeast(0),
                totalWakes = doc.totalWakes.toInt().coerceAtLeast(0),
                avgDismissSeconds = doc.avgDismissSeconds.toInt().coerceAtLeast(0),
                punctualityScore = doc.punctualityScore.toInt().coerceAtLeast(0),
                circleCode = doc.circleCode,
                lastWakeTimeLabel = doc.lastWakeTimeLabel
            )
        }.sortedWith(
            compareByDescending<LeaderboardEntry> { it.punctualityScore }
                .thenByDescending { it.currentStreak }
                .thenByDescending { it.bestStreak }
                .thenBy { if (it.avgDismissSeconds > 0) it.avgDismissSeconds else Int.MAX_VALUE }
        )

    /**
     * Real-time Firestore snapshot listener for the global Fajr Leaderboard.
     * Single-field orderBy requires zero composite index.
     */
    fun observeTopLeaderboard(limit: Long = 50L): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "fajr_leaderboard"
        emitAll(
            db.collection("fajr_leaderboard")
                .orderBy("punctualityScore", Query.Direction.DESCENDING)
                .limit(limit)
                .snapshots()
                .map { snapshot ->
                    mapLeaderboardDocs(
                        snapshot.toObjects(
                            FirestoreLeaderboardDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val exceptionToLog = fsError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Real-time Firestore snapshot listener scoped to a 6-character Friends Circle invite code.
     * Uses single-field whereEqualTo (zero composite index required).
     */
    fun observeCircleLeaderboard(circleCode: String): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val normalized = circleCode.uppercase().replace(Regex("[^A-Z0-9]"), "")
        if (normalized.length != 6) {
            emit(emptyList())
            return@flow
        }
        val path = "fajr_leaderboard?circleCode=$normalized"
        emitAll(
            db.collection("fajr_leaderboard")
                .whereEqualTo("circleCode", normalized)
                .snapshots()
                .map { snapshot ->
                    mapLeaderboardDocs(
                        snapshot.toObjects(
                            FirestoreLeaderboardDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val exceptionToLog = fsError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchTopLeaderboard(limit: Long = 50L): Result<List<LeaderboardEntry>> {
        val path = "fajr_leaderboard"
        return try {
            requireUserId()
            val snap = db.collection("fajr_leaderboard")
                .orderBy("punctualityScore", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .await()
            val entries = mapLeaderboardDocs(
                snap.toObjects(
                    FirestoreLeaderboardDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            )
            Result.success(entries)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }
}
