package com.example.game

import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

object CribbageEngine {

    fun defaultSeatsFor(
        mode: GameMode,
        playerName: String,
        humanSeats: Set<Int> = setOf(0)
    ): List<SeatConfig> {
        val botNames = listOf("Arthur (Bot)", "Clara (Bot)", "Walter (Bot)", "Eleanor (Bot)")
        return (0 until mode.seatCount).map { idx ->
            val isUser = idx == 0
            val kind = if (idx in humanSeats) SeatKind.HUMAN else SeatKind.BOT
            val label = when {
                isUser -> playerName.ifBlank { "You" }.take(18)
                kind == SeatKind.HUMAN -> "Seat ${idx + 1}"
                else -> botNames[idx % botNames.size]
            }
            SeatConfig(
                seatIndex = idx,
                label = label,
                kind = kind,
                teamIndex = mode.trackForSeat(idx)
            )
        }
    }

    fun startNewMatch(
        mode: GameMode,
        playStyle: PlayStyle,
        playerName: String,
        humanSeats: Set<Int> = setOf(0),
        customSeats: List<SeatConfig>? = null,
        roomId: String? = null,
        tournamentId: String? = null,
        tournamentRound: Int = -1,
        tournamentMatchIndex: Int = -1,
        opponentRating: Int = 1200,
        seed: Long = System.currentTimeMillis()
    ): CribbageMatchState {
        val seats = customSeats ?: defaultSeatsFor(mode, playerName, humanSeats)
        val dealerIndex = Random(seed).nextInt(mode.seatCount)
        val base = CribbageMatchState(
            mode = mode,
            playStyle = playStyle,
            seats = seats,
            dealerIndex = dealerIndex,
            roundNumber = 1,
            scores = List(mode.trackCount) { 0 },
            prevScores = List(mode.trackCount) { 0 },
            roomId = roomId,
            tournamentId = tournamentId,
            tournamentRound = tournamentRound,
            tournamentMatchIndex = tournamentMatchIndex,
            opponentRating = opponentRating
        )
        return dealRound(base, seed + 17)
    }

    fun dealRound(state: CribbageMatchState, seed: Long = System.nanoTime()): CribbageMatchState {
        val deck = PlayingCard.fullDeck().shuffled(Random(seed)).toMutableList()
        val hands = mutableMapOf<Int, List<PlayingCard>>()
        repeat(state.mode.seatCount) { seat ->
            val dealt = mutableListOf<PlayingCard>()
            repeat(state.mode.cardsPerPlayer) {
                dealt += deck.removeAt(0)
            }
            hands[seat] = dealt.sortedWith(compareBy({ it.rank }, { it.suit.ordinal }))
        }
        val initialCrib = if (state.mode == GameMode.THREE_PLAYER) {
            listOf(deck.removeAt(0))
        } else {
            emptyList()
        }
        val firstTurn = (state.dealerIndex + 1) % state.mode.seatCount
        val dealerLabel = state.seats.getOrNull(state.dealerIndex)?.label ?: "Dealer"
        return state.copy(
            phase = GamePhase.DISCARD,
            turnIndex = firstTurn,
            hands = hands,
            initialHandsForShow = emptyMap(),
            crib = initialCrib,
            starter = null,
            remainingDeck = deck,
            playPile = emptyList(),
            playTotal = 0,
            lastPeggingSeat = -1,
            passedSeats = emptySet(),
            heelsScoredThisRound = false,
            showResults = emptyList(),
            showRevealCount = 0,
            lastEvent = "Round ${state.roundNumber} · $dealerLabel deals · Discard to crib"
        )
    }

