package com.example.ui

import android.content.Context
import android.location.LocationManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.AlarmAudioPlayer
import com.example.audio.AmbientSleepSynth
import com.example.audio.AudioCacheManager
import com.example.audio.BuiltInSounds
import com.example.audio.FreesoundRepository
import com.example.audio.FreesoundSearchResult
import com.example.audio.OnlineFreeSoundRepository
import com.example.audio.OnlineSoundResult
import com.example.audio.SleepSoundCatalog
import com.example.audio.SleepTrack
import com.example.audio.SleepTrackKind
import com.example.data.AlarmItem
import com.example.data.AlarmMode
import com.example.data.FajrAlarmRepository
import com.example.data.FavoriteSoundEntity
import com.example.data.LanguagePref
import com.example.data.LeaderboardEntry
import com.example.data.MissionConfig
import com.example.data.MissionDifficulty
import com.example.data.MissionType
import com.example.data.AppPageThemeKey
import com.example.data.PhraseItem
import com.example.data.PrayerDayLog
import com.example.data.PrayerName
import com.example.data.PrayerStatus
import com.example.data.SoundEntry
import com.example.data.SoundSource
import com.example.data.SunnahHabit
import com.example.data.ThemeModePref
import com.example.data.UserPrefs
import com.example.data.WakeLogItem
import com.example.fajr.AladhanApiClient
import com.example.fajr.CityPreset
import com.example.fajr.DailyDawnTimes
import com.example.fajr.FajrCalcMethod
import com.example.fajr.FajrCalculator
import com.example.quran.DailyQuranRepository
import com.example.quran.DailyQuranVerse
import com.example.quran.LoadedSurah
import com.example.quran.QuranRadioStation
import com.example.quran.QuranReciter
import com.example.quran.QuranSurahRepository
import com.example.quran.RecentQuranEntry
import com.example.quran.SurahAyah
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

@Immutable
data class MainUiState(
    val alarms: List<AlarmItem> = emptyList(),
    val prefs: UserPrefs = UserPrefs(),
    val prefsLoaded: Boolean = false,
    val wakeLogs: List<WakeLogItem> = emptyList(),
    val phrases: List<PhraseItem> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val dawnTimes: DailyDawnTimes = FajrCalculator.calculateForDate(
        Calendar.getInstance(),
        30.0444,
        31.2357,
        FajrCalcMethod.EGYPT
    ),
    val resolvedTimeByAlarmId: Map<String, String> = emptyMap(),
    val nextAlarmMillis: Long? = null,
    val isRefreshingPrayers: Boolean = false,
    val prayerLogsByDate: Map<String, PrayerDayLog> = emptyMap()
) {
    fun prayerLogFor(dateKey: String): PrayerDayLog =
        prayerLogsByDate[dateKey] ?: PrayerDayLog(dateKey = dateKey)

    val todayPrayerLog: PrayerDayLog
        get() = prayerLogFor(PrayerDayLog.dateKeyFor())
}

@Immutable
data class TimerUiState(
    val totalSeconds: Int = 300,
    val remainingSeconds: Int = 300,
    val isRunning: Boolean = false,
    val isRinging: Boolean = false,
    val soundId: String = BuiltInSounds.DEFAULT_SOUND_ID,
    val soundTitle: String = BuiltInSounds.DEFAULT_SOUND_TITLE,
    val soundUrl: String = BuiltInSounds.DEFAULT_SOUND_URL,
    val label: String = "Timer"
)

@Immutable
data class DailyVerseUiState(
    val verse: DailyQuranVerse = DailyQuranRepository.verseAt(DailyQuranRepository.indexForToday()),
    val isLoadingAudio: Boolean = false,
    val isPlaying: Boolean = false
)

@Immutable
data class QuranAudioProgress(
    val positionMs: Int = 0,
    val durationMs: Int = 0
)

@Immutable
data class QuranReaderUiState(
    val openSurah: LoadedSurah? = null,
    val loadingSurahNumber: Int? = null,
    val loadError: String? = null,
    val cachedSurahNumbers: Set<Int> = emptySet(),
    val tafsirByAyah: Map<Int, String> = emptyMap(),
    val tafsirSurahNumber: Int? = null,
    val isLoadingTafsir: Boolean = false,
    val selectedReciterId: String = QuranSurahRepository.reciters.first().id,
    val playingSurahNumber: Int? = null,
    val playingSingleAyahKey: String? = null,
    val playingRadioId: String? = null,
    val isAudioLoading: Boolean = false,
    val isAudioPlaying: Boolean = false,
    val isAudioPaused: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val autoPlayNextSurah: Boolean = true,
    val repeatCurrentSurah: Boolean = false,
    val shuffleMode: Boolean = false,
    val sleepTimerRemainingSec: Int = 0,
    val playerThemeIndex: Int = 0,
    val lowVisionMode: Boolean = false,
    val downloadOverMobileData: Boolean = true,
    val favoriteReciterIds: Set<String> = emptySet(),
    val downloadedAudioByReciter: Map<String, Set<Int>> = emptyMap(),
    val downloadingKeys: Set<String> = emptySet(),
    val recentEntries: List<RecentQuranEntry> = emptyList(),
    val isFullPlayerExpanded: Boolean = false
) {
    val activeReciter: QuranReciter
        get() = QuranSurahRepository.reciterById(selectedReciterId)

    val activeRadio: QuranRadioStation?
        get() = playingRadioId?.let { id -> QuranSurahRepository.liveRadioStations.firstOrNull { it.id == id } }
}

@Immutable
data class SleepSoundsUiState(
    val selectedTrackId: String = SleepSoundCatalog.all.first().id,
    val durationMinutes: Int = 30,
    val remainingSeconds: Int = 30 * 60,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false
)

@Immutable
sealed interface CatalogUiState {
    data object Idle : CatalogUiState
    data object Loading : CatalogUiState
    @Immutable
    data class Success(val items: List<SoundEntry>) : CatalogUiState
    @Immutable
    data class Error(val message: String) : CatalogUiState
}

@Immutable
sealed interface LeaderboardUiState {
    data object Idle : LeaderboardUiState
    data object Loading : LeaderboardUiState
    @Immutable
    data class Success(val entries: List<LeaderboardEntry>) : LeaderboardUiState
    @Immutable
    data class Error(val message: String) : LeaderboardUiState
}

