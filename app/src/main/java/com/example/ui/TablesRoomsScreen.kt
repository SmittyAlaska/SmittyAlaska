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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TableBar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GameRoomDoc
import com.example.data.UiState
import com.example.game.GameMode
import com.example.game.PlayStyle
import com.example.ui.theme.BrassLight
import com.example.ui.theme.BurnishedBrass
import com.example.ui.theme.EmeraldBaize
import com.example.ui.theme.WalnutDark

@Composable
fun TablesRoomsScreen(
    waitingRoomsState: UiState<List<GameRoomDoc>>,
    myRoomsState: UiState<List<GameRoomDoc>>,
    currentUserId: String,
    isBusy: Boolean,
    onHostRoom: (GameMode, PlayStyle, Int, (Boolean) -> Unit) -> Unit,
    onJoinRoom: (GameRoomDoc) -> Unit,
    onResumeRoom: (GameRoomDoc) -> Unit,
    modifier: Modifier = Modifier
) {
    var showHostDialog by remember { mutableStateOf(false) }

    val myRooms = (myRoomsState as? UiState.Success)?.data.orEmpty()
    val waitingRooms = (waitingRoomsState as? UiState.Success)?.data.orEmpty()
        .filter { room -> currentUserId !in room.memberUids }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Online Tables", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Mix humans & bots across 2P, 3P PvPvP, and 2v2 rooms.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showHostDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldBaize,
                        contentColor = BrassLight
                    ),
                    modifier = Modifier.testTag("host_room_button")
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Host")
                }
            }
        }

        if (myRooms.isNotEmpty()) {
            item {
                Text("Your Active Tables", style = MaterialTheme.typography.titleMedium)
            }
            items(myRooms, key = { "my_${it.id}" }) { room ->
                RoomCard(
                    room = room,
                    isMember = true,
                    isBusy = isBusy,
                    onAction = { onResumeRoom(room) }
                )
            }
        }

        item {
            Text("Open Lobby Tables", style = MaterialTheme.typography.titleMedium)
        }
        if (waitingRooms.isEmpty()) {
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
                        Icon(Icons.Rounded.TableBar, null, tint = BurnishedBrass, modifier = Modifier.size(38.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No open seats right now", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Host a new 2P, 3P PvPvP, or 4P Team table and share the room code with friends.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(waitingRooms, key = { "open_${it.id}" }) { room ->
                RoomCard(
                    room = room,
                    isMember = false,
                    isBusy = isBusy,
                    onAction = { onJoinRoom(room) }
                )
            }
        }
    }

    if (showHostDialog) {
        var mode by remember { mutableStateOf(GameMode.TWO_PLAYER) }
        var style by remember { mutableStateOf(PlayStyle.RANDOM) }
        var humanSeats by remember { mutableIntStateOf(2) }

        AlertDialog(
            onDismissRequest = { showHostDialog = false },
            title = { Text("Host Online Table") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Game Mode", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GameMode.entries.forEach { m ->
                            FilterChip(
                                selected = mode == m,
                                onClick = {
                                    mode = m
                                    humanSeats = humanSeats.coerceIn(1, m.seatCount)
                                },
                                label = { Text(m.shortLabel) }
                            )
                        }
                    }

                    Text("Play Style", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(PlayStyle.RANDOM, PlayStyle.LADDER).forEach { s ->
                            FilterChip(
                                selected = style == s,
                                onClick = { style = s },
                                label = { Text(s.shortLabel) }
                            )
                        }
                    }

                    Text(
                        text = "Human Seats: $humanSeats  ·  Bots: ${mode.seatCount - humanSeats}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = humanSeats.toFloat(),
                        onValueChange = { humanSeats = it.toInt().coerceIn(1, mode.seatCount) },
                        valueRange = 1f..mode.seatCount.toFloat(),
                        steps = (mode.seatCount - 2).coerceAtLeast(0)
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        onHostRoom(mode, style, humanSeats) { ok ->
                            if (ok) showHostDialog = false
                        }
                    }
                ) {
                    Text("Open Table")
                }
            },
            dismissButton = {
                TextButton(onClick = { showHostDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RoomCard(
    room: GameRoomDoc,
    isMember: Boolean,
    isBusy: Boolean,
    onAction: () -> Unit
) {
    val mode = GameMode.fromRaw(room.mode)
    val style = PlayStyle.fromRaw(room.playStyle)
    val openSeats = room.seatLabels.count { it == "Open Seat" }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${mode.displayName} · ${style.shortLabel}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Code: ${room.roomCode} · ${room.lastAction}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                PillBadge(
                    text = room.status,
                    containerColor = if (room.status == "WAITING") MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.primaryContainer,
                    contentColor = if (room.status == "WAITING") WalnutDark
                    else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                room.seatLabels.forEachIndexed { idx, label ->
                    val kind = room.seatKinds.getOrElse(idx) { "BOT" }
                    PillBadge(
                        text = if (label == "Open Seat") "OPEN" else "${label.take(8)} (${if (kind == "BOT") "B" else "H"})",
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Button(
                enabled = !isBusy && (isMember || openSeats > 0),
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isMember) EmeraldBaize else BurnishedBrass,
                    contentColor = if (isMember) BrassLight else WalnutDark
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isMember) "Open Table" else "Join Open Seat",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
