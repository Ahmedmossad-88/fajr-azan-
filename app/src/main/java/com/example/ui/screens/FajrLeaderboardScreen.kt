package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LeaderboardEntry
import com.example.data.UserPrefs
import com.example.ui.LeaderboardUiState
import com.example.ui.theme.AppIcons
import com.example.ui.theme.IslamicHeroDeepEmerald
import com.example.ui.theme.IslamicHeroMidEmerald
import com.example.ui.theme.IslamicHeroNightTeal
import com.example.ui.theme.IslamicMakkahGold
import com.example.util.safeShareText

private enum class LeaderboardScope { GLOBAL, FRIENDS }
private enum class LeaderboardSort { PUNCTUALITY, STREAK, SPEED }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FajrLeaderboardScreen(
    prefs: UserPrefs,
    globalState: LeaderboardUiState,
    circleState: LeaderboardUiState,
    isSyncing: Boolean,
    isSignedIn: Boolean,
    currentUserId: String?,
    isArabic: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSignInClick: () -> Unit,
    onSyncNow: () -> Unit,
    onRefresh: () -> Unit,
    onToggleOptIn: (Boolean) -> Unit,
    onCreateCircle: () -> Unit,
    onJoinCircle: (String) -> Unit,
    onLeaveCircle: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var scopeTab by remember { mutableStateOf(LeaderboardScope.GLOBAL) }
    var sortMode by remember { mutableStateOf(LeaderboardSort.PUNCTUALITY) }
    var codeInput by remember { mutableStateOf("") }

    LaunchedEffect(isSignedIn) {
        if (isSignedIn) onRefresh()
    }

    val activeState = if (scopeTab == LeaderboardScope.GLOBAL) globalState else circleState

    val sortedEntries = remember(activeState, sortMode) {
        val raw = (activeState as? LeaderboardUiState.Success)?.entries.orEmpty()
        when (sortMode) {
            LeaderboardSort.PUNCTUALITY -> raw.sortedWith(
                compareByDescending<LeaderboardEntry> { it.punctualityScore }
                    .thenByDescending { it.currentStreak }
                    .thenBy { if (it.avgDismissSeconds > 0) it.avgDismissSeconds else Int.MAX_VALUE }
            )
            LeaderboardSort.STREAK -> raw.sortedWith(
                compareByDescending<LeaderboardEntry> { it.currentStreak }
                    .thenByDescending { it.bestStreak }
                    .thenByDescending { it.punctualityScore }
            )
            LeaderboardSort.SPEED -> raw.sortedWith(
                compareBy<LeaderboardEntry> { if (it.avgDismissSeconds > 0) it.avgDismissSeconds else Int.MAX_VALUE }
                    .thenByDescending { it.currentStreak }
            )
        }
    }

    val myRank = remember(sortedEntries, currentUserId) {
        if (currentUserId == null) null
        else sortedEntries.indexOfFirst { it.userId == currentUserId }.takeIf { it >= 0 }?.plus(1)
    }

    fun shareInvite() {
        val circleCode = prefs.friendCircleCode
        val shareBody = if (isArabic) {
            if (circleCode.isNotBlank()) {
                "نافسني على الاستيقاظ لصلاة الفجر في تطبيق منبه الفجر! سلسلتي الحالية: ${prefs.currentStreak} يوم (${prefs.punctualityScore} نقطة انضباط). رمز مجموعة الأصدقاء: $circleCode"
            } else {
                "سلسلتي الحالية في منبه الفجر: ${prefs.currentStreak} يوم (${prefs.punctualityScore} نقطة انضباط). انضم إليّ لنستيقظ للفجر في وقته!"
            }
        } else {
            if (circleCode.isNotBlank()) {
                "Compete with me on morning Fajr wake-up punctuality in Fajr Alarm! My streak: ${prefs.currentStreak} days (${prefs.punctualityScore} pts). Join my Friends Circle with code: $circleCode"
            } else {
                "My Fajr Alarm streak is ${prefs.currentStreak} days (${prefs.punctualityScore} punctuality pts). Join me to wake up on time for Fajr!"
            }
        }
        val shared = safeShareText(
            context = context,
            text = shareBody,
            chooserTitle = context.getString(R.string.leaderboard_share_title)
        )
        if (!shared) {
            onShowMessage(shareBody)
        }
    }

    fun copyCircleCode(code: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Fajr Circle Code", code))
        onShowMessage(
            if (isArabic) "تم نسخ رمز المجموعة: $code"
            else "Copied circle code: $code"
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.leaderboard_title),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("leaderboard_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.onboarding_back_btn)
                        )
                    }
                },
                actions = {
                    if (isSignedIn) {
                        IconButton(
                            onClick = onSyncNow,
                            enabled = !isSyncing,
                            modifier = Modifier.testTag("leaderboard_sync_now_btn")
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = AppIcons.CloudSync,
                                    contentDescription = stringResource(R.string.leaderboard_sync_now)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { shareInvite() },
                        modifier = Modifier.testTag("leaderboard_share_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.leaderboard_share_action)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Islamic Emerald & Gold Personal Punctuality Hero Banner
            item(key = "personal_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    IslamicHeroDeepEmerald,
                                    IslamicHeroMidEmerald,
                                    IslamicHeroNightTeal
                                )
                            )
                        )
                        .drawWithCache {
                            val halo = Offset(size.width * 0.88f, size.height * 0.2f)
                            val radius = size.minDimension * 0.48f
                            val haloBrush = Brush.radialGradient(
                                colors = listOf(IslamicMakkahGold.copy(alpha = 0.22f), Color.Transparent),
                                center = halo,
                                radius = radius * 1.4f
                            )
                            val ringStroke = Stroke(width = 1.dp.toPx())
                            val ringColor = IslamicMakkahGold.copy(alpha = 0.16f)
                            onDrawBehind {
                                drawCircle(
                                    brush = haloBrush,
                                    radius = radius * 1.4f,
                                    center = halo
                                )
                                drawCircle(
                                    color = ringColor,
                                    radius = radius,
                                    center = halo,
                                    style = ringStroke
                                )
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.leaderboard_your_standing),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFFFE4A8)
                                )
                                Text(
                                    text = if (myRank != null) "#$myRank" else "—",
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            if (isSignedIn) {
                                Surface(
                                    onClick = onSyncNow,
                                    shape = RoundedCornerShape(14.dp),
                                    color = IslamicMakkahGold,
                                    modifier = Modifier.testTag("leaderboard_hero_sync_btn")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .height(48.dp)
                                            .padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            AppIcons.CloudSync,
                                            contentDescription = null,
                                            tint = Color(0xFF0A241E),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.leaderboard_sync_now),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0A241E)
                                        )
                                    }
                                }
                            }
                        }

                        // 3-stat punctuality bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroStatPill(
                                label = stringResource(R.string.leaderboard_punctuality_label),
                                value = "${prefs.punctualityScore}",
                                modifier = Modifier.weight(1f)
                            )
                            HeroStatPill(
                                label = stringResource(R.string.insights_streak_label),
                                value = "${prefs.currentStreak}d",
                                modifier = Modifier.weight(1f)
                            )
                            HeroStatPill(
                                label = stringResource(R.string.insights_avg_dismiss),
                                value = if (prefs.avgDismissSeconds > 0) "${prefs.avgDismissSeconds}s" else "—",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Opt-in visibility toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.leaderboard_opt_in_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Switch(
                                checked = prefs.leaderboardOptIn,
                                onCheckedChange = onToggleOptIn,
                                modifier = Modifier.testTag("leaderboard_screen_opt_in_switch")
                            )
                        }
                    }
                }
            }

            // Scope Switcher: Global vs Friends Circle
            item(key = "scope_tabs") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ScopeTabButton(
                        selected = scopeTab == LeaderboardScope.GLOBAL,
                        icon = AppIcons.Public,
                        label = stringResource(R.string.leaderboard_scope_global),
                        onClick = { scopeTab = LeaderboardScope.GLOBAL },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("leaderboard_tab_global")
                    )
                    ScopeTabButton(
                        selected = scopeTab == LeaderboardScope.FRIENDS,
                        icon = AppIcons.Groups,
                        label = if (prefs.friendCircleCode.isNotBlank()) {
                            "${stringResource(R.string.leaderboard_scope_friends)} (${prefs.friendCircleCode})"
                        } else {
                            stringResource(R.string.leaderboard_scope_friends)
                        },
                        onClick = { scopeTab = LeaderboardScope.FRIENDS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("leaderboard_tab_friends")
                    )
                }
            }

            // Friends Circle Manager Card (always visible in Friends tab, compact invite option)
            if (scopeTab == LeaderboardScope.FRIENDS) {
                item(key = "friends_circle_card") {
                    FriendsCircleCard(
                        activeCode = prefs.friendCircleCode,
                        codeInput = codeInput,
                        onCodeInputChange = { codeInput = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(6) },
                        onCreateCircle = onCreateCircle,
                        onJoinCircle = {
                            onJoinCircle(codeInput)
                            codeInput = ""
                        },
                        onCopyCode = { copyCircleCode(prefs.friendCircleCode) },
                        onShareCode = { shareInvite() },
                        onLeaveCircle = onLeaveCircle
                    )
                }
            }

            // Sort Filter Row
            item(key = "sort_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = sortMode == LeaderboardSort.PUNCTUALITY,
                        onClick = { sortMode = LeaderboardSort.PUNCTUALITY },
                        leadingIcon = { Icon(AppIcons.Bolt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(stringResource(R.string.leaderboard_sort_punctuality)) },
                        modifier = Modifier.testTag("leaderboard_sort_punctuality")
                    )
                    FilterChip(
                        selected = sortMode == LeaderboardSort.STREAK,
                        onClick = { sortMode = LeaderboardSort.STREAK },
                        leadingIcon = { Icon(AppIcons.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(stringResource(R.string.leaderboard_sort_streak)) },
                        modifier = Modifier.testTag("leaderboard_sort_streak")
                    )
                    FilterChip(
                        selected = sortMode == LeaderboardSort.SPEED,
                        onClick = { sortMode = LeaderboardSort.SPEED },
                        leadingIcon = { Icon(AppIcons.Speed, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(stringResource(R.string.leaderboard_sort_speed)) },
                        modifier = Modifier.testTag("leaderboard_sort_speed")
                    )
                }
            }

            // Auth Gate or Live Firestore Leaderboard Content
            if (!isSignedIn) {
                item(key = "auth_gate") {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = IslamicMakkahGold.copy(alpha = 0.2f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        AppIcons.EmojiEvents,
                                        contentDescription = null,
                                        tint = IslamicMakkahGold,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.leaderboard_signin_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.leaderboard_signin_prompt),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onSignInClick,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("leaderboard_screen_signin_btn")
                            ) {
                                Icon(AppIcons.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.action_sign_in_google))
                            }
                        }
                    }
                }
            } else {
                when (activeState) {
                    is LeaderboardUiState.Idle,
                    is LeaderboardUiState.Loading -> {
                        item(key = "loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    is LeaderboardUiState.Error -> {
                        item(key = "error") {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = activeState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Button(
                                        onClick = onRefresh,
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(stringResource(R.string.action_retry))
                                    }
                                }
                            }
                        }
                    }

                    is LeaderboardUiState.Success -> {
                        if (sortedEntries.isEmpty()) {
                            item(key = "empty") {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            AppIcons.EmojiEvents,
                                            contentDescription = null,
                                            tint = IslamicMakkahGold,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Text(
                                            text = if (scopeTab == LeaderboardScope.FRIENDS) {
                                                stringResource(R.string.leaderboard_friends_empty)
                                            } else {
                                                stringResource(R.string.leaderboard_empty)
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Button(
                                            onClick = onSyncNow,
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text(stringResource(R.string.leaderboard_sync_now))
                                        }
                                    }
                                }
                            }
                        } else {
                            // Visual Top-3 Podium
                            item(key = "podium") {
                                TopThreePodium(
                                    entries = sortedEntries.take(3),
                                    currentUserId = currentUserId
                                )
                            }

                            // Full Ranked List
                            itemsIndexed(
                                items = sortedEntries,
                                key = { _, item -> item.userId }
                            ) { idx, entry ->
                                LeaderboardRowCard(
                                    rank = idx + 1,
                                    entry = entry,
                                    isCurrentUser = entry.userId == currentUserId
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.13f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ScopeTabButton(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FriendsCircleCard(
    activeCode: String,
    codeInput: String,
    onCodeInputChange: (String) -> Unit,
    onCreateCircle: () -> Unit,
    onJoinCircle: () -> Unit,
    onCopyCode: () -> Unit,
    onShareCode: () -> Unit,
    onLeaveCircle: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, IslamicMakkahGold.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(AppIcons.GroupAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.leaderboard_circle_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.leaderboard_circle_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (activeCode.length == 6) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.leaderboard_circle_active_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = activeCode,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("leaderboard_active_circle_code")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = onCopyCode,
                                modifier = Modifier.testTag("leaderboard_copy_circle_btn")
                            ) {
                                Icon(
                                    AppIcons.ContentCopy,
                                    contentDescription = stringResource(R.string.leaderboard_copy_code),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            IconButton(
                                onClick = onShareCode,
                                modifier = Modifier.testTag("leaderboard_share_circle_btn")
                            ) {
                                Icon(
                                    Icons.Filled.Share,
                                    contentDescription = stringResource(R.string.leaderboard_share_action),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onLeaveCircle,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("leaderboard_leave_circle_btn")
                    ) {
                        Text(stringResource(R.string.leaderboard_circle_leave))
                    }
                }
            } else {
                Button(
                    onClick = onCreateCircle,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("leaderboard_create_circle_btn")
                ) {
                    Icon(AppIcons.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.leaderboard_circle_create))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = onCodeInputChange,
                        placeholder = { Text(stringResource(R.string.leaderboard_circle_code_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("leaderboard_circle_input")
                    )
                    OutlinedButton(
                        onClick = onJoinCircle,
                        enabled = codeInput.length == 6,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("leaderboard_join_circle_btn")
                    ) {
                        Text(stringResource(R.string.leaderboard_circle_join))
                    }
                }
            }
        }
    }
}

@Composable
private fun TopThreePodium(
    entries: List<LeaderboardEntry>,
    currentUserId: String?
) {
    val first = entries.getOrNull(0) ?: return
    val second = entries.getOrNull(1)
    val third = entries.getOrNull(2)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            PodiumSlot(
                rank = 2,
                entry = second,
                isCurrentUser = second?.userId == currentUserId,
                accentColor = Color(0xFF9EA7B3),
                podiumHeight = 68,
                modifier = Modifier.weight(1f)
            )
            PodiumSlot(
                rank = 1,
                entry = first,
                isCurrentUser = first.userId == currentUserId,
                accentColor = IslamicMakkahGold,
                podiumHeight = 92,
                modifier = Modifier.weight(1.12f)
            )
            PodiumSlot(
                rank = 3,
                entry = third,
                isCurrentUser = third?.userId == currentUserId,
                accentColor = Color(0xFFB87333),
                podiumHeight = 56,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PodiumSlot(
    rank: Int,
    entry: LeaderboardEntry?,
    isCurrentUser: Boolean,
    accentColor: Color,
    podiumHeight: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (entry != null) {
            Surface(
                shape = CircleShape,
                color = accentColor,
                modifier = Modifier.size(if (rank == 1) 42.dp else 34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            Text(
                text = entry.displayName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isCurrentUser || rank == 1) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Surface(
                shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 8.dp, bottomEnd = 8.dp),
                color = accentColor.copy(alpha = if (rank == 1) 0.24f else 0.14f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(podiumHeight.dp)
            ) {
                Column(
                    modifier = Modifier.padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${entry.punctualityScore} pts",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = "${entry.currentStreak}d • ${if (entry.avgDismissSeconds > 0) "${entry.avgDismissSeconds}s" else "—"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        } else {
            Spacer(Modifier.height((podiumHeight + 48).dp))
        }
    }
}

@Composable
fun LeaderboardRowCard(
    rank: Int,
    entry: LeaderboardEntry,
    isCurrentUser: Boolean
) {
    val badgeColor = when (rank) {
        1 -> Color(0xFFD99B26)
        2 -> Color(0xFF9EA7B3)
        3 -> Color(0xFFB87333)
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val badgeTextColor = if (rank <= 3) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentUser) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = if (isCurrentUser) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = badgeColor,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = badgeTextColor
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isCurrentUser) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = stringResource(R.string.leaderboard_you_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                val subtitleParts = buildList {
                    if (entry.cityName.isNotBlank()) add(entry.cityName)
                    if (entry.avgDismissSeconds > 0) add("⚡ ${entry.avgDismissSeconds}s")
                    if (entry.lastWakeTimeLabel.isNotBlank()) add(entry.lastWakeTimeLabel)
                }
                if (subtitleParts.isNotEmpty()) {
                    Text(
                        text = subtitleParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            AppIcons.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${entry.currentStreak}d",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Text(
                    text = "${entry.punctualityScore} pts",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
