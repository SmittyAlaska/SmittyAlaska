package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TableBar
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TableBar
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CosmeticsStore
import com.example.data.CribbageRepository
import com.example.data.signOutUser
import com.example.ui.AuthScreen
import com.example.ui.CustomizationScreen
import com.example.ui.GameTableScreen
import com.example.ui.HomeLobbyScreen
import com.example.ui.SeasonScreen
import com.example.ui.TablesRoomsScreen
import com.example.ui.TournamentsScreen
import com.example.ui.theme.PeglineCribbageTheme
import com.example.viewmodel.CribbageViewModel
import com.example.viewmodel.MainTab
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PeglineCribbageTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            PeglineAuthenticatedApp(currentUserId = user.uid)
        }
    }
}

@Composable
private fun PeglineAuthenticatedApp(currentUserId: String) {
    val vm: CribbageViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CribbageViewModel(CribbageRepository(db), currentUserId, CosmeticsStore(app, currentUserId))
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val cosmetics by vm.cosmetics.collectAsStateWithLifecycle()
    val activeMatch by vm.activeMatch.collectAsStateWithLifecycle()
    val selectedCardIds by vm.selectedCardIds.collectAsStateWithLifecycle()
    val outcomeBanner by vm.outcomeBanner.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val historyState by vm.matchHistoryState.collectAsStateWithLifecycle()
    val soloBoardState by vm.soloLeaderboardState.collectAsStateWithLifecycle()
    val teamsState by vm.teamsState.collectAsStateWithLifecycle()
    val waitingRoomsState by vm.waitingRoomsState.collectAsStateWithLifecycle()
    val myRoomsState by vm.myRoomsState.collectAsStateWithLifecycle()
    val tournamentsState by vm.tournamentsState.collectAsStateWithLifecycle()

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearToast()
    }

    val match = activeMatch
    if (match != null) {
        GameTableScreen(
            state = match,
            selectedCardIds = selectedCardIds,
            outcomeBanner = outcomeBanner,
            cosmetics = cosmetics,
            onSelectCardBack = vm::selectCardBack,
            onSelectPeg = vm::selectPeg,
            onSelectBoard = vm::selectBoard,
            onRandomizeCosmetics = vm::randomizeCosmetics,
            onCardClick = vm::toggleCardSelection,
            onConfirmDiscard = vm::confirmDiscard,
            onCallGo = vm::callGo,
            onAdvanceShow = vm::advanceShow,
            onRematch = vm::rematch,
            onExit = vm::exitMatch
        )
        return
    }

    val tabs = listOf(
        Triple(MainTab.PLAY, stringResource(R.string.nav_play), Icons.Rounded.Style to Icons.Outlined.Style),
        Triple(MainTab.STYLE, stringResource(R.string.nav_style), Icons.Rounded.Palette to Icons.Outlined.Palette),
        Triple(MainTab.TOURNEY, stringResource(R.string.nav_tournaments), Icons.Rounded.EmojiEvents to Icons.Outlined.EmojiEvents),
        Triple(MainTab.SEASON, stringResource(R.string.nav_season), Icons.Rounded.CalendarMonth to Icons.Outlined.CalendarMonth),
        Triple(MainTab.TABLES, stringResource(R.string.nav_rooms), Icons.Rounded.TableBar to Icons.Outlined.TableBar)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        tabs.forEach { (tab, label, icons) ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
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
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        tabs.forEach { (tab, label, icons) ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentMod = Modifier.widthIn(max = 720.dp)
                    when (selectedTab) {
                        MainTab.PLAY -> HomeLobbyScreen(
                            profileState = profileState,
                            historyState = historyState,
                            seasonInfo = vm.seasonInfo,
                            cosmetics = cosmetics,
                            onDealMatch = vm::startLocalMatch,
                            onOpenTables = { vm.selectTab(MainTab.TABLES) },
                            onOpenSeason = { vm.selectTab(MainTab.SEASON) },
                            onOpenTournaments = { vm.selectTab(MainTab.TOURNEY) },
                            onOpenStyle = { vm.selectTab(MainTab.STYLE) },
                            onSignOut = { signOutUser(credentialManager, scope) },
                            modifier = contentMod
                        )
                        MainTab.STYLE -> CustomizationScreen(
                            cosmetics = cosmetics,
                            onSelectCardBack = vm::selectCardBack,
                            onSelectPeg = vm::selectPeg,
                            onSelectBoard = vm::selectBoard,
                            onRandomize = vm::randomizeCosmetics,
                            modifier = contentMod
                        )
                        MainTab.TOURNEY -> TournamentsScreen(
                            tournamentsState = tournamentsState,
                            currentUserId = currentUserId,
                            isBusy = isBusy,
                            onCreateTournament = vm::createTournament,
                            onJoinTournament = vm::joinTournament,
                            onStartWithBots = vm::startTournamentWithBots,
                            onPlayTournamentMatch = vm::startTournamentMatch,
                            modifier = contentMod
                        )
                        MainTab.SEASON -> SeasonScreen(
                            seasonInfo = vm.seasonInfo,
                            profileState = profileState,
                            soloLeaderboardState = soloBoardState,
                            teamsState = teamsState,
                            currentUserId = currentUserId,
                            isBusy = isBusy,
                            onCreateTeam = vm::createTeam,
                            onJoinTeam = vm::joinTeam,
                            modifier = contentMod
                        )
                        MainTab.TABLES -> TablesRoomsScreen(
                            waitingRoomsState = waitingRoomsState,
                            myRoomsState = myRoomsState,
                            currentUserId = currentUserId,
                            isBusy = isBusy,
                            onHostRoom = vm::hostRoom,
                            onJoinRoom = vm::joinRoom,
                            onResumeRoom = vm::startRoomMatch,
                            modifier = contentMod
                        )
                    }
                }
            }
        }
    }
}
