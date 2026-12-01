package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.HijriDateInfo
import com.example.ui.theme.ArabicCalligraphyFont
import com.example.ui.theme.LocalPrayColors
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun IslamicGeometricBackground(
    modifier: Modifier = Modifier,
    lineColor: Color = LocalPrayColors.current.ornamentStroke.copy(alpha = 0.25f),
) {
    Canvas(modifier = modifier) {
        val step = 76.dp.toPx()
        val cols = (size.width / step).toInt() + 2
        val rows = (size.height / step).toInt() + 2
        val starRadius = 18.dp.toPx()

        for (r in 0..rows) {
            for (c in 0..cols) {
                val cx = c * step + if (r % 2 == 1) step / 2f else 0f
                val cy = r * step
                drawEightPointStar(
                    center = Offset(cx, cy),
                    radius = starRadius,
                    color = lineColor,
                    strokeWidth = 1.dp.toPx(),
                )
            }
        }
    }
}

private fun DrawScope.drawEightPointStar(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float,
) {
    val side = radius * 1.414f
    val topLeft = Offset(center.x - side / 2f, center.y - side / 2f)
    drawRect(
        color = color,
        topLeft = topLeft,
        size = Size(side, side),
        style = Stroke(width = strokeWidth),
    )
    rotate(degrees = 45f, pivot = center) {
        drawRect(
            color = color,
            topLeft = topLeft,
            size = Size(side, side),
            style = Stroke(width = strokeWidth),
        )
    }
    drawCircle(
        color = color,
        radius = radius * 0.35f,
        center = center,
        style = Stroke(width = strokeWidth * 0.8f),
    )
}

