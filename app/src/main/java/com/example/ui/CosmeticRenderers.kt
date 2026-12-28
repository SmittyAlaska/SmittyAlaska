package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BoardLayoutType
import com.example.game.BoardStyle
import com.example.game.CardBackPattern
import com.example.game.CardBackStyle
import com.example.game.CustomizationCatalog
import com.example.game.PegShape
import com.example.game.PegStyle
import com.example.ui.theme.PegCrimson
import com.example.ui.theme.PegHarbor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StyledCardBack(
    style: CardBackStyle = CustomizationCatalog.cardBackById(CustomizationCatalog.DEFAULT_CARD_BACK_ID),
    width: Dp = 44.dp,
    height: Dp = 62.dp,
    modifier: Modifier = Modifier
) {
    val primary = Color(style.primaryColor)
    val secondary = Color(style.secondaryColor)
    val accent = Color(style.accentColor)
    val trim = Color(style.trimColor)
    val cornerDp = (width * 0.16f).coerceIn(5.dp, 12.dp)
    val shape = RoundedCornerShape(cornerDp)

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .shadow(3.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(primary, secondary))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val pad = (w * 0.08f).coerceAtLeast(2.dp.toPx())
            val innerRect = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = pad,
                        top = pad,
                        right = w - pad,
                        bottom = h - pad,
                        cornerRadius = CornerRadius(cornerDp.toPx() * 0.65f, cornerDp.toPx() * 0.65f)
                    )
                )
            }

            // Clip ornate pattern inside card border
            clipPath(innerRect) {
                drawCardPattern(style, accent, trim)
            }

            // Outer trim border
            drawRoundRect(
                color = trim.copy(alpha = 0.88f),
                topLeft = Offset(0.8.dp.toPx(), 0.8.dp.toPx()),
                size = Size(w - 1.6.dp.toPx(), h - 1.6.dp.toPx()),
                cornerRadius = CornerRadius(cornerDp.toPx(), cornerDp.toPx()),
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Inner hairline frame
            drawRoundRect(
                color = accent.copy(alpha = 0.58f),
                topLeft = Offset(pad, pad),
                size = Size(w - pad * 2f, h - pad * 2f),
                cornerRadius = CornerRadius(cornerDp.toPx() * 0.65f, cornerDp.toPx() * 0.65f),
                style = Stroke(width = 0.9.dp.toPx())
            )

            // Center medallion disc
            val medR = (w * 0.24f).coerceAtLeast(7.dp.toPx())
            val center = Offset(w / 2f, h / 2f)
            drawCircle(
                color = secondary.copy(alpha = 0.92f),
                radius = medR,
                center = center
            )
            drawCircle(
                color = accent.copy(alpha = 0.85f),
                radius = medR,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Text(
            text = style.centerGlyph,
            color = accent.copy(alpha = 0.94f),
            fontSize = (width.value * 0.25f).coerceIn(9f, 22f).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun DrawScope.drawCardPattern(
    style: CardBackStyle,
    accent: Color,
    trim: Color
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val v = style.variation

    when (style.pattern) {
        CardBackPattern.DIAMOND_LATTICE -> {
            val step = (w / (3.2f + (v % 4) * 0.6f)).coerceAtLeast(6f)
            var x = -h
            while (x < w + h) {
                drawLine(accent.copy(alpha = 0.28f), Offset(x, 0f), Offset(x + h, h), 0.9.dp.toPx())
                drawLine(trim.copy(alpha = 0.22f), Offset(x + h, 0f), Offset(x, h), 0.9.dp.toPx())
                x += step
            }
            if (v % 2 == 1) {
                drawCircle(accent.copy(alpha = 0.16f), w * 0.36f, Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
            }
        }
        CardBackPattern.SUNBURST -> {
            val rays = 12 + (v % 5) * 4
            val radius = (w + h) * 0.65f
            for (i in 0 until rays) {
                val angle = (i * 2.0 * PI / rays).toFloat()
                val ex = cx + cos(angle) * radius
                val ey = cy + sin(angle) * radius
                drawLine(
                    color = if (i % 2 == 0) accent.copy(alpha = 0.32f) else trim.copy(alpha = 0.2f),
                    start = Offset(cx, cy),
                    end = Offset(ex, ey),
                    strokeWidth = if (i % 2 == 0) 1.5.dp.toPx() else 0.8.dp.toPx()
                )
            }
            drawCircle(trim.copy(alpha = 0.2f), w * 0.38f, Offset(cx, cy), style = Stroke(1.dp.toPx()))
        }
        CardBackPattern.BOTANICAL_VINE -> {
            val rings = 3 + (v % 3)
            for (r in 1..rings) {
                val rx = w * (0.14f + r * 0.09f)
                val ry = h * (0.14f + r * 0.10f)
                drawOval(
                    color = accent.copy(alpha = 0.26f),
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2, ry * 2),
                    style = Stroke(1.dp.toPx())
                )
            }
            val leafCount = 4 + (v % 3) * 2
            for (i in 0 until leafCount) {
                val a = (i * 2.0 * PI / leafCount).toFloat()
                val lx = cx + cos(a) * w * 0.33f
                val ly = cy + sin(a) * h * 0.30f
                drawCircle(trim.copy(alpha = 0.35f), w * 0.08f, Offset(lx, ly))
            }
        }
        CardBackPattern.COMPASS_ROSE -> {
            val starPts = 8 + (v % 2) * 4
            val outerR = w * 0.44f
            val innerR = w * 0.16f
            val path = Path()
            for (i in 0 until starPts * 2) {
                val r = if (i % 2 == 0) outerR else innerR
                val a = (i * PI / starPts - PI / 2.0).toFloat()
                val px = cx + cos(a) * r
                val py = cy + sin(a) * r
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path, accent.copy(alpha = 0.28f))
            drawPath(path, trim.copy(alpha = 0.55f), style = Stroke(0.9.dp.toPx()))
            drawLine(accent.copy(alpha = 0.25f), Offset(0f, cy), Offset(w, cy), 0.9.dp.toPx())
            drawLine(accent.copy(alpha = 0.25f), Offset(cx, 0f), Offset(cx, h), 0.9.dp.toPx())
        }
        CardBackPattern.CHEVRON_CREST -> {
            val rows = 4 + (v % 4)
            val rowH = h / rows
            for (r in -1..rows) {
                val y = r * rowH
                val p = Path().apply {
                    moveTo(0f, y + rowH * 0.65f)
                    lineTo(cx, y)
                    lineTo(w, y + rowH * 0.65f)
                }
                drawPath(
                    p,
                    color = if (r % 2 == 0) accent.copy(alpha = 0.34f) else trim.copy(alpha = 0.26f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        CardBackPattern.ART_DECO_ARCH -> {
            val arches = 4 + (v % 3)
            for (i in 1..arches) {
                val frac = i.toFloat() / arches
                val aw = w * frac
                val ah = h * (0.45f + frac * 0.42f)
                drawArc(
                    color = if (i % 2 == 0) accent.copy(alpha = 0.36f) else trim.copy(alpha = 0.26f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - aw / 2f, h - ah * 0.72f),
                    size = Size(aw, ah),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawArc(
                    color = trim.copy(alpha = 0.22f),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - aw / 2f, -ah * 0.28f),
                    size = Size(aw, ah),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
        CardBackPattern.CELESTIAL_ORB -> {
            // Orbit ellipses
            drawOval(
                color = accent.copy(alpha = 0.32f),
                topLeft = Offset(w * 0.08f, h * 0.20f),
                size = Size(w * 0.84f, h * 0.60f),
                style = Stroke(1.dp.toPx())
            )
            drawOval(
                color = trim.copy(alpha = 0.26f),
                topLeft = Offset(w * 0.20f, h * 0.09f),
                size = Size(w * 0.60f, h * 0.82f),
                style = Stroke(0.9.dp.toPx())
            )
            // Deterministic constellation dots
            val dotCount = 10 + (v % 6)
            for (i in 0 until dotCount) {
                val px = ((i * 37 + v * 19) % 80 + 10) / 100f * w
                val py = ((i * 53 + v * 11) % 80 + 10) / 100f * h
                val r = if (i % 3 == 0) 1.9.dp.toPx() else 1.1.dp.toPx()
                drawCircle(accent.copy(alpha = 0.65f), r, Offset(px, py))
            }
        }
        CardBackPattern.HERRINGBONE -> {
            val cols = 4 + (v % 3)
            val cw = w / cols
            val rh = h / 6f
            for (c in 0 until cols) {
                for (r in 0..6) {
                    val x0 = c * cw
                    val y0 = r * rh
                    val flip = (c + r) % 2 == 0
                    val color = if (flip) accent.copy(alpha = 0.26f) else trim.copy(alpha = 0.22f)
                    drawRect(
                        color = color,
                        topLeft = Offset(x0 + 1f, y0 + 1f),
                        size = Size(cw - 2f, rh - 2f)
                    )
                }
            }
        }
        CardBackPattern.TARTAN_PLAID -> {
            val bandW = w * 0.16f
            drawRect(trim.copy(alpha = 0.30f), Offset(w * 0.16f, 0f), Size(bandW, h))
            drawRect(trim.copy(alpha = 0.30f), Offset(w * 0.68f, 0f), Size(bandW, h))
            drawRect(trim.copy(alpha = 0.28f), Offset(0f, h * 0.18f), Size(w, bandW))
            drawRect(trim.copy(alpha = 0.28f), Offset(0f, h * 0.66f), Size(w, bandW))
            val stripePositions = listOf(0.24f, 0.50f, 0.76f)
            stripePositions.forEachIndexed { idx, frac ->
                val alpha = if (idx == 1) 0.55f else 0.32f
                drawLine(accent.copy(alpha = alpha), Offset(w * frac, 0f), Offset(w * frac, h), 1.dp.toPx())
                drawLine(accent.copy(alpha = alpha), Offset(0f, h * frac), Offset(w, h * frac), 1.dp.toPx())
            }
        }
        CardBackPattern.GUILLOCHE -> {
            val loops = 6 + (v % 4)
            for (i in 0 until loops) {
                val frac = (i + 1).toFloat() / (loops + 1)
                val rx = w * (0.14f + frac * 0.38f)
                val ry = h * (0.14f + (1f - frac * 0.25f) * 0.36f)
                drawOval(
                    color = if (i % 2 == 0) accent.copy(alpha = 0.30f) else trim.copy(alpha = 0.22f),
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(0.9.dp.toPx())
                )
            }
            // Corner scrollwork dots
            listOf(
                Offset(w * 0.22f, h * 0.18f),
                Offset(w * 0.78f, h * 0.18f),
                Offset(w * 0.22f, h * 0.82f),
                Offset(w * 0.78f, h * 0.82f)
            ).forEach { corner ->
                drawCircle(accent.copy(alpha = 0.45f), 2.dp.toPx(), corner)
            }
        }
    }
}

@Composable
fun StyledPegIcon(
    style: PegStyle,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        drawSculptedPeg(
            center = Offset(this.size.width / 2f, this.size.height / 2f),
            radius = this.size.minDimension * 0.38f,
            shape = style.shape,
            bodyColor = Color(style.bodyColor),
            highlightColor = Color(style.highlightColor),
            shadowColor = Color(style.shadowColor),
            collarColor = Color(style.collarColor)
        )
    }
}

fun DrawScope.drawSculptedPeg(
    center: Offset,
    radius: Float,
    shape: PegShape,
    bodyColor: Color,
    highlightColor: Color,
    shadowColor: Color,
    collarColor: Color
) {
    // Contact shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.38f),
        radius = radius * 1.12f,
        center = Offset(center.x, center.y + radius * 0.18f)
    )

    // Base collar ring
    drawCircle(
        color = collarColor,
        radius = radius * 1.05f,
        center = center
    )

    val path = Path()
    when (shape) {
        PegShape.CLASSIC_KNOB -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(highlightColor, bodyColor, shadowColor),
                    center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                    radius = radius * 1.4f
                ),
                radius = radius * 0.9f,
                center = center
            )
            drawCircle(
                color = highlightColor.copy(alpha = 0.7f),
                radius = radius * 0.26f,
                center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f)
            )
            return
        }
        PegShape.DIAMOND -> {
            path.moveTo(center.x, center.y - radius * 1.12f)
            path.lineTo(center.x + radius * 0.96f, center.y)
            path.lineTo(center.x, center.y + radius * 1.12f)
            path.lineTo(center.x - radius * 0.96f, center.y)
            path.close()
        }
        PegShape.HEX_PRISM -> {
            for (i in 0 until 6) {
                val a = (i * PI / 3.0 - PI / 6.0).toFloat()
                val px = center.x + cos(a) * radius * 0.98f
                val py = center.y + sin(a) * radius * 0.98f
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
        }
        PegShape.STAR_FINIAL -> {
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) radius * 1.12f else radius * 0.56f
                val a = (i * PI / 5.0 - PI / 2.0).toFloat()
                val px = center.x + cos(a) * r
                val py = center.y + sin(a) * r
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
        }
        PegShape.CROWN -> {
            path.moveTo(center.x - radius * 0.85f, center.y + radius * 0.58f)
            path.lineTo(center.x - radius * 0.95f, center.y - radius * 0.42f)
            path.lineTo(center.x - radius * 0.42f, center.y - radius * 0.05f)
            path.lineTo(center.x, center.y - radius * 0.85f)
            path.lineTo(center.x + radius * 0.42f, center.y - radius * 0.05f)
            path.lineTo(center.x + radius * 0.95f, center.y - radius * 0.42f)
            path.lineTo(center.x + radius * 0.85f, center.y + radius * 0.58f)
            path.close()
        }
        PegShape.TEARDROP -> {
            path.moveTo(center.x, center.y - radius * 1.15f)
            path.cubicTo(
                center.x + radius * 1.1f, center.y - radius * 0.1f,
                center.x + radius * 0.9f, center.y + radius * 1.0f,
                center.x, center.y + radius * 0.95f
            )
            path.cubicTo(
                center.x - radius * 0.9f, center.y + radius * 1.0f,
                center.x - radius * 1.1f, center.y - radius * 0.1f,
                center.x, center.y - radius * 1.15f
            )
            path.close()
        }
        PegShape.BULLET -> {
            path.moveTo(center.x - radius * 0.68f, center.y + radius * 0.82f)
            path.lineTo(center.x - radius * 0.68f, center.y - radius * 0.1f)
            path.quadraticTo(center.x, center.y - radius * 1.25f, center.x + radius * 0.68f, center.y - radius * 0.1f)
            path.lineTo(center.x + radius * 0.68f, center.y + radius * 0.82f)
            path.close()
        }
        PegShape.ACORN -> {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(highlightColor, bodyColor, shadowColor),
                    center = Offset(center.x - radius * 0.25f, center.y - radius * 0.15f),
                    radius = radius * 1.3f
                ),
                topLeft = Offset(center.x - radius * 0.72f, center.y - radius * 0.65f),
                size = Size(radius * 1.44f, radius * 1.6f)
            )
            drawArc(
                color = collarColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(center.x - radius * 0.85f, center.y - radius * 0.95f),
                size = Size(radius * 1.7f, radius * 0.95f)
            )
            return
        }
        PegShape.RING_TOP -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(highlightColor, bodyColor, shadowColor),
                    center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f),
                    radius = radius * 1.25f
                ),
                radius = radius * 0.92f,
                center = center
            )
            drawCircle(
                color = collarColor,
                radius = radius * 0.44f,
                center = center,
                style = Stroke(width = (radius * 0.22f).coerceAtLeast(1.2f))
            )
            return
        }
        PegShape.SHIELD -> {
            path.moveTo(center.x - radius * 0.82f, center.y - radius * 0.82f)
            path.lineTo(center.x + radius * 0.82f, center.y - radius * 0.82f)
            path.lineTo(center.x + radius * 0.82f, center.y + radius * 0.05f)
            path.quadraticTo(center.x + radius * 0.55f, center.y + radius * 0.88f, center.x, center.y + radius * 1.08f)
            path.quadraticTo(center.x - radius * 0.55f, center.y + radius * 0.88f, center.x - radius * 0.82f, center.y + radius * 0.05f)
            path.close()
        }
    }

    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(highlightColor, bodyColor, shadowColor),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.28f),
            radius = radius * 1.6f
        )
    )
    drawPath(
        path = path,
        color = collarColor.copy(alpha = 0.85f),
        style = Stroke(width = (radius * 0.14f).coerceAtLeast(1f))
    )
    drawCircle(
        color = highlightColor.copy(alpha = 0.65f),
        radius = radius * 0.22f,
        center = Offset(center.x - radius * 0.24f, center.y - radius * 0.24f)
    )
}

