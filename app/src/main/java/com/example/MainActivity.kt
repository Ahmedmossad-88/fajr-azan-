package com.example

import android.Manifest
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutGoogle
import com.example.data.AlarmItem
import com.example.data.FajrAlarmRepository
import com.example.data.LanguagePref
import com.example.data.MissionConfig
import com.example.data.SoundSource
import com.example.data.ThemeModePref
import com.example.missions.MissionRunnerScreen
import com.example.ui.FajrMainViewModel
import com.example.ui.screens.AlarmEditorSheet
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.InsightsSettingsScreen
import com.example.ui.screens.ReliabilitySheet
import com.example.ui.screens.SoundsScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.theme.FajrAlarmTheme
import com.example.util.PermissionHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.Locale

enum class AppDestination(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ALARMS(R.string.nav_alarms, Icons.Filled.Alarm, Icons.Outlined.Alarm),
    TIMER(R.string.nav_timer, Icons.Filled.Timer, Icons.Outlined.Timer),
    SOUNDS(R.string.nav_sounds, Icons.Filled.MusicNote, Icons.Outlined.MusicNote),
    SETTINGS(R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val repository = FajrAlarmRepository(applicationContext)

        setContent {
            val mainViewModel: FajrMainViewModel = viewModel(
                factory = FajrMainViewModel.factory(applicationContext, repository)
            )
            FajrAlarmRoot(mainViewModel = mainViewModel)
        }
    }
}

