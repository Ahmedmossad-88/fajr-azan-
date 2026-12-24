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
import com.example.data.PhraseItem
import com.example.data.SoundEntry
import com.example.data.SoundSource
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
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

@Immutable
data class MainUiState(
    val alarms: List<AlarmItem> = emptyList(),
    val prefs: UserPrefs = UserPrefs(),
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
    val isRefreshingPrayers: Boolean = false
)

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

    val uiState: StateFlow<MainUiState> = combine(
        repository.alarmsFlow,
        repository.prefs.prefsFlow,
        repository.wakeLogsFlow,
        repository.phrasesFlow,
        repository.favoritesFlow,
        _apiPrayerTimes,
        _isRefreshingPrayers
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val alarms = args[0] as List<AlarmItem>
        val prefs = args[1] as UserPrefs
        @Suppress("UNCHECKED_CAST")
        val logs = args[2] as List<WakeLogItem>
        @Suppress("UNCHECKED_CAST")
        val phrases = args[3] as List<PhraseItem>
        @Suppress("UNCHECKED_CAST")
        val favs = args[4] as List<FavoriteSoundEntity>
        val apiTimes = args[5] as DailyDawnTimes?
        val refreshing = args[6] as Boolean

        val dawn = apiTimes ?: FajrCalculator.calculateForDate(
            Calendar.getInstance(),
            prefs.latitude,
            prefs.longitude,
            prefs.calcMethod
        )
        val now = System.currentTimeMillis()
        val resolvedTimes = HashMap<String, String>(alarms.size)
        var earliestEnabled: Long? = null
        for (alarm in alarms) {
            resolvedTimes[alarm.id] = alarm.formatResolvedTime(
                prefs.latitude,
                prefs.longitude,
                prefs.calcMethod
            )
            if (alarm.enabled) {
                val trigger = alarm.resolveNextTriggerMillis(
                    prefs.latitude,
                    prefs.longitude,
                    prefs.calcMethod,
                    now
                )
                if (earliestEnabled == null || trigger < earliestEnabled) {
                    earliestEnabled = trigger
                }
            }
        }
        MainUiState(
            alarms = alarms,
            prefs = prefs,
            wakeLogs = logs,
            phrases = phrases,
            favoriteIds = favs.map { it.id }.toSet(),
            dawnTimes = dawn,
            resolvedTimeByAlarmId = resolvedTimes,
            nextAlarmMillis = earliestEnabled,
            isRefreshingPrayers = refreshing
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

    val builtInSounds: List<SoundEntry> = BuiltInSounds.all

    private fun isArabicLocale(): Boolean = when (uiState.value.prefs.language) {
        LanguagePref.AR -> true
        LanguagePref.EN -> false
        LanguagePref.SYSTEM -> java.util.Locale.getDefault().language == "ar"
    }

    private fun msg(en: String, ar: String): String = if (isArabicLocale()) ar else en

    init {
        refreshPrayerTimesFromApi()
        refreshCachedSoundIndex()
        if (Firebase.auth.currentUser != null) {
            startLeaderboardObservation()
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

    fun toggleDailyVersePlayback() {
        val current = _dailyVerseState.value
        if (current.isPlaying || current.isLoadingAudio) {
            AlarmAudioPlayer.stop()
            _playingSoundId.value = null
            _dailyVerseState.value = current.copy(isLoadingAudio = false, isPlaying = false)
            return
        }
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

    fun stopPreview() {
        AlarmAudioPlayer.stop()
        _playingSoundId.value = null
        if (_dailyVerseState.value.isPlaying || _dailyVerseState.value.isLoadingAudio) {
            _dailyVerseState.value = _dailyVerseState.value.copy(isLoadingAudio = false, isPlaying = false)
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
        globalLeaderboardJob?.cancel()
        circleLeaderboardJob?.cancel()
        AmbientSleepSynth.stop()
        AlarmAudioPlayer.stop()
        super.onCleared()
    }
}