    fun submitDiscards(
        state: CribbageMatchState,
        seatIndex: Int,
        discardCards: List<PlayingCard>
    ): CribbageMatchState {
        if (state.phase != GamePhase.DISCARD) return state
        val hand = state.hands[seatIndex] ?: return state
        // Guard against discarding twice from the same seat
        if (hand.size != state.mode.cardsPerPlayer) return state
        val needed = state.mode.discardsPerPlayer
        if (discardCards.size != needed) return state
        val discardIds = discardCards.map { it.id }.toSet()
        if (discardIds.size != needed) return state
        val remaining = hand.filterNot { it.id in discardIds }
        if (remaining.size != hand.size - needed) return state

        val updatedHands = state.hands.toMutableMap().apply { put(seatIndex, remaining) }
        val updatedCrib = state.crib + discardCards
        val allDiscarded = updatedHands.values.all { it.size == 4 }

        return if (!allDiscarded) {
            val nextTurn = findNextDiscardingSeat(updatedHands, seatIndex, state.mode.seatCount)
            val label = state.seats.getOrNull(seatIndex)?.label ?: "Player"
            state.copy(
                hands = updatedHands,
                crib = updatedCrib,
                turnIndex = nextTurn,
                lastEvent = "$label sent $needed to the crib"
            )
        } else {
            cutStarterAndStartPegging(state, updatedHands, updatedCrib, cutIndex = 0)
        }
    }

    /**
     * Cuts the starter card from [remainingDeck] (defaulting to the top card), awards
     * His Heels (+2) to the dealer if the starter is a Jack, and starts pegging (or ends
     * the game immediately if His Heels reaches [CribbageMatchState.targetScore]).
     */
    fun cutStarterAndStartPegging(
        state: CribbageMatchState,
        updatedHands: Map<Int, List<PlayingCard>>,
        updatedCrib: List<PlayingCard>,
        cutIndex: Int = 0
    ): CribbageMatchState {
        val deck = state.remainingDeck.toMutableList()
        val starter = if (deck.isNotEmpty()) {
            deck.removeAt(cutIndex.coerceIn(0, deck.lastIndex))
        } else {
            null
        }
        var scores = state.scores
        var prevScores = state.prevScores
        var pegLog = state.pegLog
        var winner = -1
        var winType = WinType.NONE
        val heelsPoints = CribbageScorer.scoreHisHeels(starter)
        val dealerTrack = state.mode.trackForSeat(state.dealerIndex)
        val dealerLabel = state.seats.getOrNull(state.dealerIndex)?.label ?: "Dealer"

        val event = if (heelsPoints > 0 && starter != null) {
            prevScores = scores
            scores = addPoints(scores, dealerTrack, heelsPoints, state.targetScore)
            pegLog = pegLog + PegEvent(
                round = state.roundNumber,
                trackIndex = dealerTrack,
                actorLabel = dealerLabel,
                points = heelsPoints,
                newScore = scores[dealerTrack],
                source = PegScoreSource.HIS_HEELS,
                detail = "His Heels (${starter.shortName})"
            )
            if (scores[dealerTrack] >= state.targetScore) {
                winner = dealerTrack
                winType = classifyWin(scores, dealerTrack, state.targetScore)
            }
            "Cut ${starter.shortName} — His Heels! $dealerLabel +2"
        } else {
            val leadLabel = state.seats[(state.dealerIndex + 1) % state.mode.seatCount].label
            "Cut ${starter?.shortName ?: "?"} · $leadLabel leads"
        }

        val nextPhase = if (winner >= 0) GamePhase.FINISHED else GamePhase.PEGGING
        return state.copy(
            hands = updatedHands,
            initialHandsForShow = updatedHands.mapValues { it.value.toList() },
            crib = updatedCrib,
            starter = starter,
            remainingDeck = deck,
            scores = scores,
            prevScores = prevScores,
            pegLog = pegLog,
            heelsScoredThisRound = heelsPoints > 0,
            winnerTrackIndex = winner,
            winType = winType,
            phase = nextPhase,
            turnIndex = (state.dealerIndex + 1) % state.mode.seatCount,
            playPile = emptyList(),
            playTotal = 0,
            passedSeats = emptySet(),
            lastPeggingSeat = -1,
            lastEvent = event
        )
    }

    private fun findNextDiscardingSeat(
        hands: Map<Int, List<PlayingCard>>,
        fromSeat: Int,
        seatCount: Int
    ): Int {
        for (offset in 1..seatCount) {
            val candidate = (fromSeat + offset) % seatCount
            if ((hands[candidate]?.size ?: 0) > 4) return candidate
        }
        return (fromSeat + 1) % seatCount
    }

    fun legalPegCards(state: CribbageMatchState, seatIndex: Int): List<PlayingCard> {
        val hand = state.hands[seatIndex].orEmpty()
        return hand.filter { state.playTotal + it.pipValue <= 31 }
    }

