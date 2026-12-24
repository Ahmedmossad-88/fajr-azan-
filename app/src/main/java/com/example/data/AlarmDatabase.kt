package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey val id: String,
    val label: String,
    val mode: String,
    val hour: Int,
    val minute: Int,
    val offsetMinutes: Int,
    val enabled: Boolean,
    val repeatDaysCsv: String,
    val soundSource: String,
    val soundId: String,
    val soundTitle: String,
    val soundUri: String,
    val volumeRamp: Boolean,
    val volumeLock: Boolean,
    val snoozeLimit: Int,
    val snoozeMinutes: Int,
    val emergencyShutdownMinutes: Int = 5,
    val wakeUpCheckMinutes: Int = 0,
    val barcodeValue: String = "",
    val photoRefPath: String = "",
    val missionsCsv: String,
    val wallpaperPath: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): AlarmItem = AlarmItem(
        id = id,
        label = label,
        mode = AlarmMode.safeValueOf(mode),
        hour = hour,
        minute = minute,
        offsetMinutes = offsetMinutes,
        enabled = enabled,
        repeatDays = repeatDaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() },
        soundSource = SoundSource.safeValueOf(soundSource),
        soundId = soundId,
        soundTitle = soundTitle,
        soundUri = soundUri,
        volumeRamp = volumeRamp,
        volumeLock = volumeLock,
        snoozeLimit = snoozeLimit,
        snoozeMinutes = snoozeMinutes,
        emergencyShutdownMinutes = emergencyShutdownMinutes.coerceIn(5, 10),
        wakeUpCheckMinutes = wakeUpCheckMinutes.coerceIn(0, 15),
        barcodeValue = barcodeValue,
        photoRefPath = photoRefPath,
        missions = missionsCsv.split("|").mapNotNull { if (it.isBlank()) null else MissionConfig.decode(it) },
        wallpaperPath = wallpaperPath,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(item: AlarmItem): AlarmEntity = AlarmEntity(
            id = item.id,
            label = item.label,
            mode = item.mode.name,
            hour = item.hour,
            minute = item.minute,
            offsetMinutes = item.offsetMinutes,
            enabled = item.enabled,
            repeatDaysCsv = item.repeatDays.joinToString(","),
            soundSource = item.soundSource.name,
            soundId = item.soundId,
            soundTitle = item.soundTitle,
            soundUri = item.soundUri,
            volumeRamp = item.volumeRamp,
            volumeLock = item.volumeLock,
            snoozeLimit = item.snoozeLimit,
            snoozeMinutes = item.snoozeMinutes,
            emergencyShutdownMinutes = item.emergencyShutdownMinutes.coerceIn(5, 10),
            wakeUpCheckMinutes = item.wakeUpCheckMinutes.coerceIn(0, 15),
            barcodeValue = item.barcodeValue,
            photoRefPath = item.photoRefPath,
            missionsCsv = item.missions.joinToString("|") { it.encode() },
            wallpaperPath = item.wallpaperPath,
            createdAtMillis = item.createdAtMillis,
            updatedAtMillis = item.updatedAtMillis
        )
    }
}

@Entity(tableName = "wake_logs")
data class WakeLogEntity(
    @PrimaryKey val id: String,
    val alarmLabel: String,
    val scheduledTimeLabel: String,
    val dismissDurationSeconds: Int,
    val snoozeCount: Int,
    val missionsSummary: String,
    val usedEmergencyEscape: Boolean,
    val completedAtMillis: Long
) {
    fun toDomain() = WakeLogItem(
        id = id,
        alarmLabel = alarmLabel,
        scheduledTimeLabel = scheduledTimeLabel,
        dismissDurationSeconds = dismissDurationSeconds,
        snoozeCount = snoozeCount,
        missionsSummary = missionsSummary,
        usedEmergencyEscape = usedEmergencyEscape,
        completedAtMillis = completedAtMillis
    )

    companion object {
        fun fromDomain(item: WakeLogItem) = WakeLogEntity(
            id = item.id,
            alarmLabel = item.alarmLabel,
            scheduledTimeLabel = item.scheduledTimeLabel,
            dismissDurationSeconds = item.dismissDurationSeconds,
            snoozeCount = item.snoozeCount,
            missionsSummary = item.missionsSummary,
            usedEmergencyEscape = item.usedEmergencyEscape,
            completedAtMillis = item.completedAtMillis
        )
    }
}

@Entity(tableName = "favorite_sounds")
data class FavoriteSoundEntity(
    @PrimaryKey val id: String,
    val source: String,
    val title: String,
    val attribution: String,
    val category: String,
    val previewUrl: String,
    val localCachePath: String?,
    val savedAtMillis: Long
)

@Entity(tableName = "phrases")
data class PhraseEntity(
    @PrimaryKey val id: String,
    val text: String,
    val language: String,
    val category: String
) {
    fun toDomain() = PhraseItem(id, text, language, category)
}

@Entity(tableName = "wallpapers")
data class WallpaperEntity(
    @PrimaryKey val id: String,
    val prompt: String,
    val aspectRatio: String,
    val localFileName: String,
    val createdAtMillis: Long
) {
    fun toDomain() = WallpaperMetaItem(id, prompt, aspectRatio, localFileName, createdAtMillis)
}

