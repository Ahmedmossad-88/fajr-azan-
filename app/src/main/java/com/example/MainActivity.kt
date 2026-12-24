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
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Explore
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.alarm.AlarmRingingService
import com.example.audio.BuiltInSounds
import com.example.auth.findActivity
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutGoogle
import com.example.data.AlarmItem
import com.example.data.AlarmMode
import com.example.data.FajrAlarmRepository
import com.example.data.LanguagePref
import com.example.data.MissionConfig
import com.example.data.SoundEntry
import com.example.data.SoundSource
import com.example.data.ThemeModePref
import com.example.fajr.CityPreset
import com.example.missions.MissionRunnerScreen
import com.example.qibla.QiblaCompassReading
import com.example.qibla.QiblaMath
import com.example.qibla.observeQiblaCompass
import com.example.ui.FajrMainViewModel
import com.example.ui.screens.AdhkarTasbihSheet
import com.example.ui.screens.AlarmEditorSheet
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.FajrLeaderboardScreen
import com.example.ui.screens.InsightsSettingsScreen
import com.example.ui.screens.OnboardingWizardDialog
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.ReliabilitySheet
import com.example.ui.screens.SoundsScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.theme.FajrAlarmTheme
import com.example.util.PermissionHelper
import com.example.util.ReliabilityStatus
import com.example.widget.FajrWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class AppDestination(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ALARMS(R.string.nav_alarms, Icons.Filled.Alarm, Icons.Outlined.Alarm),
    QIBLA(R.string.nav_qibla, Icons.Filled.Explore, Icons.Outlined.Explore),
    TIMER(R.string.nav_timer, Icons.Filled.Timer, Icons.Outlined.Timer),
    SOUNDS(R.string.nav_sounds, Icons.Filled.MusicNote, Icons.Outlined.MusicNote),
    SETTINGS(R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    private val repository: FajrAlarmRepository by lazy {
        FajrAlarmRepository(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (AlarmRingingService.isRinging) {
            AlarmRingingService.bringAlarmToFront(this)
        }

        setContent {
            val mainViewModel: FajrMainViewModel = viewModel(
                factory = FajrMainViewModel.factory(applicationContext, repository)
            )
            FajrAlarmRoot(mainViewModel = mainViewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        if (AlarmRingingService.isRinging) {
            AlarmRingingService.bringAlarmToFront(this)
        }
    }
}

@Composable
private fun FajrAlarmRoot(mainViewModel: FajrMainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val state by mainViewModel.uiState.collectAsStateWithLifecycle()
    val leaderboardState by mainViewModel.leaderboardState.collectAsStateWithLifecycle()
    val circleLeaderboardState by mainViewModel.circleLeaderboardState.collectAsStateWithLifecycle()
    val isSyncingLeaderboard by mainViewModel.isSyncingLeaderboard.collectAsStateWithLifecycle()
    val statusMessage by mainViewModel.statusMessage.collectAsStateWithLifecycle()
    val activeRinging by AlarmRingingService.activeState.collectAsStateWithLifecycle()

    LaunchedEffect(activeRinging) {
        if (activeRinging != null) {
            AlarmRingingService.bringAlarmToFront(context)
        }
    }

    // Keep Android Home Screen Widget fresh whenever prayer times or alarms change
    LaunchedEffect(state.dawnTimes, state.nextAlarmMillis, state.prefs.cityName) {
        withContext(Dispatchers.IO) {
            FajrWidgetProvider.updateCacheAndRefresh(
                context = context,
                cityName = state.prefs.cityName,
                dawnTimes = state.dawnTimes,
                nextAlarmMillis = state.nextAlarmMillis
            )
        }
    }

    val isSystemDark = isSystemInDarkTheme()
    val darkTheme = when (state.prefs.themeMode) {
        ThemeModePref.SYSTEM -> isSystemDark
        ThemeModePref.LIGHT -> false
        ThemeModePref.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = context.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val isArabic = when (state.prefs.language) {
        LanguagePref.SYSTEM -> Locale.getDefault().language == "ar"
        LanguagePref.EN -> false
        LanguagePref.AR -> true
    }
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    var isSignedIn by remember { mutableStateOf(Firebase.auth.currentUser != null) }
    var userEmail by remember { mutableStateOf(Firebase.auth.currentUser?.email) }
    var currentUserId by remember { mutableStateOf(Firebase.auth.currentUser?.uid) }

    var reliability by remember {
        mutableStateOf(
            ReliabilityStatus(
                notificationsGranted = true,
                exactAlarmGranted = true,
                batteryUnrestricted = true,
                fullScreenGranted = true,
                activityGranted = true
            )
        )
    }
    fun refreshReliabilityAsync() {
        scope.launch {
            reliability = withContext(Dispatchers.Default) {
                PermissionHelper.checkStatus(context)
            }
        }
    }
    LaunchedEffect(context) {
        reliability = withContext(Dispatchers.Default) {
            PermissionHelper.checkStatus(context)
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshReliabilityAsync()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshReliabilityAsync()
    }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshReliabilityAsync()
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
    var showAdhkarSheet by remember { mutableStateOf(false) }
    var showLeaderboardScreen by remember { mutableStateOf(false) }
    var isSoundPickerMode by remember { mutableStateOf(false) }
    var previewMissions by remember { mutableStateOf<List<MissionConfig>?>(null) }
    var previewPhotoRefPath by remember { mutableStateOf("") }

    var pendingSoundSource by remember { mutableStateOf(SoundSource.BUILTIN) }
    var pendingSoundId by remember { mutableStateOf(BuiltInSounds.DEFAULT_SOUND_ID) }
    var pendingSoundTitle by remember { mutableStateOf(BuiltInSounds.DEFAULT_SOUND_TITLE) }
    var pendingSoundUri by remember { mutableStateOf(BuiltInSounds.DEFAULT_SOUND_URL) }

    fun openEditorFor(alarm: AlarmItem?) {
        editingAlarm = alarm
        pendingSoundSource = alarm?.soundSource ?: SoundSource.BUILTIN
        pendingSoundId = alarm?.soundId ?: BuiltInSounds.DEFAULT_SOUND_ID
        pendingSoundTitle = alarm?.soundTitle ?: BuiltInSounds.DEFAULT_SOUND_TITLE
        pendingSoundUri = alarm?.soundUri ?: BuiltInSounds.DEFAULT_SOUND_URL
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
                currentUserId = Firebase.auth.currentUser?.uid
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
    } else if (showLeaderboardScreen) {
        BackHandler { showLeaderboardScreen = false }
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
                        photoRefPath = previewPhotoRefPath,
                        isPreview = true,
                        onCancelPreview = { previewMissions = null },
                        onAllComplete = {
                            previewMissions = null
                            mainViewModel.showMessage(if (isArabic) "تم إكمال تجربة المهمة!" else "Mission preview completed!")
                        }
                    )
                }
            } else if (showLeaderboardScreen) {
                FajrLeaderboardScreen(
                    prefs = state.prefs,
                    globalState = leaderboardState,
                    circleState = circleLeaderboardState,
                    isSyncing = isSyncingLeaderboard,
                    isSignedIn = isSignedIn,
                    currentUserId = currentUserId,
                    isArabic = isArabic,
                    snackbarHostState = snackbarHostState,
                    onBack = { showLeaderboardScreen = false },
                    onSignInClick = { triggerGoogleSignIn() },
                    onSyncNow = mainViewModel::syncLeaderboardNow,
                    onRefresh = mainViewModel::refreshLeaderboard,
                    onToggleOptIn = mainViewModel::setLeaderboardOptIn,
                    onCreateCircle = mainViewModel::createFriendCircle,
                    onJoinCircle = mainViewModel::joinFriendCircle,
                    onLeaveCircle = mainViewModel::leaveFriendCircle,
                    onShowMessage = mainViewModel::showMessage
                )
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
                            val alarmsListState = rememberLazyListState()
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                Crossfade(
                                    targetState = currentDestination,
                                    animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                    label = "main_tab_crossfade"
                                ) { destination ->
                                    when (destination) {
                                        AppDestination.ALARMS -> {
                                            AlarmsTabHost(
                                                mainViewModel = mainViewModel,
                                                state = state,
                                                reliability = reliability,
                                                isDarkTheme = darkTheme,
                                                isArabic = isArabic,
                                                listState = alarmsListState,
                                                onToggleTheme = {
                                                    mainViewModel.setThemeMode(
                                                        if (darkTheme) ThemeModePref.LIGHT else ThemeModePref.DARK
                                                    )
                                                },
                                                onEditAlarm = { alarm -> openEditorFor(alarm) },
                                                onCreateCustomAlarm = { openEditorFor(null) },
                                                onOpenReliability = { showReliabilitySheet = true },
                                                onOpenAdhkar = { showAdhkarSheet = true },
                                                onOpenLeaderboard = {
                                                    showLeaderboardScreen = true
                                                    if (isSignedIn) mainViewModel.startLeaderboardObservation()
                                                }
                                            )
                                        }

                                        AppDestination.QIBLA -> {
                                            QiblaTabHost(
                                                latitude = state.prefs.latitude,
                                                longitude = state.prefs.longitude,
                                                cityName = state.prefs.cityName,
                                                isArabic = isArabic,
                                                onDetectLocation = {
                                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                                },
                                                onSelectCity = mainViewModel::selectCityPreset
                                            )
                                        }

                                        AppDestination.TIMER -> {
                                            TimerTabHost(
                                                mainViewModel = mainViewModel,
                                                isArabic = isArabic
                                            )
                                        }

                                        AppDestination.SOUNDS -> {
                                            SoundsTabHost(
                                                mainViewModel = mainViewModel,
                                                favoriteIds = state.favoriteIds,
                                                isPickerMode = isSoundPickerMode,
                                                isArabic = isArabic,
                                                onPickAudioFile = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                                onPickSystemRingtone = {
                                                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                                    }
                                                    ringtonePickerLauncher.launch(intent)
                                                },
                                                onSoundSelectedReady = { cached ->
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
                                                },
                                                onCancelPicker = {
                                                    isSoundPickerMode = false
                                                    currentDestination = AppDestination.ALARMS
                                                    showEditorSheet = true
                                                }
                                            )
                                        }

                                        AppDestination.SETTINGS -> {
                                            LaunchedEffect(isSignedIn) {
                                                if (isSignedIn) mainViewModel.startLeaderboardObservation()
                                            }
                                            InsightsSettingsScreen(
                                                state = state,
                                                leaderboardState = leaderboardState,
                                                reliability = reliability,
                                                isSignedIn = isSignedIn,
                                                currentUserId = currentUserId,
                                                userEmail = userEmail,
                                                isArabic = isArabic,
                                                onSignInClick = { triggerGoogleSignIn() },
                                                onSignOutClick = {
                                                    mainViewModel.onSignedOut()
                                                    signOutGoogle(credentialManager, scope) {
                                                        isSignedIn = false
                                                        userEmail = null
                                                        currentUserId = null
                                                        mainViewModel.showMessage(if (isArabic) "تم تسجيل الخروج" else "Signed out")
                                                    }
                                                },
                                                onSetTheme = { mainViewModel.setThemeMode(it) },
                                                onSetLanguage = { mainViewModel.setLanguage(it) },
                                                onSelectCity = { mainViewModel.selectCityPreset(it) },
                                                onSelectMethod = { mainViewModel.selectCalcMethod(it) },
                                                onDetectLocation = {
                                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                                },
                                                onSetExtraLoudBoost = mainViewModel::setExtraLoudBoost,
                                                onSetSpokenGreeting = mainViewModel::setSpokenGreeting,
                                                onOpenLeaderboard = {
                                                    showLeaderboardScreen = true
                                                    if (isSignedIn) mainViewModel.startLeaderboardObservation()
                                                },
                                                onReopenOnboarding = mainViewModel::reopenOnboarding,
                                                onAddPhrase = { text, lang, cat -> mainViewModel.addPhrase(text, lang, cat) },
                                                onDeletePhrase = { id -> mainViewModel.deletePhrase(id) },
                                                onOpenReliability = { showReliabilitySheet = true }
                                            )
                                        }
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
                            onPreviewMissions = { missions, photoPath ->
                                showEditorSheet = false
                                previewPhotoRefPath = photoPath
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

                    if (showAdhkarSheet) {
                        AdhkarTasbihSheet(
                            isArabic = isArabic,
                            onDismiss = { showAdhkarSheet = false }
                        )
                    }

                    if (!state.prefs.onboardingCompleted) {
                        val fajrTitle = stringResource(R.string.prayer_fajr)
                        OnboardingWizardDialog(
                            cityName = state.prefs.cityName,
                            extraLoudBoost = state.prefs.extraLoudBoost,
                            spokenGreeting = state.prefs.spokenGreeting,
                            reliability = reliability,
                            isArabic = isArabic,
                            onSelectCity = mainViewModel::selectCityPreset,
                            onDetectLocation = {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            },
                            onRequestNotifications = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onSetExtraLoudBoost = mainViewModel::setExtraLoudBoost,
                            onSetSpokenGreeting = mainViewModel::setSpokenGreeting,
                            onCreateFirstFajrAlarm = {
                                mainViewModel.createQuickPreset(AlarmMode.FAJR, 0, fajrTitle, 5, 0)
                            },
                            onComplete = mainViewModel::completeOnboarding
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlarmsTabHost(
    mainViewModel: FajrMainViewModel,
    state: com.example.ui.MainUiState,
    reliability: ReliabilityStatus,
    isDarkTheme: Boolean,
    isArabic: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onToggleTheme: () -> Unit,
    onEditAlarm: (AlarmItem) -> Unit,
    onCreateCustomAlarm: () -> Unit,
    onOpenReliability: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenLeaderboard: () -> Unit
) {
    val dailyVerse by mainViewModel.dailyVerseState.collectAsStateWithLifecycle()
    AlarmsScreen(
        state = state,
        dailyVerse = dailyVerse,
        reliability = reliability,
        isDarkTheme = isDarkTheme,
        isArabic = isArabic,
        listState = listState,
        onToggleTheme = onToggleTheme,
        onToggleVersePlay = mainViewModel::toggleDailyVersePlayback,
        onNextVerse = mainViewModel::nextDailyVerse,
        onToggleAlarm = mainViewModel::toggleAlarm,
        onEditAlarm = onEditAlarm,
        onCreateCustomAlarm = onCreateCustomAlarm,
        onQuickPreset = mainViewModel::createQuickPreset,
        onQuickNap = mainViewModel::createQuickNapAlarm,
        onRefreshPrayers = mainViewModel::refreshPrayerTimesFromApi,
        onOpenReliability = onOpenReliability,
        onOpenAdhkar = onOpenAdhkar,
        onOpenLeaderboard = onOpenLeaderboard
    )
}

@Composable
private fun QiblaTabHost(
    latitude: Double,
    longitude: Double,
    cityName: String,
    isArabic: Boolean,
    onDetectLocation: () -> Unit,
    onSelectCity: (CityPreset) -> Unit
) {
    val context = LocalContext.current
    val initialReading = remember(latitude, longitude) {
        QiblaCompassReading(
            azimuthDegrees = 0f,
            qiblaBearingDegrees = QiblaMath.calculateQiblaBearing(latitude, longitude),
            distanceKm = QiblaMath.distanceToKaabaKm(latitude, longitude)
        )
    }
    val compassFlow = remember(context, latitude, longitude) {
        observeQiblaCompass(context, latitude, longitude)
    }
    val reading by compassFlow.collectAsStateWithLifecycle(initialValue = initialReading)

    QiblaScreen(
        reading = reading,
        cityName = cityName,
        isArabic = isArabic,
        onDetectLocation = onDetectLocation,
        onSelectCity = onSelectCity
    )
}

@Composable
private fun TimerTabHost(
    mainViewModel: FajrMainViewModel,
    isArabic: Boolean
) {
    val timerState by mainViewModel.timerState.collectAsStateWithLifecycle()
    val sleepState by mainViewModel.sleepState.collectAsStateWithLifecycle()
    TimerScreen(
        timer = timerState,
        sleepState = sleepState,
        builtInSounds = mainViewModel.builtInSounds,
        isArabic = isArabic,
        onSetDuration = mainViewModel::setTimerDuration,
        onSetSound = mainViewModel::setTimerSound,
        onStart = mainViewModel::startTimer,
        onPause = mainViewModel::pauseTimer,
        onReset = mainViewModel::resetTimer,
        onStopRinging = mainViewModel::stopTimerAlarm,
        onSelectSleepTrack = mainViewModel::selectSleepTrack,
        onSetSleepDuration = mainViewModel::setSleepDurationMinutes,
        onToggleSleepSound = mainViewModel::toggleSleepSound
    )
}

@Composable
private fun SoundsTabHost(
    mainViewModel: FajrMainViewModel,
    favoriteIds: Set<String>,
    isPickerMode: Boolean,
    isArabic: Boolean,
    onPickAudioFile: () -> Unit,
    onPickSystemRingtone: () -> Unit,
    onSoundSelectedReady: (SoundEntry) -> Unit,
    onCancelPicker: () -> Unit
) {
    val catalogState by mainViewModel.catalogState.collectAsStateWithLifecycle()
    val deviceSounds by mainViewModel.deviceSounds.collectAsStateWithLifecycle()
    val playingSoundId by mainViewModel.playingSoundId.collectAsStateWithLifecycle()
    val cachingSoundIds by mainViewModel.cachingSoundIds.collectAsStateWithLifecycle()
    val cachedSafeNames by mainViewModel.cachedSafeNames.collectAsStateWithLifecycle()

    SoundsScreen(
        builtInSounds = mainViewModel.builtInSounds,
        catalogState = catalogState,
        deviceSounds = deviceSounds,
        favoriteIds = favoriteIds,
        playingSoundId = playingSoundId,
        cachingSoundIds = cachingSoundIds,
        cachedSafeNames = cachedSafeNames,
        isPickerMode = isPickerMode,
        isArabic = isArabic,
        onLoadCatalog = mainViewModel::loadCloudCatalog,
        onSearchOnlineFree = mainViewModel::searchOnlineFreeSounds,
        onPickAudioFile = onPickAudioFile,
        onPickSystemRingtone = onPickSystemRingtone,
        onTogglePreview = mainViewModel::togglePreview,
        onToggleFavorite = mainViewModel::toggleFavorite,
        onSelectSound = { sound ->
            mainViewModel.cacheAndSelectSound(sound, onSoundSelectedReady)
        },
        onCancelPicker = onCancelPicker
    )
}
