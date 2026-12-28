package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.CribbageEngine
import com.example.game.CribbageMatchState
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.PlayerCosmetics
import com.example.game.SeatKind
import com.example.game.WinType
import com.example.ui.theme.BrassLight
import com.example.ui.theme.BurnishedBrass
import com.example.ui.theme.EmeraldBaize
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.PegBrass
import com.example.ui.theme.PegCrimson
import com.example.ui.theme.PegHarbor
import com.example.ui.theme.WalnutDark
import com.example.viewmodel.MatchOutcomeBanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameTableScreen(
    state: CribbageMatchState,
    selectedCardIds: Set<Int>,
    outcomeBanner: MatchOutcomeBanner?,
    cosmetics: PlayerCosmetics = PlayerCosmetics(),
    onSelectCardBack: (String) -> Unit = {},
    onSelectPeg: (String) -> Unit = {},
    onSelectBoard: (String) -> Unit = {},
    onRandomizeCosmetics: () -> Unit = {},
    onCardClick: (Int) -> Unit,
    onConfirmDiscard: () -> Unit,
    onCallGo: () -> Unit,
    onAdvanceShow: () -> Unit,
    onRematch: () -> Unit,
    onExit: () -> Unit
) {
    BackHandler { onExit() }
    var showStyleSheet by remember { mutableStateOf(false) }

    val humanTurn = state.hasHumanTurn()
    val displayedSeat = if (humanTurn) state.turnIndex else state.userSeatIndex
    val activeHand = state.hands[displayedSeat].orEmpty()
    val legalPegIds = if (state.phase == GamePhase.PEGGING && humanTurn) {
        CribbageEngine.legalPegCards(state, state.turnIndex).map { it.id }.toSet()
    } else {
        emptySet()
    }
    val trackColors = listOf(Color(cosmetics.peg.bodyColor), PegCrimson, PegHarbor)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1C6249), EmeraldBaize, EmeraldDeep),
                    radius = 1200f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar + Cribbage pegging board
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onExit,
                            modifier = Modifier.testTag("exit_table_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Leave table",
                                tint = Color(0xFFF6F1E6)
                            )
                        }
                        Column {
                            Text(
                                text = "${state.mode.shortLabel} · ${state.playStyle.shortLabel}",
                                style = MaterialTheme.typography.titleSmall,
                                color = BrassLight
                            )
                            Text(
                                text = "Round ${state.roundNumber} · To ${state.targetScore}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD2DED6)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = { showStyleSheet = true },
                            modifier = Modifier.testTag("table_style_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = "Customize table style",
                                tint = BrassLight
                            )
                        }
                        PillBadge(
                            text = state.phase.name,
                            containerColor = BurnishedBrass.copy(alpha = 0.25f),
                            contentColor = BrassLight
                        )
                    }
                }

                CribbageBoardView(
                    trackLabels = state.activeTrackLabels,
                    scores = state.scores,
                    prevScores = state.prevScores,
                    targetScore = state.targetScore,
                    boardStyle = cosmetics.board,
                    userPegStyle = cosmetics.peg
                )

                // Opponent seat badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.seats.filter { it.seatIndex != displayedSeat }.forEach { seat ->
                        val isTurn = state.turnIndex == seat.seatIndex && state.phase != GamePhase.SHOW && state.phase != GamePhase.FINISHED
                        val isDealer = state.dealerIndex == seat.seatIndex
                        val cardCount = state.hands[seat.seatIndex]?.size ?: 0
                        val pegColor = trackColors[state.mode.trackForSeat(seat.seatIndex) % trackColors.size]
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isTurn) Color(0xEE183F30) else Color(0x990A241B),
                            border = BorderStroke(
                                width = if (isTurn) 1.5.dp else 1.dp,
                                color = if (isTurn) BrassLight else pegColor.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(pegColor)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Column {
                                        Text(
                                            text = seat.label + if (isDealer) " ★" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFF6F1E6),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (seat.kind == SeatKind.HUMAN) Icons.Rounded.Person else Icons.Rounded.SmartToy,
                                                contentDescription = null,
                                                tint = BrassLight.copy(alpha = 0.8f),
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Spacer(Modifier.width(3.dp))
                                            Text(
                                                text = "$cardCount cards",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFB9C9C0),
                                                fontSize = 9.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Center baize felt arena
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (state.phase) {
                    GamePhase.SHOW -> {
                        ShowBreakdownPanel(
                            state = state,
                            onAdvance = onAdvanceShow
                        )
                    }
                    GamePhase.FINISHED -> {
                        VictoryPanel(
                            state = state,
                            outcome = outcomeBanner,
                            onRematch = onRematch,
                            onExit = onExit
                        )
                    }
                    else -> {
                        // Cut Starter Card + Pegging Count Dial + Crib stack
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (state.starter != null) {
                                    PlayingCardView(card = state.starter, compact = true)
                                } else {
                                    CardBackView(width = 46.dp, height = 64.dp, style = cosmetics.cardBack)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (state.starter != null) "Starter" else "Cut Deck",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFCDE0D5)
                                )
                            }

                            // Center running count medallion
                            Box(
                                modifier = Modifier
                                    .size(86.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xCC0A241B))
                                    .border(2.5.dp, BurnishedBrass, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (state.phase == GamePhase.DISCARD) "CRIB" else "COUNT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrassLight,
                                        fontSize = 9.sp
                                    )
                                    Text(
                                        text = if (state.phase == GamePhase.DISCARD) "${state.crib.size}/4" else "${state.playTotal}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color(0xFFFBF8F0),
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (state.phase == GamePhase.PEGGING) {
                                        Text(
                                            text = "of 31",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFB7CBC0),
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CardBackView(width = 46.dp, height = 64.dp, style = cosmetics.cardBack)
                                Spacer(Modifier.height(4.dp))
                                val dealerLabel = state.seats.getOrNull(state.dealerIndex)?.label?.substringBefore(" ") ?: "Dealer"
                                Text(
                                    text = "$dealerLabel's Crib",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrassLight,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // Played pegging pile
                        if (state.playPile.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy((-14).dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                state.playPile.takeLast(7).forEach { playedCard ->
                                    PlayingCardView(card = playedCard, compact = true)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }

                        // Live action ticker
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xBB091F17),
                            border = BorderStroke(1.dp, BrassLight.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = state.lastEvent,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF5F0E4),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Bottom player hand & controls
            if (state.phase == GamePhase.DISCARD || state.phase == GamePhase.PEGGING) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val activeSeat = state.seats.getOrNull(displayedSeat)
                    val isPassTurn = humanTurn && state.phase == GamePhase.DISCARD && displayedSeat != state.userSeatIndex
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isPassTurn) "${activeSeat?.label}'s hand (Pass device)"
                            else "${activeSeat?.label ?: "Your Hand"}" + if (state.dealerIndex == displayedSeat) " · Dealer ★" else "",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFF5F0E4)
                        )
                        if (humanTurn) {
                            PillBadge(
                                text = if (state.phase == GamePhase.DISCARD) "PICK ${state.mode.discardsPerPlayer}" else "YOUR TURN",
                                containerColor = BurnishedBrass,
                                contentColor = WalnutDark
                            )
                        } else {
                            PillBadge(
                                text = "${state.seats.getOrNull(state.turnIndex)?.label ?: "Bot"}...",
                                containerColor = Color(0xAA0C281E),
                                contentColor = BrassLight
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    val cardOverlap = when {
                        activeHand.size >= 6 -> (-10).dp
                        activeHand.size == 5 -> (-2).dp
                        else -> 6.dp
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(cardOverlap, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        activeHand.forEach { card ->
                            val isSelected = card.id in selectedCardIds
                            val enabled = when {
                                !humanTurn -> false
                                state.phase == GamePhase.DISCARD -> true
                                state.phase == GamePhase.PEGGING -> card.id in legalPegIds
                                else -> false
                            }
                            PlayingCardView(
                                card = card,
                                selected = isSelected,
                                enabled = enabled,
                                onClick = { onCardClick(card.id) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    when {
                        state.phase == GamePhase.DISCARD && humanTurn -> {
                            val needed = state.mode.discardsPerPlayer
                            val ready = selectedCardIds.size == needed
                            Button(
                                onClick = onConfirmDiscard,
                                enabled = ready,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BurnishedBrass,
                                    contentColor = WalnutDark
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("confirm_discard_button")
                            ) {
                                Text(
                                    text = if (ready) "Send $needed to Crib" else "Select $needed Card${if (needed > 1) "s" else ""} (${selectedCardIds.size}/$needed)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        state.phase == GamePhase.PEGGING && humanTurn && legalPegIds.isEmpty() -> {
                            Button(
                                onClick = onCallGo,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PegCrimson,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("call_go_button")
                            ) {
                                Text(
                                    text = "Say Go (No Legal Card <= 31)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        else -> {
                            Text(
                                text = when {
                                    state.phase == GamePhase.PEGGING && humanTurn -> "Tap a highlighted card to play"
                                    else -> "Waiting for ${state.seats.getOrNull(state.turnIndex)?.label ?: "opponent"}..."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD0E0D7),
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showStyleSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showStyleSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(620.dp)
                    .padding(bottom = 12.dp)
            ) {
                CustomizationScreen(
                    cosmetics = cosmetics,
                    onSelectCardBack = onSelectCardBack,
                    onSelectPeg = onSelectPeg,
                    onSelectBoard = onSelectBoard,
                    onRandomize = onRandomizeCosmetics,
                    compactHeader = true
                )
            }
        }
    }
}

@Composable
private fun ShowBreakdownPanel(
    state: CribbageMatchState,
    onAdvance: () -> Unit
) {
    val allRevealed = state.showRevealCount >= state.showResults.size
    val visible = state.showResults.take(state.showRevealCount.coerceAtLeast(0))

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xEE102D22),
        border = BorderStroke(1.5.dp, BurnishedBrass.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "The Show",
                        style = MaterialTheme.typography.headlineMedium,
                        color = BrassLight
                    )
                    Text(
                        text = "Starter: ${state.starter?.shortName ?: "—"} · Tap to score each hand",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCEDCD4)
                    )
                }
                if (state.starter != null) {
                    PlayingCardView(card = state.starter, compact = true)
                }
            }

            if (visible.isEmpty()) {
                Text(
                    text = "Ready to count hands starting left of the dealer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE7EFEA),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                visible.forEach { res ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xCC0A2118),
                        border = BorderStroke(1.dp, if (res.isCrib) BurnishedBrass else Color(0x44FFFFFF))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = res.seatOrCribLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (res.isCrib) BrassLight else Color(0xFFF6F1E6)
                                )
                                PillBadge(
                                    text = "+${res.breakdown.total} PTS",
                                    containerColor = BurnishedBrass,
                                    contentColor = WalnutDark
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                res.cards.forEach { c -> PlayingCardView(card = c, compact = true) }
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = res.breakdown.summaryLines.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD5E2DA)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onAdvance,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BurnishedBrass,
                    contentColor = WalnutDark
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("advance_show_button")
            ) {
                Text(
                    text = if (allRevealed) "Deal Round ${state.roundNumber + 1}" else "Count Next Hand (${state.showRevealCount + 1}/${state.showResults.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun VictoryPanel(
    state: CribbageMatchState,
    outcome: MatchOutcomeBanner?,
    onRematch: () -> Unit,
    onExit: () -> Unit
) {
    val winnerName = state.activeTrackLabels.getOrElse(state.winnerTrackIndex) { "Champion" }
    val won = outcome?.won ?: (state.winnerTrackIndex == state.mode.trackForSeat(state.userSeatIndex))

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xF0102A20),
        border = BorderStroke(2.dp, BurnishedBrass),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = if (won) BrassLight else Color(0xFFB5C4BB),
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = if (won) "Victory!" else "$winnerName Wins",
                style = MaterialTheme.typography.displayMedium,
                color = Color(0xFFFBF8F0)
            )
            if (state.winType == WinType.SKUNK || state.winType == WinType.DOUBLE_SKUNK) {
                PillBadge(
                    text = state.winType.label.uppercase(),
                    containerColor = BurnishedBrass,
                    contentColor = WalnutDark
                )
            }
            Text(
                text = state.lastEvent,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFD5E1DA),
                textAlign = TextAlign.Center
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x990A2018),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("ELO DELTA", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB9C9C0))
                        val delta = outcome?.ratingDelta ?: 0
                        Text(
                            text = if (delta >= 0) "+$delta" else "$delta",
                            style = MaterialTheme.typography.titleLarge,
                            color = BrassLight
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x990A2018),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("SEASON PTS", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB9C9C0))
                        Text(
                            text = "+${outcome?.seasonPoints ?: 0}",
                            style = MaterialTheme.typography.titleLarge,
                            color = BrassLight
                        )
                    }
                }
            }

            if (state.mode == GameMode.FOUR_PLAYER_TEAMS) {
                Text(
                    text = "Team season standings updated automatically.",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassLight.copy(alpha = 0.85f)
                )
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onRematch,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BurnishedBrass,
                    contentColor = WalnutDark
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("rematch_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Play Again", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onExit,
                border = BorderStroke(1.dp, BrassLight.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Back to Lobby", color = Color(0xFFF6F1E6))
            }
        }
    }
}
