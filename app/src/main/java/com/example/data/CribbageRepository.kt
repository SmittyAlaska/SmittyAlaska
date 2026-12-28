package com.example.data

import com.example.game.CribbageMatchState
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.PlayStyle
import com.example.game.PlayingCard
import com.example.game.SeatKind
import com.example.game.SeasonCalendar
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class CribbageRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun seasonId(): String = SeasonCalendar.currentSeason().seasonId

    suspend fun ensureUserProfile(): Result<UserProfileDoc> {
        var path = "users"
        return try {
            val user = auth.currentUser ?: error("Not signed in")
            val uid = user.uid
            val activeSeason = seasonId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val snap = ref.get().await()
            val fallbackName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Parlor Player").take(50)
            if (!snap.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", fallbackName)
                    user.photoUrl?.toString()?.take(500)?.let { put("photoUrl", it) }
                    put("soloRating", 1200L)
                    put("soloWins", 0L)
                    put("soloLosses", 0L)
                    put("teamRating", 1200L)
                    put("teamWins", 0L)
                    put("teamLosses", 0L)
                    put("seasonSoloPoints", 0L)
                    put("seasonTeamPoints", 0L)
                    put("currentSeasonId", activeSeason)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
                syncPublicPlayer(
                    uid = uid,
                    displayName = fallbackName,
                    soloRating = 1200L,
                    seasonSoloPoints = 0L,
                    seasonId = activeSeason,
                    wins = 0L,
                    losses = 0L
                )
                val fresh = ref.get().await().toObject(UserProfileDoc::class.java, est)
                    ?: UserProfileDoc(id = uid, userId = uid, displayName = fallbackName, currentSeasonId = activeSeason)
                Result.success(fresh)
            } else {
                val existing = snap.toObject(UserProfileDoc::class.java, est)
                    ?: UserProfileDoc(id = uid, userId = uid, displayName = fallbackName, currentSeasonId = activeSeason)
                // Season rollover check
                if (existing.currentSeasonId != activeSeason) {
                    ref.update(
                        mapOf(
                            "currentSeasonId" to activeSeason,
                            "seasonSoloPoints" to 0L,
                            "seasonTeamPoints" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    syncPublicPlayer(
                        uid = uid,
                        displayName = existing.displayName,
                        soloRating = existing.soloRating,
                        seasonSoloPoints = 0L,
                        seasonId = activeSeason,
                        wins = existing.soloWins,
                        losses = existing.soloLosses
                    )
                    Result.success(
                        existing.copy(
                            currentSeasonId = activeSeason,
                            seasonSoloPoints = 0L,
                            seasonTeamPoints = 0L
                        )
                    )
                } else {
                    syncPublicPlayer(
                        uid = uid,
                        displayName = existing.displayName,
                        soloRating = existing.soloRating,
                        seasonSoloPoints = existing.seasonSoloPoints,
                        seasonId = activeSeason,
                        wins = existing.soloWins,
                        losses = existing.soloLosses
                    )
                    Result.success(existing)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncPublicPlayer(
        uid: String,
        displayName: String,
        soloRating: Long,
        seasonSoloPoints: Long,
        seasonId: String,
        wins: Long,
        losses: Long
    ) {
        val safeName = displayName.trim().ifBlank { "Player" }.take(50)
        db.collection("public_players").document(uid).set(
            mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "soloRating" to soloRating.coerceIn(0L, 4000L),
                "seasonSoloPoints" to seasonSoloPoints.coerceAtLeast(0L),
                "seasonId" to seasonId.take(64),
                "wins" to wins.coerceAtLeast(0L),
                "losses" to losses.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    fun observeProfile(userId: String): Flow<UserProfileDoc?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId).snapshots()
                .map { it.toObject(UserProfileDoc::class.java, est) }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeMatchHistory(userId: String): Flow<List<MatchRecordDoc>> = flow {
        val path = "users/$userId/match_history"
        emitAll(
            db.collection("users").document(userId).collection("match_history")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRecordDoc::class.java, est)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeSoloLeaderboard(userId: String): Flow<List<PublicPlayerDoc>> = flow {
        val activeSeason = seasonId()
        val path = "public_players"
        emitAll(
            db.collection("public_players")
                .whereEqualTo("seasonId", activeSeason)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicPlayerDoc::class.java, est)
                        .sortedWith(compareByDescending<PublicPlayerDoc> { it.seasonSoloPoints }.thenByDescending { it.soloRating })
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeTeams(userId: String): Flow<List<TeamDoc>> = flow {
        val activeSeason = seasonId()
        val path = "teams"
        emitAll(
            db.collection("teams")
                .whereEqualTo("seasonId", activeSeason)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamDoc::class.java, est)
                        .sortedWith(compareByDescending<TeamDoc> { it.seasonPoints }.thenByDescending { it.teamRating })
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeWaitingRooms(userId: String): Flow<List<GameRoomDoc>> = flow {
        val path = "game_rooms"
        emitAll(
            db.collection("game_rooms")
                .whereEqualTo("status", "WAITING")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameRoomDoc::class.java, est)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMyRooms(userId: String): Flow<List<GameRoomDoc>> = flow {
        val path = "game_rooms"
        emitAll(
            db.collection("game_rooms")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameRoomDoc::class.java, est)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeTournaments(userId: String): Flow<List<TournamentDoc>> = flow {
        val activeSeason = seasonId()
        val path = "tournaments"
        emitAll(
            db.collection("tournaments")
                .whereEqualTo("seasonId", activeSeason)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentDoc::class.java, est)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun recordMatchOutcome(
        profile: UserProfileDoc,
        mode: GameMode,
        playStyle: PlayStyle,
        won: Boolean,
        playerScore: Int,
        bestOpponentScore: Int,
        ratingDelta: Int,
        seasonPointsEarned: Int,
        summary: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val activeSeason = seasonId()
            val userRef = db.collection("users").document(uid)
            val isTeamGame = mode == GameMode.FOUR_PLAYER_TEAMS || playStyle == PlayStyle.TEAM_TOURNAMENT
            val newSoloRating = if (!isTeamGame) (profile.soloRating + ratingDelta).coerceIn(0L, 4000L) else profile.soloRating
            val newTeamRating = if (isTeamGame) (profile.teamRating + ratingDelta).coerceIn(0L, 4000L) else profile.teamRating
            val newSoloWins = profile.soloWins + if (!isTeamGame && won) 1L else 0L
            val newSoloLosses = profile.soloLosses + if (!isTeamGame && !won) 1L else 0L
            val newTeamWins = profile.teamWins + if (isTeamGame && won) 1L else 0L
            val newTeamLosses = profile.teamLosses + if (isTeamGame && !won) 1L else 0L
            val newSeasonSolo = profile.seasonSoloPoints + if (!isTeamGame) seasonPointsEarned.toLong() else 0L
            val newSeasonTeam = profile.seasonTeamPoints + if (isTeamGame) seasonPointsEarned.toLong() else 0L

            path = userRef.path
            userRef.update(
                mapOf(
                    "soloRating" to newSoloRating,
                    "soloWins" to newSoloWins,
                    "soloLosses" to newSoloLosses,
                    "teamRating" to newTeamRating,
                    "teamWins" to newTeamWins,
                    "teamLosses" to newTeamLosses,
                    "seasonSoloPoints" to newSeasonSolo,
                    "seasonTeamPoints" to newSeasonTeam,
                    "currentSeasonId" to activeSeason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val matchRef = userRef.collection("match_history").document()
            path = matchRef.path
            matchRef.set(
                mapOf(
                    "mode" to mode.name,
                    "playStyle" to playStyle.name,
                    "seasonId" to activeSeason,
                    "won" to won,
                    "playerScore" to playerScore.coerceIn(0, 200).toLong(),
                    "bestOpponentScore" to bestOpponentScore.coerceIn(0, 200).toLong(),
                    "ratingDelta" to ratingDelta.coerceIn(-200, 200).toLong(),
                    "seasonPointsEarned" to seasonPointsEarned.coerceIn(0, 500).toLong(),
                    "summary" to summary.take(140),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncPublicPlayer(
                uid = uid,
                displayName = profile.displayName,
                soloRating = newSoloRating,
                seasonSoloPoints = newSeasonSolo,
                seasonId = activeSeason,
                wins = newSoloWins,
                losses = newSoloLosses
            )

            if (isTeamGame && !profile.teamId.isNullOrBlank()) {
                val teamRef = db.collection("teams").document(profile.teamId)
                val teamSnap = teamRef.get().await()
                if (teamSnap.exists()) {
                    val t = teamSnap.toObject(TeamDoc::class.java, est)
                    if (t != null && uid in t.memberUids) {
                        teamRef.update(
                            mapOf(
                                "teamRating" to (t.teamRating + ratingDelta).coerceIn(0L, 4000L),
                                "seasonPoints" to (t.seasonPoints + seasonPointsEarned).coerceAtLeast(0L),
                                "wins" to t.wins + if (won) 1L else 0L,
                                "losses" to t.losses + if (!won) 1L else 0L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createTeam(
        name: String,
        tag: String,
        profile: UserProfileDoc
    ): Result<String> {
        var path = "teams"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(40)
            val cleanTag = tag.trim().uppercase().take(6)
            require(cleanName.length >= 2) { "Team name must be at least 2 characters." }
            require(cleanTag.length >= 2) { "Team tag must be 2 to 6 characters." }
            val activeSeason = seasonId()
            val ref = db.collection("teams").document()
            path = ref.path
            ref.set(
                mapOf(
                    "name" to cleanName,
                    "tag" to cleanTag,
                    "ownerId" to uid,
                    "memberUids" to listOf(uid),
                    "memberNames" to listOf(profile.displayName.take(30)),
                    "teamRating" to 1200L,
                    "seasonId" to activeSeason,
                    "seasonPoints" to 0L,
                    "wins" to 0L,
                    "losses" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("users").document(uid).update(
                mapOf(
                    "teamId" to ref.id,
                    "teamName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinTeam(team: TeamDoc, profile: UserProfileDoc): Result<Unit> {
        val path = "teams/${team.id}"
        return try {
            val uid = requireUserId()
            require(team.memberUids.size == 1 && uid !in team.memberUids) {
                "Team is already full or you are already a member."
            }
            db.collection("teams").document(team.id).update(
                mapOf(
                    "memberUids" to team.memberUids + uid,
                    "memberNames" to team.memberNames + profile.displayName.take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "teamId" to team.id,
                    "teamName" to team.name.take(50),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createGameRoom(
        mode: GameMode,
        playStyle: PlayStyle,
        hostName: String,
        humanSeatsCount: Int
    ): Result<String> {
        var path = "game_rooms"
        return try {
            val uid = requireUserId()
            val ref = db.collection("game_rooms").document()
            path = ref.path
            val roomCode = (1..6).map { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"[Random.nextInt(32)] }.joinToString("")
            val safeHumans = humanSeatsCount.coerceIn(1, mode.seatCount)
            val seatLabels = (0 until mode.seatCount).map { idx ->
                when {
                    idx == 0 -> hostName.ifBlank { "Host" }.take(24)
                    idx < safeHumans -> "Open Seat"
                    else -> "Bot ${idx + 1}"
                }
            }
            val seatKinds = (0 until mode.seatCount).map { idx ->
                if (idx < safeHumans) SeatKind.HUMAN.name else SeatKind.BOT.name
            }
            val status = if (safeHumans == 1) "PLAYING" else "WAITING"
            val initialDeck = PlayingCard.fullDeck().shuffled().map { it.id.toLong() }
            val handsMap = mutableMapOf<String, List<Long>>()
            var cursor = 0
            for (seat in 0 until mode.seatCount) {
                val slice = initialDeck.subList(cursor, cursor + mode.cardsPerPlayer)
                handsMap[seat.toString()] = slice
                cursor += mode.cardsPerPlayer
            }
            val restDeck = initialDeck.drop(cursor)
            ref.set(
                mapOf(
                    "roomCode" to roomCode,
                    "hostId" to uid,
                    "mode" to mode.name,
                    "playStyle" to playStyle.name,
                    "status" to status,
                    "seasonId" to seasonId(),
                    "seatCount" to mode.seatCount.toLong(),
                    "memberUids" to listOf(uid),
                    "seatLabels" to seatLabels,
                    "seatKinds" to seatKinds,
                    "scores" to List(mode.trackCount) { 0L },
                    "turnIndex" to 1L % mode.seatCount.toLong(),
                    "dealerIndex" to 0L,
                    "phase" to GamePhase.DISCARD.name,
                    "deckOrder" to restDeck,
                    "hands" to handsMap,
                    "crib" to emptyList<Long>(),
                    "starter" to -1L,
                    "playPile" to emptyList<Long>(),
                    "playTotal" to 0L,
                    "passedSeats" to emptyList<Long>(),
                    "winnerIndex" to -1L,
                    "lastAction" to if (status == "WAITING") "Waiting for players · Code $roomCode" else "Match started",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinGameRoom(room: GameRoomDoc, playerName: String): Result<Unit> {
        val path = "game_rooms/${room.id}"
        return try {
            val uid = requireUserId()
            if (uid in room.memberUids) return Result.success(Unit)
            val openSeatIdx = room.seatLabels.indexOfFirst { it == "Open Seat" }
            require(openSeatIdx >= 0) { "This table has no open human seats." }
            val updatedLabels = room.seatLabels.toMutableList().apply {
                this[openSeatIdx] = playerName.ifBlank { "Player" }.take(24)
            }
            val updatedMembers = room.memberUids + uid
            val stillOpen = updatedLabels.any { it == "Open Seat" }
            db.collection("game_rooms").document(room.id).update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "seatLabels" to updatedLabels,
                    "seatKinds" to room.seatKinds,
                    "status" to if (stillOpen) "WAITING" else "PLAYING",
                    "lastAction" to "$playerName joined seat ${openSeatIdx + 1}",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncRoomState(roomId: String, state: CribbageMatchState): Result<Unit> {
        val path = "game_rooms/$roomId"
        return try {
            requireUserId()
            val status = if (state.phase == GamePhase.FINISHED) "FINISHED" else "PLAYING"
            val handsMap = state.hands.entries.associate { (k, v) -> k.toString() to v.map { it.id.toLong() } }
            db.collection("game_rooms").document(roomId).update(
                mapOf(
                    "status" to status,
                    "phase" to state.phase.name,
                    "turnIndex" to state.turnIndex.toLong(),
                    "dealerIndex" to state.dealerIndex.toLong(),
                    "deckOrder" to state.remainingDeck.map { it.id.toLong() },
                    "hands" to handsMap,
                    "crib" to state.crib.map { it.id.toLong() },
                    "starter" to (state.starter?.id?.toLong() ?: -1L),
                    "playPile" to state.playPile.map { it.id.toLong() },
                    "playTotal" to state.playTotal.toLong(),
                    "passedSeats" to state.passedSeats.map { it.toLong() },
                    "scores" to state.scores.map { it.toLong() },
                    "winnerIndex" to state.winnerTrackIndex.toLong(),
                    "lastAction" to state.lastEvent.take(140),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createTournament(
        title: String,
        isTeamVsTeam: Boolean,
        profile: UserProfileDoc
    ): Result<String> {
        var path = "tournaments"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(60)
            require(cleanTitle.length >= 3) { "Tournament title must be at least 3 characters." }
            val entryId = if (isTeamVsTeam) (profile.teamId ?: "solo_team_$uid") else uid
            val entryName = if (isTeamVsTeam) (profile.teamName ?: "${profile.displayName}'s Pair") else profile.displayName
            val ref = db.collection("tournaments").document()
            path = ref.path
            ref.set(
                mapOf(
                    "title" to cleanTitle,
                    "format" to if (isTeamVsTeam) "TEAM_VS_TEAM" else "SOLO",
                    "mode" to if (isTeamVsTeam) GameMode.FOUR_PLAYER_TEAMS.name else GameMode.TWO_PLAYER.name,
                    "status" to "OPEN",
                    "seasonId" to seasonId(),
                    "hostId" to uid,
                    "maxEntries" to 4L,
                    "entryIds" to listOf(entryId),
                    "entryNames" to listOf(entryName.take(40)),
                    "participantUids" to listOf(uid),
                    "roundOneResults" to emptyList<Long>(),
                    "roundTwoResults" to emptyList<Long>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinTournament(tournament: TournamentDoc, profile: UserProfileDoc): Result<Unit> {
        val path = "tournaments/${tournament.id}"
        return try {
            val uid = requireUserId()
            require(tournament.status == "OPEN") { "Tournament already started." }
            require(tournament.entryIds.size < tournament.maxEntries.toInt()) { "Tournament bracket is full." }
            val isTeam = tournament.format == "TEAM_VS_TEAM"
            val entryId = if (isTeam) (profile.teamId ?: "team_$uid") else uid
            val entryName = if (isTeam) (profile.teamName ?: "${profile.displayName}'s Pair") else profile.displayName
            require(entryId !in tournament.entryIds) { "Already entered in this tournament." }

            val newIds = tournament.entryIds + entryId
            val newNames = tournament.entryNames + entryName.take(40)
            val newParticipants = (tournament.participantUids + uid).distinct()
            val full = newIds.size >= tournament.maxEntries.toInt()
            db.collection("tournaments").document(tournament.id).update(
                mapOf(
                    "entryIds" to newIds,
                    "entryNames" to newNames,
                    "participantUids" to newParticipants,
                    "status" to if (full) "ACTIVE" else "OPEN",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun fillTournamentWithBotsAndStart(tournament: TournamentDoc): Result<Unit> {
        val path = "tournaments/${tournament.id}"
        return try {
            requireUserId()
            val isTeam = tournament.format == "TEAM_VS_TEAM"
            val botPool = if (isTeam) {
                listOf("Walnut Duo", "Crimson Pair", "Emerald Jacks", "Brass Aces")
            } else {
                listOf("Arthur (Bot)", "Clara (Bot)", "Walter (Bot)", "Eleanor (Bot)")
            }
            val ids = tournament.entryIds.toMutableList()
            val names = tournament.entryNames.toMutableList()
            var idx = 0
            while (ids.size < tournament.maxEntries.toInt()) {
                ids += "bot_entry_$idx"
                names += botPool[idx % botPool.size]
                idx++
            }
            db.collection("tournaments").document(tournament.id).update(
                mapOf(
                    "entryIds" to ids,
                    "entryNames" to names,
                    "status" to "ACTIVE",
                    "roundOneResults" to listOf(0L, 0L),
                    "roundTwoResults" to listOf(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordTournamentMatchResult(
        tournamentId: String,
        round: Int,
        matchIndex: Int,
        winnerSlot: Int
    ): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            requireUserId()
            val ref = db.collection("tournaments").document(tournamentId)
            val snap = ref.get().await()
            val t = snap.toObject(TournamentDoc::class.java, est) ?: error("Tournament not found")
            if (t.status == "COMPLETED") return Result.success(Unit)

            val r1 = t.roundOneResults.toMutableList()
            while (r1.size < 2) r1.add(0L)
            val r2 = t.roundTwoResults.toMutableList()
            while (r2.size < 1) r2.add(0L)

            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (round == 1) {
                r1[matchIndex.coerceIn(0, 1)] = winnerSlot.toLong()
                // Resolve opposite semifinal bot-vs-bot match automatically if still pending
                val otherIdx = if (matchIndex == 0) 1 else 0
                if (r1[otherIdx] == 0L) r1[otherIdx] = if (Random.nextBoolean()) 1L else 2L
                updates["roundOneResults"] = r1
                updates["roundTwoResults"] = r2
            } else {
                r2[0] = winnerSlot.toLong()
                updates["roundTwoResults"] = r2
                val semi0Winner = if (r1[0] == 1L) 0 else 1
                val semi1Winner = if (r1[1] == 1L) 2 else 3
                val champIdx = if (winnerSlot == 1) semi0Winner else semi1Winner
                updates["status"] = "COMPLETED"
                updates["finalWinnerId"] = t.entryIds.getOrElse(champIdx) { "" }
                updates["finalWinnerName"] = t.entryNames.getOrElse(champIdx) { "Champion" }
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
