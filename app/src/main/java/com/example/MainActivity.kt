package com.example

import android.Manifest
import android.content.Intent
import android.content.res.Configuration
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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.data.AppPageThemeKey
import com.example.data.FajrAlarmRepository
import com.example.data.MissionConfig
import com.example.data.PrayerDayLog
import com.example.data.SoundEntry
import com.example.data.SoundSource
import com.example.data.ThemeModePref
import com.example.fajr.CityPreset
import com.example.missions.MissionRunnerScreen
import com.example.qibla.QiblaCompassReading
import com.example.qibla.QiblaMath
import com.example.qibla.observeQiblaCompass
import com.example.ui.FajrMainViewModel
import com.example.ui.screens.AlarmEditorSheet
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.FajrLeaderboardScreen
import com.example.ui.screens.FloatingQuranMiniPlayer
import com.example.ui.screens.InsightsSettingsScreen
import com.example.ui.screens.OnboardingWizardDialog
import com.example.ui.screens.PrayerTrackerScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.QuranAdhkarScreen
import com.example.ui.screens.QuranFullScreenPlayer
import com.example.ui.screens.ReliabilitySheet
import com.example.ui.screens.SoundsScreen
import com.example.ui.screens.ThemeColorStudioScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.theme.AppIcons
import com.example.ui.theme.FajrAlarmTheme
import com.example.ui.theme.LocalHeroPalette
import com.example.util.LocalizedActivityContextWrapper
import com.example.util.PermissionHelper
import com.example.util.ReliabilityStatus
import com.example.widget.FajrWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppDestination(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val pageThemeKey: AppPageThemeKey
) {
    ALARMS(R.string.nav_alarms, AppIcons.Alarm, AppIcons.AlarmOutlined, AppPageThemeKey.HOME),
    TRACKER(R.string.nav_tracker, Icons.Filled.CheckCircle, AppIcons.CheckCircleOutlined, AppPageThemeKey.TRACKER),
    QIBLA(R.string.nav_qibla, AppIcons.Explore, AppIcons.ExploreOutlined, AppPageThemeKey.QIBLA),
    QURAN(R.string.nav_quran_adhkar, AppIcons.MenuBook, AppIcons.MenuBookOutlined, AppPageThemeKey.QURAN)
}