@Composable
fun StyledCribbageBoard(
    boardStyle: BoardStyle,
    userPeg: PegStyle,
    trackLabels: List<String>,
    scores: List<Int>,
    prevScores: List<Int>,
    targetScore: Int = 121,
    compactPreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    val baseColor = Color(boardStyle.baseColor)
    val edgeColor = Color(boardStyle.edgeColor)
    val accentColor = Color(boardStyle.accentColor)
    val isLightBoard = baseColor.luminance() > 0.45f
    val primaryTextColor = if (isLightBoard) Color(0xFF1F160F) else Color(0xFFF3ECE0)
    val scoreTextColor = if (isLightBoard) Color(0xFF5A3B12) else accentColor
    val trackColors = listOf(
        Color(userPeg.bodyColor),
        PegCrimson,
        PegHarbor
    )
    val trackCount = scores.size.coerceIn(2, 3)

    Surface(
        shape = RoundedCornerShape(if (compactPreview) 12.dp else 16.dp),
        color = edgeColor,
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.65f)),
        shadowElevation = if (compactPreview) 2.dp else 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compactPreview) 8.dp else 12.dp,
                vertical = if (compactPreview) 7.dp else 10.dp
            )
        ) {
            if (!compactPreview) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    scores.forEachIndexed { idx, score ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (idx == 0) {
                                StyledPegIcon(style = userPeg, size = 14.dp)
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(trackColors[idx % trackColors.size])
                                )
                            }
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = trackLabels.getOrElse(idx) { "P${idx + 1}" },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFEAE2D2),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "$score",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                    }
                }
                Spacer(Modifier.height(7.dp))
            }

            val canvasHeight = when {
                compactPreview -> 52.dp
                trackCount == 3 -> 64.dp
                else -> 50.dp
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(canvasHeight)
            ) {
                drawBoardSurface(boardStyle, primaryTextColor)
                drawBoardTracks(
                    style = boardStyle,
                    userPeg = userPeg,
                    scores = scores,
                    prevScores = prevScores,
                    targetScore = targetScore,
                    trackColors = trackColors,
                    trackCount = trackCount,
                    compact = compactPreview
                )
            }
        }
    }
}

