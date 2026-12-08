package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.LocalGuildStore
import com.example.data.local.SessionPolicyTracker
import com.example.data.local.SessionPreferences
import com.example.data.local.SessionState
import com.example.data.local.isOwnerMobileNumber
import com.example.data.model.Tournament
import com.example.ui.AdminSubTab
import com.example.ui.AppTab
import com.example.ui.GuildViewModel
import com.example.ui.RankingsSubTab
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateLobbyBottomSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RankingsScreen
import com.example.ui.screens.RegistrationBottomSheet
import com.example.ui.screens.RoomAlertsBottomSheet
import com.example.ui.screens.TournamentLobbySheet
import com.example.ui.screens.TournamentsScreen
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.util.RoomNotificationHelper
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var openAlertsFromIntent = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }.onFailure { err ->
            Log.w("MainActivity", "Optional FirebaseApp init skipped: ${err.message}")
        }
        RoomNotificationHelper.ensureChannel(this)
        openAlertsFromIntent.value =
            intent?.getBooleanExtra(RoomNotificationHelper.EXTRA_OPEN_ALERTS, false) == true
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            MyApplicationTheme {
                GuildRoot(
                    openAlertsTrigger = openAlertsFromIntent.value,
                    onConsumeOpenAlertsTrigger = { openAlertsFromIntent.value = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(RoomNotificationHelper.EXTRA_OPEN_ALERTS, false)) {
            openAlertsFromIntent.value = true
        }
    }
}

@Composable
private fun GuildRoot(
    openAlertsTrigger: Boolean,
    onConsumeOpenAlertsTrigger: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val rootScope = rememberCoroutineScope()
    val sessionPreferences = remember(appContext) { SessionPreferences(appContext) }
    val sessionState by sessionPreferences.sessionFlow.collectAsStateWithLifecycle(initialValue = SessionState())
    var isSessionGateReady by remember { mutableStateOf(SessionPolicyTracker.hasEvaluatedColdStart) }
    var hydratedSession by remember { mutableStateOf<SessionState?>(null) }

    LaunchedEffect(Unit) {
        val snapshot = runCatching { sessionPreferences.readSnapshot() }.getOrDefault(SessionState())
        hydratedSession = snapshot
        SessionPolicyTracker.hasEvaluatedColdStart = true
        isSessionGateReady = true
    }

    val activeSession = if (sessionState.isProfileComplete) {
        sessionState
    } else {
        hydratedSession ?: sessionState
    }

    if (!isSessionGateReady) {
        SessionRestoreSplashScreen()
        return
    }

    if (!activeSession.isProfileComplete) {
        AuthScreen(
            initialMobileNumber = activeSession.mobileNumber,
            initialPlayerName = activeSession.playerName,
            initialFreeFireUid = activeSession.freeFireUid,
            onOnboardingComplete = { mobile, name, uid ->
                val userId = "player_$mobile"
                val owner = isOwnerMobileNumber(mobile)
                val optimistic = activeSession.copy(
                    rememberMe = true,
                    hasSavedSession = true,
                    savedUserId = userId,
                    savedDisplayName = name,
                    mobileNumber = mobile,
                    playerName = name,
                    freeFireUid = uid,
                    isAdminMode = owner
                )
                hydratedSession = optimistic
                rootScope.launch {
                    sessionPreferences.savePlayerOnboardingSession(
                        mobileNumber = mobile,
                        playerName = name,
                        freeFireUid = uid,
                        isAdminMode = owner
                    )
                }
            }
        )
    } else {
        val userId = activeSession.savedUserId.ifBlank { "player_${activeSession.mobileNumber}" }
        val effectiveName = sessionState.playerName.ifBlank { activeSession.playerName }
        val effectiveMobile = sessionState.mobileNumber.ifBlank { activeSession.mobileNumber }
        val effectiveUid = sessionState.freeFireUid.ifBlank { activeSession.freeFireUid }
        val activeIsOwner = isOwnerMobileNumber(effectiveMobile)
        val effectiveAdminMode = activeIsOwner && activeSession.effectiveAdminMode

        key(userId) {
            val localStore = remember(appContext, userId) {
                LocalGuildStore(
                    context = appContext,
                    activeUserIdProvider = { userId },
                    adminModeFlow = sessionPreferences.sessionFlow.map { it.effectiveAdminMode }
                )
            }
            val viewModel: GuildViewModel = viewModel(
                key = userId,
                factory = viewModelFactory {
                    initializer {
                        GuildViewModel(
                            repository = localStore,
                            currentUserId = userId,
                            userEmail = null,
                            isEmailVerified = false,
                            displayName = effectiveName.ifBlank { "Guild Player" },
                            postSystemNotification = { alert ->
                                RoomNotificationHelper.postRoomAlertNotification(appContext, alert)
                            },
                            initialAdminMode = effectiveAdminMode
                        )
                    }
                }
            )

            MhLegacyGuildApp(
                viewModel = viewModel,
                openAlertsTrigger = openAlertsTrigger,
                onConsumeOpenAlertsTrigger = onConsumeOpenAlertsTrigger,
                playerName = effectiveName,
                mobileNumber = effectiveMobile,
                freeFireUid = effectiveUid,
                isOwner = activeIsOwner,
                isAdminMode = effectiveAdminMode,
                onSaveProfile = { newName, newUid, onDone, onError ->
                    rootScope.launch {
                        runCatching {
                            sessionPreferences.updatePlayerProfile(newName, newUid)
                        }.fold(
                            onSuccess = {
                                hydratedSession = activeSession.copy(
                                    playerName = newName,
                                    savedDisplayName = newName,
                                    freeFireUid = newUid
                                )
                                onDone()
                            },
                            onFailure = { err ->
                                onError(err.localizedMessage ?: "Failed to save profile")
                            }
                        )
                    }
                },
                onAdminModeChanged = { enabled ->
                    if (activeIsOwner) {
                        hydratedSession = activeSession.copy(isAdminMode = enabled)
                        rootScope.launch {
                            sessionPreferences.setAdminMode(enabled)
                        }
                    }
                },
                onSignOut = {
                    rootScope.launch {
                        sessionPreferences.clearSignedInSession()
                        hydratedSession = SessionState()
                    }
                }
            )
        }
    }
}