enum class DrawerOverlay {
    NONE,
    SETTINGS,
    COLOR_STUDIO,
    LEADERBOARD,
    SOUNDS,
    TIMER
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FajrAlarmRoot(mainViewModel: FajrMainViewModel) {
    // Keep the real Activity context for CredentialManager, Window, Services, Sensors & Intents
    val activityContext = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(activityContext) {
        lazy(LazyThreadSafetyMode.NONE) { CredentialManager.create(activityContext) }
    }

    val state by mainViewModel.uiState.collectAsStateWithLifecycle()
    val quranReader by mainViewModel.quranReaderState.collectAsStateWithLifecycle()
    val statusMessage by mainViewModel.statusMessage.collectAsStateWithLifecycle()
    val activeRinging by AlarmRingingService.activeState.collectAsStateWithLifecycle()

    LaunchedEffect(activeRinging) {
        if (activeRinging != null) {
            AlarmRingingService.bringAlarmToFront(activityContext)
        }
    }

    // Keep Android Home Screen Widget fresh only once real preferences are loaded
    LaunchedEffect(state.prefsLoaded, state.dawnTimes, state.nextAlarmMillis, state.prefs.cityName) {
        if (!state.prefsLoaded) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            FajrWidgetProvider.updateCacheAndRefresh(
                context = activityContext,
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
            val window = activityContext.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    // Live 10-language + automatic RTL localization wrapper that keeps the real Activity as baseContext
    val languagePref = state.prefs.language
    val resolvedLocale = remember(languagePref) { languagePref.resolveLocale() }
    val localizedConfig = remember(activityContext, resolvedLocale) {
        Configuration(activityContext.resources.configuration).apply {
            setLocale(resolvedLocale)
            setLayoutDirection(resolvedLocale)
        }
    }
    val localizedContext = remember(activityContext, localizedConfig) {
        LocalizedActivityContextWrapper(activityContext, localizedConfig)
    }
    val isRtl = languagePref.isRtlEffective()
    val isArabic = languagePref.isArabicEffective()
    val usesArabicFont = languagePref.usesArabicScriptFont()
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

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
                PermissionHelper.checkStatus(activityContext)
            }
        }
    }
    LaunchedEffect(activityContext) {
        reliability = withContext(Dispatchers.Default) {
            PermissionHelper.checkStatus(activityContext)
        }
    }
    var todayDateKey by remember { mutableStateOf(PrayerDayLog.dateKeyFor()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, activityContext) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshReliabilityAsync()
                val latestKey = PrayerDayLog.dateKeyFor()
                if (latestKey != todayDateKey) {
                    todayDateKey = latestKey
                }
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
                activityContext.contentResolver.takePersistableUriPermission(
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
                RingtoneManager.getRingtone(activityContext, pickedUri)?.getTitle(activityContext) ?: "System Ringtone"
            } catch (_: Exception) { "System Ringtone" }
            mainViewModel.addDevicePickedSound(pickedUri, title)
        }
    }

    var currentDestination by remember { mutableStateOf(AppDestination.ALARMS) }
    var activeOverlay by remember { mutableStateOf(DrawerOverlay.NONE) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val alarmsListState = rememberLazyListState()
    val trackerListState = rememberLazyListState()
    val quranListState = rememberLazyListState()

    var showEditorSheet by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmItem?>(null) }
    var showReliabilitySheet by remember { mutableStateOf(false) }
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
        val cm = try {
            credentialManager.value
        } catch (e: Exception) {
            mainViewModel.showMessage(e.localizedMessage ?: "Google Sign-In unavailable on this device")
            return
        }
        onGoogleSignInClicked(
            context = activityContext,
            credentialManager = cm,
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

    // Back handling hierarchy: Full Quran Player -> Mission preview -> Open drawer -> Sound picker -> Overlay -> Non-home tab
    if (quranReader.isFullPlayerExpanded) {
        BackHandler { mainViewModel.setFullPlayerExpanded(false) }
    } else if (previewMissions != null) {
        BackHandler { previewMissions = null }
    } else if (drawerState.isOpen) {
        BackHandler { scope.launch { drawerState.close() } }
    } else if (isSoundPickerMode && activeOverlay == DrawerOverlay.SOUNDS) {
        BackHandler {
            isSoundPickerMode = false
            activeOverlay = DrawerOverlay.NONE
            showEditorSheet = true
        }
    } else if (activeOverlay != DrawerOverlay.NONE) {
        BackHandler {
            mainViewModel.stopSoundPreviewOnly()
            activeOverlay = DrawerOverlay.NONE
        }
    } else if (currentDestination != AppDestination.ALARMS) {
        BackHandler { currentDestination = AppDestination.ALARMS }
    }

    val activeThemePage: AppPageThemeKey? = if (activeOverlay == DrawerOverlay.NONE) {
        currentDestination.pageThemeKey
    } else {
        null
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig,
        LocalResources provides localizedContext.resources,
        LocalLayoutDirection provides layoutDirection
    ) {
        FajrAlarmTheme(
            darkTheme = darkTheme,
            isArabic = usesArabicFont,
            customTheme = state.prefs.customTheme,
            activePage = activeThemePage
        ) {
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
            } else {
                when (activeOverlay) {
                    DrawerOverlay.SETTINGS -> {
                        InsightsSettingsScreen(
                            state = state,
                            reliability = reliability,
                            isSignedIn = isSignedIn,
                            userEmail = userEmail,
                            isArabic = isArabic,
                            onBack = { activeOverlay = DrawerOverlay.NONE },
                            onSignInClick = { triggerGoogleSignIn() },
                            onSignOutClick = {
                                mainViewModel.onSignedOut()
                                val cm = try { credentialManager.value } catch (_: Exception) { null }
                                if (cm != null) {
                                    signOutGoogle(cm, scope) {
                                        isSignedIn = false
                                        userEmail = null
                                        currentUserId = null
                                        mainViewModel.showMessage(if (isArabic) "تم تسجيل الخروج" else "Signed out")
                                    }
                                } else {
                                    Firebase.auth.signOut()
                                    isSignedIn = false
                                    userEmail = null
                                    currentUserId = null
                                    mainViewModel.showMessage(if (isArabic) "تم تسجيل الخروج" else "Signed out")
                                }
                            },
                            onSetTheme = mainViewModel::setThemeMode,
                            onOpenColorStudio = { activeOverlay = DrawerOverlay.COLOR_STUDIO },
                            onSetLanguage = mainViewModel::setLanguage,
                            onSetAutoMarkFajr = mainViewModel::setAutoMarkFajrOnWake,
                            onOpenTracker = {
                                activeOverlay = DrawerOverlay.NONE
                                currentDestination = AppDestination.TRACKER
                            },
                            onSelectCity = mainViewModel::selectCityPreset,
                            onSelectMethod = mainViewModel::selectCalcMethod,
                            onDetectLocation = {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            },
                            onSetExtraLoudBoost = mainViewModel::setExtraLoudBoost,
                            onSetSpokenGreeting = mainViewModel::setSpokenGreeting,
                            onToggleLeaderboardOptIn = mainViewModel::setLeaderboardOptIn,
                            onOpenLeaderboard = {
                                activeOverlay = DrawerOverlay.LEADERBOARD
                                if (isSignedIn) mainViewModel.startLeaderboardObservation()
                            },
                            onReopenOnboarding = {
                                activeOverlay = DrawerOverlay.NONE
                                mainViewModel.reopenOnboarding()
                            },
                            onAddPhrase = mainViewModel::addPhrase,
                            onDeletePhrase = mainViewModel::deletePhrase,
                            onOpenReliability = { showReliabilitySheet = true }
                        )
                    }

                    DrawerOverlay.COLOR_STUDIO -> {
                        ThemeColorStudioScreen(
                            themeMode = state.prefs.themeMode,
                            customTheme = state.prefs.customTheme,
                            isDarkTheme = darkTheme,
                            isArabic = isArabic,
                            onBack = { activeOverlay = DrawerOverlay.NONE },
                            onSetThemeMode = mainViewModel::setThemeMode,
                            onSelectPreset = mainViewModel::setThemePreset,
                            onSetCustomGlobalColors = mainViewModel::setCustomGlobalColors,
                            onSetPageAccentColor = mainViewModel::setPageAccentColor,
                            onResetTheme = mainViewModel::resetCustomTheme
                        )
                    }

                    DrawerOverlay.LEADERBOARD -> {
                        LeaderboardOverlayHost(
                            mainViewModel = mainViewModel,
                            prefs = state.prefs,
                            isSignedIn = isSignedIn,
                            currentUserId = currentUserId,
                            isArabic = isArabic,
                            snackbarHostState = snackbarHostState,
                            onBack = { activeOverlay = DrawerOverlay.NONE },
                            onSignInClick = { triggerGoogleSignIn() }
                        )
                    }

                    DrawerOverlay.SOUNDS -> {
                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            topBar = {
                                TopAppBar(
                                    title = {
                                        Text(
                                            text = stringResource(R.string.drawer_sounds),
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    navigationIcon = {
                                        IconButton(
                                            onClick = {
                                                mainViewModel.stopPreview()
                                                if (isSoundPickerMode) {
                                                    isSoundPickerMode = false
                                                    activeOverlay = DrawerOverlay.NONE
                                                    showEditorSheet = true
                                                } else {
                                                    activeOverlay = DrawerOverlay.NONE
                                                }
                                            },
                                            modifier = Modifier.testTag("sounds_back_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = stringResource(R.string.onboarding_back_btn)
                                            )
                                        }
                                    }
                                )
                            }
                        ) { innerPadding ->
                            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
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
                                            activeOverlay = DrawerOverlay.NONE
                                            showEditorSheet = true
                                        } else {
                                            mainViewModel.showMessage("Selected \"${cached.title}\"")
                                        }
                                    },
                                    onCancelPicker = {
                                        isSoundPickerMode = false
                                        activeOverlay = DrawerOverlay.NONE
                                        showEditorSheet = true
                                    }
                                )
                            }
                        }
                    }

                    DrawerOverlay.TIMER -> {
                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            topBar = {
                                TopAppBar(
                                    title = {
                                        Text(
                                            text = stringResource(R.string.drawer_timer_sleep),
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    navigationIcon = {
                                        IconButton(
                                            onClick = { activeOverlay = DrawerOverlay.NONE },
                                            modifier = Modifier.testTag("timer_back_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = stringResource(R.string.onboarding_back_btn)
                                            )
                                        }
                                    }
                                )
                            }
                        ) { innerPadding ->
                            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                TimerTabHost(
                                    mainViewModel = mainViewModel,
                                    isArabic = isArabic
                                )
                            }
                        }
                    }

                    DrawerOverlay.NONE -> {
                        ModalNavigationDrawer(
                            drawerState = drawerState,
                            drawerContent = {
                                FajrDrawerSheet(
                                    cityName = state.prefs.cityName,
                                    fajrStreak = state.prefs.currentStreak,
                                    todayPrayersDone = state.prayerLogFor(todayDateKey).prayedCount,
                                    isSignedIn = isSignedIn,
                                    onOpenSettings = {
                                        scope.launch { drawerState.close() }
                                        activeOverlay = DrawerOverlay.SETTINGS
                                    },
                                    onOpenColorStudio = {
                                        scope.launch { drawerState.close() }
                                        activeOverlay = DrawerOverlay.COLOR_STUDIO
                                    },
                                    onOpenLeaderboard = {
                                        scope.launch { drawerState.close() }
                                        activeOverlay = DrawerOverlay.LEADERBOARD
                                        if (isSignedIn) mainViewModel.startLeaderboardObservation()
                                    },
                                    onOpenSounds = {
                                        scope.launch { drawerState.close() }
                                        isSoundPickerMode = false
                                        activeOverlay = DrawerOverlay.SOUNDS
                                    },
                                    onOpenTimer = {
                                        scope.launch { drawerState.close() }
                                        activeOverlay = DrawerOverlay.TIMER
                                    },
                                    onOpenReliability = {
                                        scope.launch { drawerState.close() }
                                        showReliabilitySheet = true
                                    }
                                )
                            }
                        ) {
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
                                                        mainViewModel.stopSoundPreviewOnly()
                                                        currentDestination = dest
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
                                        topBar = {
                                            TopAppBar(
                                                navigationIcon = {
                                                    IconButton(
                                                        onClick = { scope.launch { drawerState.open() } },
                                                        modifier = Modifier.testTag("drawer_menu_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Menu,
                                                            contentDescription = stringResource(R.string.drawer_menu_desc)
                                                        )
                                                    }
                                                },
                                                title = {
                                                    Column {
                                                        Text(
                                                            text = if (currentDestination == AppDestination.ALARMS) {
                                                                stringResource(R.string.app_name)
                                                            } else {
                                                                stringResource(currentDestination.labelRes)
                                                            },
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = state.prefs.cityName,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                },
                                                actions = {
                                                    IconButton(
                                                        onClick = { activeOverlay = DrawerOverlay.COLOR_STUDIO },
                                                        modifier = Modifier.testTag("topbar_color_studio_btn")
                                                    ) {
                                                        Icon(
                                                            imageVector = AppIcons.Palette,
                                                            contentDescription = stringResource(R.string.drawer_color_studio),
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            mainViewModel.setThemeMode(
                                                                if (darkTheme) ThemeModePref.LIGHT else ThemeModePref.DARK
                                                            )
                                                        },
                                                        modifier = Modifier.testTag("topbar_theme_toggle_btn")
                                                    ) {
                                                        Icon(
                                                            imageVector = if (darkTheme) AppIcons.LightMode else AppIcons.DarkMode,
                                                            contentDescription = stringResource(R.string.toggle_theme_desc)
                                                        )
                                                    }
                                                }
                                            )
                                        },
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
                                                                mainViewModel.stopSoundPreviewOnly()
                                                                currentDestination = dest
                                                            },
                                                            icon = {
                                                                Icon(
                                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                                    contentDescription = stringResource(dest.labelRes)
                                                                )
                                                            },
                                                            label = {
                                                                Text(
                                                                    text = stringResource(dest.labelRes),
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            },
                                                            modifier = Modifier.testTag("nav_bar_${dest.name.lowercase()}")
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    ) { innerPadding ->
                                        val hasGlobalQuranAudio = currentDestination != AppDestination.QURAN &&
                                            (quranReader.playingSurahNumber != null || quranReader.playingRadioId != null) &&
                                            (quranReader.isAudioPlaying || quranReader.isAudioPaused || quranReader.isAudioLoading)

                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(innerPadding)
                                        ) {
                                            AnimatedContent(
                                                targetState = currentDestination,
                                                transitionSpec = {
                                                    val forward = targetState.ordinal > initialState.ordinal
                                                    val dir = if (forward) 1 else -1
                                                    (fadeIn(tween(170, easing = FastOutSlowInEasing)) +
                                                        slideInHorizontally(tween(170, easing = FastOutSlowInEasing)) { (it * 0.08f * dir).toInt() }) togetherWith
                                                        (fadeOut(tween(115, easing = FastOutSlowInEasing)) +
                                                            slideOutHorizontally(tween(115, easing = FastOutSlowInEasing)) { (-it * 0.05f * dir).toInt() })
                                                },
                                                label = "main_tab_transition"
                                            ) { dest ->
                                                when (dest) {
                                                    AppDestination.ALARMS -> {
                                                        AlarmsTabHost(
                                                            mainViewModel = mainViewModel,
                                                            state = state,
                                                            todayDateKey = todayDateKey,
                                                            reliability = reliability,
                                                            isDarkTheme = darkTheme,
                                                            isArabic = isArabic,
                                                            listState = alarmsListState,
                                                            onToggleTheme = {
                                                                mainViewModel.setThemeMode(
                                                                    if (darkTheme) ThemeModePref.LIGHT else ThemeModePref.DARK
                                                                )
                                                            },
                                                            onOpenTracker = { currentDestination = AppDestination.TRACKER },
                                                            onEditAlarm = { alarm -> openEditorFor(alarm) },
                                                            onCreateCustomAlarm = { openEditorFor(null) },
                                                            onOpenReliability = { showReliabilitySheet = true },
                                                            onOpenQuran = { currentDestination = AppDestination.QURAN },
                                                            onOpenLeaderboard = {
                                                                activeOverlay = DrawerOverlay.LEADERBOARD
                                                            }
                                                        )
                                                    }

                                                    AppDestination.TRACKER -> {
                                                        PrayerTrackerScreen(
                                                            state = state,
                                                            todayDateKey = todayDateKey,
                                                            locale = resolvedLocale,
                                                            listState = trackerListState,
                                                            onSetPrayerStatus = mainViewModel::setPrayerStatus,
                                                            onToggleSunnah = mainViewModel::toggleSunnah,
                                                            onUpdateQuranWird = mainViewModel::updateQuranWird,
                                                            onOpenLeaderboard = {
                                                                activeOverlay = DrawerOverlay.LEADERBOARD
                                                            }
                                                        )
                                                    }

                                                    AppDestination.QIBLA -> {
                                                        QiblaTabHost(
                                                            sensorContext = activityContext,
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

                                                    AppDestination.QURAN -> {
                                                        QuranTabHost(
                                                            mainViewModel = mainViewModel,
                                                            quranReader = quranReader,
                                                            listState = quranListState,
                                                            isArabic = isArabic
                                                        )
                                                    }
                                                }
                                            }

                                            // Persistent Floating Quran Mini-Player across Alarms / Tracker / Qibla tabs!
                                            androidx.compose.animation.AnimatedVisibility(
                                                visible = hasGlobalQuranAudio,
                                                enter = slideInVertically(tween(200)) { it } + fadeIn(tween(160)),
                                                exit = slideOutVertically(tween(160)) { it } + fadeOut(tween(120)),
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                            ) {
                                                FloatingQuranMiniPlayer(
                                                    quranReader = quranReader,
                                                    isArabic = isArabic,
                                                    onExpandFullPlayer = { mainViewModel.setFullPlayerExpanded(true) },
                                                    onTogglePlayPause = {
                                                        val sNum = quranReader.playingSurahNumber
                                                        val radio = quranReader.activeRadio
                                                        when {
                                                            sNum != null -> mainViewModel.toggleFullSurahPlayback(sNum)
                                                            radio != null -> mainViewModel.playLiveRadio(radio)
                                                        }
                                                    },
                                                    onStop = mainViewModel::stopQuranAudio
                                                )
                                            }
                                        }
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
                            activeOverlay = DrawerOverlay.SOUNDS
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

                if (state.prefsLoaded && !state.prefs.onboardingCompleted) {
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
                // Edge-to-Edge Immersive Full-Screen Quran Player Overlay with Spring Slide Animation!
                AnimatedVisibility(
                    visible = quranReader.isFullPlayerExpanded,
                    enter = slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { it } + fadeIn(tween(180)),
                    exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(150))
                ) {
                    QuranFullScreenPlayer(
                        quranReader = quranReader,
                        audioProgressFlow = mainViewModel.quranAudioProgress,
                        isArabic = isArabic,
                        onCollapse = { mainViewModel.setFullPlayerExpanded(false) },
                        onTogglePlayPause = mainViewModel::toggleFullSurahPlayback,
                        onSeekTo = mainViewModel::seekQuranAudio,
                        onSeekRelative = mainViewModel::seekQuranRelative,
                        onNextSurah = mainViewModel::playNextSurahInQueue,
                        onPreviousSurah = mainViewModel::playPreviousSurahInQueue,
                        onCycleSpeed = mainViewModel::cyclePlaybackSpeed,
                        onToggleShuffle = mainViewModel::toggleShuffleMode,
                        onToggleRepeat = mainViewModel::toggleRepeatCurrentSurah,
                        onCycleTheme = mainViewModel::cyclePlayerTheme,
                        onSetSleepTimer = mainViewModel::setQuranSleepTimerMinutes,
                        onDownloadSurah = mainViewModel::downloadSurahAudio,
                        onSelectSurahFromQueue = { num -> mainViewModel.playFullSurahAudio(num) },
                        onSelectReciter = mainViewModel::selectQuranReciter,
                        onOpenFullMushaf = { num ->
                            currentDestination = AppDestination.QURAN
                            activeOverlay = DrawerOverlay.NONE
                            mainViewModel.openSurah(num)
                        },
                        onLoadTafsir = mainViewModel::loadTafsirForSurah,
                        onShowMessage = mainViewModel::showMessage
                    )
                }
            }
        }
    }
}

@Composable
private fun FajrDrawerSheet(
    cityName: String,
    fajrStreak: Int,
    todayPrayersDone: Int,
    isSignedIn: Boolean,
    onOpenSettings: () -> Unit,
    onOpenColorStudio: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenSounds: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenReliability: () -> Unit
) {
    val hero = LocalHeroPalette.current
    ModalDrawerSheet(
        modifier = Modifier.width(304.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            // Islamic Hero Header inside Drawer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(hero.start, hero.mid, hero.end)))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = cityName,
                        style = MaterialTheme.typography.bodySmall,
                        color = hero.accent
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    AppIcons.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = hero.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$fajrStreak ${stringResource(R.string.insights_days_suffix)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "$todayPrayersDone / 5",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.drawer_section_appearance),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.settings_title)) },
                icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                selected = false,
                onClick = onOpenSettings,
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_item_settings")
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.drawer_color_studio)) },
                icon = { Icon(AppIcons.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                selected = false,
                onClick = onOpenColorStudio,
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_item_color_studio")
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))

            Text(
                text = stringResource(R.string.drawer_section_tools),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.drawer_leaderboard)) },
                icon = { Icon(AppIcons.EmojiEvents, contentDescription = null) },
                selected = false,
                onClick = onOpenLeaderboard,
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_item_leaderboard")
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.drawer_sounds)) },
                icon = { Icon(AppIcons.MusicNote, contentDescription = null) },
                selected = false,
                onClick = onOpenSounds,
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_item_sounds")
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.drawer_timer_sleep)) },
                icon = { Icon(AppIcons.Timer, contentDescription = null) },
                selected = false,
                onClick = onOpenTimer,
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_item_timer")
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.drawer_reliability)) },
                icon = { Icon(AppIcons.Shield, contentDescription = null) },
                selected = false,
                onClick = onOpenReliability,
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_item_reliability")
            )

            Spacer(Modifier.height(12.dp))
            Text(
                text = if (isSignedIn) stringResource(R.string.signed_in_as) else stringResource(R.string.guest_mode_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 22.dp)
            )
        }
    }
}