@Composable
fun MosqueSkylineCanvas(
    modifier: Modifier = Modifier,
    silhouetteColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
    accentLineColor: Color = LocalPrayColors.current.goldAccent.copy(alpha = 0.35f),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val path = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.68f)

            // Left minaret
            lineTo(w * 0.08f, h * 0.68f)
            lineTo(w * 0.08f, h * 0.34f)
            lineTo(w * 0.095f, h * 0.24f)
            lineTo(w * 0.11f, h * 0.34f)
            lineTo(w * 0.11f, h * 0.68f)

            // Side small dome
            lineTo(w * 0.19f, h * 0.68f)
            cubicTo(
                w * 0.20f, h * 0.44f,
                w * 0.31f, h * 0.44f,
                w * 0.32f, h * 0.68f
            )

            // Central grand mosque dome
            lineTo(w * 0.36f, h * 0.68f)
            cubicTo(
                w * 0.37f, h * 0.24f,
                w * 0.50f, h * 0.14f,
                w * 0.50f, h * 0.08f
            )
            cubicTo(
                w * 0.50f, h * 0.14f,
                w * 0.63f, h * 0.24f,
                w * 0.64f, h * 0.68f
            )

            // Right small dome
            lineTo(w * 0.68f, h * 0.68f)
            cubicTo(
                w * 0.69f, h * 0.44f,
                w * 0.80f, h * 0.44f,
                w * 0.81f, h * 0.68f
            )

            // Right minaret
            lineTo(w * 0.89f, h * 0.68f)
            lineTo(w * 0.89f, h * 0.34f)
            lineTo(w * 0.905f, h * 0.24f)
            lineTo(w * 0.92f, h * 0.34f)
            lineTo(w * 0.92f, h * 0.68f)

            lineTo(w, h * 0.68f)
            lineTo(w, h)
            close()
        }

        drawPath(path = path, color = silhouetteColor)

        // Subtle golden arch curve across the top
        val archPath = Path().apply {
            moveTo(w * 0.06f, h * 0.72f)
            quadraticTo(w * 0.5f, h * 0.02f, w * 0.94f, h * 0.72f)
        }
        drawPath(
            path = archPath,
            color = accentLineColor,
            style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
fun CalligraphyOrnamentHeader(
    arabicPhrase: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val prayColors = LocalPrayColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, prayColors.goldAccent.copy(alpha = 0.6f))
                        )
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Canvas(modifier = Modifier.size(14.dp)) {
                drawEightPointStar(
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.minDimension * 0.44f,
                    color = prayColors.goldAccent,
                    strokeWidth = 1.2.dp.toPx(),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = arabicPhrase,
                fontFamily = ArabicCalligraphyFont,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Canvas(modifier = Modifier.size(14.dp)) {
                drawEightPointStar(
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.minDimension * 0.44f,
                    color = prayColors.goldAccent,
                    strokeWidth = 1.2.dp.toPx(),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(prayColors.goldAccent.copy(alpha = 0.6f), Color.Transparent)
                        )
                    )
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun AnimatedHijriMoonPhaseCard(
    hijriDate: HijriDateInfo,
    modifier: Modifier = Modifier,
) {
    val prayColors = LocalPrayColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "moon_phase_anim")

    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_pulse",
    )

    val starTwinkle by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "star_twinkle",
    )

    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "moon_float",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, prayColors.ornamentStroke.copy(alpha = 0.55f), RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 2.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(prayColors.moonSkyStart, prayColors.moonSkyEnd)
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Animated Moon Phase Canvas inside a subtle arch
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(topStart = 58.dp, topEnd = 58.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                        .background(Color.Black.copy(alpha = 0.18f))
                        .border(
                            1.dp,
                            Color(0xFFE9C985).copy(alpha = 0.35f),
                            RoundedCornerShape(topStart = 58.dp, topEnd = 58.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                        ),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f + floatOffset.dp.toPx())
                        val moonRadius = size.minDimension * 0.27f

                        // Twinkling stars
                        val stars = listOf(
                            Triple(0.18f, 0.22f, 2.0f),
                            Triple(0.80f, 0.20f, 2.4f),
                            Triple(0.24f, 0.78f, 1.6f),
                            Triple(0.76f, 0.74f, 1.9f),
                            Triple(0.50f, 0.13f, 2.2f),
                        )
                        stars.forEachIndexed { idx, (fx, fy, r) ->
                            val alpha = if (idx % 2 == 0) starTwinkle else (1.35f - starTwinkle).coerceIn(0.3f, 1f)
                            drawCircle(
                                color = Color(0xFFFFF4D6).copy(alpha = alpha * 0.85f),
                                radius = r.dp.toPx(),
                                center = Offset(size.width * fx, size.height * fy),
                            )
                        }

                        // Soft atmospheric halo
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFF6DFA5).copy(alpha = 0.28f),
                                    Color.Transparent,
                                ),
                                center = center,
                                radius = moonRadius * 2.1f * glowPulse,
                            ),
                            radius = moonRadius * 2.1f * glowPulse,
                            center = center,
                        )

                        // Dark side of the moon sphere
                        drawCircle(
                            color = Color(0xFF1A2A32),
                            radius = moonRadius,
                            center = center,
                        )

                        // Illuminated portion calculated from lunar illumination fraction
                        val illum = hijriDate.illuminationFraction.coerceIn(0.02f, 1f)
                        val moonCircle = Path().apply {
                            addOval(
                                Rect(
                                    left = center.x - moonRadius,
                                    top = center.y - moonRadius,
                                    right = center.x + moonRadius,
                                    bottom = center.y + moonRadius,
                                )
                            )
                        }

                        // Terminator semi-minor axis
                        val litPath = Path()
                        val steps = 48
                        val terminatorScale = 1f - 2f * illum // +1 (new) -> 0 (quarter) -> -1 (full)
                        val isWaxing = hijriDate.isWaxing

                        for (i in 0..steps) {
                            val angle = -Math.PI / 2.0 + (Math.PI * i / steps)
                            val y = center.y + (moonRadius * sin(angle)).toFloat()
                            val limbX = if (isWaxing) {
                                center.x + (moonRadius * cos(angle)).toFloat()
                            } else {
                                center.x - (moonRadius * cos(angle)).toFloat()
                            }
                            if (i == 0) litPath.moveTo(limbX, y) else litPath.lineTo(limbX, y)
                        }
                        for (i in steps downTo 0) {
                            val angle = -Math.PI / 2.0 + (Math.PI * i / steps)
                            val y = center.y + (moonRadius * sin(angle)).toFloat()
                            val termX = if (isWaxing) {
                                center.x + (moonRadius * terminatorScale * cos(angle)).toFloat()
                            } else {
                                center.x - (moonRadius * terminatorScale * cos(angle)).toFloat()
                            }
                            litPath.lineTo(termX, y)
                        }
                        litPath.close()

                        val clippedMoon = Path.combine(PathOperation.Intersect, moonCircle, litPath)
                        drawPath(
                            path = clippedMoon,
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFFF8E1), Color(0xFFE9C985)),
                                center = Offset(center.x - moonRadius * 0.25f, center.y - moonRadius * 0.25f),
                                radius = moonRadius * 1.4f,
                            ),
                        )

                        // Delicate moon rim
                        drawCircle(
                            color = Color(0xFFF3DDA9).copy(alpha = 0.4f),
                            radius = moonRadius,
                            center = center,
                            style = Stroke(width = 0.8.dp.toPx()),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                val strings = com.example.ui.LocalAppStrings.current
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE9C985))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.moonPhaseLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE9C985),
                            letterSpacing = 1.sp,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = hijriDate.moonPhaseName,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFFAF6EE),
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${hijriDate.formattedIndonesian}  •  ${hijriDate.monthArabic}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD5E2E0),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val pct = (hijriDate.illuminationFraction * 100f).roundToInt()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = strings.hijriDayIllumFormat(hijriDate.day, pct),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFF4D6),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}
