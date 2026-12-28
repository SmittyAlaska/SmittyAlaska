package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BoardLayoutType
import com.example.game.BoardStyle
import com.example.game.CardBackCategory
import com.example.game.CardBackStyle
import com.example.game.CustomizationCatalog
import com.example.game.PegCategory
import com.example.game.PegStyle
import com.example.game.PlayerCosmetics
import com.example.ui.theme.BrassLight
import com.example.ui.theme.BurnishedBrass
import com.example.ui.theme.EmeraldBaize
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.WalnutDark

enum class CosmeticTab(val label: String) {
    CARDS("Cards (100)"),
    PEGS("Pegs (20)"),
    BOARDS("Boards (50)")
}

@Composable
fun CustomizationScreen(
    cosmetics: PlayerCosmetics,
    onSelectCardBack: (String) -> Unit,
    onSelectPeg: (String) -> Unit,
    onSelectBoard: (String) -> Unit,
    onRandomize: () -> Unit,
    initialTab: CosmeticTab = CosmeticTab.CARDS,
    compactHeader: Boolean = false,
    modifier: Modifier = Modifier
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCardCategory by remember { mutableStateOf<CardBackCategory?>(null) }
    var selectedPegCategory by remember { mutableStateOf<PegCategory?>(null) }
    var selectedBoardLayout by remember { mutableStateOf<BoardLayoutType?>(null) }

    val equippedCard = cosmetics.cardBack
    val equippedPeg = cosmetics.peg
    val equippedBoard = cosmetics.board

    val filteredCards by remember(searchQuery, selectedCardCategory) {
        derivedStateOf {
            val q = searchQuery.trim().removePrefix("#").lowercase()
            CustomizationCatalog.cardBacks.filter { item ->
                val catOk = selectedCardCategory == null || item.category == selectedCardCategory
                val qOk = q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.category.displayName.lowercase().contains(q) ||
                    item.number.toString() == q
                catOk && qOk
            }
        }
    }

    val filteredPegs by remember(searchQuery, selectedPegCategory) {
        derivedStateOf {
            val q = searchQuery.trim().removePrefix("#").lowercase()
            CustomizationCatalog.pegs.filter { item ->
                val catOk = selectedPegCategory == null || item.category == selectedPegCategory
                val qOk = q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.category.displayName.lowercase().contains(q) ||
                    item.number.toString() == q
                catOk && qOk
            }
        }
    }

    val filteredBoards by remember(searchQuery, selectedBoardLayout) {
        derivedStateOf {
            val q = searchQuery.trim().removePrefix("#").lowercase()
            CustomizationCatalog.boards.filter { item ->
                val layoutOk = selectedBoardLayout == null || item.layout == selectedBoardLayout
                val qOk = q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.family.displayName.lowercase().contains(q) ||
                    item.layout.displayName.lowercase().contains(q) ||
                    item.number.toString() == q
                layoutOk && qOk
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(if (compactHeader) 4.dp else 14.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (compactHeader) "Table Style" else "Parlor Studio",
                    style = if (compactHeader) MaterialTheme.typography.headlineSmall
                    else MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "100 decks · 20 pegs · 50 boards",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, BurnishedBrass.copy(alpha = 0.5f)),
                modifier = Modifier
                    .clickable(onClick = onRandomize)
                    .testTag("randomize_cosmetics_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle style",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Shuffle",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Live preview showcase card
        LiveCosmeticPreviewCard(
            cardBack = equippedCard,
            peg = equippedPeg,
            board = equippedBoard
        )

        Spacer(Modifier.height(12.dp))

        // 3-section switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CosmeticTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) EmeraldBaize else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) BrassLight else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable {
                            activeTab = tab
                            searchQuery = ""
                        }
                        .testTag("style_tab_${tab.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) BrassLight else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            placeholder = {
                Text(
                    text = when (activeTab) {
                        CosmeticTab.CARDS -> "Search decks or #1–100..."
                        CosmeticTab.PEGS -> "Search pegs or #1–20..."
                        CosmeticTab.BOARDS -> "Search boards, layouts, or #1–50..."
                    },
                    maxLines = 1
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("style_search_input")
        )

        Spacer(Modifier.height(8.dp))

        // Category / Layout Filter Chips
        when (activeTab) {
            CosmeticTab.CARDS -> {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = selectedCardCategory == null,
                            onClick = { selectedCardCategory = null },
                            label = { Text("All (100)") },
                            colors = styleFilterChipColors()
                        )
                    }
                    items(CardBackCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCardCategory == cat,
                            onClick = {
                                selectedCardCategory = if (selectedCardCategory == cat) null else cat
                            },
                            label = { Text(cat.displayName) },
                            colors = styleFilterChipColors()
                        )
                    }
                }
            }
            CosmeticTab.PEGS -> {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = selectedPegCategory == null,
                            onClick = { selectedPegCategory = null },
                            label = { Text("All (20)") },
                            colors = styleFilterChipColors()
                        )
                    }
                    items(PegCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedPegCategory == cat,
                            onClick = {
                                selectedPegCategory = if (selectedPegCategory == cat) null else cat
                            },
                            label = { Text(cat.displayName) },
                            colors = styleFilterChipColors()
                        )
                    }
                }
            }
            CosmeticTab.BOARDS -> {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = selectedBoardLayout == null,
                            onClick = { selectedBoardLayout = null },
                            label = { Text("All (50)") },
                            colors = styleFilterChipColors()
                        )
                    }
                    items(BoardLayoutType.entries) { layout ->
                        FilterChip(
                            selected = selectedBoardLayout == layout,
                            onClick = {
                                selectedBoardLayout = if (selectedBoardLayout == layout) null else layout
                            },
                            label = { Text(layout.shortLabel) },
                            colors = styleFilterChipColors()
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Gallery Grid
        when (activeTab) {
            CosmeticTab.CARDS -> {
                if (filteredCards.isEmpty()) {
                    EmptyCosmeticSearchState(onReset = {
                        searchQuery = ""
                        selectedCardCategory = null
                    })
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 104.dp),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(filteredCards, key = { it.id }) { card ->
                            CardBackTile(
                                style = card,
                                equipped = card.id == equippedCard.id,
                                onClick = { onSelectCardBack(card.id) }
                            )
                        }
                    }
                }
            }
            CosmeticTab.PEGS -> {
                if (filteredPegs.isEmpty()) {
                    EmptyCosmeticSearchState(onReset = {
                        searchQuery = ""
                        selectedPegCategory = null
                    })
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 108.dp),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(filteredPegs, key = { it.id }) { peg ->
                            PegTile(
                                style = peg,
                                equipped = peg.id == equippedPeg.id,
                                onClick = { onSelectPeg(peg.id) }
                            )
                        }
                    }
                }
            }
            CosmeticTab.BOARDS -> {
                if (filteredBoards.isEmpty()) {
                    EmptyCosmeticSearchState(onReset = {
                        searchQuery = ""
                        selectedBoardLayout = null
                    })
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 160.dp),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(filteredBoards, key = { it.id }) { board ->
                            BoardTile(
                                style = board,
                                userPeg = equippedPeg,
                                equipped = board.id == equippedBoard.id,
                                onClick = { onSelectBoard(board.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun styleFilterChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = EmeraldBaize,
    selectedLabelColor = BrassLight
)

@Composable
private fun LiveCosmeticPreviewCard(
    cardBack: CardBackStyle,
    peg: PegStyle,
    board: BoardStyle
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = EmeraldDeep,
        border = BorderStroke(1.5.dp, BurnishedBrass.copy(alpha = 0.65f)),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(EmeraldDeep, EmeraldBaize, EmeraldDeep)))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Fanned card backs preview
                    Box(modifier = Modifier.width(66.dp).height(64.dp), contentAlignment = Alignment.Center) {
                        StyledCardBack(
                            style = cardBack,
                            width = 40.dp,
                            height = 56.dp,
                            modifier = Modifier
                                .offset(x = (-9).dp, y = 2.dp)
                                .rotate(-12f)
                        )
                        StyledCardBack(
                            style = cardBack,
                            width = 40.dp,
                            height = 56.dp,
                            modifier = Modifier
                                .offset(x = 9.dp, y = 0.dp)
                                .rotate(8f)
                        )
                    }

                    // Active board preview
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StyledCribbageBoard(
                            boardStyle = board,
                            userPeg = peg,
                            trackLabels = listOf("You", "Opp"),
                            scores = listOf(84, 67),
                            prevScores = listOf(72, 58),
                            compactPreview = true
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StyledPegIcon(style = peg, size = 20.dp)
                            Text(
                                text = "Deck #${cardBack.number} · Peg #${peg.number} · Board #${board.number}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardBackTile(
    style: CardBackStyle,
    equipped: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (equipped) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (equipped) 2.dp else 1.dp,
            color = if (equipped) BurnishedBrass else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("card_back_${style.id}")
    ) {
        Box(modifier = Modifier.padding(10.dp)) {
            if (equipped) {
                EquippedCheckDot(modifier = Modifier.align(Alignment.TopEnd))
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "#${style.number.toString().padStart(3, '0')}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (equipped) BurnishedBrass else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start)
                )
                StyledCardBack(style = style, width = 52.dp, height = 72.dp)
                Text(
                    text = style.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 13.sp
                )
            }
        }
    }
}

@Composable
private fun PegTile(
    style: PegStyle,
    equipped: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (equipped) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (equipped) 2.dp else 1.dp,
            color = if (equipped) BurnishedBrass else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("peg_${style.id}")
    ) {
        Box(modifier = Modifier.padding(10.dp)) {
            if (equipped) {
                EquippedCheckDot(modifier = Modifier.align(Alignment.TopEnd))
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "#${style.number.toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (equipped) BurnishedBrass else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start)
                )
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(EmeraldDeep.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    StyledPegIcon(style = style, size = 40.dp)
                }
                Text(
                    text = style.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = style.category.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BoardTile(
    style: BoardStyle,
    userPeg: PegStyle,
    equipped: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (equipped) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (equipped) 2.dp else 1.dp,
            color = if (equipped) BurnishedBrass else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("board_${style.id}")
    ) {
        Box(modifier = Modifier.padding(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#${style.number.toString().padStart(2, '0')} · ${style.layout.shortLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (equipped) BurnishedBrass else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    if (equipped) {
                        EquippedCheckDot()
                    }
                }
                StyledCribbageBoard(
                    boardStyle = style,
                    userPeg = userPeg,
                    trackLabels = listOf("You", "Opp"),
                    scores = listOf(78, 54),
                    prevScores = listOf(66, 48),
                    compactPreview = true
                )
                Text(
                    text = style.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EquippedCheckDot(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(BurnishedBrass),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "Equipped",
            tint = WalnutDark,
            modifier = Modifier.size(13.dp)
        )
    }
}

@Composable
private fun EmptyCosmeticSearchState(onReset: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Palette,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(36.dp)
        )
        Text(
            text = "No matching styles found.",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier
                .height(48.dp)
                .clickable(onClick = onReset)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "Reset filters",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}