@Composable
private fun LeaderboardOverlayHost(
    mainViewModel: FajrMainViewModel,
    prefs: com.example.data.UserPrefs,
    isSignedIn: Boolean,
    currentUserId: String?,
    isArabic: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSignInClick: () -> Unit
) {
    val leaderboardState by mainViewModel.leaderboardState.collectAsStateWithLifecycle()
    val circleLeaderboardState by mainViewModel.circleLeaderboardState.collectAsStateWithLifecycle()
    val isSyncingLeaderboard by mainViewModel.isSyncingLeaderboard.collectAsStateWithLifecycle()

    LaunchedEffect(isSignedIn) {
        if (isSignedIn) mainViewModel.startLeaderboardObservation()
    }
    DisposableEffect(Unit) {
        onDispose { mainViewModel.stopLeaderboardObservation() }
    }

    FajrLeaderboardScreen(
        prefs = prefs,
        globalState = leaderboardState,
        circleState = circleLeaderboardState,
        isSyncing = isSyncingLeaderboard,
        isSignedIn = isSignedIn,
        currentUserId = currentUserId,
        isArabic = isArabic,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onSignInClick = onSignInClick,
        onSyncNow = mainViewModel::syncLeaderboardNow,
        onRefresh = mainViewModel::refreshLeaderboard,
        onToggleOptIn = mainViewModel::setLeaderboardOptIn,
        onCreateCircle = mainViewModel::createFriendCircle,
        onJoinCircle = mainViewModel::joinFriendCircle,
        onLeaveCircle = mainViewModel::leaveFriendCircle,
        onShowMessage = mainViewModel::showMessage
    )
}