private fun DrawScope.drawBoardSurface(style: BoardStyle, textHint: Color) {
    val base = Color(style.baseColor)
    val edge = Color(style.edgeColor)
    val inlay = Color(style.inlayColor)
    val accent = Color(style.accentColor)
    val corner = CornerRadius(10.dp.toPx(), 10.dp.toPx())

    drawRoundRect(
        brush = Brush.verticalGradient(listOf(base, edge, base)),
        cornerRadius = corner,
        size = size
    )

    if (style.hasGrainLines) {
        val lineCount = 5
        for (i in 1..lineCount) {
            val y = size.height * (i.toFloat() / (lineCount + 1))
            val path = Path().apply {
                moveTo(0f, y)
                cubicTo(
                    size.width * 0.33f, y - 3.dp.toPx(),
                    size.width * 0.66f, y + 3.dp.toPx(),
                    size.width, y
                )
            }
            drawPath(path, inlay.copy(alpha = 0.24f), style = Stroke(width = 1.dp.toPx()))
        }
    }

    if (style.hasCenterMedallion) {
        val medR = (size.height * 0.24f).coerceAtLeast(6.dp.toPx())
        drawCircle(
            color = accent.copy(alpha = 0.16f),
            radius = medR,
            center = Offset(size.width / 2f, size.height / 2f)
        )
        drawCircle(
            color = accent.copy(alpha = 0.42f),
            radius = medR,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = 1.dp.toPx())
        )
    }

    if (style.hasCornerRivets) {
        val off = 6.dp.toPx()
        val r = 2.dp.toPx()
        listOf(
            Offset(off, off),
            Offset(size.width - off, off),
            Offset(off, size.height - off),
            Offset(size.width - off, size.height - off)
        ).forEach { pt ->
            drawCircle(accent.copy(alpha = 0.72f), r, pt)
            drawCircle(textHint.copy(alpha = 0.3f), r * 0.45f, pt)
        }
    }

    drawRoundRect(
        color = inlay.copy(alpha = 0.52f),
        cornerRadius = corner,
        style = Stroke(width = 1.dp.toPx())
    )
}