    fun playPegCard(
        state: CribbageMatchState,
        seatIndex: Int,
        card: PlayingCard
    ): CribbageMatchState {
        if (state.phase != GamePhase.PEGGING || state.turnIndex != seatIndex) return state
        val hand = state.hands[seatIndex] ?: return state
        if (hand.none { it.id == card.id }) return state
        if (state.playTotal + card.pipValue > 31) return state

        val pegResult = CribbageScorer.scorePeggingPlay(state.playPile, card)
        val track = state.mode.trackForSeat(seatIndex)
        val seatLabel = state.seats.getOrNull(seatIndex)?.label ?: "Player"
        val updatedHands = state.hands.toMutableMap().apply {
            put(seatIndex, hand.filterNot { it.id == card.id })
        }

        var prevScores = state.prevScores
        var scores = state.scores
        var pegLog = state.pegLog
        var winner = -1
        var winType = WinType.NONE
        if (pegResult.points > 0) {
            prevScores = scores
            scores = addPoints(scores, track, pegResult.points, state.targetScore)
            pegLog = pegLog + PegEvent(
                round = state.roundNumber,
                trackIndex = track,
                actorLabel = seatLabel,
                points = pegResult.points,
                newScore = scores[track],
                source = classifyPegSource(pegResult.reasons),
                detail = "${card.shortName}: ${pegResult.reasons.joinToString(", ")}"
            )
            if (scores[track] >= state.targetScore) {
                winner = track
                winType = classifyWin(scores, track, state.targetScore)
            }
        }

        val reasonText = if (pegResult.reasons.isNotEmpty()) " (${pegResult.reasons.joinToString(", ")})" else ""
        if (winner >= 0) {
            return state.copy(
                hands = updatedHands,
                playPile = state.playPile + card,
                playTotal = pegResult.newTotal,
                scores = scores,
                prevScores = prevScores,
                pegLog = pegLog,
                winnerTrackIndex = winner,
                winType = winType,
                phase = GamePhase.FINISHED,
                lastEvent = "$seatLabel played ${card.shortName}$reasonText — wins at ${state.targetScore}!"
            )
        }

        val allEmpty = updatedHands.values.all { it.isEmpty() }
        if (allEmpty) {
            val lastBonus = if (pegResult.newTotal < 31) 1 else 0
            if (lastBonus > 0) {
                prevScores = scores
                scores = addPoints(scores, track, lastBonus, state.targetScore)
                pegLog = pegLog + PegEvent(
                    round = state.roundNumber,
                    trackIndex = track,
                    actorLabel = seatLabel,
                    points = lastBonus,
                    newScore = scores[track],
                    source = PegScoreSource.LAST_CARD,
                    detail = "Last card (${card.shortName})"
                )
                if (scores[track] >= state.targetScore) {
                    return state.copy(
                        hands = updatedHands,
                        playPile = state.playPile + card,
                        playTotal = pegResult.newTotal,
                        scores = scores,
                        prevScores = prevScores,
                        pegLog = pegLog,
                        winnerTrackIndex = track,
                        winType = classifyWin(scores, track, state.targetScore),
                        phase = GamePhase.FINISHED,
                        lastEvent = "$seatLabel played last card ${card.shortName} (+1) — wins!"
                    )
                }
            }
            val showResults = computeShowResults(state.copy(hands = updatedHands, scores = scores))
            return state.copy(
                hands = updatedHands,
                playPile = state.playPile + card,
                playTotal = pegResult.newTotal,
                scores = scores,
                prevScores = prevScores,
                pegLog = pegLog,
                phase = GamePhase.SHOW,
                showResults = showResults,
                showRevealCount = 0,
                lastEvent = "$seatLabel played ${card.shortName}$reasonText${if (lastBonus > 0) " + Last Card" else ""} · Counting hands"
            )
        }

        // If 31 was hit, reset pile and resume with next player who has cards
        if (pegResult.newTotal == 31) {
            val nextSeat = nextSeatWithCards(updatedHands, seatIndex, state.mode.seatCount)
            return state.copy(
                hands = updatedHands,
                playPile = emptyList(),
                playTotal = 0,
                passedSeats = emptySet(),
                lastPeggingSeat = -1,
                turnIndex = nextSeat,
                scores = scores,
                prevScores = prevScores,
                pegLog = pegLog,
                lastEvent = "$seatLabel hit 31 with ${card.shortName}$reasonText · Count reset"
            )
        }

        val nextTurn = findNextPeggingSeat(
            updatedHands,
            state.passedSeats,
            seatIndex,
            state.mode.seatCount,
            pegResult.newTotal
        )
        return if (nextTurn == -1) {
            // Immediate Go for current player!
            prevScores = scores
            scores = addPoints(scores, track, 1, state.targetScore)
            pegLog = pegLog + PegEvent(
                round = state.roundNumber,
                trackIndex = track,
                actorLabel = seatLabel,
                points = 1,
                newScore = scores[track],
                source = PegScoreSource.GO,
                detail = "Go (+1)"
            )
            if (scores[track] >= state.targetScore) {
                return state.copy(
                    hands = updatedHands,
                    playPile = state.playPile + card,
                    playTotal = pegResult.newTotal,
                    scores = scores,
                    prevScores = prevScores,
                    pegLog = pegLog,
                    winnerTrackIndex = track,
                    winType = classifyWin(scores, track, state.targetScore),
                    phase = GamePhase.FINISHED,
                    lastEvent = "$seatLabel scored Go (+1) — wins at ${state.targetScore}!"
                )
            }
            val resumeSeat = nextSeatWithCards(updatedHands, seatIndex, state.mode.seatCount)
            state.copy(
                hands = updatedHands,
                playPile = emptyList(),
                playTotal = 0,
                passedSeats = emptySet(),
                lastPeggingSeat = -1,
                turnIndex = resumeSeat,
                scores = scores,
                prevScores = prevScores,
                pegLog = pegLog,
                lastEvent = "$seatLabel played ${card.shortName}$reasonText · Go +1 · Reset"
            )
        } else {
            state.copy(
                hands = updatedHands,
                playPile = state.playPile + card,
                playTotal = pegResult.newTotal,
                lastPeggingSeat = seatIndex,
                turnIndex = nextTurn,
                scores = scores,
                prevScores = prevScores,
                pegLog = pegLog,
                lastEvent = "$seatLabel played ${card.shortName}$reasonText · Count ${pegResult.newTotal}"
            )
        }
    }

