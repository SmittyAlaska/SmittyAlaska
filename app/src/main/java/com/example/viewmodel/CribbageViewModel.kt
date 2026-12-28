package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CosmeticsStore
import com.example.data.CribbageRepository
import com.example.data.GameRoomDoc
import com.example.data.MatchRecordDoc
import com.example.data.PublicPlayerDoc
import com.example.data.TeamDoc
import com.example.data.TournamentDoc
import com.example.data.UiState
import com.example.data.UserProfileDoc
import com.example.game.CribbageEngine
import com.example.game.CribbageMatchState
import com.example.game.CribbageScorer
import com.example.game.CustomizationCatalog
import com.example.game.PlayerCosmetics
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.PlayStyle
import com.example.game.PlayingCard
import com.example.game.SeatConfig
import com.example.game.SeatKind
import com.example.game.SeasonCalendar
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab { PLAY, TOURNEY, SEASON, TABLES, STYLE }

data class MatchOutcomeBanner(
    val won: Boolean,
    val ratingDelta: Int,
    val seasonPoints: Int,
    val summary: String
)

class CribbageViewModel(
    private val repository: CribbageRepository,
    private val currentUserId: String,
    private val cosmeticsStore: CosmeticsStore? = null
) : ViewModel() {

    val seasonInfo = SeasonCalendar.currentSeason()

    private val _selectedTab = MutableStateFlow(MainTab.PLAY)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _cosmetics = MutableStateFlow(cosmeticsStore?.load() ?: PlayerCosmetics())
    val cosmetics: StateFlow<PlayerCosmetics> = _cosmetics.asStateFlow()

    private val _activeMatch = MutableStateFlow<CribbageMatchState?>(null)
    val activeMatch: StateFlow<CribbageMatchState?> = _activeMatch.asStateFlow()

    private val _selectedCardIds = MutableStateFlow<Set<Int>>(emptySet())
    val selectedCardIds: StateFlow<Set<Int>> = _selectedCardIds.asStateFlow()

    private val _outcomeBanner = MutableStateFlow<MatchOutcomeBanner?>(null)
    val outcomeBanner: StateFlow<MatchOutcomeBanner?> = _outcomeBanner.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private var botTurnJob: Job? = null

    val profileState: StateFlow<UiState<UserProfileDoc?>> =
        repository.observeProfile(currentUserId).toUiState("profile")

    val matchHistoryState: StateFlow<UiState<List<MatchRecordDoc>>> =
        repository.observeMatchHistory(currentUserId).toUiState("match history")

    val soloLeaderboardState: StateFlow<UiState<List<PublicPlayerDoc>>> =
        repository.observeSoloLeaderboard(currentUserId).toUiState("leaderboard")

    val teamsState: StateFlow<UiState<List<TeamDoc>>> =
        repository.observeTeams(currentUserId).toUiState("teams")

    val waitingRoomsState: StateFlow<UiState<List<GameRoomDoc>>> =
        repository.observeWaitingRooms(currentUserId).toUiState("waiting rooms")

    val myRoomsState: StateFlow<UiState<List<GameRoomDoc>>> =
        repository.observeMyRooms(currentUserId).toUiState("my rooms")

    val tournamentsState: StateFlow<UiState<List<TournamentDoc>>> =
        repository.observeTournaments(currentUserId).toUiState("tournaments")

    init {
        viewModelScope.launch {
            repository.ensureUserProfile().onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Could not initialize profile"
            }
        }
    }

    private fun currentProfile(): UserProfileDoc {
        val st = profileState.value
        return (st as? UiState.Success)?.data
            ?: UserProfileDoc(
                id = currentUserId,
                userId = currentUserId,
                displayName = "You",
                currentSeasonId = seasonInfo.seasonId
            )
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun selectCardBack(id: String) {
        val valid = CustomizationCatalog.cardBackById(id)
        val updated = _cosmetics.value.copy(cardBackId = valid.id)
        _cosmetics.value = updated
        cosmeticsStore?.save(updated)
    }

    fun selectPeg(id: String) {
        val valid = CustomizationCatalog.pegById(id)
        val updated = _cosmetics.value.copy(pegId = valid.id)
        _cosmetics.value = updated
        cosmeticsStore?.save(updated)
    }

    fun selectBoard(id: String) {
        val valid = CustomizationCatalog.boardById(id)
        val updated = _cosmetics.value.copy(boardId = valid.id)
        _cosmetics.value = updated
        cosmeticsStore?.save(updated)
    }

    fun randomizeCosmetics() {
        val updated = PlayerCosmetics(
            cardBackId = CustomizationCatalog.cardBacks.random().id,
            pegId = CustomizationCatalog.pegs.random().id,
            boardId = CustomizationCatalog.boards.random().id
        )
        _cosmetics.value = updated
        cosmeticsStore?.save(updated)
        _toastMessage.value = "Shuffled: Deck #${updated.cardBack.number} · ${updated.peg.name} · Board #${updated.board.number}"
    }

    fun startLocalMatch(
        mode: GameMode,
        playStyle: PlayStyle,
        humanSeatFlags: List<Boolean>
    ) {
        val profile = currentProfile()
        val humanSeats = buildSet {
            add(0)
            humanSeatFlags.forEachIndexed { idx, isHuman ->
                if (idx in 0 until mode.seatCount && isHuman) add(idx)
            }
        }
        val state = CribbageEngine.startNewMatch(
            mode = mode,
            playStyle = playStyle,
            playerName = profile.displayName,
            humanSeats = humanSeats,
            opponentRating = when (playStyle) {
                PlayStyle.LADDER -> (profile.soloRating.toInt() + (-80..80).random()).coerceIn(900, 2200)
                else -> 1200
            }
        )
        _outcomeBanner.value = null
        _selectedCardIds.value = emptySet()
        _activeMatch.value = state
        scheduleBotIfNeeded()
    }

    fun startRoomMatch(room: GameRoomDoc) {
        val profile = currentProfile()
        val mode = GameMode.fromRaw(room.mode)
        val style = PlayStyle.fromRaw(room.playStyle)
        val seatCount = room.seatCount.toInt().coerceIn(2, 4)
        val seats = (0 until seatCount).map { idx ->
            val label = room.seatLabels.getOrElse(idx) { "Seat ${idx + 1}" }
            val kind = SeatKind.fromRaw(room.seatKinds.getOrElse(idx) { "BOT" })
            SeatConfig(
                seatIndex = idx,
                label = if (idx == 0) profile.displayName.take(18) else label,
                kind = if (label == "Open Seat") SeatKind.BOT else kind,
                teamIndex = mode.trackForSeat(idx)
            )
        }
        val state = CribbageEngine.startNewMatch(
            mode = mode,
            playStyle = style,
            playerName = profile.displayName,
            customSeats = seats,
            roomId = room.id
        )
        _outcomeBanner.value = null
        _selectedCardIds.value = emptySet()
        _activeMatch.value = state
        scheduleBotIfNeeded()
    }

    fun startTournamentMatch(tournament: TournamentDoc, round: Int, matchIndex: Int) {
        val profile = currentProfile()
        val isTeam = tournament.format == "TEAM_VS_TEAM"
        val mode = if (isTeam) GameMode.FOUR_PLAYER_TEAMS else GameMode.TWO_PLAYER
        val style = if (isTeam) PlayStyle.TEAM_TOURNAMENT else PlayStyle.TOURNAMENT
        val oppName = tournament.entryNames.getOrElse(if (round == 1) matchIndex * 2 + 1 else 2) { "Challenger" }
        val seats = if (isTeam) {
            listOf(
                SeatConfig(0, profile.displayName.take(16), SeatKind.HUMAN, 0),
                SeatConfig(1, "$oppName A".take(16), SeatKind.BOT, 1),
                SeatConfig(2, "Partner (Bot)", SeatKind.BOT, 0),
                SeatConfig(3, "$oppName B".take(16), SeatKind.BOT, 1)
            )
        } else {
            listOf(
                SeatConfig(0, profile.displayName.take(16), SeatKind.HUMAN, 0),
                SeatConfig(1, oppName.take(16), SeatKind.BOT, 1)
            )
        }
        val state = CribbageEngine.startNewMatch(
            mode = mode,
            playStyle = style,
            playerName = profile.displayName,
            customSeats = seats,
            tournamentId = tournament.id,
            tournamentRound = round,
            tournamentMatchIndex = matchIndex,
            opponentRating = 1280
        )
        _outcomeBanner.value = null
        _selectedCardIds.value = emptySet()
        _activeMatch.value = state
        scheduleBotIfNeeded()
    }

    fun exitMatch() {
        botTurnJob?.cancel()
        _activeMatch.value = null
        _selectedCardIds.value = emptySet()
        _outcomeBanner.value = null
    }

    fun toggleCardSelection(cardId: Int) {
        val state = _activeMatch.value ?: return
        if (state.phase == GamePhase.DISCARD && state.hasHumanTurn()) {
            val needed = state.mode.discardsPerPlayer
            _selectedCardIds.update { current ->
                when {
                    cardId in current -> current - cardId
                    current.size < needed -> current + cardId
                    needed == 1 -> setOf(cardId)
                    else -> current
                }
            }
        } else if (state.phase == GamePhase.PEGGING && state.hasHumanTurn()) {
            val seat = state.turnIndex
            val card = state.hands[seat]?.firstOrNull { it.id == cardId } ?: return
            if (state.playTotal + card.pipValue > 31) {
                _toastMessage.value = "Card exceeds 31! Pick a lower card or tap Go."
                return
            }
            playCardForCurrentSeat(card)
        }
    }

    fun confirmDiscard() {
        val state = _activeMatch.value ?: return
        if (state.phase != GamePhase.DISCARD || !state.hasHumanTurn()) return
        val seat = state.turnIndex
        val needed = state.mode.discardsPerPlayer
        val selected = _selectedCardIds.value
        if (selected.size != needed) {
            _toastMessage.value = "Select $needed card${if (needed > 1) "s" else ""} for the crib."
            return
        }
        val hand = state.hands[seat].orEmpty()
        val chosen = hand.filter { it.id in selected }
        val next = CribbageEngine.submitDiscards(state, seat, chosen)
        _selectedCardIds.value = emptySet()
        updateMatchState(next)
    }

    private fun playCardForCurrentSeat(card: PlayingCard) {
        val state = _activeMatch.value ?: return
        val next = CribbageEngine.playPegCard(state, state.turnIndex, card)
        _selectedCardIds.value = emptySet()
        updateMatchState(next)
    }

    fun callGo() {
        val state = _activeMatch.value ?: return
        if (state.phase != GamePhase.PEGGING || !state.hasHumanTurn()) return
        val next = CribbageEngine.sayGo(state, state.turnIndex)
        updateMatchState(next)
    }

    fun advanceShow() {
        val state = _activeMatch.value ?: return
        if (state.phase != GamePhase.SHOW) return
        val next = CribbageEngine.revealNextShowResult(state)
        updateMatchState(next)
    }

    fun rematch() {
        val prev = _activeMatch.value ?: return
        val fresh = CribbageEngine.startNewMatch(
            mode = prev.mode,
            playStyle = prev.playStyle,
            playerName = currentProfile().displayName,
            customSeats = prev.seats,
            roomId = prev.roomId,
            opponentRating = prev.opponentRating
        )
        _outcomeBanner.value = null
        _selectedCardIds.value = emptySet()
        _activeMatch.value = fresh
        scheduleBotIfNeeded()
    }

    private fun updateMatchState(next: CribbageMatchState) {
        _activeMatch.value = next
        next.roomId?.let { roomId ->
            viewModelScope.launch { repository.syncRoomState(roomId, next) }
        }
        if (next.phase == GamePhase.FINISHED && !next.resultRecorded) {
            recordFinishedMatch(next)
        } else {
            scheduleBotIfNeeded()
        }
    }

    private fun scheduleBotIfNeeded() {
        botTurnJob?.cancel()
        val state = _activeMatch.value ?: return
        if (state.phase == GamePhase.FINISHED || state.phase == GamePhase.SHOW) return
        val seat = state.seats.getOrNull(state.turnIndex) ?: return
        if (seat.kind != SeatKind.BOT) return

        botTurnJob = viewModelScope.launch {
            delay(650L)
            val current = _activeMatch.value ?: return@launch
            if (current.turnIndex != seat.seatIndex) return@launch
            val next = when (current.phase) {
                GamePhase.DISCARD -> {
                    val hand = current.hands[seat.seatIndex].orEmpty()
                    val isDealerTeam = current.mode.trackForSeat(seat.seatIndex) ==
                        current.mode.trackForSeat(current.dealerIndex)
                    val discards = CribbageScorer.chooseBotDiscards(
                        hand = hand,
                        discardCount = current.mode.discardsPerPlayer,
                        isDealer = isDealerTeam
                    )
                    CribbageEngine.submitDiscards(current, seat.seatIndex, discards)
                }
                GamePhase.PEGGING -> {
                    val hand = current.hands[seat.seatIndex].orEmpty()
                    val pick = CribbageScorer.chooseBotPegCard(hand, current.playPile, current.playTotal)
                    if (pick != null) {
                        CribbageEngine.playPegCard(current, seat.seatIndex, pick)
                    } else {
                        CribbageEngine.sayGo(current, seat.seatIndex)
                    }
                }
                else -> current
            }
            if (next != current) {
                updateMatchState(next)
            }
        }
    }

    private fun recordFinishedMatch(finished: CribbageMatchState) {
        val marked = finished.copy(resultRecorded = true)
        _activeMatch.value = marked

        val userTrack = finished.mode.trackForSeat(finished.userSeatIndex)
        val won = finished.winnerTrackIndex == userTrack
        val playerScore = finished.scores.getOrElse(userTrack) { 0 }
        val oppScore = finished.scores.filterIndexed { i, _ -> i != userTrack }.maxOrNull() ?: 0
        val profile = currentProfile()
        val isTeam = finished.mode == GameMode.FOUR_PLAYER_TEAMS || finished.playStyle == PlayStyle.TEAM_TOURNAMENT
        val baseRating = if (isTeam) profile.teamRating.toInt() else profile.soloRating.toInt()
        val delta = CribbageEngine.calculateEloDelta(baseRating, finished.opponentRating, won, finished.playStyle)
        val seasonPts = if (won) finished.playStyle.winSeasonPoints else finished.playStyle.lossSeasonPoints
        val summary = "${finished.mode.shortLabel} ${finished.playStyle.shortLabel} · $playerScore–$oppScore"

        _outcomeBanner.value = MatchOutcomeBanner(won, delta, seasonPts, summary)

        viewModelScope.launch {
            repository.recordMatchOutcome(
                profile = profile,
                mode = finished.mode,
                playStyle = finished.playStyle,
                won = won,
                playerScore = playerScore,
                bestOpponentScore = oppScore,
                ratingDelta = delta,
                seasonPointsEarned = seasonPts,
                summary = summary
            )
            if (finished.tournamentId != null && finished.tournamentRound > 0) {
                repository.recordTournamentMatchResult(
                    tournamentId = finished.tournamentId,
                    round = finished.tournamentRound,
                    matchIndex = finished.tournamentMatchIndex.coerceAtLeast(0),
                    winnerSlot = if (won) 1 else 2
                )
            }
        }
    }

    fun createTeam(name: String, tag: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createTeam(name, tag, currentProfile())
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Team created!"
                onDone(true)
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to create team"
                onDone(false)
            }
        }
    }

    fun joinTeam(team: TeamDoc) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.joinTeam(team, currentProfile())
            _isBusy.value = false
            res.onSuccess { _toastMessage.value = "Joined ${team.name}!" }
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Could not join team" }
        }
    }

    fun hostRoom(mode: GameMode, playStyle: PlayStyle, humanSeats: Int, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createGameRoom(mode, playStyle, currentProfile().displayName, humanSeats)
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Online table opened!"
                onDone(true)
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Could not host table"
                onDone(false)
            }
        }
    }

    fun joinRoom(room: GameRoomDoc) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.joinGameRoom(room, currentProfile().displayName)
            _isBusy.value = false
            res.onSuccess { startRoomMatch(room) }
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Could not join table" }
        }
    }

    fun createTournament(title: String, isTeamVsTeam: Boolean, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createTournament(title, isTeamVsTeam, currentProfile())
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Tournament bracket posted!"
                onDone(true)
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Could not create tournament"
                onDone(false)
            }
        }
    }

    fun joinTournament(tournament: TournamentDoc) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.joinTournament(tournament, currentProfile())
            _isBusy.value = false
            res.onSuccess { _toastMessage.value = "Entered ${tournament.title}!" }
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Could not join tournament" }
        }
    }

    fun startTournamentWithBots(tournament: TournamentDoc) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.fillTournamentWithBotsAndStart(tournament)
            _isBusy.value = false
            res.onSuccess { _toastMessage.value = "Bracket filled & live!" }
                .onFailure { err -> _toastMessage.value = err.localizedMessage ?: "Could not start bracket" }
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("CribbageVM", "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
}