private fun DrawScope.pointOnLayout(
    layout: BoardLayoutType,
    fraction: Float,
    trackIndex: Int,
    trackCount: Int
): Offset {
    val f = fraction.coerceIn(0f, 1f)
    val padX = 14.dp.toPx()
    val padY = 9.dp.toPx()
    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
    val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
    val laneOffsetNorm = if (trackCount == 1) 0f else (trackIndex.toFloat() / (trackCount - 1) - 0.5f)
    val laneSpread = if (trackCount == 3) size.height * 0.56f else size.height * 0.42f

    return when (layout) {
        BoardLayoutType.LINEAR_RACE -> {
            val rowH = size.height / trackCount
            Offset(padX + f * usableW, rowH * trackIndex + rowH / 2f)
        }
        BoardLayoutType.SERPENTINE_S -> {
            val baseX = padX + f * usableW
            val wave = sin(f * 2.0 * PI).toFloat() * (usableH * 0.16f)
            val baseY = size.height / 2f + laneOffsetNorm * (laneSpread * 0.75f) + wave
            Offset(baseX, baseY.coerceIn(padY, size.height - padY))
        }
        BoardLayoutType.OVAL_STADIUM -> {
            // Track wraps around an oval stadium ring starting on left mid going clockwise
            val rx = usableW * 0.46f
            val ry = usableH * 0.38f
            val spreadScale = 1f - laneOffsetNorm * 0.36f
            val angle = (PI + f * 2.0 * PI * 0.96).toFloat()
            val cx = size.width / 2f
            val cy = size.height / 2f
            Offset(
                cx + cos(angle) * rx * spreadScale,
                cy + sin(angle) * ry * spreadScale
            )
        }
        BoardLayoutType.ARCH_PARLOR -> {
            val baseX = padX + f * usableW
            val arch = -sin(f * PI).toFloat() * (usableH * 0.24f)
            val baseY = size.height * 0.62f + laneOffsetNorm * (laneSpread * 0.72f) + arch
            Offset(baseX, baseY.coerceIn(padY, size.height - padY))
        }
        BoardLayoutType.DOUBLE_LOOP -> {
            // Hairpin out-and-back lane: 0..0.5 left->right upper, 0.5..1 right->left lower
            val halfSpan = laneSpread * 0.32f
            val laneJitter = laneOffsetNorm * (size.height * 0.17f)
            val x = if (f <= 0.5f) {
                padX + (f * 2f) * usableW
            } else {
                padX + (1f - (f - 0.5f) * 2f) * usableW
            }
            val y = if (f <= 0.5f) {
                (size.height / 2f - halfSpan) + laneJitter
            } else {
                (size.height / 2f + halfSpan) + laneJitter
            }
            Offset(x, y.coerceIn(padY * 0.85f, size.height - padY * 0.85f))
        }
    }
}

