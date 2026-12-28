package com.example.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.game.BoardStyle
import com.example.game.CardBackStyle
import com.example.game.CustomizationCatalog
import com.example.game.PegStyle
import com.example.game.PlayingCard
import com.example.ui.theme.BrassLight
import com.example.ui.theme.BurnishedBrass
import com.example.ui.theme.CardBackEmerald
import com.example.ui.theme.CardBlackSuit
import com.example.ui.theme.CardIvory
import com.example.ui.theme.CardRedSuit
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.PegBrass
import com.example.ui.theme.PegCrimson
import com.example.ui.theme.PegHarbor
import com.example.ui.theme.WalnutDark
import com.example.ui.theme.WalnutLight
import com.example.ui.theme.WalnutMid

@Composable
fun AsyncBannerImage(
    @DrawableRes resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun PlayingCardView(
    card: PlayingCard,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val width: Dp = if (compact) 46.dp else 62.dp
    val height: Dp = if (compact) 64.dp else 88.dp
    val lift by animateDpAsState(
        targetValue = if (selected) (-12).dp else 0.dp,
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.7f),
        label = "card_lift"
    )
    val suitColor = if (card.suit.isRed) CardRedSuit else CardBlackSuit
    val borderColor = if (selected) BurnishedBrass else Color(0xFFD6CCBA)

    Surface(
        shape = RoundedCornerShape(if (compact) 8.dp else 11.dp),
        color = CardIvory,
        shadowElevation = if (selected) 8.dp else 3.dp,
        border = BorderStroke(if (selected) 2.2.dp else 1.dp, borderColor),
        modifier = modifier
            .offset(y = lift)
            .size(width = width, height = height)
            .alpha(if (enabled) 1f else 0.48f)
            .then(
                if (onClick != null && enabled) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (compact) 3.dp else 5.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = card.rankLabel,
                    color = suitColor,
                    fontSize = if (compact) 11.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = if (compact) 11.sp else 14.sp
                )
                Text(
                    text = card.suit.symbol,
                    color = suitColor,
                    fontSize = if (compact) 10.sp else 12.sp,
                    lineHeight = if (compact) 10.sp else 12.sp
                )
            }

            Text(
                text = card.suit.symbol,
                color = suitColor.copy(alpha = 0.92f),
                fontSize = if (compact) 20.sp else 28.sp,
                modifier = Modifier.align(Alignment.Center)
            )

            Text(
                text = card.rankLabel,
                color = suitColor.copy(alpha = 0.65f),
                fontSize = if (compact) 9.sp else 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}

@Composable
fun CardBackView(
    modifier: Modifier = Modifier,
    width: Dp = 44.dp,
    height: Dp = 62.dp,
    style: CardBackStyle = CustomizationCatalog.cardBackById(CustomizationCatalog.DEFAULT_CARD_BACK_ID)
) {
    StyledCardBack(
        style = style,
        width = width,
        height = height,
        modifier = modifier
    )
}

@Composable
fun CribbageBoardView(
    trackLabels: List<String>,
    scores: List<Int>,
    prevScores: List<Int>,
    targetScore: Int = 121,
    boardStyle: BoardStyle = CustomizationCatalog.boardById(CustomizationCatalog.DEFAULT_BOARD_ID),
    userPegStyle: PegStyle = CustomizationCatalog.pegById(CustomizationCatalog.DEFAULT_PEG_ID),
    modifier: Modifier = Modifier
) {
    StyledCribbageBoard(
        boardStyle = boardStyle,
        userPeg = userPegStyle,
        trackLabels = trackLabels,
        scores = scores,
        prevScores = prevScores,
        targetScore = targetScore,
        modifier = modifier
    )
}

@Composable
fun PillBadge(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        modifier = modifier
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
fun HeroBannerCard(
    @DrawableRes imageRes: Int,
    eyebrow: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(EmeraldDeep)
    ) {
        AsyncBannerImage(
            resId = imageRes,
            contentDescription = title,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xE80A251B),
                            Color(0xAA0C3527),
                            Color(0x330C3527)
                        )
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                PillBadge(
                    text = eyebrow,
                    containerColor = BurnishedBrass.copy(alpha = 0.28f),
                    contentColor = BrassLight
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color(0xFFFBF8F0)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFDDE6E0),
                    maxLines = 2
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            }
        }
    }
}
