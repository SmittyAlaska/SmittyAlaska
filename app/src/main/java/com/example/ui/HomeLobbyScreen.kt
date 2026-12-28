package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.TableBar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.MatchRecordDoc
import com.example.data.UiState
import com.example.data.UserProfileDoc
import com.example.game.GameMode
import com.example.game.PlayStyle
import com.example.game.PlayerCosmetics
import com.example.game.SeasonCalendar
import com.example.ui.theme.BrassLight
import com.example.ui.theme.BurnishedBrass
import com.example.ui.theme.EmeraldBaize
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.OxbloodCrimson
import com.example.ui.theme.WalnutDark

@Composable
fun HomeLobbyScreen(
    profileState: UiState<UserProfileDoc?>,
    historyState: UiState<List<MatchRecordDoc>>,
    seasonInfo: SeasonCalendar.SeasonInfo,
    cosmetics: PlayerCosmetics = PlayerCosmetics(),
    onDealMatch: (GameMode, PlayStyle, List<Boolean>) -> Unit,
    onOpenTables: () -> Unit,
    onOpenSeason: () -> Unit,
    onOpenTournaments: () -> Unit,
    onOpenStyle: () -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data
    var selectedMode by remember { mutableStateOf(GameMode.TWO_PLAYER) }
    var selectedStyle by remember { mutableStateOf(PlayStyle.RANDOM) }
    // Seat 0 is always current human player; seats 1..3 configurable Human (pass-and-play) or Bot
    val humanSeatFlags = remember { mutableStateListOf(true, false, false, false) }

    val history = (historyState as? UiState.Success)?.data.orEmpty().take(5)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pegline Cribbage",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Welcome back, ${profile?.displayName ?: "Player"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Sign out",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            HeroBannerCard(
                imageRes = R.drawable.img_parlor_hero_1798476119988,
                eyebrow = "DAY ${seasonInfo.currentDay} OF 45",
                title = seasonInfo.title,
                subtitle = "${seasonInfo.daysRemaining} days left in solo & team seasons.",
                modifier = Modifier
                    .clickable(onClick = onOpenSeason)
                    .testTag("season_hero_card"),
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BurnishedBrass,
                        contentColor = WalnutDark
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Season",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Solo Elo",
                    value = "${profile?.soloRating ?: 1200}",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Team Elo",
                    value = "${profile?.teamRating ?: 1200}",
                    accent = BurnishedBrass,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Season Pts",
                    value = "${(profile?.seasonSoloPoints ?: 0) + (profile?.seasonTeamPoints ?: 0)}",
                    accent = OxbloodCrimson,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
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
                        Text(
                            text = "Table Format",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        PillBadge(
                            text = selectedMode.shortLabel,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GameMode.entries.forEach { mode ->
                            val active = mode == selectedMode
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) EmeraldBaize else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (active) BorderStroke(1.5.dp, BrassLight) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        selectedMode = mode
                                        if (mode == GameMode.FOUR_PLAYER_TEAMS && selectedStyle == PlayStyle.TOURNAMENT) {
                                            selectedStyle = PlayStyle.TEAM_TOURNAMENT
                                        }
                                    }
                                    .testTag("mode_${mode.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = mode.shortLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (active) BrassLight else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when (mode) {
                                            GameMode.TWO_PLAYER -> "Duel"
                                            GameMode.THREE_PLAYER -> "PvPvP"
                                            GameMode.FOUR_PLAYER_TEAMS -> "2Pv2P"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = selectedMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Seats (Tap to toggle Human / Bot)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (seat in 0 until selectedMode.seatCount) {
                            val isYou = seat == 0
                            val isHuman = isYou || humanSeatFlags[seat]
                            val teamTag = if (selectedMode == GameMode.FOUR_PLAYER_TEAMS) {
                                if (seat % 2 == 0) " · Team Brass" else " · Team Crimson"
                            } else {
                                ""
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (!isYou) {
                                            Modifier.clickable { humanSeatFlags[seat] = !humanSeatFlags[seat] }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .testTag("seat_toggle_$seat")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (isHuman) Icons.Rounded.Person else Icons.Rounded.SmartToy,
                                            contentDescription = null,
                                            tint = if (isHuman) EmeraldBright else BurnishedBrass,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = (if (isYou) "${profile?.displayName ?: "You"} (Host)" else "Seat ${seat + 1}") + teamTag,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    PillBadge(
                                        text = if (isYou) "YOU" else if (isHuman) "HUMAN" else "BOT",
                                        containerColor = if (isHuman) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = if (isHuman) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Play Style",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))

                    val stylesRow1 = listOf(PlayStyle.RANDOM, PlayStyle.LADDER)
                    val stylesRow2 = listOf(PlayStyle.TOURNAMENT, PlayStyle.TEAM_TOURNAMENT)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(stylesRow1, stylesRow2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { style ->
                                    val active = style == selectedStyle
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (active) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainer,
                                        border = if (active) BorderStroke(1.5.dp, BurnishedBrass) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                selectedStyle = style
                                                if (style == PlayStyle.TEAM_TOURNAMENT) {
                                                    selectedMode = GameMode.FOUR_PLAYER_TEAMS
                                                }
                                            }
                                            .testTag("style_${style.name.lowercase()}")
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
                                            Text(
                                                text = style.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "+${style.winSeasonPoints} season pts",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (selectedStyle == PlayStyle.TOURNAMENT || selectedStyle == PlayStyle.TEAM_TOURNAMENT) {
                                onOpenTournaments()
                            } else {
                                onDealMatch(selectedMode, selectedStyle, humanSeatFlags.toList())
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldBaize,
                            contentColor = BrassLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("deal_match_button")
                    ) {
                        Icon(
                            imageVector = if (selectedStyle == PlayStyle.TOURNAMENT || selectedStyle == PlayStyle.TEAM_TOURNAMENT)
                                Icons.Rounded.Groups else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when (selectedStyle) {
                                PlayStyle.TOURNAMENT -> "Open Solo Brackets"
                                PlayStyle.TEAM_TOURNAMENT -> "Open Team Brackets"
                                else -> "Deal ${selectedMode.shortLabel} ${selectedStyle.shortLabel} Match"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenTables,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_online_tables_button")
                    ) {
                        Icon(Icons.Rounded.TableBar, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Play Online vs Humans")
                    }
                }
            }
        }

        // Table Style showcase card (100 decks · 20 pegs · 50 boards)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenStyle)
                    .testTag("open_style_studio_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StyledCardBack(
                        style = cosmetics.cardBack,
                        width = 38.dp,
                        height = 54.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = BurnishedBrass,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Table Style Studio",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${cosmetics.cardBack.name} · ${cosmetics.peg.name} · ${cosmetics.board.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Choose from 100 card backs, 20 pegs & 50 boards",
                            style = MaterialTheme.typography.labelSmall,
                            color = BurnishedBrass
                        )
                    }
                    StyledPegIcon(style = cosmetics.peg, size = 28.dp)
                }
            }
        }

        // Compact 45-day progress footer card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "45-Day Season Progress",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "${(seasonInfo.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = BurnishedBrass
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { seasonInfo.progress },
                        color = BurnishedBrass,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Solo Tier: ${SeasonCalendar.tierForPoints((profile?.seasonSoloPoints ?: 0).toInt())}  ·  Team Tier: ${SeasonCalendar.tierForPoints((profile?.seasonTeamPoints ?: 0).toInt())}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (history.isNotEmpty()) {
            item {
                Text(
                    text = "Recent Matches",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(history, key = { it.id }) { match ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = match.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "+${match.seasonPointsEarned} season pts  ·  Elo ${if (match.ratingDelta >= 0) "+${match.ratingDelta}" else match.ratingDelta}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        PillBadge(
                            text = if (match.won) "WIN" else "LOSS",
                            containerColor = if (match.won) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = if (match.won) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        } else {
            item {
                Box(modifier = Modifier.height(6.dp))
            }
        }
    }
}
