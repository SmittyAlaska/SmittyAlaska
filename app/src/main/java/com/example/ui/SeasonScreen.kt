package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PublicPlayerDoc
import com.example.data.TeamDoc
import com.example.data.UiState
import com.example.data.UserProfileDoc
import com.example.game.SeasonCalendar
import com.example.ui.theme.BrassLight
import com.example.ui.theme.BurnishedBrass
import com.example.ui.theme.EmeraldBaize
import com.example.ui.theme.WalnutDark

@Composable
fun SeasonScreen(
    seasonInfo: SeasonCalendar.SeasonInfo,
    profileState: UiState<UserProfileDoc?>,
    soloLeaderboardState: UiState<List<PublicPlayerDoc>>,
    teamsState: UiState<List<TeamDoc>>,
    currentUserId: String,
    isBusy: Boolean,
    onCreateTeam: (String, String, (Boolean) -> Unit) -> Unit,
    onJoinTeam: (TeamDoc) -> Unit,
    modifier: Modifier = Modifier
) {
    var showTeamTrack by remember { mutableStateOf(false) }
    var showCreateTeamDialog by remember { mutableStateOf(false) }

    val profile = (profileState as? UiState.Success)?.data
    val soloBoard = (soloLeaderboardState as? UiState.Success)?.data.orEmpty()
    val teams = (teamsState as? UiState.Success)?.data.orEmpty()
    val myTeam = teams.firstOrNull { currentUserId in it.memberUids }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HeroBannerCard(
                imageRes = R.drawable.img_season_banner_1798476118935,
                eyebrow = "45-DAY SEASON · DAY ${seasonInfo.currentDay}",
                title = seasonInfo.title,
                subtitle = "${seasonInfo.daysRemaining} days remaining before rank reset.",
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BurnishedBrass,
                        contentColor = WalnutDark
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${seasonInfo.daysRemaining}d",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "LEFT",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            )
        }

        // Solo vs Team track toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (!showTeamTrack) EmeraldBaize else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showTeamTrack = false }
                        .testTag("season_solo_tab")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = if (!showTeamTrack) BrassLight else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Solo Season",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (!showTeamTrack) BrassLight else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (showTeamTrack) EmeraldBaize else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showTeamTrack = true }
                        .testTag("season_team_tab")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = if (showTeamTrack) BrassLight else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Team Season",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (showTeamTrack) BrassLight else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Personal Season Tier Card
        item {
            val pts = if (showTeamTrack) (profile?.seasonTeamPoints ?: 0).toInt()
            else (profile?.seasonSoloPoints ?: 0).toInt()
            val tier = SeasonCalendar.tierForPoints(pts)
            val nextTarget = when {
                pts < 250 -> 250
                pts < 500 -> 500
                pts < 800 -> 800
                pts < 1200 -> 1200
                else -> 1200
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (showTeamTrack) "Your Team Season Tier" else "Your Solo Season Tier",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = tier,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        PillBadge(
                            text = "$pts PTS",
                            containerColor = BurnishedBrass,
                            contentColor = WalnutDark
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { (pts.toFloat() / nextTarget.toFloat()).coerceIn(0f, 1f) },
                        color = BurnishedBrass,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (pts >= 1200) "Peak Grandmaster tier reached!"
                        else "${nextTarget - pts} pts to next tier · ${seasonInfo.daysRemaining}d left in cycle",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!showTeamTrack) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Leaderboard, null, tint = BurnishedBrass, modifier = Modifier.size(18.dp))
                    Text("Solo Ladder & Season Standings", style = MaterialTheme.typography.titleMedium)
                }
            }
            if (soloBoard.isEmpty()) {
                item {
                    EmptyBoardNote("Play a match to appear on the 45-day Solo Season standings.")
                }
            } else {
                itemsIndexed(soloBoard, key = { _, p -> p.id }) { idx, player ->
                    StandingRow(
                        rank = idx + 1,
                        title = player.displayName + if (player.userId == currentUserId) " (You)" else "",
                        subtitle = "Elo ${player.soloRating} · ${player.wins}W–${player.losses}L",
                        points = "${player.seasonSoloPoints} pts",
                        highlight = player.userId == currentUserId
                    )
                }
            }
        } else {
            // Team Management Panel
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, BurnishedBrass.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (myTeam != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("YOUR PARTNERSHIP", style = MaterialTheme.typography.labelSmall, color = WalnutDark)
                                    Text("[${myTeam.tag}] ${myTeam.name}", style = MaterialTheme.typography.titleMedium, color = WalnutDark)
                                    Text(
                                        text = "Roster: ${myTeam.memberNames.joinToString(" & ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WalnutDark.copy(alpha = 0.8f)
                                    )
                                }
                                PillBadge(text = "Elo ${myTeam.teamRating}", containerColor = EmeraldBaize, contentColor = BrassLight)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Form a 2-Player Team", style = MaterialTheme.typography.titleSmall, color = WalnutDark)
                                    Text(
                                        "Team up for 2v2 ladder, Team Tournaments, and the 45-day Team Season.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WalnutDark.copy(alpha = 0.8f)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = { showCreateTeamDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldBaize, contentColor = BrassLight),
                                    modifier = Modifier.testTag("create_team_button")
                                ) {
                                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Create")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Groups, null, tint = BurnishedBrass, modifier = Modifier.size(18.dp))
                    Text("2v2 Team Season Standings", style = MaterialTheme.typography.titleMedium)
                }
            }

            if (teams.isEmpty()) {
                item {
                    EmptyBoardNote("No teams registered yet for ${seasonInfo.title}. Create the first 2-player squad!")
                }
            } else {
                itemsIndexed(teams, key = { _, t -> t.id }) { idx, team ->
                    val canJoin = myTeam == null && team.memberUids.size == 1 && currentUserId !in team.memberUids
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StandingRow(
                            rank = idx + 1,
                            title = "[${team.tag}] ${team.name}",
                            subtitle = "Elo ${team.teamRating} · ${team.wins}W–${team.losses}L · ${team.memberNames.joinToString(" & ")}",
                            points = "${team.seasonPoints} pts",
                            highlight = currentUserId in team.memberUids
                        )
                        if (canJoin) {
                            OutlinedButton(
                                enabled = !isBusy,
                                onClick = { onJoinTeam(team) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Join ${team.name} as Partner")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateTeamDialog) {
        var name by remember { mutableStateOf("") }
        var tag by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateTeamDialog = false },
            title = { Text("Create 2-Player Team") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 40) name = it },
                        label = { Text("Team Name") },
                        placeholder = { Text("Brass Knights") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tag,
                        onValueChange = { if (it.length <= 6) tag = it.uppercase() },
                        label = { Text("Tag (2–6 letters)") },
                        placeholder = { Text("BRS") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy && name.trim().length >= 2 && tag.trim().length >= 2,
                    onClick = {
                        onCreateTeam(name.trim(), tag.trim()) { ok ->
                            if (ok) showCreateTeamDialog = false
                        }
                    }
                ) {
                    Text("Create Team")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateTeamDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StandingRow(
    rank: Int,
    title: String,
    subtitle: String,
    points: String,
    highlight: Boolean
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (highlight) BurnishedBrass else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (rank <= 3) BurnishedBrass else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(30.dp)
                )
                if (rank == 1) {
                    Icon(Icons.Rounded.Star, null, tint = BurnishedBrass, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Column {
                    Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(points, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EmptyBoardNote(message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(18.dp)
        )
    }
}
