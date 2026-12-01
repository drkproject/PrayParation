package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.location.rememberCompassState
import com.example.ui.LocalAppStrings
import com.example.ui.components.CalligraphyOrnamentHeader
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.theme.LocalPrayColors
import com.example.viewmodel.PrayParationUiState
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(
    uiState: PrayParationUiState,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val prayColors = LocalPrayColors.current
    val location = uiState.preferences.location
    val qibla = uiState.qiblaInfo
    val compass = rememberCompassState(location.latitude, location.longitude)

    // Smooth shortest-angle rotation for the compass dial (-azimuth)
    var continuousDialAngle by remember { mutableFloatStateOf(-compass.azimuthDegrees) }
    LaunchedEffect(compass.azimuthDegrees) {
        val target = -compass.azimuthDegrees
        var delta = (target - (continuousDialAngle % 360f))
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        continuousDialAngle += delta
    }

    val animatedDialAngle by animateFloatAsState(
        targetValue = continuousDialAngle,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "qibla_dial_angle",
    )

    // Signed shortest difference from device heading to Qibla bearing in [-180, 180]
    val rawDiff = ((qibla.bearingDegrees - compass.azimuthDegrees + 540f) % 360f) - 180f
    val isAligned = compass.isSensorAvailable && abs(rawDiff) <= 5f

    val haptic = LocalHapticFeedback.current
    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    val textMeasurer = rememberTextMeasurer()

    Box(modifier = modifier.fillMaxSize()) {
        IslamicGeometricBackground(modifier = Modifier.fillMaxSize())

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                CalligraphyOrnamentHeader(
                    arabicPhrase = "فَوَلِّ وَجْهَكَ شَطْرَ الْمَسْجِدِ الْحَرَامِ",
                    subtitle = strings.qiblaHeaderSubtitle,
                )
            }

            // Location & Distance to Kaaba card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            prayColors.ornamentStroke.copy(alpha = 0.6f),
                            RoundedCornerShape(22.dp)
                        )
                        .testTag("qibla_location_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = prayColors.sandCard,
                    tonalElevation = 1.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = location.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.qiblaDistanceFormat(qibla.distanceKm),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Compass Dial Hero Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isAligned) 2.dp else 1.dp,
                            color = if (isAligned) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                prayColors.ornamentStroke.copy(alpha = 0.65f)
                            },
                            shape = RoundedCornerShape(28.dp),
                        )
                        .testTag("qibla_compass_card"),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        prayColors.heroStart.copy(alpha = 0.45f),
                                        MaterialTheme.colorScheme.surface,
                                    )
                                )
                            )
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Alignment Status Pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isAligned) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                prayColors.sageCard
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isAligned) MaterialTheme.colorScheme.primary else prayColors.ornamentStroke
                            ),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            ) {
                                Icon(
                                    imageVector = if (isAligned) Icons.Rounded.CheckCircle else Icons.Rounded.Explore,
                                    contentDescription = null,
                                    tint = if (isAligned) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val guidanceText = when {
                                    !compass.isSensorAvailable -> "${qibla.bearingDegrees.roundToInt()}° (${qibla.cardinalLabel(strings.language)})"
                                    isAligned -> strings.qiblaAlignedText
                                    rawDiff > 0 -> strings.qiblaTurnRightFormat(abs(rawDiff).roundToInt())
                                    else -> strings.qiblaTurnLeftFormat(abs(rawDiff).roundToInt())
                                }
                                Text(
                                    text = guidanceText,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAligned) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Compass Rose Canvas
                        val primaryColor = MaterialTheme.colorScheme.primary
                        val goldColor = prayColors.goldAccent
                        val onSurface = MaterialTheme.colorScheme.onSurface
                        val mutedText = MaterialTheme.colorScheme.onSurfaceVariant
                        val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
                        val dialBorder = prayColors.ornamentStroke

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .widthIn(max = 300.dp)
                                .aspectRatio(1f),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val outerR = size.minDimension * 0.46f

                                // Fixed top device forward marker
                                val topTip = Path().apply {
                                    moveTo(center.x, center.y - outerR - 14.dp.toPx())
                                    lineTo(center.x - 7.dp.toPx(), center.y - outerR - 2.dp.toPx())
                                    lineTo(center.x + 7.dp.toPx(), center.y - outerR - 2.dp.toPx())
                                    close()
                                }
                                drawPath(
                                    path = topTip,
                                    color = if (isAligned) primaryColor else goldColor,
                                )

                                // Outer ornamental rings
                                drawCircle(
                                    color = if (isAligned) primaryColor.copy(alpha = 0.25f) else surfaceVariant.copy(alpha = 0.45f),
                                    radius = outerR,
                                    center = center,
                                )
                                drawCircle(
                                    color = dialBorder,
                                    radius = outerR,
                                    center = center,
                                    style = Stroke(width = 2.dp.toPx()),
                                )
                                drawCircle(
                                    color = goldColor.copy(alpha = 0.45f),
                                    radius = outerR * 0.84f,
                                    center = center,
                                    style = Stroke(width = 1.dp.toPx()),
                                )

                                val effectiveDialAngle = if (compass.isSensorAvailable) animatedDialAngle else 0f

                                // Rotating Compass Dial
                                rotate(degrees = effectiveDialAngle, pivot = center) {
                                    // Degree ticks every 15 degrees
                                    for (deg in 0 until 360 step 15) {
                                        val isCardinal = deg % 90 == 0
                                        val isMajor = deg % 45 == 0
                                        val rad = Math.toRadians((deg - 90).toDouble())
                                        val innerTick = outerR * when {
                                            isCardinal -> 0.84f
                                            isMajor -> 0.89f
                                            else -> 0.93f
                                        }
                                        val p1 = Offset(
                                            center.x + (innerTick * cos(rad)).toFloat(),
                                            center.y + (innerTick * sin(rad)).toFloat(),
                                        )
                                        val p2 = Offset(
                                            center.x + (outerR * 0.98f * cos(rad)).toFloat(),
                                            center.y + (outerR * 0.98f * sin(rad)).toFloat(),
                                        )
                                        drawLine(
                                            color = if (deg == 0) goldColor else mutedText.copy(alpha = if (isMajor) 0.85f else 0.45f),
                                            start = p1,
                                            end = p2,
                                            strokeWidth = if (isCardinal) 2.5.dp.toPx() else 1.2.dp.toPx(),
                                            cap = StrokeCap.Round,
                                        )
                                    }

                                    // 8-point Islamic Star in center of compass rose
                                    val starSide = outerR * 0.42f
                                    val rectTopLeft = Offset(center.x - starSide / 2f, center.y - starSide / 2f)
                                    drawRect(
                                        color = dialBorder.copy(alpha = 0.55f),
                                        topLeft = rectTopLeft,
                                        size = Size(starSide, starSide),
                                        style = Stroke(width = 1.2.dp.toPx()),
                                    )
                                    rotate(degrees = 45f, pivot = center) {
                                        drawRect(
                                            color = dialBorder.copy(alpha = 0.55f),
                                            topLeft = rectTopLeft,
                                            size = Size(starSide, starSide),
                                            style = Stroke(width = 1.2.dp.toPx()),
                                        )
                                    }

                                    // Cardinal Letters (N, E, S, W)
                                    val cardinals = listOf(
                                        0 to strings.northShort,
                                        90 to strings.eastShort,
                                        180 to strings.southShort,
                                        270 to strings.westShort,
                                    )
                                    cardinals.forEach { (deg, label) ->
                                        drawCardinalLabel(
                                            textMeasurer = textMeasurer,
                                            label = label,
                                            center = center,
                                            radius = outerR * 0.72f,
                                            angleDeg = deg.toFloat(),
                                            color = if (deg == 0) goldColor else onSurface,
                                        )
                                    }

                                    // Qibla Pointer Needle & Kaaba Icon fixed at qibla.bearingDegrees on the dial
                                    rotate(degrees = qibla.bearingDegrees, pivot = center) {
                                        // Needle shaft
                                        val needlePath = Path().apply {
                                            moveTo(center.x, center.y - outerR * 0.78f)
                                            lineTo(center.x - 10.dp.toPx(), center.y + 8.dp.toPx())
                                            lineTo(center.x, center.y)
                                            lineTo(center.x + 10.dp.toPx(), center.y + 8.dp.toPx())
                                            close()
                                        }
                                        drawPath(
                                            path = needlePath,
                                            color = if (isAligned) primaryColor else goldColor,
                                        )

                                        // Kaaba symbolic black-and-gold square at tip
                                        val kaabaCenter = Offset(center.x, center.y - outerR * 0.87f)
                                        val ks = 16.dp.toPx()
                                        drawRect(
                                            color = Color(0xFF1A1A1A),
                                            topLeft = Offset(kaabaCenter.x - ks / 2f, kaabaCenter.y - ks / 2f),
                                            size = Size(ks, ks),
                                        )
                                        // Gold Kiswah band
                                        drawLine(
                                            color = Color(0xFFE9C46A),
                                            start = Offset(kaabaCenter.x - ks / 2f, kaabaCenter.y - ks * 0.18f),
                                            end = Offset(kaabaCenter.x + ks / 2f, kaabaCenter.y - ks * 0.18f),
                                            strokeWidth = 2.dp.toPx(),
                                        )
                                    }
                                }

                                // Center pivot dot
                                drawCircle(
                                    color = primaryColor,
                                    radius = 6.dp.toPx(),
                                    center = center,
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 2.5.dp.toPx(),
                                    center = center,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Bearing & Heading Readouts
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = prayColors.sageCard,
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(12.dp),
                                ) {
                                    Text(
                                        text = strings.qiblaBearingTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "%.1f°".format(qibla.bearingDegrees),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = qibla.cardinalLabel(strings.language),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = prayColors.sandCard,
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(12.dp),
                                ) {
                                    Text(
                                        text = strings.deviceHeadingTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (compass.isSensorAvailable) {
                                            "%.0f°".format(compass.azimuthDegrees)
                                        } else {
                                            "--°"
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (compass.isSensorAvailable) "True North" else "No Sensor",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sensor calibration / fallback tip
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (compass.isSensorAvailable) {
                                strings.sensorCalibrationTip
                            } else {
                                strings.sensorUnavailableNote
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Start,
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCardinalLabel(
    textMeasurer: TextMeasurer,
    label: String,
    center: Offset,
    radius: Float,
    angleDeg: Float,
    color: Color,
) {
    val rad = Math.toRadians((angleDeg - 90f).toDouble())
    val pos = Offset(
        center.x + (radius * cos(rad)).toFloat(),
        center.y + (radius * sin(rad)).toFloat(),
    )
    val measured = textMeasurer.measure(
        text = label,
        style = TextStyle(
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = color,
        ),
    )
    drawText(
        textLayoutResult = measured,
        topLeft = Offset(
            pos.x - measured.size.width / 2f,
            pos.y - measured.size.height / 2f,
        ),
    )
}