@Composable
private fun AlarmsTabHost(
    mainViewModel: FajrMainViewModel,
    state: com.example.ui.MainUiState,
    todayDateKey: String,
    reliability: ReliabilityStatus,
    isDarkTheme: Boolean,
    isArabic: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onToggleTheme: () -> Unit,
    onOpenTracker: () -> Unit,
    onEditAlarm: (AlarmItem) -> Unit,
    onCreateCustomAlarm: () -> Unit,
    onOpenReliability: () -> Unit,
    onOpenQuran: () -> Unit,
    onOpenLeaderboard: () -> Unit
) {
    val dailyVerse by mainViewModel.dailyVerseState.collectAsStateWithLifecycle()
    AlarmsScreen(
        state = state,
        todayDateKey = todayDateKey,
        dailyVerse = dailyVerse,
        reliability = reliability,
        isDarkTheme = isDarkTheme,
        isArabic = isArabic,
        listState = listState,
        onToggleTheme = onToggleTheme,
        onToggleVersePlay = mainViewModel::toggleDailyVersePlayback,
        onNextVerse = mainViewModel::nextDailyVerse,
        onCyclePrayerStatus = mainViewModel::cyclePrayerStatus,
        onOpenTracker = onOpenTracker,
        onToggleAlarm = mainViewModel::toggleAlarm,
        onEditAlarm = onEditAlarm,
        onCreateCustomAlarm = onCreateCustomAlarm,
        onQuickPreset = mainViewModel::createQuickPreset,
        onQuickNap = mainViewModel::createQuickNapAlarm,
        onRefreshPrayers = mainViewModel::refreshPrayerTimesFromApi,
        onOpenReliability = onOpenReliability,
        onOpenQuran = onOpenQuran,
        onOpenLeaderboard = onOpenLeaderboard
    )
}