private fun DrawScope.drawBoardTracks(
    style: BoardStyle,
    userPeg: PegStyle,
    scores: List<Int>,
    prevScores: List<Int>,
    targetScore: Int,
    trackColors: List<Color>,
    trackCount: Int,
    compact: Boolean
) {
    val groove = Color(style.grooveColor)
    val hole = Color(style.holeColor)
    val accent = Color(style.accentColor)
    val samples = 28

    // Draw grooves & peg holes for each track
    for (t in 0 until trackCount) {
        val groovePath = Path()
        for (i in 0..samples) {
            val pt = pointOnLayout(style.layout, i.toFloat() / samples, t, trackCount)
            if (i == 0) groovePath.moveTo(pt.x, pt.y) else groovePath.lineTo(pt.x, pt.y)
        }
        drawPath(
            groovePath,
            color = groove.copy(alpha = 0.68f),
            style = Stroke(width = if (compact) 4.5.dp.toPx() else 6.dp.toPx(), cap = StrokeCap.Round)
        )

        val holeCount = if (compact) 16 else 24
        for (h in 0..holeCount) {
            val pt = pointOnLayout(style.layout, h.toFloat() / holeCount, t, trackCount)
            val isMilestone = h > 0 && h % (holeCount / 4) == 0
            drawCircle(
                color = if (isMilestone) accent.copy(alpha = 0.55f) else hole,
                radius = if (isMilestone) (if (compact) 1.6.dp.toPx() else 2.2.dp.toPx())
                else (if (compact) 1.1.dp.toPx() else 1.7.dp.toPx()),
                center = pt
            )
        }
    }

    // Draw progress inlay & pegs
    for (t in 0 until trackCount) {
        val curFrac = (scores.getOrElse(t) { 0 }.toFloat() / targetScore).coerceIn(0f, 1f)
        val prevFrac = (prevScores.getOrElse(t) { 0 }.toFloat() / targetScore).coerceIn(0f, 1f)
        val pegBase = trackColors[t % trackColors.size]

        val progressPath = Path()
        val steps = (samples * curFrac).toInt().coerceAtLeast(1)
        for (i in 0..steps) {
            val f = (curFrac * i / steps).coerceAtMost(curFrac)
            val pt = pointOnLayout(style.layout, f, t, trackCount)
            if (i == 0) progressPath.moveTo(pt.x, pt.y) else progressPath.lineTo(pt.x, pt.y)
        }
        drawPath(
            progressPath,
            color = pegBase.copy(alpha = 0.72f),
            style = Stroke(width = if (compact) 2.dp.toPx() else 2.6.dp.toPx(), cap = StrokeCap.Round)
        )

        val prevPt = pointOnLayout(style.layout, prevFrac, t, trackCount)
        val curPt = pointOnLayout(style.layout, curFrac, t, trackCount)

        if (t == 0) {
            // Back peg
            drawSculptedPeg(
                center = prevPt,
                radius = if (compact) 3.2.dp.toPx() else 4.2.dp.toPx(),
                shape = userPeg.shape,
                bodyColor = Color(userPeg.bodyColor).copy(alpha = 0.65f),
                highlightColor = Color(userPeg.highlightColor).copy(alpha = 0.55f),
                shadowColor = Color(userPeg.shadowColor),
                collarColor = Color(userPeg.collarColor).copy(alpha = 0.65f)
            )
            // Front peg
            drawSculptedPeg(
                center = curPt,
                radius = if (compact) 4.4.dp.toPx() else 5.8.dp.toPx(),
                shape = userPeg.shape,
                bodyColor = Color(userPeg.bodyColor),
                highlightColor = Color(userPeg.highlightColor),
                shadowColor = Color(userPeg.shadowColor),
                collarColor = Color(userPeg.collarColor)
            )
        } else {
            drawCircle(pegBase.copy(alpha = 0.52f), if (compact) 2.8.dp.toPx() else 3.8.dp.toPx(), prevPt)
            drawCircle(Color.Black.copy(alpha = 0.42f), if (compact) 4.2.dp.toPx() else 5.8.dp.toPx(), Offset(curPt.x, curPt.y + 1.dp.toPx()))
            drawCircle(pegBase, if (compact) 3.6.dp.toPx() else 5.dp.toPx(), curPt)
            drawCircle(Color.White.copy(alpha = 0.55f), if (compact) 1.2.dp.toPx() else 1.7.dp.toPx(), Offset(curPt.x - 1.2.dp.toPx(), curPt.y - 1.2.dp.toPx()))
        }
    }
}