@Composable
private fun SessionRestoreSplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_guild_crest_1796702191949),
                contentDescription = "MH^LEGACY GUILD Crest",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Text(
                text = "MH^LEGACY GUILD",
                style = MaterialTheme.typography.titleLarge,
                color = GoldBright
            )
            CircularProgressIndicator(
                color = CrimsonAccent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MhLegacyGuildApp(
    viewModel: GuildViewModel,
    openAlertsTrigger: Boolean = false,
    onConsumeOpenAlertsTrigger: () -> Unit = {},
    playerName: String = "",
    mobileNumber: String = "",
    freeFireUid: String = "",
    isOwner: Boolean = isOwnerMobileNumber(mobileNumber),
    isAdminMode: Boolean = false,
    onSaveProfile: (String, String, () -> Unit, (String) -> Unit) -> Unit = { _, _, onDone, _ -> onDone() },
    onAdminModeChanged: (Boolean) -> Unit = {},
    onSignOut: (() -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val tournamentFilter by viewModel.tournamentFilter.collectAsStateWithLifecycle()
    val rankingsSubTab by viewModel.rankingsSubTab.collectAsStateWithLifecycle()
    val adminSubTab by viewModel.adminSubTab.collectAsStateWithLifecycle()
    val adminRegFilter by viewModel.adminRegFilter.collectAsStateWithLifecycle()
    val activeLobbyRoster by viewModel.activeLobbyRoster.collectAsStateWithLifecycle()
    val activeLobbyCredentials by viewModel.activeLobbyCredentials.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var registerTarget by remember { mutableStateOf<Tournament?>(null) }
    var lobbyTarget by remember { mutableStateOf<Tournament?>(null) }
    var adminRoomTournamentId by remember { mutableStateOf<String?>(null) }
    var showAlertsSheet by remember { mutableStateOf(false) }
    var showCreateLobbySheet by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(lobbyTarget?.id, selectedTab, adminSubTab, adminRoomTournamentId, uiState.isAdmin) {
        val targetId = when {
            lobbyTarget != null -> lobbyTarget?.id
            uiState.isAdmin && selectedTab == AppTab.ADMIN && adminSubTab == AdminSubTab.ROOMS -> adminRoomTournamentId
            else -> null
        }
        viewModel.setSelectedLobby(targetId)
    }

    LaunchedEffect(openAlertsTrigger) {
        if (openAlertsTrigger) {
            showAlertsSheet = true
            onConsumeOpenAlertsTrigger()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = selectedTab != AppTab.HOME) {
        viewModel.selectTab(AppTab.HOME)
    }

    val visibleTabs = remember(uiState.isAdmin) {
        if (uiState.isAdmin) AppTab.entries else AppTab.entries.filter { it != AppTab.ADMIN }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        val useNavigationRail = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = VoidBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = CarbonSurface,
                            titleContentColor = TextPrimary
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_guild_crest_1796702191949),
                                    contentDescription = "MH Legacy Crest",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Column {
                                    Text(
                                        text = "MH^LEGACY GUILD",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Free Entry • +25 Pts/Kill • Live Arena",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showAlertsSheet = true },
                                modifier = Modifier.testTag("top_bar_alerts_btn")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (uiState.unreadAlertsCount > 0) {
                                            Badge(
                                                containerColor = CrimsonPrimary,
                                                contentColor = TextPrimary
                                            ) {
                                                Text(uiState.unreadAlertsCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Notifications,
                                        contentDescription = "Room Alerts",
                                        tint = GoldBright
                                    )
                                }
                            }
                            Surface(
                                onClick = { viewModel.openProfile() },
                                color = if (isOwner && uiState.isAdmin) CrimsonContainer else GoldContainer,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isOwner && uiState.isAdmin) CrimsonPrimary.copy(alpha = 0.7f) else GoldPrimary.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.testTag("role_badge_pill")
                            ) {
                                val topRoleText = when {
                                    isOwner && uiState.isAdmin -> "OWNER • ADMIN"
                                    isOwner -> "OWNER • PLAYER"
                                    else -> "PLAYER"
                                }
                                Text(
                                    text = topRoleText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldBright,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = { showSignOutDialog = true },
                                modifier = Modifier.testTag("sign_out_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Log Out",
                                    tint = TextSecondary
                                )
                            }
                        }
                    )
                    HorizontalDivider(color = GunmetalBorder)
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    Column {
                        HorizontalDivider(color = GunmetalBorder)
                        NavigationBar(
                            containerColor = CarbonSurface,
                            tonalElevation = 0.dp
                        ) {
                            visibleTabs.forEach { tab ->
                                val selected = tab == selectedTab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        TabIconWithBadge(
                                            tab = tab,
                                            selected = selected,
                                            pendingCount = uiState.pendingApprovalsCount
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = GoldBright,
                                        selectedTextColor = GoldBright,
                                        indicatorColor = CrimsonContainer,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = CarbonSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.size(12.dp))
                        visibleTabs.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        pendingCount = uiState.pendingApprovalsCount
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = GoldBright,
                                    selectedTextColor = GoldBright,
                                    indicatorColor = CrimsonContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(1.dp)
                            .background(GunmetalBorder)
                    )
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)

                    Column(modifier = contentModifier) {
                        if (uiState.errorMessage != null) {
                            Surface(
                                color = CrimsonContainer,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CrimsonPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = uiState.errorMessage!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = viewModel::retrySync,
                                        modifier = Modifier.testTag("retry_sync_btn")
                                    ) {
                                        Text(
                                            text = "RETRY",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GoldBright
                                        )
                                    }
                                }
                            }
                        }

                        when (selectedTab) {
                            AppTab.HOME -> HomeScreen(
                                uiState = uiState,
                                onOpenTournaments = viewModel::openTournamentsWithFilter,
                                onRegisterClick = { registerTarget = it },
                                onOpenLobbyClick = { lobbyTarget = it },
                                onOpenLeaderboard = {
                                    viewModel.setRankingsSubTab(RankingsSubTab.LEADERBOARD)
                                    viewModel.selectTab(AppTab.RANKINGS)
                                },
                                onOpenMatchHistory = viewModel::openMatchHistory,
                                onOpenAlerts = { showAlertsSheet = true },
                                onOpenAdminPanel = viewModel::openAdminCreateLobby,
                                modifier = Modifier.weight(1f)
                            )
                            AppTab.TOURNAMENTS -> TournamentsScreen(
                                uiState = uiState,
                                selectedFilter = tournamentFilter,
                                onFilterSelected = viewModel::setTournamentFilter,
                                onRegisterClick = { registerTarget = it },
                                onLobbyClick = { lobbyTarget = it },
                                onCreateLobbyClick = {
                                    if (uiState.isAdmin) {
                                        showCreateLobbySheet = true
                                    }
                                },
                                onDeleteLobbyClick = { tournament ->
                                    if (uiState.isAdmin) {
                                        viewModel.deleteTournament(tournament) {
                                            if (lobbyTarget?.id == tournament.id) lobbyTarget = null
                                            if (registerTarget?.id == tournament.id) registerTarget = null
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            AppTab.RANKINGS -> RankingsScreen(
                                uiState = uiState,
                                selectedSubTab = rankingsSubTab,
                                onSubTabSelected = viewModel::setRankingsSubTab,
                                modifier = Modifier.weight(1f)
                            )
                            AppTab.PROFILE -> ProfileScreen(
                                playerName = playerName,
                                mobileNumber = mobileNumber,
                                freeFireUid = freeFireUid,
                                uiState = uiState,
                                onSaveProfile = onSaveProfile,
                                onAdminModeChanged = onAdminModeChanged,
                                onSignOutClick = { showSignOutDialog = true },
                                isOwner = isOwner,
                                onOpenAdminPanel = viewModel::openAdminCreateLobby,
                                modifier = Modifier.weight(1f)
                            )
                            AppTab.ADMIN -> {
                                if (uiState.isAdmin) {
                                    AdminScreen(
                                        uiState = uiState,
                                        selectedSubTab = adminSubTab,
                                        selectedRegFilter = adminRegFilter,
                                        activeRoomCredentials = activeLobbyCredentials,
                                        onSelectRoomTournament = { adminRoomTournamentId = it },
                                        onSubTabSelected = viewModel::setAdminSubTab,
                                        onRegFilterSelected = viewModel::setAdminRegFilter,
                                        onApproveRegistration = viewModel::approveRegistration,
                                        onRejectRegistration = viewModel::rejectRegistration,
                                        onSaveRoomCredentials = viewModel::saveRoomCredentials,
                                        onSendRoomAlert = viewModel::sendRoomAlert,
                                        onCreateTournament = { title, mode, mapName, schedule, entry, rId, rPass, pubNow, p1, p2, p3, kp, badge, slots, onOk ->
                                            viewModel.createTournament(
                                                title = title,
                                                mode = mode,
                                                mapName = mapName,
                                                scheduleLabel = schedule,
                                                entryLabel = entry,
                                                roomId = rId,
                                                roomPassword = rPass,
                                                publishRoomNow = pubNow,
                                                firstPrizePoints = p1,
                                                secondPrizePoints = p2,
                                                thirdPrizePoints = p3,
                                                killPoints = kp,
                                                winnerBadge = badge,
                                                maxSlots = slots,
                                                onSuccess = onOk
                                            )
                                        },
                                        onPublishMatchResult = viewModel::publishMatchResult,
                                        onDeleteTournament = { tournament ->
                                            viewModel.deleteTournament(tournament) {
                                                if (lobbyTarget?.id == tournament.id) lobbyTarget = null
                                                if (registerTarget?.id == tournament.id) registerTarget = null
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    LaunchedEffect(Unit) { viewModel.selectTab(AppTab.HOME) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeRegisterTournament = registerTarget
    if (activeRegisterTournament != null) {
        RegistrationBottomSheet(
            tournament = activeRegisterTournament,
            defaultPlayerIgn = playerName,
            defaultPlayerUid = freeFireUid,
            onDismiss = { registerTarget = null },
            onSubmit = { ign, uid, partnerIgn, partnerUid, member3Ign, member3Uid, member4Ign, member4Uid, squadNote, onError ->
                viewModel.submitRegistration(
                    tournament = activeRegisterTournament,
                    playerIgn = ign,
                    playerUid = uid,
                    partnerIgn = partnerIgn,
                    partnerUid = partnerUid,
                    squadMember3Ign = member3Ign,
                    squadMember3Uid = member3Uid,
                    squadMember4Ign = member4Ign,
                    squadMember4Uid = member4Uid,
                    squadNote = squadNote,
                    onSuccess = { registerTarget = null },
                    onError = onError
                )
            }
        )
    }

    val activeLobbyTournament = lobbyTarget?.let { target ->
        uiState.tournaments.find { it.id == target.id } ?: target
    }
    if (activeLobbyTournament != null) {
        val myLobbyReg = uiState.registrations.firstOrNull {
            it.tournamentId == activeLobbyTournament.id && it.userId == uiState.currentUserId
        }
        TournamentLobbySheet(
            tournament = activeLobbyTournament,
            roster = activeLobbyRoster,
            roomCredentials = activeLobbyCredentials,
            myRegistration = myLobbyReg,
            isAdmin = uiState.isAdmin,
            onDismiss = { lobbyTarget = null },
            onRegisterClick = {
                val selected = activeLobbyTournament
                lobbyTarget = null
                registerTarget = selected
            }
        )
    }

    if (uiState.isAdmin && showCreateLobbySheet) {
        CreateLobbyBottomSheet(
            onDismiss = { showCreateLobbySheet = false },
            onCreateLobby = { title, mode, mapName, schedule, entry, rId, rPass, pubNow, p1, p2, p3, kp, badge, slots, onErr ->
                viewModel.createTournament(
                    title = title,
                    mode = mode,
                    mapName = mapName,
                    scheduleLabel = schedule,
                    entryLabel = entry,
                    roomId = rId,
                    roomPassword = rPass,
                    publishRoomNow = pubNow,
                    firstPrizePoints = p1,
                    secondPrizePoints = p2,
                    thirdPrizePoints = p3,
                    killPoints = kp,
                    winnerBadge = badge,
                    maxSlots = slots,
                    onSuccess = { showCreateLobbySheet = false },
                    onError = onErr
                )
            }
        )
    }

    if (showAlertsSheet) {
        RoomAlertsBottomSheet(
            alerts = uiState.roomAlerts,
            unreadCount = uiState.unreadAlertsCount,
            onMarkAlertRead = viewModel::markAlertRead,
            onMarkAllRead = viewModel::markAllAlertsRead,
            onDismiss = { showAlertsSheet = false }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = CarbonSurface,
            titleContentColor = GoldBright,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = "MH^LEGACY GUILD Account",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                val roleLabel = when {
                    isOwner && isAdminMode -> "OWNER / ADMIN"
                    isOwner -> "OWNER (PLAYER VIEW)"
                    else -> "PLAYER"
                }
                Text(
                    text = "Player: ${playerName.ifBlank { "Guild Player" }}\n" +
                        "Mobile: +91 $mobileNumber\n" +
                        "Free Fire UID: $freeFireUid\n" +
                        "Role: $roleLabel\n\n" +
                        "You stay logged in even after closing the app unless you tap Log Out.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut?.invoke()
                    },
                    modifier = Modifier.testTag("confirm_sign_out_btn")
                ) {
                    Text(
                        text = "LOG OUT",
                        style = MaterialTheme.typography.labelLarge,
                        color = CrimsonAccent
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSignOutDialog = false },
                    modifier = Modifier.testTag("cancel_sign_out_btn")
                ) {
                    Text(
                        text = "STAY LOGGED IN",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldBright
                    )
                }
            },
            modifier = Modifier.testTag("sign_out_confirm_dialog")
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: AppTab,
    selected: Boolean,
    pendingCount: Int
) {
    val icon: ImageVector = when (tab) {
        AppTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
        AppTab.TOURNAMENTS -> if (selected) Icons.Filled.SportsEsports else Icons.Outlined.SportsEsports
        AppTab.RANKINGS -> if (selected) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents
        AppTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
        AppTab.ADMIN -> if (selected) Icons.Filled.AdminPanelSettings else Icons.Outlined.AdminPanelSettings
    }

    if (tab == AppTab.ADMIN && pendingCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = CrimsonPrimary,
                    contentColor = TextPrimary
                ) {
                    Text(pendingCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}
