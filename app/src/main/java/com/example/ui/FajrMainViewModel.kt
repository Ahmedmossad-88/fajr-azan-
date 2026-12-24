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
import com.example.audio.AudioCacheManager
import com.example.audio.BuiltInSounds
import com.example.audio.OnlineFreeSoundRepository
import com.example.audio.OnlineSoundResult
import com.example.data.AlarmItem
import com.example.data.AlarmMode
import com.example.data.FajrAlarmRepository
import com.example.data.FavoriteSoundEntity
import com.example.data.LanguagePref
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
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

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
    val isRefreshingPrayers: Boolean = false
)

data class TimerUiState(
    val totalSeconds: Int = 300,
    val remainingSeconds: Int = 300,
    val isRunning: Boolean = false,
    val isRinging: Boolean = false,
    val soundId: String = "builtin_digital_pulse",
    val soundTitle: String = "Digital Pulse",
    val label: String = "Timer"
)

sealed interface CatalogUiState {
    data object Idle : CatalogUiState
    data object Loading : CatalogUiState
    data class Success(val items: List<SoundEntry>) : CatalogUiState
    data class Error(val message: String) : CatalogUiState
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
        MainUiState(
            alarms = alarms,
            prefs = prefs,
            wakeLogs = logs,
            phrases = phrases,
            favoriteIds = favs.map { it.id }.toSet(),
            dawnTimes = dawn,
            isRefreshingPrayers = refreshing
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MainUiState())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _playingSoundId = MutableStateFlow<String?>(null)
    val playingSoundId: StateFlow<String?> = _playingSoundId.asStateFlow()

    private val _cachingSoundIds = MutableStateFlow<Set<String>>(emptySet())
    val cachingSoundIds: StateFlow<Set<String>> = _cachingSoundIds.asStateFlow()

    private val _catalogState = MutableStateFlow<CatalogUiState>(CatalogUiState.Idle)
    val catalogState: StateFlow<CatalogUiState> = _catalogState.asStateFlow()

    private val _deviceSounds = MutableStateFlow<List<SoundEntry>>(emptyList())
    val deviceSounds: StateFlow<List<SoundEntry>> = _deviceSounds.asStateFlow()

    val builtInSounds: List<SoundEntry> = BuiltInSounds.all

    init {
        refreshPrayerTimesFromApi()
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
        _timerState.value = _timerState.value.copy(soundId = soundId, soundTitle = title)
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
                    uriOrUrl = "",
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

    // --- Alarms ---
    fun saveAlarm(alarm: AlarmItem) {
        viewModelScope.launch {
            val res = repository.saveAlarm(alarm)
            _statusMessage.value = if (res.isFailure) {
                "Saved offline"
            } else {
                "Alarm saved"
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
            _statusMessage.value = "Alarm deleted"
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
            soundId = if (mode == AlarmMode.FIXED) "builtin_digital_pulse" else "builtin_hijaz_call",
            soundTitle = if (mode == AlarmMode.FIXED) "Digital Pulse" else "Morning Hijaz",
            volumeRamp = true,
            volumeLock = true,
            snoozeLimit = 1,
            snoozeMinutes = 5,
            missions = listOf(MissionConfig(MissionType.MATH, MissionDifficulty.EASY, 3))
        )
        saveAlarm(alarm)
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
            _statusMessage.value = "Prayer times updated for ${preset.nameEn}"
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
                    _statusMessage.value = "Location updated ($label)"
                } else {
                    _statusMessage.value = "No cached location found. Please choose a city preset."
                }
            } catch (e: Exception) {
                _statusMessage.value = "Unable to detect location: ${e.localizedMessage}"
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
            val fsItems = if (Firebase.auth.currentUser != null) {
                repository.cloud.fetchPublishedSoundCatalog().getOrDefault(emptyList())
            } else {
                emptyList()
            }
            when (val onlineRes = OnlineFreeSoundRepository.search(query)) {
                is OnlineSoundResult.Success -> {
                    val combined = (fsItems + onlineRes.items).distinctBy { it.id }.map { s ->
                        val cached = AudioCacheManager.getCachedFile(appContext, s.id)
                        s.copy(localCachePath = cached?.absolutePath)
                    }
                    _catalogState.value = CatalogUiState.Success(combined)
                }
                is OnlineSoundResult.Error -> {
                    if (fsItems.isNotEmpty()) {
                        _catalogState.value = CatalogUiState.Success(fsItems)
                        _statusMessage.value = onlineRes.message
                    } else {
                        _catalogState.value = CatalogUiState.Error(onlineRes.message)
                    }
                }
            }
        }
    }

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

    fun togglePreview(sound: SoundEntry) {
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
    }

    fun cacheAndSelectSound(sound: SoundEntry, onReady: (SoundEntry) -> Unit) {
        if (sound.source == SoundSource.BUILTIN || sound.source == SoundSource.DEVICE) {
            onReady(sound)
            return
        }
        val existing = AudioCacheManager.getCachedFile(appContext, sound.id)
        if (existing != null) {
            onReady(sound.copy(localCachePath = existing.absolutePath))
            return
        }
        viewModelScope.launch {
            _cachingSoundIds.value = _cachingSoundIds.value + sound.id
            val res = AudioCacheManager.downloadAndCache(appContext, sound.id, sound.previewUrl)
            _cachingSoundIds.value = _cachingSoundIds.value - sound.id
            res.fold(
                onSuccess = { file ->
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
                _statusMessage.value = "Synced with Google"
            }
        }
    }

    private suspend fun syncProfileIfSignedIn() {
        val user = Firebase.auth.currentUser ?: return
        repository.cloud.upsertUserProfile(repository.prefs.getSnapshot(), user.displayName ?: "Fajr User")
    }

    override fun onCleared() {
        timerJob?.cancel()
        AlarmAudioPlayer.stop()
        super.onCleared()
    }
}