    fun sayGo(state: CribbageMatchState, seatIndex: Int): CribbageMatchState {
        if (state.phase != GamePhase.PEGGING || state.turnIndex != seatIndex) return state
        if (legalPegCards(state, seatIndex).isNotEmpty()) return state

        val seatLabel = state.seats.getOrNull(seatIndex)?.label ?: "Player"
        val updatedPassed = state.passedSeats + seatIndex
        val nextTurn = findNextPeggingSeat(
            state.hands,
            updatedPassed,
            seatIndex,
            state.mode.seatCount,
            state.playTotal
        )
        if (nextTurn == -1) {
            val goSeat = state.lastPeggingSeat.takeIf { it >= 0 } ?: seatIndex
            val goTrack = state.mode.trackForSeat(goSeat)
            val goLabel = state.seats.getOrNull(goSeat)?.label ?: "Player"
            val prevScores = state.scores
            val scores = addPoints(state.scores, goTrack, 1, state.targetScore)
            val pegLog = state.pegLog + PegEvent(
                round = state.roundNumber,
                trackIndex = goTrack,
                actorLabel = goLabel,
                points = 1,
                newScore = scores[goTrack],
                source = PegScoreSource.GO,
                detail = "Go (+1)"
            )
            if (scores[goTrack] >= state.targetScore) {
                return state.copy(
                    scores = scores,
                    prevScores = prevScores,
                    pegLog = pegLog,
                    winnerTrackIndex = goTrack,
                    winType = classifyWin(scores, goTrack, state.targetScore),
                    phase = GamePhase.FINISHED,
                    lastEvent = "$goLabel earned Go (+1) — wins at ${state.targetScore}!"
                )
            }
            val resumeSeat = nextSeatWithCards(state.hands, goSeat, state.mode.seatCount)
            return state.copy(
                playPile = emptyList(),
                playTotal = 0,
                passedSeats = emptySet(),
                lastPeggingSeat = -1,
                turnIndex = resumeSeat,
                scores = scores,
                prevScores = prevScores,
                pegLog = pegLog,
                lastEvent = "$seatLabel says Go · $goLabel +1 · Count reset"
            )
        }
        return state.copy(
            passedSeats = updatedPassed,
            turnIndex = nextTurn,
            lastEvent = "$seatLabel says Go"
        )
    }

