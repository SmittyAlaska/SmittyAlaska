package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val photoUrl: String? = null,
    val soloRating: Long = 1200L,
    val soloWins: Long = 0L,
    val soloLosses: Long = 0L,
    val teamRating: Long = 1200L,
    val teamWins: Long = 0L,
    val teamLosses: Long = 0L,
    val seasonSoloPoints: Long = 0L,
    val seasonTeamPoints: Long = 0L,
    val currentSeasonId: String = "",
    val teamId: String? = null,
    val teamName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRecordDoc(
    @DocumentId val id: String = "",
    val mode: String = "TWO_PLAYER",
    val playStyle: String = "RANDOM",
    val seasonId: String = "",
    val won: Boolean = false,
    val playerScore: Long = 0L,
    val bestOpponentScore: Long = 0L,
    val ratingDelta: Long = 0L,
    val seasonPointsEarned: Long = 0L,
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicPlayerDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val soloRating: Long = 1200L,
    val seasonSoloPoints: Long = 0L,
    val seasonId: String = "",
    val wins: Long = 0L,
    val losses: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TeamDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val tag: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: List<String> = emptyList(),
    val teamRating: Long = 1200L,
    val seasonId: String = "",
    val seasonPoints: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRoomDoc(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostId: String = "",
    val mode: String = "TWO_PLAYER",
    val playStyle: String = "RANDOM",
    val status: String = "WAITING",
    val seasonId: String = "",
    val tournamentId: String? = null,
    val seatCount: Long = 2L,
    val memberUids: List<String> = emptyList(),
    val seatLabels: List<String> = emptyList(),
    val seatKinds: List<String> = emptyList(),
    val scores: List<Long> = emptyList(),
    val turnIndex: Long = 0L,
    val dealerIndex: Long = 0L,
    val phase: String = "DISCARD",
    val deckOrder: List<Long> = emptyList(),
    val hands: Map<String, List<Long>> = emptyMap(),
    val crib: List<Long> = emptyList(),
    val starter: Long = -1L,
    val playPile: List<Long> = emptyList(),
    val playTotal: Long = 0L,
    val passedSeats: List<Long> = emptyList(),
    val winnerIndex: Long = -1L,
    val lastAction: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TournamentDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val format: String = "SOLO",
    val mode: String = "TWO_PLAYER",
    val status: String = "OPEN",
    val seasonId: String = "",
    val hostId: String = "",
    val maxEntries: Long = 4L,
    val entryIds: List<String> = emptyList(),
    val entryNames: List<String> = emptyList(),
    val participantUids: List<String> = emptyList(),
    val roundOneResults: List<Long> = emptyList(),
    val roundTwoResults: List<Long> = emptyList(),
    val finalWinnerId: String? = null,
    val finalWinnerName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