class FajrMainViewModel(
    private val appContext: Context,
    val repository: FajrAlarmRepository
) : ViewModel() {

    companion object {
        fun factory(context: Context, repository: FajrAlarmRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { FajrMainViewModel(context.applicationContext, repository) }
            }
    }

    private val _apiPrayerTimes = MutableStateFlow<DailyDawnTimes?>(null)
    private val _isRefreshingPrayers = MutableStateFlow(false)

    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()
    private var timerJob: Job? = null

    private val _sleepState = MutableStateFlow(SleepSoundsUiState())
    val sleepState: StateFlow<SleepSoundsUiState> = _sleepState.asStateFlow()
    private var sleepJob: Job? = null

    private data class LocationKey(
        val lat: Double,
        val lng: Double,
        val method: FajrCalcMethod
    )

    private data class ResolvedAlarmsSlice(
        val alarms: List<AlarmItem>,
        val resolvedTimes: Map<String, String>,
        val nextAlarmMillis: Long?
    )

    private val locationKeyFlow = repository.prefs.prefsFlow
        .map { LocationKey(it.latitude, it.longitude, it.calcMethod) }
        .distinctUntilChanged()

    private val dawnTimesFlow = combine(locationKeyFlow, _apiPrayerTimes) { loc, apiTimes ->
        apiTimes ?: FajrCalculator.calculateForDate(
            Calendar.getInstance(),
            loc.lat,
            loc.lng,
            loc.method
        )
    }.flowOn(Dispatchers.Default)

    private val resolvedAlarmsFlow = combine(repository.alarmsFlow, locationKeyFlow) { alarms, loc ->
        val now = System.currentTimeMillis()
        val resolvedTimes = HashMap<String, String>(alarms.size)
        var earliestEnabled: Long? = null
        for (alarm in alarms) {
            resolvedTimes[alarm.id] = alarm.formatResolvedTime(loc.lat, loc.lng, loc.method)
            if (alarm.enabled) {
                val trigger = alarm.resolveNextTriggerMillis(loc.lat, loc.lng, loc.method, now)
                if (earliestEnabled == null || trigger < earliestEnabled) {
                    earliestEnabled = trigger
                }
            }
        }
        ResolvedAlarmsSlice(alarms, resolvedTimes, earliestEnabled)
    }.flowOn(Dispatchers.Default)

    private val prayerLogsMapFlow = repository.prayerLogsFlow
        .map { logs -> logs.associateBy { it.dateKey } }
        .flowOn(Dispatchers.Default)

    private val favoriteIdsFlow = repository.favoritesFlow
        .map { favs -> favs.mapTo(HashSet(favs.size)) { it.id } }
        .flowOn(Dispatchers.Default)

    val uiState: StateFlow<MainUiState> = combine(
        resolvedAlarmsFlow,
        repository.prefs.prefsFlow,
        repository.wakeLogsFlow,
        repository.phrasesFlow,
        favoriteIdsFlow,
        dawnTimesFlow,
        _isRefreshingPrayers,
        prayerLogsMapFlow
    ) { args ->
        val alarmSlice = args[0] as ResolvedAlarmsSlice
        val prefs = args[1] as UserPrefs
        @Suppress("UNCHECKED_CAST")
        val logs = args[2] as List<WakeLogItem>
        @Suppress("UNCHECKED_CAST")
        val phrases = args[3] as List<PhraseItem>
        @Suppress("UNCHECKED_CAST")
        val favIds = args[4] as Set<String>
        val dawn = args[5] as DailyDawnTimes
        val refreshing = args[6] as Boolean
        @Suppress("UNCHECKED_CAST")
        val prayerMap = args[7] as Map<String, PrayerDayLog>

        MainUiState(
            alarms = alarmSlice.alarms,
            prefs = prefs,
            prefsLoaded = true,
            wakeLogs = logs,
            phrases = phrases,
            favoriteIds = favIds,
            dawnTimes = dawn,
            resolvedTimeByAlarmId = alarmSlice.resolvedTimes,
            nextAlarmMillis = alarmSlice.nextAlarmMillis,
            isRefreshingPrayers = refreshing,
            prayerLogsByDate = prayerMap
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MainUiState())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _playingSoundId = MutableStateFlow<String?>(null)
    val playingSoundId: StateFlow<String?> = _playingSoundId.asStateFlow()

    private val _cachingSoundIds = MutableStateFlow<Set<String>>(emptySet())
    val cachingSoundIds: StateFlow<Set<String>> = _cachingSoundIds.asStateFlow()

    private val _cachedSafeNames = MutableStateFlow<Set<String>>(emptySet())
    val cachedSafeNames: StateFlow<Set<String>> = _cachedSafeNames.asStateFlow()

    private val _catalogState = MutableStateFlow<CatalogUiState>(CatalogUiState.Idle)
    val catalogState: StateFlow<CatalogUiState> = _catalogState.asStateFlow()

    private val _leaderboardState = MutableStateFlow<LeaderboardUiState>(LeaderboardUiState.Idle)
    val leaderboardState: StateFlow<LeaderboardUiState> = _leaderboardState.asStateFlow()

    private val _circleLeaderboardState = MutableStateFlow<LeaderboardUiState>(LeaderboardUiState.Idle)
    val circleLeaderboardState: StateFlow<LeaderboardUiState> = _circleLeaderboardState.asStateFlow()

    private val _isSyncingLeaderboard = MutableStateFlow(false)
    val isSyncingLeaderboard: StateFlow<Boolean> = _isSyncingLeaderboard.asStateFlow()

    private var globalLeaderboardJob: Job? = null
    private var circleLeaderboardJob: Job? = null

    private val _deviceSounds = MutableStateFlow<List<SoundEntry>>(emptyList())
    val deviceSounds: StateFlow<List<SoundEntry>> = _deviceSounds.asStateFlow()

    private var dailyVerseIndex: Int = DailyQuranRepository.indexForToday()
    private val _dailyVerseState = MutableStateFlow(
        DailyVerseUiState(verse = DailyQuranRepository.verseAt(dailyVerseIndex))
    )
    val dailyVerseState: StateFlow<DailyVerseUiState> = _dailyVerseState.asStateFlow()

    private val _quranReaderState = MutableStateFlow(QuranReaderUiState())
    val quranReaderState: StateFlow<QuranReaderUiState> = _quranReaderState.asStateFlow()
    private val _quranAudioProgress = MutableStateFlow(QuranAudioProgress())
    val quranAudioProgress: StateFlow<QuranAudioProgress> = _quranAudioProgress.asStateFlow()
    private var quranLoadJob: Job? = null
    private var tafsirLoadJob: Job? = null
    private var quranProgressJob: Job? = null
    private var quranSleepTimerJob: Job? = null
    private var quranPrefsLoaded = false
    private val quranPrefs by lazy(LazyThreadSafetyMode.NONE) {
        appContext.getSharedPreferences("quran_hub_prefs", Context.MODE_PRIVATE)
    }

    val builtInSounds: List<SoundEntry> = BuiltInSounds.all

    private fun isArabicLocale(): Boolean = uiState.value.prefs.language.isArabicEffective()

    private fun msg(en: String, ar: String): String = if (isArabicLocale()) ar else en

    init {
        // Defer non-critical network & disk scans slightly so cold-start frame 1 renders instantaneously
        viewModelScope.launch {
            delay(500L)
            refreshPrayerTimesFromApi()
        }
        viewModelScope.launch {
            delay(750L)
            refreshCachedSoundIndex()
        }
    }

    private fun refreshCachedSoundIndex() {
        viewModelScope.launch {
            _cachedSafeNames.value = AudioCacheManager.listCachedSafeNames(appContext)
        }
    }

    fun refreshPrayerTimesFromApi() {
        viewModelScope.launch {
            _isRefreshingPrayers.value = true
            val prefs = repository.prefs.getSnapshot()
            val fetched = AladhanApiClient.fetchTodayTimings(
                latitude = prefs.latitude,
                longitude = prefs.longitude,
                method = prefs.calcMethod
            )
            if (fetched != null) {
                _apiPrayerTimes.value = fetched
            }
            _isRefreshingPrayers.value = false
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    // --- Timer Controls ---
    fun setTimerDuration(seconds: Int, label: String? = null) {
        if (_timerState.value.isRunning || _timerState.value.isRinging) return
        val clamped = seconds.coerceIn(5, 24 * 3600)
        _timerState.value = _timerState.value.copy(
            totalSeconds = clamped,
            remainingSeconds = clamped,
            label = label ?: _timerState.value.label
        )
    }

    fun setTimerSound(soundId: String, title: String) {
        val url = BuiltInSounds.findById(soundId)?.previewUrl.orEmpty()
        _timerState.value = _timerState.value.copy(soundId = soundId, soundTitle = title, soundUrl = url)
    }

    fun startTimer() {
        val current = _timerState.value
        if (current.isRunning || current.remainingSeconds <= 0) return
        _timerState.value = current.copy(isRunning = true, isRinging = false)
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive && _timerState.value.remainingSeconds > 0) {
                delay(1000L)
                val next = (_timerState.value.remainingSeconds - 1).coerceAtLeast(0)
                _timerState.value = _timerState.value.copy(remainingSeconds = next)
            }
            if (isActive && _timerState.value.remainingSeconds == 0) {
                _timerState.value = _timerState.value.copy(isRunning = false, isRinging = true)
                AlarmAudioPlayer.playAlarm(
                    context = appContext,
                    source = SoundSource.BUILTIN,
                    soundId = _timerState.value.soundId,
                    uriOrUrl = _timerState.value.soundUrl,
                    initialVolume = 0.95f
                )
            }
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        _timerState.value = _timerState.value.copy(isRunning = false)
    }

    fun resetTimer() {
        timerJob?.cancel()
        AlarmAudioPlayer.stop()
        _playingSoundId.value = null
        val t = _timerState.value
        _timerState.value = t.copy(
            remainingSeconds = t.totalSeconds,
            isRunning = false,
            isRinging = false
        )
    }

    fun stopTimerAlarm() {
        resetTimer()
    }

    // --- Sleep Sounds & Auto-Fade Timer ---
    fun selectSleepTrack(trackId: String) {
        val wasPlaying = _sleepState.value.isPlaying
        _sleepState.value = _sleepState.value.copy(selectedTrackId = trackId)
        if (wasPlaying) {
            startSleepSound()
        }
    }

    fun setSleepDurationMinutes(minutes: Int) {
        val mins = minutes.coerceIn(5, 120)
        _sleepState.value = _sleepState.value.copy(
            durationMinutes = mins,
            remainingSeconds = mins * 60
        )
    }

    fun toggleSleepSound() {
        val cur = _sleepState.value
        if (cur.isPlaying || cur.isLoading) {
            stopSleepSound()
        } else {
            startSleepSound()
        }
    }

    private fun startSleepSound() {
        stopSleepSoundInternal()
        AlarmAudioPlayer.stop()
        _playingSoundId.value = null
        if (_dailyVerseState.value.isPlaying || _dailyVerseState.value.isLoadingAudio) {
            _dailyVerseState.value = _dailyVerseState.value.copy(isLoadingAudio = false, isPlaying = false)
        }

        val cur = _sleepState.value
        val track = SleepSoundCatalog.findById(cur.selectedTrackId)
        val totalSec = cur.durationMinutes * 60

        val isQuran = track.kind == SleepTrackKind.QURAN_AYAT_AL_KURSI ||
            track.kind == SleepTrackKind.QURAN_SURAH_AL_MULK

        if (isQuran) {
            _sleepState.value = cur.copy(isLoading = true, isPlaying = false, remainingSeconds = totalSec)
            AlarmAudioPlayer.playRecitation(
                context = appContext,
                verseId = track.id,
                primaryUrl = track.audioUrl,
                fallbackUrl = track.fallbackUrl,
                onPrepared = {
                    viewModelScope.launch {
                        _sleepState.value = _sleepState.value.copy(isLoading = false, isPlaying = true)
                        launchSleepCountdown(isAmbient = false)
                    }
                },
                onEnded = {
                    viewModelScope.launch {
                        // Loop calming Quran recitation until sleep timer finishes
                        if (_sleepState.value.isPlaying && _sleepState.value.remainingSeconds > 2) {
                            startSleepSound()
                        } else {
                            stopSleepSound()
                        }
                    }
                },
                onError = { err ->
                    viewModelScope.launch {
                        stopSleepSound()
                        _statusMessage.value = err
                    }
                }
            )
        } else {
            _sleepState.value = cur.copy(isLoading = false, isPlaying = true, remainingSeconds = totalSec)
            AmbientSleepSynth.start(track.kind, initialVolume = 0.65f)
            launchSleepCountdown(isAmbient = true)
        }
    }

    private fun launchSleepCountdown(isAmbient: Boolean) {
        sleepJob?.cancel()
        sleepJob = viewModelScope.launch {
            while (isActive && _sleepState.value.remainingSeconds > 0 && _sleepState.value.isPlaying) {
                delay(1000L)
                val next = (_sleepState.value.remainingSeconds - 1).coerceAtLeast(0)
                _sleepState.value = _sleepState.value.copy(remainingSeconds = next)
                // Smooth 10-second gentle fade-out before auto-stopping
                if (next in 1..10) {
                    val fadeVol = (next / 10f) * 0.65f
                    if (isAmbient) AmbientSleepSynth.setVolume(fadeVol)
                    else AlarmAudioPlayer.setVolume(fadeVol)
                }
            }
            if (isActive && _sleepState.value.remainingSeconds == 0) {
                stopSleepSound()
            }
        }
    }

    fun stopSleepSound() {
        stopSleepSoundInternal()
        val cur = _sleepState.value
        _sleepState.value = cur.copy(
            isPlaying = false,
            isLoading = false,
            remainingSeconds = cur.durationMinutes * 60
        )
    }

    private fun stopSleepSoundInternal() {
        sleepJob?.cancel()
        sleepJob = null
        AmbientSleepSynth.stop()
        AlarmAudioPlayer.stop()
    }

    // --- Alarms ---
    fun saveAlarm(alarm: AlarmItem) {
        viewModelScope.launch {
            val res = repository.saveAlarm(alarm)
            _statusMessage.value = if (res.isFailure) {
                msg("Saved offline", "تم الحفظ محلياً بدون إنترنت")
            } else {
                msg("Alarm saved", "تم حفظ المنبه بنجاح")
            }
        }
    }

    fun toggleAlarm(alarm: AlarmItem, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleAlarm(alarm, enabled)
        }
    }

    fun deleteAlarm(alarmId: String) {
        viewModelScope.launch {
            repository.deleteAlarm(alarmId)
            _statusMessage.value = msg("Alarm deleted", "تم حذف المنبه")
        }
    }

    fun createQuickPreset(mode: AlarmMode, offsetMinutes: Int, label: String, fixedHour: Int = 9, fixedMinute: Int = 0) {
        val alarm = AlarmItem(
            id = "",
            label = label,
            mode = mode,
            hour = fixedHour,
            minute = fixedMinute,
            offsetMinutes = offsetMinutes,
            enabled = true,
            repeatDays = listOf(1, 2, 3, 4, 5, 6, 7),
            soundSource = SoundSource.BUILTIN,
            soundId = BuiltInSounds.DEFAULT_SOUND_ID,
            soundTitle = BuiltInSounds.DEFAULT_SOUND_TITLE,
            soundUri = BuiltInSounds.DEFAULT_SOUND_URL,
            volumeRamp = true,
            volumeLock = true,
            snoozeLimit = 1,
            snoozeMinutes = 5,
            missions = listOf(MissionConfig(MissionType.MATH, MissionDifficulty.EASY, 3))
        )
        saveAlarm(alarm)
    }

    /**
     * Alarmy-style Quick Power-Nap Alarm: schedules a one-time alarm in exact `minutesFromNow`.
     */
    fun createQuickNapAlarm(
        minutesFromNow: Int,
        label: String,
        missionType: MissionType? = MissionType.SHAKE
    ) {
        val mins = minutesFromNow.coerceIn(1, 180)
        val cal = Calendar.getInstance().apply {
            add(Calendar.MINUTE, mins)
        }
        val missions = if (missionType != null) {
            listOf(MissionConfig(missionType, MissionDifficulty.EASY))
        } else {
            emptyList()
        }
        val alarm = AlarmItem(
            id = "",
            label = label,
            mode = AlarmMode.FIXED,
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            offsetMinutes = 0,
            enabled = true,
            repeatDays = emptyList(), // One-time quick nap alarm
            soundSource = SoundSource.BUILTIN,
            soundId = BuiltInSounds.DEFAULT_SOUND_ID,
            soundTitle = BuiltInSounds.DEFAULT_SOUND_TITLE,
            soundUri = BuiltInSounds.DEFAULT_SOUND_URL,
            volumeRamp = true,
            volumeLock = true,
            snoozeLimit = 1,
            snoozeMinutes = 5,
            wakeUpCheckMinutes = 0,
            missions = missions
        )
        viewModelScope.launch {
            repository.saveAlarm(alarm)
            _statusMessage.value = "$label (+${mins}m)"
        }
    }

    fun setThemeMode(mode: ThemeModePref) {
        viewModelScope.launch {
            repository.prefs.setThemeMode(mode)
            syncProfileIfSignedIn()
        }
    }

    fun setThemePreset(presetId: String) {
        viewModelScope.launch {
            repository.prefs.setThemePreset(presetId)
        }
    }

    fun setCustomGlobalColors(primaryArgb: Int?, accentArgb: Int?, surfaceTintArgb: Int?) {
        viewModelScope.launch {
            repository.prefs.setCustomGlobalColors(primaryArgb, accentArgb, surfaceTintArgb)
        }
    }

    fun setPageAccentColor(page: AppPageThemeKey, argb: Int?) {
        viewModelScope.launch {
            repository.prefs.setPageAccentColor(page, argb)
        }
    }

    fun resetCustomTheme() {
        viewModelScope.launch {
            repository.prefs.resetCustomTheme()
            _statusMessage.value = msg("Theme reset to default", "تم استعادة الألوان الافتراضية")
        }
    }

    fun setAutoMarkFajrOnWake(enabled: Boolean) {
        viewModelScope.launch {
            repository.prefs.setAutoMarkFajrOnWake(enabled)
        }
    }

    fun cyclePrayerStatus(dateKey: String, prayer: PrayerName) {
        viewModelScope.launch {
            repository.cyclePrayerStatus(dateKey, prayer)
        }
    }

    fun setPrayerStatus(dateKey: String, prayer: PrayerName, status: PrayerStatus) {
        viewModelScope.launch {
            repository.setPrayerStatus(dateKey, prayer, status)
        }
    }

    fun toggleSunnah(dateKey: String, habit: SunnahHabit) {
        viewModelScope.launch {
            repository.toggleSunnah(dateKey, habit)
        }
    }

    fun updateQuranWird(dateKey: String, done: Boolean, pagesRead: Int) {
        viewModelScope.launch {
            repository.updateQuranWird(dateKey, done, pagesRead)
        }
    }

    fun setLanguage(lang: LanguagePref) {
        viewModelScope.launch {
            repository.prefs.setLanguage(lang)
            syncProfileIfSignedIn()
        }
    }

    fun selectCityPreset(preset: CityPreset) {
        viewModelScope.launch {
            _apiPrayerTimes.value = null
            repository.prefs.setLocation(preset.nameEn, preset.latitude, preset.longitude, preset.defaultMethod)
            repository.rescheduleAllAlarms()
            refreshPrayerTimesFromApi()
            syncProfileIfSignedIn()
            _statusMessage.value = msg(
                "Prayer times updated for ${preset.nameEn}",
                "تم تحديث مواقيت الصلاة لمدينة ${preset.nameAr}"
            )
        }
    }

    fun selectCalcMethod(method: FajrCalcMethod) {
        viewModelScope.launch {
            _apiPrayerTimes.value = null
            repository.prefs.setCalcMethod(method)
            repository.rescheduleAllAlarms()
            refreshPrayerTimesFromApi()
            syncProfileIfSignedIn()
        }
    }

    fun setExtraLoudBoost(enabled: Boolean) {
        viewModelScope.launch {
            repository.prefs.setExtraLoudBoost(enabled)
            _statusMessage.value = if (enabled) {
                msg("Extra-loud alarm booster enabled", "تم تفعيل مضخم الصوت الفائق للمنبه")
            } else {
                msg("Extra-loud alarm booster disabled", "تم إيقاف مضخم الصوت الفائق")
            }
        }
    }

    fun setSpokenGreeting(enabled: Boolean) {
        viewModelScope.launch {
            repository.prefs.setSpokenGreeting(enabled)
        }
    }

    fun setLeaderboardOptIn(optIn: Boolean) {
        viewModelScope.launch {
            _isSyncingLeaderboard.value = true
            val res = repository.syncLeaderboardOptIn(optIn)
            _isSyncingLeaderboard.value = false
            if (res.isFailure) {
                _statusMessage.value = msg(
                    "Could not update leaderboard visibility.",
                    "تعذر تحديث ظهورك في قائمة المتصدرين."
                )
            } else if (Firebase.auth.currentUser != null) {
                startLeaderboardObservation()
            }
        }
    }

    fun startLeaderboardObservation() {
        if (Firebase.auth.currentUser == null) {
            stopLeaderboardObservation()
            return
        }
        if (globalLeaderboardJob?.isActive != true) {
            _leaderboardState.value = LeaderboardUiState.Loading
            globalLeaderboardJob = viewModelScope.launch {
                try {
                    repository.cloud.observeTopLeaderboard(50L).collect { list ->
                        _leaderboardState.value = LeaderboardUiState.Success(list)
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _leaderboardState.value = LeaderboardUiState.Error(
                        e.localizedMessage ?: msg("Unable to load leaderboard.", "تعذر تحميل قائمة المتصدرين.")
                    )
                }
            }
        }
        viewModelScope.launch {
            val circleCode = repository.prefs.getSnapshot().friendCircleCode
            observeCircleCode(circleCode)
        }
    }

    private fun observeCircleCode(circleCode: String) {
        circleLeaderboardJob?.cancel()
        circleLeaderboardJob = null
        if (Firebase.auth.currentUser == null || circleCode.length != 6) {
            _circleLeaderboardState.value = LeaderboardUiState.Success(emptyList())
            return
        }
        _circleLeaderboardState.value = LeaderboardUiState.Loading
        circleLeaderboardJob = viewModelScope.launch {
            try {
                repository.cloud.observeCircleLeaderboard(circleCode).collect { list ->
                    _circleLeaderboardState.value = LeaderboardUiState.Success(list)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _circleLeaderboardState.value = LeaderboardUiState.Error(
                    e.localizedMessage ?: msg("Unable to load friends circle.", "تعذر تحميل مجموعة الأصدقاء.")
                )
            }
        }
    }

    fun stopLeaderboardObservation() {
        globalLeaderboardJob?.cancel()
        globalLeaderboardJob = null
        circleLeaderboardJob?.cancel()
        circleLeaderboardJob = null
        _leaderboardState.value = LeaderboardUiState.Idle
        _circleLeaderboardState.value = LeaderboardUiState.Idle
    }

    fun syncLeaderboardNow() {
        if (Firebase.auth.currentUser == null) {
            _statusMessage.value = msg(
                "Sign in with Google to sync your score.",
                "سجّل الدخول بجوجل لمزامنة نقاطك."
            )
            return
        }
        viewModelScope.launch {
            _isSyncingLeaderboard.value = true
            val res = repository.syncLeaderboardNow()
            _isSyncingLeaderboard.value = false
            if (res.isSuccess) {
                _statusMessage.value = msg(
                    "Streak & punctuality score synced!",
                    "تمت مزامنة السلسلة ونقاط الانضباط!"
                )
                startLeaderboardObservation()
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: msg("Sync failed. Please try again.", "فشلت المزامنة. حاول مجدداً.")
            }
        }
    }

    fun createFriendCircle() {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val randomSuffix = (1..3).map { alphabet.random() }.joinToString("")
        val code = "FJR$randomSuffix"
        joinFriendCircle(code)
    }

    fun joinFriendCircle(rawCode: String) {
        viewModelScope.launch {
            _isSyncingLeaderboard.value = true
            val res = repository.setFriendCircleCode(rawCode)
            _isSyncingLeaderboard.value = false
            res.fold(
                onSuccess = { normalized ->
                    observeCircleCode(normalized)
                    _statusMessage.value = msg(
                        "Joined Friends Circle $normalized",
                        "انضممت إلى مجموعة الأصدقاء $normalized"
                    )
                },
                onFailure = {
                    _statusMessage.value = msg(
                        "Enter a valid 6-character circle code (A-Z, 0-9).",
                        "أدخل رمز مجموعة صحيح من ٦ أحرف أو أرقام إنجليزية."
                    )
                }
            )
        }
    }

    fun leaveFriendCircle() {
        viewModelScope.launch {
            _isSyncingLeaderboard.value = true
            repository.leaveFriendCircle()
            _isSyncingLeaderboard.value = false
            observeCircleCode("")
            _statusMessage.value = msg("Left Friends Circle", "غادرت مجموعة الأصدقاء")
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.prefs.setOnboardingCompleted(true)
        }
    }

    fun reopenOnboarding() {
        viewModelScope.launch {
            repository.prefs.setOnboardingCompleted(false)
        }
    }

    fun refreshLeaderboard() {
        if (Firebase.auth.currentUser == null) {
            stopLeaderboardObservation()
            return
        }
        startLeaderboardObservation()
        viewModelScope.launch {
            _isSyncingLeaderboard.value = true
            val res = repository.cloud.fetchTopLeaderboard(50L)
            _isSyncingLeaderboard.value = false
            res.fold(
                onSuccess = { list ->
                    _leaderboardState.value = LeaderboardUiState.Success(list)
                },
                onFailure = { err ->
                    _leaderboardState.value = LeaderboardUiState.Error(
                        err.localizedMessage ?: msg("Unable to load leaderboard.", "تعذر تحميل قائمة المتصدرين.")
                    )
                }
            )
        }
    }

    @Suppress("MissingPermission")
    fun applyDetectedLocation() {
        viewModelScope.launch {
            try {
                val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                if (loc != null) {
                    val label = String.format(java.util.Locale.US, "%.2f°, %.2f°", loc.latitude, loc.longitude)
                    val cur = repository.prefs.getSnapshot()
                    _apiPrayerTimes.value = null
                    repository.prefs.setLocation(label, loc.latitude, loc.longitude, cur.calcMethod)
                    repository.rescheduleAllAlarms()
                    refreshPrayerTimesFromApi()
                    syncProfileIfSignedIn()
                    _statusMessage.value = msg("Location updated ($label)", "تم تحديث الموقع ($label)")
                } else {
                    _statusMessage.value = msg(
                        "No cached location found. Please choose a city preset.",
                        "لم يتم العثور على موقع محفوظ. اختر مدينتك من القائمة."
                    )
                }
            } catch (e: Exception) {
                _statusMessage.value = msg(
                    "Unable to detect location: ${e.localizedMessage}",
                    "تعذر تحديد الموقع: ${e.localizedMessage}"
                )
            }
        }
    }

    fun addPhrase(text: String, language: String, category: String) {
        viewModelScope.launch {
            val res = repository.addPhrase(text, language, category)
            if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to add phrase."
            }
        }
    }

    fun deletePhrase(phraseId: String) {
        viewModelScope.launch { repository.deletePhrase(phraseId) }
    }

    fun searchOnlineFreeSounds(query: String) {
        viewModelScope.launch {
            _catalogState.value = CatalogUiState.Loading
            val (fsItems, freesoundRes, onlineRes, cachedSet) = coroutineScope {
                val fsDeferred = async(Dispatchers.IO) {
                    if (Firebase.auth.currentUser != null) {
                        repository.cloud.fetchPublishedSoundCatalog().getOrDefault(emptyList())
                    } else {
                        emptyList()
                    }
                }
                val freesoundDeferred = async(Dispatchers.IO) {
                    FreesoundRepository.search(query)
                }
                val archiveDeferred = async(Dispatchers.IO) {
                    OnlineFreeSoundRepository.search(query)
                }
                val cacheDeferred = async(Dispatchers.IO) {
                    AudioCacheManager.listCachedSafeNames(appContext)
                }
                SearchQuad(
                    fsDeferred.await(),
                    freesoundDeferred.await(),
                    archiveDeferred.await(),
                    cacheDeferred.await()
                )
            }
            _cachedSafeNames.value = cachedSet

            val freesoundItems = when (freesoundRes) {
                is FreesoundSearchResult.Success -> freesoundRes.items
                is FreesoundSearchResult.Error -> {
                    _statusMessage.value = "Freesound: ${freesoundRes.message}"
                    emptyList()
                }
                is FreesoundSearchResult.KeyMissing -> emptyList()
            }

            val cacheDir = AudioCacheManager.cacheDir(appContext).absolutePath
            fun attachCachePath(list: List<SoundEntry>): List<SoundEntry> =
                list.distinctBy { it.id }.map { s ->
                    val safe = AudioCacheManager.safeNameForId(s.id)
                    if (safe in cachedSet) s.copy(localCachePath = "$cacheDir/$safe.mp3") else s
                }

            when (onlineRes) {
                is OnlineSoundResult.Success -> {
                    _catalogState.value = CatalogUiState.Success(
                        attachCachePath(freesoundItems + fsItems + onlineRes.items)
                    )
                }
                is OnlineSoundResult.Error -> {
                    val fallbackCombined = attachCachePath(freesoundItems + fsItems)
                    if (fallbackCombined.isNotEmpty()) {
                        _catalogState.value = CatalogUiState.Success(fallbackCombined)
                    } else {
                        _catalogState.value = CatalogUiState.Error(onlineRes.message)
                    }
                }
            }
        }
    }

    private data class SearchQuad(
        val fsItems: List<SoundEntry>,
        val freesoundRes: FreesoundSearchResult,
        val onlineRes: OnlineSoundResult,
        val cachedSet: Set<String>
    )

    fun loadCloudCatalog() {
        searchOnlineFreeSounds("adhan")
    }

    fun addDevicePickedSound(uri: Uri, fallbackTitle: String) {
        val name = try {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Exception) { null } ?: fallbackTitle

        val entry = SoundEntry(
            id = "dev_${uri.toString().hashCode().toUInt()}",
            source = SoundSource.DEVICE,
            title = name.substringBeforeLast(".").take(60),
            category = "Device",
            durationSeconds = 0,
            license = "Local",
            attribution = "Device audio",
            previewUrl = uri.toString(),
            localCachePath = uri.toString()
        )
        _deviceSounds.value = listOf(entry) + _deviceSounds.value.filterNot { it.id == entry.id }
        _statusMessage.value = "Added \"${entry.title}\""
    }

    // --- Complete 114-Surah Quran Reader, Reciters, Live Radio, Tafsir & Full-Screen Player ---
    fun refreshCachedSurahsIndex() {
        viewModelScope.launch {
            val (cached, downloaded, savedPrefs) = withContext(Dispatchers.IO) {
                val cachedNums = QuranSurahRepository.listCachedSurahNumbers(appContext)
                val dlMap = QuranSurahRepository.listDownloadedSurahsByReciter(appContext)
                val prefsSnap = if (!quranPrefsLoaded) {
                    quranPrefsLoaded = true
                    loadQuranHubPrefsSnapshot()
                } else null
                Triple(cachedNums, dlMap, prefsSnap)
            }
            val cur = _quranReaderState.value
            _quranReaderState.value = if (savedPrefs != null) {
                cur.copy(
                    cachedSurahNumbers = cached,
                    downloadedAudioByReciter = downloaded,
                    selectedReciterId = savedPrefs.selectedReciterId,
                    favoriteReciterIds = savedPrefs.favoriteReciterIds,
                    recentEntries = savedPrefs.recentEntries,
                    lowVisionMode = savedPrefs.lowVisionMode,
                    downloadOverMobileData = savedPrefs.downloadOverMobileData,
                    autoPlayNextSurah = savedPrefs.autoPlayNextSurah,
                    playerThemeIndex = savedPrefs.playerThemeIndex,
                    playbackSpeed = savedPrefs.playbackSpeed
                )
            } else {
                cur.copy(
                    cachedSurahNumbers = cached,
                    downloadedAudioByReciter = downloaded
                )
            }
        }
    }

    private data class QuranPrefsSnapshot(
        val selectedReciterId: String,
        val favoriteReciterIds: Set<String>,
        val recentEntries: List<RecentQuranEntry>,
        val lowVisionMode: Boolean,
        val downloadOverMobileData: Boolean,
        val autoPlayNextSurah: Boolean,
        val playerThemeIndex: Int,
        val playbackSpeed: Float
    )

    private fun loadQuranHubPrefsSnapshot(): QuranPrefsSnapshot {
        val reciterId = quranPrefs.getString("reciter_id", null)
            ?.takeIf { id -> QuranSurahRepository.reciters.any { it.id == id } }
            ?: QuranSurahRepository.reciters.first().id
        val favs = quranPrefs.getStringSet("fav_reciters", null)?.toSet()
            ?: setOf("yasser", "alafasy", "husary")
        val recentsRaw = quranPrefs.getString("recent_entries", "").orEmpty()
        val recents = recentsRaw.split(";").mapNotNull { entry ->
            val parts = entry.split(",")
            if (parts.size == 3) {
                val sNum = parts[0].toIntOrNull()
                val rId = parts[1]
                val ts = parts[2].toLongOrNull()
                if (sNum != null && sNum in 1..114 && ts != null) RecentQuranEntry(sNum, rId, ts) else null
            } else null
        }.take(20)
        return QuranPrefsSnapshot(
            selectedReciterId = reciterId,
            favoriteReciterIds = favs,
            recentEntries = recents,
            lowVisionMode = quranPrefs.getBoolean("low_vision", false),
            downloadOverMobileData = quranPrefs.getBoolean("mobile_data_dl", true),
            autoPlayNextSurah = quranPrefs.getBoolean("auto_next", true),
            playerThemeIndex = quranPrefs.getInt("player_theme", 0).coerceIn(0, 3),
            playbackSpeed = quranPrefs.getFloat("playback_speed", 1.0f).coerceIn(0.75f, 2.0f)
        )
    }

    private fun saveRecentEntries(entries: List<RecentQuranEntry>) {
        val serialized = entries.take(20).joinToString(";") { "${it.surahNumber},${it.reciterId},${it.timestampMs}" }
        quranPrefs.edit().putString("recent_entries", serialized).apply()
    }

    private fun recordQuranRecent(surahNumber: Int, reciterId: String) {
        val existing = _quranReaderState.value.recentEntries
        val updated = (listOf(RecentQuranEntry(surahNumber, reciterId, System.currentTimeMillis())) +
            existing.filterNot { it.surahNumber == surahNumber && it.reciterId == reciterId }).take(20)
        _quranReaderState.value = _quranReaderState.value.copy(recentEntries = updated)
        viewModelScope.launch(Dispatchers.IO) { saveRecentEntries(updated) }
    }

    fun openSurah(surahNumber: Int) {
        val safeNum = surahNumber.coerceIn(1, 114)
        quranLoadJob?.cancel()
        _quranReaderState.value = _quranReaderState.value.copy(
            loadingSurahNumber = safeNum,
            loadError = null
        )
        quranLoadJob = viewModelScope.launch {
            val res = QuranSurahRepository.loadCompleteSurah(appContext, safeNum)
            res.fold(
                onSuccess = { loaded ->
                    val latest = _quranReaderState.value
                    _quranReaderState.value = latest.copy(
                        openSurah = loaded,
                        loadingSurahNumber = null,
                        loadError = null,
                        cachedSurahNumbers = latest.cachedSurahNumbers + safeNum,
                        tafsirByAyah = if (latest.tafsirSurahNumber == safeNum) latest.tafsirByAyah else emptyMap(),
                        tafsirSurahNumber = if (latest.tafsirSurahNumber == safeNum) safeNum else null
                    )
                },
                onFailure = { err ->
                    _quranReaderState.value = _quranReaderState.value.copy(
                        loadingSurahNumber = null,
                        loadError = err.localizedMessage ?: msg(
                            "Could not load Surah. Please check your internet connection.",
                            "تعذر تحميل السورة. تأكد من اتصالك بالإنترنت وحاول مجدداً."
                        )
                    )
                }
            )
        }
    }

    fun loadTafsirForSurah(surahNumber: Int) {
        val safeNum = surahNumber.coerceIn(1, 114)
        val cur = _quranReaderState.value
        if (cur.tafsirSurahNumber == safeNum && cur.tafsirByAyah.isNotEmpty()) return
        tafsirLoadJob?.cancel()
        _quranReaderState.value = cur.copy(isLoadingTafsir = true)
        tafsirLoadJob = viewModelScope.launch {
            val res = QuranSurahRepository.loadSurahTafsir(appContext, safeNum)
            res.fold(
                onSuccess = { map ->
                    _quranReaderState.value = _quranReaderState.value.copy(
                        tafsirByAyah = map,
                        tafsirSurahNumber = safeNum,
                        isLoadingTafsir = false
                    )
                },
                onFailure = {
                    _quranReaderState.value = _quranReaderState.value.copy(isLoadingTafsir = false)
                    _statusMessage.value = msg(
                        "Unable to load Tafsir. Check your connection.",
                        "تعذر تحميل التفسير الميسّر. تأكد من اتصالك بالإنترنت."
                    )
                }
            )
        }
    }

    fun closeSurahReader() {
        quranLoadJob?.cancel()
        _quranReaderState.value = _quranReaderState.value.copy(
            openSurah = null,
            loadingSurahNumber = null,
            loadError = null
        )
    }

    fun setFullPlayerExpanded(expanded: Boolean) {
        _quranReaderState.value = _quranReaderState.value.copy(isFullPlayerExpanded = expanded)
        if (expanded) {
            val cur = _quranReaderState.value
            val playingNum = cur.playingSurahNumber
            if (playingNum != null && cur.openSurah?.meta?.number != playingNum) {
                openSurah(playingNum)
            }
        }
    }

    fun selectQuranReciter(reciterId: String) {
        val prev = _quranReaderState.value
        val wasPlayingSurah = prev.playingSurahNumber
        val wasActive = prev.isAudioPlaying || prev.isAudioLoading || prev.isAudioPaused
        _quranReaderState.value = prev.copy(selectedReciterId = reciterId)
        quranPrefs.edit().putString("reciter_id", reciterId).apply()
        if (wasActive && wasPlayingSurah != null && prev.playingRadioId == null) {
            playFullSurahAudio(wasPlayingSurah)
        }
    }

    fun playSurahWithReciter(reciterId: String, surahNumber: Int, expandPlayer: Boolean = false) {
        val cur = _quranReaderState.value
        _quranReaderState.value = cur.copy(
            selectedReciterId = reciterId,
            isFullPlayerExpanded = if (expandPlayer) true else cur.isFullPlayerExpanded
        )
        quranPrefs.edit().putString("reciter_id", reciterId).apply()
        if (_quranReaderState.value.openSurah?.meta?.number != surahNumber) {
            openSurah(surahNumber)
        }
        playFullSurahAudio(surahNumber)
    }

    fun toggleFavoriteReciter(reciterId: String) {
        val cur = _quranReaderState.value
        val updated = if (reciterId in cur.favoriteReciterIds) {
            cur.favoriteReciterIds - reciterId
        } else {
            cur.favoriteReciterIds + reciterId
        }
        _quranReaderState.value = cur.copy(favoriteReciterIds = updated)
        quranPrefs.edit().putStringSet("fav_reciters", updated).apply()
    }

    fun downloadSurahAudio(reciterId: String, surahNumber: Int) {
        val safeNum = surahNumber.coerceIn(1, 114)
        val key = "${reciterId}_$safeNum"
        val cur = _quranReaderState.value
        if (key in cur.downloadingKeys) return
        if (cur.downloadedAudioByReciter[reciterId]?.contains(safeNum) == true) {
            _statusMessage.value = msg("Already downloaded offline", "السورة محمّلة مسبقاً للاستماع بدون إنترنت")
            return
        }
        val reciter = QuranSurahRepository.reciterById(reciterId)
        val meta = QuranSurahRepository.metaFor(safeNum)
        _quranReaderState.value = cur.copy(downloadingKeys = cur.downloadingKeys + key)
        viewModelScope.launch {
            val res = QuranSurahRepository.downloadSurahAudio(appContext, reciter, safeNum)
            val latest = _quranReaderState.value
            val nextDlKeys = latest.downloadingKeys - key
            res.fold(
                onSuccess = {
                    val prevSet = latest.downloadedAudioByReciter[reciterId] ?: emptySet()
                    val nextMap = latest.downloadedAudioByReciter + (reciterId to (prevSet + safeNum))
                    _quranReaderState.value = latest.copy(
                        downloadingKeys = nextDlKeys,
                        downloadedAudioByReciter = nextMap
                    )
                    _statusMessage.value = msg(
                        "Downloaded Surah ${meta.nameEn} offline",
                        "تم تحميل سورة ${meta.nameAr} للاستماع بدون إنترنت"
                    )
                },
                onFailure = {
                    _quranReaderState.value = latest.copy(downloadingKeys = nextDlKeys)
                    _statusMessage.value = msg(
                        "Download failed. Check internet connection.",
                        "تعذر التحميل. تأكد من اتصالك بالإنترنت."
                    )
                }
            )
        }
    }

    fun toggleAutoPlayNextSurah() {
        val next = !_quranReaderState.value.autoPlayNextSurah
        _quranReaderState.value = _quranReaderState.value.copy(autoPlayNextSurah = next)
        quranPrefs.edit().putBoolean("auto_next", next).apply()
    }

    fun toggleRepeatCurrentSurah() {
        val next = !_quranReaderState.value.repeatCurrentSurah
        _quranReaderState.value = _quranReaderState.value.copy(repeatCurrentSurah = next)
    }

    fun toggleShuffleMode() {
        val next = !_quranReaderState.value.shuffleMode
        _quranReaderState.value = _quranReaderState.value.copy(shuffleMode = next)
    }

    fun cyclePlaybackSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        val cur = _quranReaderState.value.playbackSpeed
        val idx = speeds.indexOfFirst { kotlin.math.abs(it - cur) < 0.05f }
        val next = speeds[(idx + 1) % speeds.size]
        setPlaybackSpeed(next)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 2.0f)
        _quranReaderState.value = _quranReaderState.value.copy(playbackSpeed = clamped)
        quranPrefs.edit().putFloat("playback_speed", clamped).apply()
        if (_quranReaderState.value.playingRadioId == null) {
            AlarmAudioPlayer.setPlaybackSpeed(clamped)
        }
    }

    fun seekQuranRelative(deltaMs: Int) {
        if (_quranReaderState.value.playingRadioId != null) return
        val newPos = AlarmAudioPlayer.seekRelativeMs(deltaMs)
        _quranAudioProgress.value = _quranAudioProgress.value.copy(positionMs = newPos)
    }

    fun setQuranSleepTimerMinutes(minutes: Int) {
        quranSleepTimerJob?.cancel()
        if (minutes <= 0) {
            _quranReaderState.value = _quranReaderState.value.copy(sleepTimerRemainingSec = 0)
            return
        }
        val totalSec = minutes * 60
        _quranReaderState.value = _quranReaderState.value.copy(sleepTimerRemainingSec = totalSec)
        _statusMessage.value = msg(
            "Quran sleep timer set for $minutes min",
            "تم ضبط مؤقت إيقاف التلاوة بعد $minutes دقيقة"
        )
        quranSleepTimerJob = viewModelScope.launch {
            var rem = totalSec
            while (isActive && rem > 0) {
                delay(1000L)
                rem--
                _quranReaderState.value = _quranReaderState.value.copy(sleepTimerRemainingSec = rem)
            }
            if (isActive && rem == 0) {
                val cur = _quranReaderState.value
                if (cur.isAudioPlaying) {
                    if (cur.playingRadioId != null) {
                        stopQuranAudio()
                    } else if (AlarmAudioPlayer.pauseMedia()) {
                        quranProgressJob?.cancel()
                        _quranReaderState.value = _quranReaderState.value.copy(
                            isAudioPlaying = false,
                            isAudioPaused = true
                        )
                    } else {
                        stopQuranAudio()
                    }
                }
            }
        }
    }

    fun cyclePlayerTheme() {
        val next = (_quranReaderState.value.playerThemeIndex + 1) % 4
        setPlayerTheme(next)
    }

    fun setPlayerTheme(index: Int) {
        val safe = index.coerceIn(0, 3)
        _quranReaderState.value = _quranReaderState.value.copy(playerThemeIndex = safe)
        quranPrefs.edit().putInt("player_theme", safe).apply()
    }

    fun toggleLowVisionMode() {
        val next = !_quranReaderState.value.lowVisionMode
        _quranReaderState.value = _quranReaderState.value.copy(lowVisionMode = next)
        quranPrefs.edit().putBoolean("low_vision", next).apply()
    }

    fun toggleDownloadOverMobileData() {
        val next = !_quranReaderState.value.downloadOverMobileData
        _quranReaderState.value = _quranReaderState.value.copy(downloadOverMobileData = next)
        quranPrefs.edit().putBoolean("mobile_data_dl", next).apply()
    }

    fun playNextSurahInQueue() {
        val cur = _quranReaderState.value
        val currentNum = cur.playingSurahNumber ?: cur.openSurah?.meta?.number ?: 1
        val nextNum = if (cur.shuffleMode) {
            ((1..114).filter { it != currentNum }).random()
        } else {
            if (currentNum < 114) currentNum + 1 else 1
        }
        if (cur.openSurah != null || cur.isFullPlayerExpanded) {
            openSurah(nextNum)
        }
        playFullSurahAudio(nextNum)
    }

    fun playPreviousSurahInQueue() {
        val cur = _quranReaderState.value
        val currentNum = cur.playingSurahNumber ?: cur.openSurah?.meta?.number ?: 1
        val prevNum = if (currentNum > 1) currentNum - 1 else 114
        if (cur.openSurah != null || cur.isFullPlayerExpanded) {
            openSurah(prevNum)
        }
        playFullSurahAudio(prevNum)
    }

    fun toggleFullSurahPlayback(surahNumber: Int) {
        val cur = _quranReaderState.value
        if (cur.playingSurahNumber == surahNumber && cur.playingSingleAyahKey == null && cur.playingRadioId == null) {
            if (cur.isAudioLoading) {
                stopQuranAudio()
                return
            }
            if (cur.isAudioPlaying) {
                if (AlarmAudioPlayer.pauseMedia()) {
                    quranProgressJob?.cancel()
                    _quranReaderState.value = cur.copy(isAudioPlaying = false, isAudioPaused = true)
                } else {
                    stopQuranAudio()
                }
                return
            }
            if (cur.isAudioPaused) {
                if (AlarmAudioPlayer.resumeMedia()) {
                    _quranReaderState.value = cur.copy(isAudioPlaying = true, isAudioPaused = false)
                    startQuranProgressTicker()
                    return
                }
            }
        }
        playFullSurahAudio(surahNumber)
    }

    fun playFullSurahAudio(surahNumber: Int) {
        val safeNum = surahNumber.coerceIn(1, 114)
        val cur = _quranReaderState.value
        val reciter = cur.activeReciter
        quranProgressJob?.cancel()
        _playingSoundId.value = null
        if (_dailyVerseState.value.isPlaying || _dailyVerseState.value.isLoadingAudio) {
            _dailyVerseState.value = _dailyVerseState.value.copy(isLoadingAudio = false, isPlaying = false)
        }
        // Keep openSurah text synced for live Ayah display in the full-screen player
        if (cur.openSurah?.meta?.number != safeNum && cur.loadingSurahNumber != safeNum) {
            openSurah(safeNum)
        }
        recordQuranRecent(safeNum, reciter.id)
        _quranAudioProgress.value = QuranAudioProgress(0, 0)
        _quranReaderState.value = _quranReaderState.value.copy(
            playingSurahNumber = safeNum,
            playingSingleAyahKey = null,
            playingRadioId = null,
            isAudioLoading = true,
            isAudioPlaying = false,
            isAudioPaused = false
        )
        val localFile = QuranSurahRepository.getOfflineAudioFileIfReady(appContext, reciter.id, safeNum)?.absolutePath
        val speed = _quranReaderState.value.playbackSpeed
        AlarmAudioPlayer.playFullSurah(
            context = appContext,
            trackId = "surah_${reciter.id}_$safeNum",
            primaryUrl = reciter.fullSurahAudioUrl(safeNum),
            fallbackUrl = reciter.fullSurahFallbackUrl(safeNum),
            localFilePath = localFile,
            playbackSpeed = speed,
            isLiveStream = false,
            onPrepared = { durationMs ->
                viewModelScope.launch {
                    val latest = _quranReaderState.value
                    if (latest.playingSurahNumber == safeNum && latest.playingRadioId == null) {
                        _quranAudioProgress.value = QuranAudioProgress(0, durationMs)
                        _quranReaderState.value = latest.copy(
                            isAudioLoading = false,
                            isAudioPlaying = true,
                            isAudioPaused = false
                        )
                        startQuranProgressTicker()
                    }
                }
            },
            onEnded = {
                viewModelScope.launch {
                    quranProgressJob?.cancel()
                    val latest = _quranReaderState.value
                    if (latest.playingSurahNumber == safeNum && latest.playingRadioId == null) {
                        when {
                            latest.repeatCurrentSurah -> {
                                playFullSurahAudio(safeNum)
                            }
                            latest.shuffleMode -> {
                                playNextSurahInQueue()
                            }
                            latest.autoPlayNextSurah && safeNum < 114 -> {
                                val nextNum = safeNum + 1
                                if (latest.openSurah?.meta?.number == safeNum || latest.isFullPlayerExpanded) {
                                    openSurah(nextNum)
                                }
                                playFullSurahAudio(nextNum)
                            }
                            else -> {
                                _quranAudioProgress.value = _quranAudioProgress.value.copy(positionMs = 0)
                                _quranReaderState.value = latest.copy(
                                    isAudioLoading = false,
                                    isAudioPlaying = false,
                                    isAudioPaused = false
                                )
                            }
                        }
                    }
                }
            },
            onError = { errMsg ->
                viewModelScope.launch {
                    quranProgressJob?.cancel()
                    _quranReaderState.value = _quranReaderState.value.copy(
                        isAudioLoading = false,
                        isAudioPlaying = false,
                        isAudioPaused = false
                    )
                    _statusMessage.value = errMsg
                }
            }
        )
    }

    fun playLiveRadio(station: QuranRadioStation) {
        val cur = _quranReaderState.value
        if (cur.playingRadioId == station.id && (cur.isAudioPlaying || cur.isAudioLoading)) {
            stopQuranAudio()
            return
        }
        quranProgressJob?.cancel()
        _playingSoundId.value = null
        if (_dailyVerseState.value.isPlaying || _dailyVerseState.value.isLoadingAudio) {
            _dailyVerseState.value = _dailyVerseState.value.copy(isLoadingAudio = false, isPlaying = false)
        }
        _quranAudioProgress.value = QuranAudioProgress(0, 0)
        _quranReaderState.value = cur.copy(
            playingSurahNumber = null,
            playingSingleAyahKey = null,
            playingRadioId = station.id,
            isAudioLoading = true,
            isAudioPlaying = false,
            isAudioPaused = false
        )
        AlarmAudioPlayer.playFullSurah(
            context = appContext,
            trackId = "radio_${station.id}",
            primaryUrl = station.streamUrl,
            fallbackUrl = station.fallbackUrl,
            isLiveStream = true,
            onPrepared = {
                viewModelScope.launch {
                    if (_quranReaderState.value.playingRadioId == station.id) {
                        _quranReaderState.value = _quranReaderState.value.copy(
                            isAudioLoading = false,
                            isAudioPlaying = true,
                            isAudioPaused = false
                        )
                    }
                }
            },
            onEnded = {
                viewModelScope.launch {
                    if (_quranReaderState.value.playingRadioId == station.id) {
                        _quranReaderState.value = _quranReaderState.value.copy(
                            playingRadioId = null,
                            isAudioLoading = false,
                            isAudioPlaying = false,
                            isAudioPaused = false
                        )
                    }
                }
            },
            onError = { errMsg ->
                viewModelScope.launch {
                    _quranReaderState.value = _quranReaderState.value.copy(
                        playingRadioId = null,
                        isAudioLoading = false,
                        isAudioPlaying = false,
                        isAudioPaused = false
                    )
                    _statusMessage.value = errMsg
                }
            }
        )
    }

    fun playSingleSurahAyah(surahNumber: Int, ayah: SurahAyah) {
        val key = "$surahNumber:${ayah.numberInSurah}"
        val cur = _quranReaderState.value
        if (cur.playingSingleAyahKey == key && (cur.isAudioPlaying || cur.isAudioLoading)) {
            stopQuranAudio()
            return
        }
        quranProgressJob?.cancel()
        _playingSoundId.value = null
        if (_dailyVerseState.value.isPlaying || _dailyVerseState.value.isLoadingAudio) {
            _dailyVerseState.value = _dailyVerseState.value.copy(isLoadingAudio = false, isPlaying = false)
        }
        _quranReaderState.value = cur.copy(
            playingSurahNumber = null,
            playingSingleAyahKey = key,
            playingRadioId = null,
            isAudioLoading = true,
            isAudioPlaying = false,
            isAudioPaused = false
        )
        AlarmAudioPlayer.playRecitation(
            context = appContext,
            verseId = "ayah_${surahNumber}_${ayah.numberInSurah}",
            primaryUrl = ayah.singleAyahAudioUrl(surahNumber),
            fallbackUrl = ayah.singleAyahFallbackAudioUrl(surahNumber),
            onPrepared = {
                viewModelScope.launch {
                    if (_quranReaderState.value.playingSingleAyahKey == key) {
                        _quranReaderState.value = _quranReaderState.value.copy(
                            isAudioLoading = false,
                            isAudioPlaying = true
                        )
                    }
                }
            },
            onEnded = {
                viewModelScope.launch {
                    if (_quranReaderState.value.playingSingleAyahKey == key) {
                        _quranReaderState.value = _quranReaderState.value.copy(
                            playingSingleAyahKey = null,
                            isAudioLoading = false,
                            isAudioPlaying = false
                        )
                    }
                }
            },
            onError = { err ->
                viewModelScope.launch {
                    _quranReaderState.value = _quranReaderState.value.copy(
                        playingSingleAyahKey = null,
                        isAudioLoading = false,
                        isAudioPlaying = false
                    )
                    _statusMessage.value = err
                }
            }
        )
    }

    fun seekQuranAudio(positionMs: Int) {
        if (_quranReaderState.value.playingRadioId != null) return
        AlarmAudioPlayer.seekMediaTo(positionMs)
        _quranAudioProgress.value = _quranAudioProgress.value.copy(positionMs = positionMs.coerceAtLeast(0))
    }

    fun stopQuranAudio() {
        quranProgressJob?.cancel()
        quranProgressJob = null
        AlarmAudioPlayer.stop()
        _quranAudioProgress.value = QuranAudioProgress(0, 0)
        _quranReaderState.value = _quranReaderState.value.copy(
            playingSurahNumber = null,
            playingSingleAyahKey = null,
            playingRadioId = null,
            isAudioLoading = false,
            isAudioPlaying = false,
            isAudioPaused = false,
            isFullPlayerExpanded = false
        )
    }

    private fun startQuranProgressTicker() {
        quranProgressJob?.cancel()
        quranProgressJob = viewModelScope.launch {
            while (isActive && _quranReaderState.value.isAudioPlaying && _quranReaderState.value.playingRadioId == null) {
                val pos = AlarmAudioPlayer.currentMediaPositionMs()
                val dur = AlarmAudioPlayer.currentMediaDurationMs()
                val prev = _quranAudioProgress.value
                _quranAudioProgress.value = QuranAudioProgress(
                    positionMs = pos,
                    durationMs = if (dur > 0) dur else prev.durationMs
                )
                delay(500L)
            }
        }
    }

    fun toggleDailyVersePlayback() {
        val current = _dailyVerseState.value
        if (current.isPlaying || current.isLoadingAudio) {
            AlarmAudioPlayer.stop()
            _playingSoundId.value = null
            _dailyVerseState.value = current.copy(isLoadingAudio = false, isPlaying = false)
            return
        }
        quranProgressJob?.cancel()
        _quranReaderState.value = _quranReaderState.value.copy(
            playingSurahNumber = null,
            playingSingleAyahKey = null,
            isAudioLoading = false,
            isAudioPlaying = false,
            isAudioPaused = false
        )
        val verse = current.verse
        _playingSoundId.value = null
        _dailyVerseState.value = current.copy(isLoadingAudio = true, isPlaying = false)
        AlarmAudioPlayer.playRecitation(
            context = appContext,
            verseId = verse.id,
            primaryUrl = verse.audioUrl,
            fallbackUrl = verse.fallbackAudioUrl,
            onPrepared = {
                viewModelScope.launch {
                    val latest = _dailyVerseState.value
                    if (latest.verse.id == verse.id) {
                        _dailyVerseState.value = latest.copy(isLoadingAudio = false, isPlaying = true)
                    }
                }
            },
            onEnded = {
                viewModelScope.launch {
                    val latest = _dailyVerseState.value
                    if (latest.verse.id == verse.id) {
                        _dailyVerseState.value = latest.copy(isLoadingAudio = false, isPlaying = false)
                    }
                }
            },
            onError = { errMsg ->
                viewModelScope.launch {
                    val latest = _dailyVerseState.value
                    if (latest.verse.id == verse.id) {
                        _dailyVerseState.value = latest.copy(isLoadingAudio = false, isPlaying = false)
                    }
                    _statusMessage.value = errMsg
                }
            }
        )
    }

    fun nextDailyVerse() {
        if (_dailyVerseState.value.isPlaying || _dailyVerseState.value.isLoadingAudio) {
            AlarmAudioPlayer.stop()
        }
        dailyVerseIndex = (dailyVerseIndex + 1) % DailyQuranRepository.verses.size
        _dailyVerseState.value = DailyVerseUiState(
            verse = DailyQuranRepository.verseAt(dailyVerseIndex),
            isLoadingAudio = false,
            isPlaying = false
        )
    }

    fun selectDailyVerseIndex(index: Int) {
        if (_dailyVerseState.value.isPlaying || _dailyVerseState.value.isLoadingAudio) {
            AlarmAudioPlayer.stop()
        }
        val size = DailyQuranRepository.verses.size.coerceAtLeast(1)
        dailyVerseIndex = ((index % size) + size) % size
        _dailyVerseState.value = DailyVerseUiState(
            verse = DailyQuranRepository.verseAt(dailyVerseIndex),
            isLoadingAudio = false,
            isPlaying = false
        )
    }

    fun togglePreview(sound: SoundEntry) {
        if (_dailyVerseState.value.isPlaying || _dailyVerseState.value.isLoadingAudio) {
            _dailyVerseState.value = _dailyVerseState.value.copy(isLoadingAudio = false, isPlaying = false)
        }
        if (_playingSoundId.value == sound.id) {
            AlarmAudioPlayer.stop()
            _playingSoundId.value = null
        } else {
            _playingSoundId.value = sound.id
            AlarmAudioPlayer.playPreview(
                context = appContext,
                sound = sound,
                onEnded = {
                    viewModelScope.launch {
                        if (_playingSoundId.value == sound.id) {
                            _playingSoundId.value = null
                        }
                    }
                },
                onFallbackUsed = {
                    viewModelScope.launch {
                        _statusMessage.value = "Playing built-in fallback tone"
                    }
                }
            )
        }
    }

    fun stopSoundPreviewOnly() {
        if (_playingSoundId.value != null) {
            AlarmAudioPlayer.stop()
            _playingSoundId.value = null
        }
    }

    fun stopPreview() {
        quranProgressJob?.cancel()
        quranProgressJob = null
        AlarmAudioPlayer.stop()
        _playingSoundId.value = null
        _quranAudioProgress.value = QuranAudioProgress(0, 0)
        if (_dailyVerseState.value.isPlaying || _dailyVerseState.value.isLoadingAudio) {
            _dailyVerseState.value = _dailyVerseState.value.copy(isLoadingAudio = false, isPlaying = false)
        }
        val qr = _quranReaderState.value
        if (qr.isAudioPlaying || qr.isAudioLoading || qr.isAudioPaused || qr.playingRadioId != null) {
            _quranReaderState.value = qr.copy(
                playingSurahNumber = null,
                playingSingleAyahKey = null,
                playingRadioId = null,
                isAudioLoading = false,
                isAudioPlaying = false,
                isAudioPaused = false
            )
        }
    }

    fun cacheAndSelectSound(sound: SoundEntry, onReady: (SoundEntry) -> Unit) {
        if (sound.previewUrl.isBlank() || sound.source == SoundSource.DEVICE) {
            onReady(sound)
            return
        }
        viewModelScope.launch {
            val existing = withContext(Dispatchers.IO) {
                AudioCacheManager.getCachedFile(appContext, sound.id)
            }
            if (existing != null) {
                _cachedSafeNames.value = _cachedSafeNames.value + AudioCacheManager.safeNameForId(sound.id)
                onReady(sound.copy(localCachePath = existing.absolutePath))
                return@launch
            }
            _cachingSoundIds.value = _cachingSoundIds.value + sound.id
            val res = AudioCacheManager.downloadAndCache(appContext, sound.id, sound.previewUrl)
            _cachingSoundIds.value = _cachingSoundIds.value - sound.id
            res.fold(
                onSuccess = { file ->
                    _cachedSafeNames.value = _cachedSafeNames.value + AudioCacheManager.safeNameForId(sound.id)
                    _statusMessage.value = "Downloaded offline: ${sound.title}"
                    onReady(sound.copy(localCachePath = file.absolutePath))
                },
                onFailure = { err ->
                    _statusMessage.value = "Download failed (${err.localizedMessage}). Built-in fallback ready."
                    onReady(sound)
                }
            )
        }
    }

    fun toggleFavorite(sound: SoundEntry, currentlyFav: Boolean) {
        viewModelScope.launch {
            repository.toggleFavoriteSound(sound, currentlyFav)
        }
    }

    fun onSignedIn() {
        viewModelScope.launch {
            val res = repository.syncWithCloudOnSignIn()
            if (res.isSuccess) {
                _statusMessage.value = msg("Synced with Google", "تمت المزامنة مع حساب جوجل")
            }
            startLeaderboardObservation()
        }
    }

    fun onSignedOut() {
        stopLeaderboardObservation()
    }

    private suspend fun syncProfileIfSignedIn() {
        val user = Firebase.auth.currentUser ?: return
        val latest = repository.prefs.getSnapshot()
        repository.cloud.upsertUserProfile(latest, user.displayName ?: "Fajr User")
        if (latest.leaderboardOptIn) {
            repository.cloud.upsertLeaderboardEntry(latest, user.displayName)
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        sleepJob?.cancel()
        quranLoadJob?.cancel()
        tafsirLoadJob?.cancel()
        quranProgressJob?.cancel()
        quranSleepTimerJob?.cancel()
        globalLeaderboardJob?.cancel()
        circleLeaderboardJob?.cancel()
        AmbientSleepSynth.stop()
        AlarmAudioPlayer.stop()
        super.onCleared()
    }
}
