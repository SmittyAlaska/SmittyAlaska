package com.example

import com.example.game.CribbageEngine
import com.example.game.CribbageScorer
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.PegScoreSource
import com.example.game.PlayStyle
import com.example.game.PlayingCard
import com.example.game.SeasonCalendar
import com.example.game.WinType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CribbageEngineTest {

    // Card ID helper: suit 0=S, 1=H, 2=D, 3=C; rank 1=A..13=K
    private fun card(suit: Int, rank: Int) = PlayingCard(suit * 13 + (rank - 1))

    @Test
    fun perfect29HandScoresExactly29() {
        val hand = listOf(
            card(0, 5), // 5S
            card(2, 5), // 5D
            card(3, 5), // 5C
            card(1, 11) // JH (matches starter suit)
        )
        val starter = card(1, 5) // 5H
        val result = CribbageScorer.scoreHand(hand, starter, isCrib = false)
        assertEquals(29, result.total)
        assertEquals(16, result.fifteens)
        assertEquals(12, result.pairs)
        assertEquals(1, result.nobs)
        assertEquals(0, result.runs)
        assertEquals(0, result.flush)
    }

    @Test
    fun handWithZeroPointsScoresNineteenLabel() {
        // {A, 3, 7, 9} + K: no 15s, no pairs, no runs, no flush, no nobs
        val hand = listOf(card(0, 1), card(1, 3), card(2, 7), card(3, 9))
        val starter = card(0, 13)
        val result = CribbageScorer.scoreHand(hand, starter, isCrib = false)
        assertEquals(0, result.total)
        assertTrue(result.summaryLines.contains("Nineteen (0 pts)"))
    }

    @Test
    fun scoresDoubleDoubleAndTripleRunsAccurately() {
        // Double run of 3: 3,3,4,5 + off-suit K -> 6 (runs) + 2 (pair) + 4 (3+3+4+5, 5+K) = 12
        val doubleRun = CribbageScorer.scoreHand(
            listOf(card(0, 3), card(1, 3), card(2, 4), card(3, 5)),
            card(0, 13)
        )
        assertEquals(6, doubleRun.runs)
        assertEquals(2, doubleRun.pairs)
        assertEquals(4, doubleRun.fifteens)
        assertEquals(12, doubleRun.total)

        // Double-double run of 3: 3,3,4,4,5 -> 12 (runs) + 4 (pairs) + 4 (two 3+3+4+5) = 20
        val doubleDouble = CribbageScorer.scoreHand(
            listOf(card(0, 3), card(1, 3), card(2, 4), card(3, 4)),
            card(0, 5)
        )
        assertEquals(12, doubleDouble.runs)
        assertEquals(4, doubleDouble.pairs)
        assertEquals(4, doubleDouble.fifteens)
        assertEquals(20, doubleDouble.total)

        // Triple run of 3: 3,3,3,4,5 -> 9 (runs) + 6 (pair royal) + 6 (three 3+3+4+5) = 21
        val tripleRun = CribbageScorer.scoreHand(
            listOf(card(0, 3), card(1, 3), card(2, 3), card(3, 4)),
            card(0, 5)
        )
        assertEquals(9, tripleRun.runs)
        assertEquals(6, tripleRun.pairs)
        assertEquals(6, tripleRun.fifteens)
        assertEquals(21, tripleRun.total)

        // Double run of 4: 3,3,4,5,6 -> 8 (runs) + 2 (pair) + 4 (3+3+4+5, 4+5+6) = 14
        val doubleRunFour = CribbageScorer.scoreHand(
            listOf(card(0, 3), card(1, 3), card(2, 4), card(3, 5)),
            card(0, 6)
        )
        assertEquals(8, doubleRunFour.runs)
        assertEquals(2, doubleRunFour.pairs)
        assertEquals(4, doubleRunFour.fifteens)
        assertEquals(14, doubleRunFour.total)
    }

    @Test
    fun cribFlushRequiresAllFiveCardsSameSuitAndSupportsNobs() {
        val crib = listOf(card(0, 2), card(0, 4), card(0, 7), card(0, 11)) // JS in crib
        val offStarter = card(1, 12)
        val sameStarter = card(0, 12)

        assertEquals(4, CribbageScorer.scoreHand(crib, offStarter, isCrib = false).flush)
        assertEquals(0, CribbageScorer.scoreCrib(crib, offStarter).flush)
        assertEquals(0, CribbageScorer.scoreCrib(crib, offStarter).nobs)

        val matching = CribbageScorer.scoreCrib(crib, sameStarter)
        assertEquals(5, matching.flush)
        assertEquals(1, matching.nobs)
    }

    @Test
    fun starterJackAwardsHisHeelsAndNotNobs() {
        val starterJack = card(2, 11) // JD
        assertEquals(2, CribbageScorer.scoreHisHeels(starterJack))
        assertEquals(0, CribbageScorer.scoreHisHeels(card(2, 10)))
        // Starter Jack itself never counts as His Nobs for a Jack-less hand
        val noJackHand = listOf(card(2, 2), card(0, 4), card(1, 7), card(3, 9))
        assertEquals(0, CribbageScorer.scoreHand(noJackHand, starterJack).nobs)
    }

    @Test
    fun hisHeelsCanPegOutTo121Immediately() {
        val base = CribbageEngine.startNewMatch(GameMode.TWO_PLAYER, PlayStyle.RANDOM, "Alice", seed = 7L)
        val dealer = base.dealerIndex
        val dealerTrack = base.mode.trackForSeat(dealer)
        val nearWin = base.copy(
            scores = List(base.mode.trackCount) { if (it == dealerTrack) 119 else 80 },
            remainingDeck = listOf(card(1, 11)) + base.remainingDeck // Jack starter on top
        )
        val result = CribbageEngine.cutStarterAndStartPegging(
            state = nearWin,
            updatedHands = mapOf(0 to listOf(card(0, 2), card(0, 3), card(0, 4), card(0, 6)),
                                 1 to listOf(card(1, 2), card(1, 3), card(1, 4), card(1, 6))),
            updatedCrib = listOf(card(2, 2), card(2, 3), card(2, 4), card(2, 6))
        )
        assertEquals(121, result.scores[dealerTrack])
        assertEquals(GamePhase.FINISHED, result.phase)
        assertEquals(dealerTrack, result.winnerTrackIndex)
        assertEquals(WinType.SKUNK, result.winType)
        assertTrue(result.heelsScoredThisRound)
        assertEquals(PegScoreSource.HIS_HEELS, result.pegLog.last().source)
    }

    @Test
    fun peggingScoresFifteenThirtyOnePairsRunsAndCombos() {
        val fifteen = CribbageScorer.scorePeggingPlay(listOf(card(0, 7)), card(1, 8))
        assertEquals(2, fifteen.points)
        assertEquals(15, fifteen.newTotal)

        val thirtyOnePair = CribbageScorer.scorePeggingPlay(
            listOf(card(0, 10), card(1, 10), card(2, 5), card(0, 3)),
            card(1, 3)
        )
        assertEquals(31, thirtyOnePair.newTotal)
        assertEquals(4, thirtyOnePair.points) // 31 for 2 + Pair for 2

        val doublePairRoyal = CribbageScorer.scorePeggingPlay(
            listOf(card(0, 7), card(1, 7), card(2, 7)),
            card(3, 7)
        )
        assertEquals(12, doublePairRoyal.points)

        // Out-of-order run of 4: 4, 6, 3, 5
        val runOfFour = CribbageScorer.scorePeggingPlay(
            listOf(card(0, 4), card(1, 6), card(2, 3)),
            card(3, 5)
        )
        assertEquals(4, runOfFour.points)

        // Combo 15 + Run of 3
        val run15 = CribbageScorer.scorePeggingPlay(listOf(card(0, 4), card(1, 5)), card(2, 6))
        assertEquals(5, run15.points)
    }

    @Test
    fun peggingTracksScoresUpTo121AndCapsAndDetectsDoubleSkunk() {
        val base = CribbageEngine.startNewMatch(GameMode.TWO_PLAYER, PlayStyle.RANDOM, "Alice", seed = 10L)
        val state = base.copy(
            phase = GamePhase.PEGGING,
            turnIndex = 0,
            scores = listOf(120, 58),
            prevScores = listOf(118, 58),
            hands = mapOf(
                0 to listOf(card(0, 8)),
                1 to listOf(card(1, 10))
            ),
            playPile = listOf(card(2, 7)),
            playTotal = 7
        )
        val after = CribbageEngine.playPegCard(state, 0, card(0, 8))
        assertEquals(121, after.scores[0]) // capped at 121
        assertEquals(GamePhase.FINISHED, after.phase)
        assertEquals(0, after.winnerTrackIndex)
        assertEquals(WinType.DOUBLE_SKUNK, after.winType)
        assertEquals(0, CribbageEngine.pointsRemainingToWin(after, 0))
        assertEquals(1, after.pegLog.size)
        assertEquals(PegScoreSource.FIFTEEN, after.pegLog.first().source)
    }

    @Test
    fun dealingMatchesAllThreePlayerCountsWithNoDuplicates() {
        GameMode.entries.forEach { mode ->
            val state = CribbageEngine.startNewMatch(mode, PlayStyle.RANDOM, "A", seed = mode.ordinal + 11L)
            assertEquals(mode.seatCount, state.hands.size)
            assertEquals(mode.trackCount, state.scores.size)
            state.hands.values.forEach { assertEquals(mode.cardsPerPlayer, it.size) }
            val expectedCrib = if (mode == GameMode.THREE_PLAYER) 1 else 0
            assertEquals(expectedCrib, state.crib.size)
            val allDealtIds = buildList {
                state.hands.values.flatten().forEach { add(it.id) }
                state.crib.forEach { add(it.id) }
                state.remainingDeck.forEach { add(it.id) }
            }
            assertEquals(52, allDealtIds.size)
            assertEquals(52, allDealtIds.toSet().size)
        }
    }

    @Test
    fun submitDiscardsRejectsDuplicateSeatDiscard() {
        val start = CribbageEngine.startNewMatch(GameMode.TWO_PLAYER, PlayStyle.RANDOM, "Alice", seed = 5L)
        val seat0Cards = start.hands[0]!!.take(2)
        val afterFirst = CribbageEngine.submitDiscards(start, 0, seat0Cards)
        assertEquals(4, afterFirst.hands[0]!!.size)
        // Second discard from same seat must be ignored
        val duplicateAttempt = CribbageEngine.submitDiscards(afterFirst, 0, afterFirst.hands[0]!!.take(2))
        assertEquals(afterFirst, duplicateAttempt)
        assertFalse(duplicateAttempt.crib.size > 2)
    }

    @Test
    fun seasonCalendarIsAlways45DaysLong() {
        val s1 = SeasonCalendar.currentSeason()
        assertTrue(s1.currentDay in 1..45)
        assertTrue(s1.daysRemaining in 0..44)
        assertEquals(45, s1.currentDay + s1.daysRemaining)
    }
}