@Entity(tableName = "prayer_logs")
data class PrayerDayLogEntity(
    @PrimaryKey val dateKey: String,
    val fajrStatus: String,
    val dhuhrStatus: String,
    val asrStatus: String,
    val maghribStatus: String,
    val ishaStatus: String,
    val sunnahMask: Int,
    val quranWirdDone: Boolean,
    val quranPagesRead: Int,
    val updatedAtMillis: Long
) {
    fun toDomain(): PrayerDayLog = PrayerDayLog(
        dateKey = dateKey,
        fajrStatus = PrayerStatus.safeValueOf(fajrStatus),
        dhuhrStatus = PrayerStatus.safeValueOf(dhuhrStatus),
        asrStatus = PrayerStatus.safeValueOf(asrStatus),
        maghribStatus = PrayerStatus.safeValueOf(maghribStatus),
        ishaStatus = PrayerStatus.safeValueOf(ishaStatus),
        sunnahMask = sunnahMask and 0x3F,
        quranWirdDone = quranWirdDone,
        quranPagesRead = quranPagesRead.coerceIn(0, 604),
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(log: PrayerDayLog): PrayerDayLogEntity = PrayerDayLogEntity(
            dateKey = log.dateKey,
            fajrStatus = log.fajrStatus.name,
            dhuhrStatus = log.dhuhrStatus.name,
            asrStatus = log.asrStatus.name,
            maghribStatus = log.maghribStatus.name,
            ishaStatus = log.ishaStatus.name,
            sunnahMask = log.sunnahMask and 0x3F,
            quranWirdDone = log.quranWirdDone,
            quranPagesRead = log.quranPagesRead.coerceIn(0, 604),
            updatedAtMillis = log.updatedAtMillis
        )
    }
}

@Dao
interface FajrDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC")
    fun observeAlarms(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms")
    suspend fun getAllAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun getAlarmById(id: String): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarm(alarm: AlarmEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarms(alarms: List<AlarmEntity>)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteAlarm(id: String)

    @Query("SELECT * FROM wake_logs ORDER BY completedAtMillis DESC LIMIT 50")
    fun observeWakeLogs(): Flow<List<WakeLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWakeLog(log: WakeLogEntity)

    @Query("SELECT * FROM favorite_sounds ORDER BY savedAtMillis DESC")
    fun observeFavorites(): Flow<List<FavoriteSoundEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavorite(fav: FavoriteSoundEntity)

    @Query("DELETE FROM favorite_sounds WHERE id = :id")
    suspend fun deleteFavorite(id: String)

    @Query("SELECT * FROM phrases")
    fun observePhrases(): Flow<List<PhraseEntity>>

    @Query("SELECT * FROM phrases")
    suspend fun getAllPhrases(): List<PhraseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPhrase(phrase: PhraseEntity)

    @Query("DELETE FROM phrases WHERE id = :id")
    suspend fun deletePhrase(id: String)

    @Query("SELECT * FROM wallpapers ORDER BY createdAtMillis DESC")
    fun observeWallpapers(): Flow<List<WallpaperEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallpaper(wallpaper: WallpaperEntity)

    @Query("DELETE FROM wallpapers WHERE id = :id")
    suspend fun deleteWallpaper(id: String)

    @Query("SELECT * FROM prayer_logs ORDER BY dateKey DESC LIMIT 90")
    fun observePrayerLogs(): Flow<List<PrayerDayLogEntity>>

    @Query("SELECT * FROM prayer_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getPrayerLogByDate(dateKey: String): PrayerDayLogEntity?

    @Query("SELECT * FROM prayer_logs ORDER BY dateKey DESC LIMIT 90")
    suspend fun getAllPrayerLogs(): List<PrayerDayLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrayerLog(log: PrayerDayLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrayerLogs(logs: List<PrayerDayLogEntity>)
}

@Database(
    entities = [
        AlarmEntity::class,
        WakeLogEntity::class,
        FavoriteSoundEntity::class,
        PhraseEntity::class,
        WallpaperEntity::class,
        PrayerDayLogEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class FajrDatabase : RoomDatabase() {
    abstract fun fajrDao(): FajrDao

    companion object {
        @Volatile
        private var INSTANCE: FajrDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE alarms ADD COLUMN wakeUpCheckMinutes INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE alarms ADD COLUMN photoRefPath TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `prayer_logs` (
                        `dateKey` TEXT NOT NULL,
                        `fajrStatus` TEXT NOT NULL,
                        `dhuhrStatus` TEXT NOT NULL,
                        `asrStatus` TEXT NOT NULL,
                        `maghribStatus` TEXT NOT NULL,
                        `ishaStatus` TEXT NOT NULL,
                        `sunnahMask` INTEGER NOT NULL,
                        `quranWirdDone` INTEGER NOT NULL,
                        `quranPagesRead` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`dateKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): FajrDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FajrDatabase::class.java,
                    "fajr_alarm_local.db"
                ).addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
