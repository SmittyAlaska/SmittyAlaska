package com.example.game

import androidx.compose.runtime.Immutable

enum class Suit(val symbol: String, val isRed: Boolean, val label: String) {
    SPADES("\u2660", false, "Spades"),
    HEARTS("\u2665", true, "Hearts"),
    DIAMONDS("\u2666", true, "Diamonds"),
    CLUBS("\u2663", false, "Clubs")
}

@Immutable
data class PlayingCard(val id: Int) {
    init {
        require(id in 0..51) { "Card id must be in 0..51, got $id" }
    }

    val suit: Suit get() = Suit.entries[id / 13]
    val rank: Int get() = (id % 13) + 1 // 1 = A, 11 = J, 12 = Q, 13 = K
    val pipValue: Int get() = rank.coerceAtMost(10)
    val rankLabel: String
        get() = when (rank) {
            1 -> "A"
            11 -> "J"
            12 -> "Q"
            13 -> "K"
            else -> rank.toString()
        }

    val shortName: String get() = "$rankLabel${suit.symbol}"

    companion object {
        fun fullDeck(): List<PlayingCard> = (0..51).map(::PlayingCard)
    }
}

enum class GameMode(
    val displayName: String,
    val shortLabel: String,
    val seatCount: Int,
    val trackCount: Int,
    val cardsPerPlayer: Int,
    val discardsPerPlayer: Int,
    val description: String
) {
    TWO_PLAYER(
        displayName = "2-Player Duel",
        shortLabel = "1v1",
        seatCount = 2,
        trackCount = 2,
        cardsPerPlayer = 6,
        discardsPerPlayer = 2,
        description = "Classic head-to-head cribbage to 121."
    ),
    THREE_PLAYER(
        displayName = "3-Player PvPvP",
        shortLabel = "3P",
        seatCount = 3,
        trackCount = 3,
        cardsPerPlayer = 5,
        discardsPerPlayer = 1,
        description = "Three-way race with 1 bonus card dealt to crib."
    ),
    FOUR_PLAYER_TEAMS(
        displayName = "4-Player Teams",
        shortLabel = "2v2",
        seatCount = 4,
        trackCount = 2,
        cardsPerPlayer = 5,
        discardsPerPlayer = 1,
        description = "2Pv2P partnership play sharing two 121-hole tracks."
    );

    fun trackForSeat(seatIndex: Int): Int = when (this) {
        FOUR_PLAYER_TEAMS -> seatIndex % 2
        else -> seatIndex.coerceIn(0, trackCount - 1)
    }

    companion object {
        fun fromRaw(raw: String): GameMode =
            entries.firstOrNull { it.name == raw } ?: TWO_PLAYER
    }
}

enum class PlayStyle(
    val displayName: String,
    val shortLabel: String,
    val winSeasonPoints: Int,
    val lossSeasonPoints: Int,
    val kFactor: Double,
    val isRanked: Boolean
) {
    RANDOM("Random Play", "Casual", 18, 6, 0.0, false),
    LADDER("Ladder Match", "Ranked", 42, 12, 28.0, true),
    TOURNAMENT("Tournament", "Bracket", 75, 25, 34.0, true),
    TEAM_TOURNAMENT("Team Tournament", "Team Cup", 90, 30, 38.0, true);

    companion object {
        fun fromRaw(raw: String): PlayStyle =
            entries.firstOrNull { it.name == raw } ?: RANDOM
    }
}

enum class SeatKind {
    HUMAN,
    BOT;

    companion object {
        fun fromRaw(raw: String): SeatKind =
            entries.firstOrNull { it.name == raw } ?: BOT
    }
}

enum class GamePhase {
    DISCARD,
    PEGGING,
    SHOW,
    FINISHED;

    companion object {
        fun fromRaw(raw: String): GamePhase =
            entries.firstOrNull { it.name == raw } ?: DISCARD
    }
}

@Immutable
data class SeatConfig(
    val seatIndex: Int,
    val label: String,
    val kind: SeatKind,
    val teamIndex: Int
)

@Immutable
data class HandScoreBreakdown(
    val total: Int,
    val fifteens: Int,
    val pairs: Int,
    val runs: Int,
    val flush: Int,
    val nobs: Int,
    val summaryLines: List<String>
)

@Immutable
data class ShowResult(
    val seatOrCribLabel: String,
    val trackIndex: Int,
    val cards: List<PlayingCard>,
    val isCrib: Boolean,
    val breakdown: HandScoreBreakdown
)

@Immutable
data class PegPlayResult(
    val points: Int,
    val reasons: List<String>,
    val newTotal: Int
)

enum class WinType(val label: String, val gameValue: Int) {
    NONE("", 0),
    STANDARD("Win", 1),
    SKUNK("Skunk!", 2),
    DOUBLE_SKUNK("Double Skunk!", 3)
}

enum class PegScoreSource {
    HIS_HEELS,
    FIFTEEN,
    THIRTY_ONE,
    PAIR,
    RUN,
    PEGGING_COMBO,
    GO,
    LAST_CARD,
    HAND,
    CRIB
}

@Immutable
data class PegEvent(
    val round: Int,
    val trackIndex: Int,
    val actorLabel: String,
    val points: Int,
    val newScore: Int,
    val source: PegScoreSource,
    val detail: String
)

@Immutable
data class CribbageMatchState(
    val mode: GameMode = GameMode.TWO_PLAYER,
    val playStyle: PlayStyle = PlayStyle.RANDOM,
    val seats: List<SeatConfig> = emptyList(),
    val dealerIndex: Int = 0,
    val turnIndex: Int = 1,
    val phase: GamePhase = GamePhase.DISCARD,
    val roundNumber: Int = 1,
    val hands: Map<Int, List<PlayingCard>> = emptyMap(),
    val initialHandsForShow: Map<Int, List<PlayingCard>> = emptyMap(),
    val crib: List<PlayingCard> = emptyList(),
    val starter: PlayingCard? = null,
    val remainingDeck: List<PlayingCard> = emptyList(),
    val playPile: List<PlayingCard> = emptyList(),
    val playTotal: Int = 0,
    val lastPeggingSeat: Int = -1,
    val passedSeats: Set<Int> = emptySet(),
    val scores: List<Int> = listOf(0, 0),
    val prevScores: List<Int> = listOf(0, 0),
    val pegLog: List<PegEvent> = emptyList(),
    val heelsScoredThisRound: Boolean = false,
    val showResults: List<ShowResult> = emptyList(),
    val showRevealCount: Int = 0,
    val winnerTrackIndex: Int = -1,
    val winType: WinType = WinType.NONE,
    val lastEvent: String = "Select cards for the crib",
    val targetScore: Int = 121,
    val roomId: String? = null,
    val tournamentId: String? = null,
    val tournamentRound: Int = -1,
    val tournamentMatchIndex: Int = -1,
    val userSeatIndex: Int = 0,
    val opponentRating: Int = 1200,
    val resultRecorded: Boolean = false
) {
    val activeTrackLabels: List<String>
        get() = when (mode) {
            GameMode.FOUR_PLAYER_TEAMS -> listOf("Team Brass (You)", "Team Crimson")
            else -> seats.map { it.label }
        }

    fun hasHumanTurn(): Boolean {
        if (phase != GamePhase.DISCARD && phase != GamePhase.PEGGING) return false
        return seats.getOrNull(turnIndex)?.kind == SeatKind.HUMAN
    }
}
