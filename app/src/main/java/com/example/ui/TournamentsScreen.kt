package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TournamentDoc
import com.example.data.UiState
import com.example.ui.theme.BrassLight
import com.example.ui.theme.BurnishedBrass
import com.example.ui.theme.EmeraldBaize
import com.example.ui.theme.WalnutDark

@Composable
fun TournamentsScreen(
    tournamentsState: UiState<List<TournamentDoc>>,
    currentUserId: String,
    isBusy: Boolean,
    onCreateTournament: (String, Boolean, (Boolean) -> Unit) -> Unit,
    onJoinTournament: (TournamentDoc) -> Unit,
    onStartWithBots: (TournamentDoc) -> Unit,
    onPlayTournamentMatch: (TournamentDoc, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var filterMode by remember { mutableStateOf("ALL") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val allTournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
    val filtered = when (filterMode) {
        "TEAM" -> allTournaments.filter { it.format == "TEAM_VS_TEAM" }
        "SOLO" -> allTournaments.filter { it.format == "SOLO" }
        else -> allTournaments
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HeroBannerCard(
                imageRes = R.drawable.img_tournament_banner_1798476118271,
                eyebrow = "BRACKET PLAY",
                title = "Tournaments",
                subtitle = "Elimination cups for solo players & 2v2 team vs team rivalries.",
                trailing = {
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurnishedBrass,
                            contentColor = WalnutDark
                        ),
                        modifier = Modifier.testTag("create_tournament_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Host", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to "All Brackets", "TEAM" to "Team vs Team", "SOLO" to "Solo").forEach { (key, label) ->
                    FilterChip(
                        selected = filterMode == key,
                        onClick = { filterMode = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = BurnishedBrass,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("No brackets yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Host a 4-team Team vs Team cup or Solo bracket to kick off this 45-day season.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { tourney ->
                TournamentCard(
                    tournament = tourney,
                    currentUserId = currentUserId,
                    isBusy = isBusy,
                    onJoin = { onJoinTournament(tourney) },
                    onStartWithBots = { onStartWithBots(tourney) },
                    onPlayMatch = { round, idx -> onPlayTournamentMatch(tourney, round, idx) }
                )
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("Parlor Team Cup") }
        var isTeamVsTeam by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Host Tournament Bracket") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 60) title = it },
                        label = { Text("Bracket Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTeamVsTeam) "Team vs Team (2v2)" else "Solo Bracket (1v1)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (isTeamVsTeam) "4 teams clash across semis & finals." else "4 players compete head-to-head.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isTeamVsTeam,
                            onCheckedChange = { isTeamVsTeam = it }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy && title.trim().length >= 3,
                    onClick = {
                        onCreateTournament(title.trim(), isTeamVsTeam) { ok ->
                            if (ok) showCreateDialog = false
                        }
                    }
                ) {
                    Text("Create Bracket")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun TournamentCard(
    tournament: TournamentDoc,
    currentUserId: String,
    isBusy: Boolean,
    onJoin: () -> Unit,
    onStartWithBots: () -> Unit,
    onPlayMatch: (Int, Int) -> Unit
) {
    val isTeam = tournament.format == "TEAM_VS_TEAM"
    val joined = currentUserId in tournament.participantUids
    val isHost = tournament.hostId == currentUserId
    val r1a = tournament.roundOneResults.getOrElse(0) { 0L }
    val r1b = tournament.roundOneResults.getOrElse(1) { 0L }
    val r2 = tournament.roundTwoResults.getOrElse(0) { 0L }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isTeam) Icons.Rounded.Groups else Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = if (isTeam) BurnishedBrass else EmeraldBaize,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = tournament.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = (if (isTeam) "Team vs Team (2v2)" else "Solo 1v1") + " · ${tournament.entryNames.size}/${tournament.maxEntries} entered",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                PillBadge(
                    text = tournament.status,
                    containerColor = when (tournament.status) {
                        "ACTIVE" -> MaterialTheme.colorScheme.primaryContainer
                        "COMPLETED" -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            }

            // Compact visual bracket slots
            if (tournament.status == "OPEN") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (slot in 0 until tournament.maxEntries.toInt().coerceAtMost(4)) {
                        val name = tournament.entryNames.getOrNull(slot)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = name ?: "Open",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (name != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!joined) {
                        Button(
                            enabled = !isBusy,
                            onClick = onJoin,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text(if (isTeam) "Enter Team" else "Join Cup") }
                    }
                    if (isHost) {
                        OutlinedButton(
                            enabled = !isBusy,
                            onClick = onStartWithBots,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Fill Bots & Start") }
                    }
                }
            } else {
                // Active / Completed Bracket Preview
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val semi1 = "${tournament.entryNames.getOrElse(0) { "Seed 1" }} vs ${tournament.entryNames.getOrElse(1) { "Seed 2" }}"
                    val semi2 = "${tournament.entryNames.getOrElse(2) { "Seed 3" }} vs ${tournament.entryNames.getOrElse(3) { "Seed 4" }}"
                    BracketRow("Semifinal 1", semi1, r1a != 0L)
                    BracketRow("Semifinal 2", semi2, r1b != 0L)
                    if (tournament.status == "COMPLETED" && !tournament.finalWinnerName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, null, tint = BurnishedBrass, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Champion: ${tournament.finalWinnerName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = WalnutDark
                                )
                            }
                        }
                    } else if (joined) {
                        val nextRound = if (r1a == 0L) 1 else 2
                        Button(
                            onClick = { onPlayMatch(nextRound, 0) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldBaize,
                                contentColor = BrassLight
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (nextRound == 1) "Play Semifinal Match" else "Play Grand Final")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BracketRow(roundLabel: String, matchup: String, finished: Boolean) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(roundLabel.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(matchup, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                text = if (finished) "DONE" else "LIVE",
                style = MaterialTheme.typography.labelSmall,
                color = if (finished) MaterialTheme.colorScheme.onSurfaceVariant else BurnishedBrass,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