@Composable
private fun FajrAlarmRoot(mainViewModel: FajrMainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val state by mainViewModel.uiState.collectAsStateWithLifecycle()
    val timerState by mainViewModel.timerState.collectAsStateWithLifecycle()
    val catalogState by mainViewModel.catalogState.collectAsStateWithLifecycle()
    val deviceSounds by mainViewModel.deviceSounds.collectAsStateWithLifecycle()
    val playingSoundId by mainViewModel.playingSoundId.collectAsStateWithLifecycle()
    val cachingSoundIds by mainViewModel.cachingSoundIds.collectAsStateWithLifecycle()
    val statusMessage by mainViewModel.statusMessage.collectAsStateWithLifecycle()

    val isSystemDark = isSystemInDarkTheme()
    val darkTheme = when (state.prefs.themeMode) {
        ThemeModePref.SYSTEM -> isSystemDark
        ThemeModePref.LIGHT -> false
        ThemeModePref.DARK -> true
    }

    val isArabic = when (state.prefs.language) {
        LanguagePref.SYSTEM -> Locale.getDefault().language == "ar"
        LanguagePref.EN -> false
        LanguagePref.AR -> true
    }
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    var isSignedIn by remember { mutableStateOf(Firebase.auth.currentUser != null) }
    var userEmail by remember { mutableStateOf(Firebase.auth.currentUser?.email) }

    var reliability by remember { mutableStateOf(PermissionHelper.checkStatus(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reliability = PermissionHelper.checkStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        reliability = PermissionHelper.checkStatus(context)
    }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        reliability = PermissionHelper.checkStatus(context)
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            mainViewModel.applyDetectedLocation()
        } else {
            mainViewModel.showMessage("Location permission denied. Please choose a city preset.")
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}
            mainViewModel.addDevicePickedSound(uri, "Custom Audio")
        }
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val pickedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        }
        if (pickedUri != null) {
            val title = try {
                RingtoneManager.getRingtone(context, pickedUri)?.getTitle(context) ?: "System Ringtone"
            } catch (_: Exception) { "System Ringtone" }
            mainViewModel.addDevicePickedSound(pickedUri, title)
        }
    }

    var currentDestination by remember { mutableStateOf(AppDestination.ALARMS) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmItem?>(null) }
    var showReliabilitySheet by remember { mutableStateOf(false) }
    var isSoundPickerMode by remember { mutableStateOf(false) }
    var previewMissions by remember { mutableStateOf<List<MissionConfig>?>(null) }

    var pendingSoundSource by remember { mutableStateOf(SoundSource.BUILTIN) }
    var pendingSoundId by remember { mutableStateOf("builtin_digital_pulse") }
    var pendingSoundTitle by remember { mutableStateOf("Digital Pulse") }
    var pendingSoundUri by remember { mutableStateOf("") }

    fun openEditorFor(alarm: AlarmItem?) {
        editingAlarm = alarm
        pendingSoundSource = alarm?.soundSource ?: SoundSource.BUILTIN
        pendingSoundId = alarm?.soundId ?: "builtin_digital_pulse"
        pendingSoundTitle = alarm?.soundTitle ?: "Digital Pulse"
        pendingSoundUri = alarm?.soundUri ?: ""
        showEditorSheet = true
    }

    fun triggerGoogleSignIn() {
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isSignedIn = true
                userEmail = Firebase.auth.currentUser?.email
                mainViewModel.onSignedIn()
            },
            onAuthError = { msg -> mainViewModel.showMessage(msg) },
            onAuthCancelled = { }
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearStatusMessage()
        }
    }

    if (previewMissions != null) {
        BackHandler { previewMissions = null }
    } else if (isSoundPickerMode) {
        BackHandler {
            isSoundPickerMode = false
            currentDestination = AppDestination.ALARMS
            showEditorSheet = true
        }
    } else if (currentDestination != AppDestination.ALARMS) {
        BackHandler { currentDestination = AppDestination.ALARMS }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        FajrAlarmTheme(darkTheme = darkTheme, isArabic = isArabic) {
            if (previewMissions != null) {
                val combinedPhrases = remember(state.phrases, isArabic) {
                    val user = state.phrases.map { it.text }
                    if (user.isNotEmpty()) user
                    else if (isArabic) FajrAlarmRepository.DEFAULT_ARABIC_PHRASES
                    else FajrAlarmRepository.DEFAULT_ENGLISH_PHRASES
                }
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MissionRunnerScreen(
                        missions = previewMissions.orEmpty(),
                        typingPhrases = combinedPhrases,
                        emergencyShutdownMinutes = editingAlarm?.emergencyShutdownMinutes ?: 5,
                        barcodeValue = editingAlarm?.barcodeValue.orEmpty(),
                        isPreview = true,
                        onCancelPreview = { previewMissions = null },
                        onAllComplete = {
                            previewMissions = null
                            mainViewModel.showMessage("Mission preview completed!")
                        }
                    )
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail {
                                AppDestination.entries.forEach { dest ->
                                    val selected = currentDestination == dest
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            mainViewModel.stopPreview()
                                            currentDestination = dest
                                            if (dest != AppDestination.SOUNDS) isSoundPickerMode = false
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        modifier = Modifier.testTag("nav_rail_${dest.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Scaffold(
                            modifier = Modifier.weight(1f),
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            floatingActionButton = {
                                if (currentDestination == AppDestination.ALARMS) {
                                    FloatingActionButton(
                                        onClick = { openEditorFor(null) },
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.testTag("add_alarm_fab")
                                    ) {
                                        Icon(
                                            Icons.Filled.Add,
                                            contentDescription = stringResource(R.string.action_add_alarm)
                                        )
                                    }
                                }
                            },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar {
                                        AppDestination.entries.forEach { dest ->
                                            val selected = currentDestination == dest
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = {
                                                    mainViewModel.stopPreview()
                                                    currentDestination = dest
                                                    if (dest != AppDestination.SOUNDS) isSoundPickerMode = false
                                                },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                        contentDescription = stringResource(dest.labelRes)
                                                    )
                                                },
                                                label = { Text(stringResource(dest.labelRes)) },
                                                modifier = Modifier.testTag("nav_bar_${dest.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                when (currentDestination) {
                                    AppDestination.ALARMS -> {
                                        AlarmsScreen(
                                            state = state,
                                            reliability = reliability,
                                            onToggleAlarm = { alarm, enabled -> mainViewModel.toggleAlarm(alarm, enabled) },
                                            onEditAlarm = { alarm -> openEditorFor(alarm) },
                                            onCreateCustomAlarm = { openEditorFor(null) },
                                            onQuickPreset = { mode, offset, label, h, m ->
                                                mainViewModel.createQuickPreset(mode, offset, label, h, m)
                                            },
                                            onRefreshPrayers = { mainViewModel.refreshPrayerTimesFromApi() },
                                            onOpenReliability = { showReliabilitySheet = true }
                                        )
                                    }

                                    AppDestination.TIMER -> {
                                        TimerScreen(
                                            timer = timerState,
                                            builtInSounds = mainViewModel.builtInSounds,
                                            isArabic = isArabic,
                                            onSetDuration = { sec -> mainViewModel.setTimerDuration(sec) },
                                            onSetSound = { id, title -> mainViewModel.setTimerSound(id, title) },
                                            onStart = { mainViewModel.startTimer() },
                                            onPause = { mainViewModel.pauseTimer() },
                                            onReset = { mainViewModel.resetTimer() },
                                            onStopRinging = { mainViewModel.stopTimerAlarm() }
                                        )
                                    }

                                    AppDestination.SOUNDS -> {
                                        SoundsScreen(
                                            builtInSounds = mainViewModel.builtInSounds,
                                            catalogState = catalogState,
                                            deviceSounds = deviceSounds,
                                            favoriteIds = state.favoriteIds,
                                            playingSoundId = playingSoundId,
                                            cachingSoundIds = cachingSoundIds,
                                            isPickerMode = isSoundPickerMode,
                                            isArabic = isArabic,
                                            onLoadCatalog = { mainViewModel.loadCloudCatalog() },
                                            onSearchOnlineFree = { q -> mainViewModel.searchOnlineFreeSounds(q) },
                                            onPickAudioFile = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                            onPickSystemRingtone = {
                                                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                                }
                                                ringtonePickerLauncher.launch(intent)
                                            },
                                            onTogglePreview = { sound -> mainViewModel.togglePreview(sound) },
                                            onToggleFavorite = { sound, fav -> mainViewModel.toggleFavorite(sound, fav) },
                                            onSelectSound = { sound ->
                                                mainViewModel.cacheAndSelectSound(sound) { cached ->
                                                    pendingSoundSource = cached.source
                                                    pendingSoundId = cached.id
                                                    pendingSoundTitle = cached.title
                                                    pendingSoundUri = cached.previewUrl
                                                    mainViewModel.stopPreview()
                                                    if (isSoundPickerMode) {
                                                        isSoundPickerMode = false
                                                        currentDestination = AppDestination.ALARMS
                                                        showEditorSheet = true
                                                    } else {
                                                        mainViewModel.showMessage("Selected \"${cached.title}\"")
                                                    }
                                                }
                                            },
                                            onCancelPicker = {
                                                isSoundPickerMode = false
                                                currentDestination = AppDestination.ALARMS
                                                showEditorSheet = true
                                            }
                                        )
                                    }

                                    AppDestination.SETTINGS -> {
                                        InsightsSettingsScreen(
                                            state = state,
                                            reliability = reliability,
                                            isSignedIn = isSignedIn,
                                            userEmail = userEmail,
                                            isArabic = isArabic,
                                            onSignInClick = { triggerGoogleSignIn() },
                                            onSignOutClick = {
                                                signOutGoogle(credentialManager, scope) {
                                                    isSignedIn = false
                                                    userEmail = null
                                                    mainViewModel.showMessage("Signed out")
                                                }
                                            },
                                            onSetTheme = { mainViewModel.setThemeMode(it) },
                                            onSetLanguage = { mainViewModel.setLanguage(it) },
                                            onSelectCity = { mainViewModel.selectCityPreset(it) },
                                            onSelectMethod = { mainViewModel.selectCalcMethod(it) },
                                            onDetectLocation = {
                                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                            },
                                            onAddPhrase = { text, lang, cat -> mainViewModel.addPhrase(text, lang, cat) },
                                            onDeletePhrase = { id -> mainViewModel.deletePhrase(id) },
                                            onOpenReliability = { showReliabilitySheet = true }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showEditorSheet) {
                        AlarmEditorSheet(
                            initialAlarm = editingAlarm,
                            activeSoundTitle = pendingSoundTitle,
                            activeSoundId = pendingSoundId,
                            activeSoundSource = pendingSoundSource,
                            activeSoundUri = pendingSoundUri,
                            onDismiss = { showEditorSheet = false },
                            onSave = { saved ->
                                mainViewModel.saveAlarm(saved)
                                showEditorSheet = false
                            },
                            onDelete = { id ->
                                mainViewModel.deleteAlarm(id)
                                showEditorSheet = false
                            },
                            onOpenSoundPicker = {
                                showEditorSheet = false
                                isSoundPickerMode = true
                                currentDestination = AppDestination.SOUNDS
                            },
                            onPreviewMissions = { missions ->
                                showEditorSheet = false
                                previewMissions = missions
                            }
                        )
                    }

                    if (showReliabilitySheet) {
                        ReliabilitySheet(
                            status = reliability,
                            onRequestNotifications = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onRequestActivity = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                }
                            },
                            onDismiss = { showReliabilitySheet = false }
                        )
                    }
                }
            }
        }
    }
}