    private fun classifyPegSource(reasons: List<String>): PegScoreSource = when {
        reasons.size > 1 -> PegScoreSource.PEGGING_COMBO
        reasons.singleOrNull()?.startsWith("15") == true -> PegScoreSource.FIFTEEN
        reasons.singleOrNull()?.startsWith("31") == true -> PegScoreSource.THIRTY_ONE
        reasons.singleOrNull()?.contains("Pair") == true -> PegScoreSource.PAIR
        reasons.singleOrNull()?.startsWith("Run") == true -> PegScoreSource.RUN
        else -> PegScoreSource.PEGGING_COMBO
    }

    private fun findNextPeggingSeat(
        hands: Map<Int, List<PlayingCard>>,
        passedSeats: Set<Int>,
        fromSeat: Int,
        seatCount: Int,
        currentTotal: Int
    ): Int {
        for (offset in 1..seatCount) {
            val candidate = (fromSeat + offset) % seatCount
            if (candidate in passedSeats) continue
            val hand = hands[candidate].orEmpty()
            if (hand.any { currentTotal + it.pipValue <= 31 }) {
                return candidate
            }
        }
        return -1
    }

    private fun nextSeatWithCards(
        hands: Map<Int, List<PlayingCard>>,
        fromSeat: Int,
        seatCount: Int
    ): Int {
        for (offset in 1..seatCount) {
            val candidate = (fromSeat + offset) % seatCount
            if (hands[candidate].orEmpty().isNotEmpty()) return candidate
        }
        return fromSeat
    }

    private fun computeShowResults(state: CribbageMatchState): List<ShowResult> {
        val list = mutableListOf<ShowResult>()
        val count = state.mode.seatCount
        for (offset in 1..count) {
            val seatIdx = (state.dealerIndex + offset) % count
            val hand = state.initialHandsForShow[seatIdx].orEmpty()
            val label = state.seats.getOrNull(seatIdx)?.label ?: "Seat ${seatIdx + 1}"
            val breakdown = CribbageScorer.scoreHand(hand, state.starter, isCrib = false)
            list += ShowResult(
                seatOrCribLabel = if (seatIdx == state.dealerIndex) "$label (Hand)" else label,
                trackIndex = state.mode.trackForSeat(seatIdx),
                cards = hand,
                isCrib = false,
                breakdown = breakdown
            )
        }
        val dealerLabel = state.seats.getOrNull(state.dealerIndex)?.label ?: "Dealer"
        list += ShowResult(
            seatOrCribLabel = "$dealerLabel's Crib",
            trackIndex = state.mode.trackForSeat(state.dealerIndex),
            cards = state.crib,
            isCrib = true,
            breakdown = CribbageScorer.scoreCrib(state.crib, state.starter)
        )
        return list
    }

    fun revealNextShowResult(state: CribbageMatchState): CribbageMatchState {
        if (state.phase != GamePhase.SHOW) return state
        if (state.showRevealCount >= state.showResults.size) {
            // Advance to next round!
            val nextDealer = (state.dealerIndex + 1) % state.mode.seatCount
            return dealRound(
                state.copy(
                    dealerIndex = nextDealer,
                    roundNumber = state.roundNumber + 1
                )
            )
        }
        val nextResult = state.showResults[state.showRevealCount]
        val prevScores = state.scores
        val updatedScores = addPoints(
            state.scores,
            nextResult.trackIndex,
            nextResult.breakdown.total,
            state.targetScore
        )
        val pegLog = if (nextResult.breakdown.total > 0) {
            state.pegLog + PegEvent(
                round = state.roundNumber,
                trackIndex = nextResult.trackIndex,
                actorLabel = nextResult.seatOrCribLabel,
                points = nextResult.breakdown.total,
                newScore = updatedScores[nextResult.trackIndex],
                source = if (nextResult.isCrib) PegScoreSource.CRIB else PegScoreSource.HAND,
                detail = nextResult.breakdown.summaryLines.joinToString(", ")
            )
        } else {
            state.pegLog
        }
        val won = updatedScores[nextResult.trackIndex] >= state.targetScore
        return state.copy(
            scores = updatedScores,
            prevScores = prevScores,
            pegLog = pegLog,
            showRevealCount = state.showRevealCount + 1,
            winnerTrackIndex = if (won) nextResult.trackIndex else -1,
            winType = if (won) classifyWin(updatedScores, nextResult.trackIndex, state.targetScore) else WinType.NONE,
            phase = if (won) GamePhase.FINISHED else GamePhase.SHOW,
            lastEvent = if (won) {
                "${nextResult.seatOrCribLabel} scores ${nextResult.breakdown.total} — game!"
            } else {
                "${nextResult.seatOrCribLabel}: +${nextResult.breakdown.total} pts"
            }
        )
    }