@Composable
private fun QuranTabHost(
    mainViewModel: FajrMainViewModel,
    quranReader: com.example.ui.QuranReaderUiState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    isArabic: Boolean
) {
    val dailyVerse by mainViewModel.dailyVerseState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        mainViewModel.refreshCachedSurahsIndex()
    }
    QuranAdhkarScreen(
        dailyVerse = dailyVerse,
        quranReader = quranReader,
        audioProgressFlow = mainViewModel.quranAudioProgress,
        listState = listState,
        isArabic = isArabic,
        onToggleVersePlay = mainViewModel::toggleDailyVersePlayback,
        onNextVerse = mainViewModel::nextDailyVerse,
        onOpenSurah = mainViewModel::openSurah,
        onCloseSurah = mainViewModel::closeSurahReader,
        onLoadTafsir = mainViewModel::loadTafsirForSurah,
        onToggleFullSurahPlay = mainViewModel::toggleFullSurahPlayback,
        onPlaySurahWithReciter = mainViewModel::playSurahWithReciter,
        onPlayLiveRadio = mainViewModel::playLiveRadio,
        onPlaySingleAyah = mainViewModel::playSingleSurahAyah,
        onStopSurahAudio = mainViewModel::stopQuranAudio,
        onExpandFullPlayer = { mainViewModel.setFullPlayerExpanded(true) },
        onToggleFavoriteReciter = mainViewModel::toggleFavoriteReciter,
        onDownloadSurahAudio = mainViewModel::downloadSurahAudio,
        onToggleAutoNextSurah = mainViewModel::toggleAutoPlayNextSurah,
        onToggleMobileDataDownloads = mainViewModel::toggleDownloadOverMobileData,
        onToggleLowVisionMode = mainViewModel::toggleLowVisionMode,
        onCyclePlaybackSpeed = mainViewModel::cyclePlaybackSpeed,
        onCyclePlayerTheme = mainViewModel::cyclePlayerTheme,
        onShowMessage = mainViewModel::showMessage
    )
}

@Composable
private fun QiblaTabHost(
    sensorContext: android.content.Context,
    latitude: Double,
    longitude: Double,
    cityName: String,
    isArabic: Boolean,
    onDetectLocation: () -> Unit,
    onSelectCity: (CityPreset) -> Unit
) {
    val initialReading = remember(latitude, longitude) {
        QiblaCompassReading(
            azimuthDegrees = 0f,
            qiblaBearingDegrees = QiblaMath.calculateQiblaBearing(latitude, longitude),
            distanceKm = QiblaMath.distanceToKaabaKm(latitude, longitude)
        )
    }
    val compassFlow = remember(sensorContext, latitude, longitude) {
        observeQiblaCompass(sensorContext, latitude, longitude)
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