    fun addPoints(scores: List<Int>, trackIndex: Int, delta: Int, target: Int = 121): List<Int> {
        if (trackIndex !in scores.indices || delta <= 0) return scores
        return scores.mapIndexed { idx, value ->
            if (idx == trackIndex) (value + delta).coerceAtMost(target) else value
        }
    }

    /**
     * Classifies a finished Cribbage game according to standard 121-hole rules:
     * Double Skunk if the best opponent has <= 60 points, Skunk if <= 90, otherwise Standard.
     */
    fun classifyWin(scores: List<Int>, winnerTrackIndex: Int, target: Int = 121): WinType {
        if (winnerTrackIndex !in scores.indices || scores[winnerTrackIndex] < target) {
            return WinType.NONE
        }
        val bestOpponent = scores.filterIndexed { idx, _ -> idx != winnerTrackIndex }.maxOrNull() ?: 0
        return when {
            bestOpponent <= 60 -> WinType.DOUBLE_SKUNK
            bestOpponent <= 90 -> WinType.SKUNK
            else -> WinType.STANDARD
        }
    }

    fun pointsRemainingToWin(state: CribbageMatchState, trackIndex: Int): Int =
        (state.targetScore - state.scores.getOrElse(trackIndex) { 0 }).coerceAtLeast(0)

    fun calculateEloDelta(
        playerRating: Int,
        opponentRating: Int,
        won: Boolean,
        playStyle: PlayStyle
    ): Int {
        if (!playStyle.isRanked) return 0
        val expected = 1.0 / (1.0 + 10.0.pow((opponentRating - playerRating) / 400.0))
        val score = if (won) 1.0 else 0.0
        return (playStyle.kFactor * (score - expected)).roundToInt().coerceIn(-60, 60)
    }
}

object SeasonCalendar {
    const val SEASON_LENGTH_DAYS = 45L
    // Anchor date: 2026-12-01T00:00:00Z (epoch day 20788)
    private const val ANCHOR_EPOCH_DAY = 20788L

    data class SeasonInfo(
        val seasonId: String,
        val seasonNumber: Int,
        val title: String,
        val currentDay: Int,
        val daysRemaining: Int,
        val progress: Float
    )

    fun currentSeason(nowMillis: Long = System.currentTimeMillis()): SeasonInfo {
        val epochDay = nowMillis / 86_400_000L
        val elapsed = (epochDay - ANCHOR_EPOCH_DAY).coerceAtLeast(0L)
        val seasonIndex = (elapsed / SEASON_LENGTH_DAYS).toInt()
        val seasonNumber = seasonIndex + 1
        val dayInSeason = (elapsed % SEASON_LENGTH_DAYS).toInt() + 1
        val remaining = (SEASON_LENGTH_DAYS.toInt() - dayInSeason).coerceAtLeast(0)
        val names = listOf("Winter Baize", "Vernal Brass", "Solstice Peg", "Autumn Walnut")
        val themeName = names[seasonIndex % names.size]
        return SeasonInfo(
            seasonId = "season_2026_s$seasonNumber",
            seasonNumber = seasonNumber,
            title = "S$seasonNumber · $themeName",
            currentDay = dayInSeason,
            daysRemaining = remaining,
            progress = dayInSeason.toFloat() / SEASON_LENGTH_DAYS.toFloat()
        )
    }

    fun tierForPoints(points: Int): String = when {
        points >= 1200 -> "Grandmaster"
        points >= 800 -> "Emerald"
        points >= 500 -> "Sterling"
        points >= 250 -> "Brass"
        else -> "Walnut"
    }
}
