package com.example.ui.screens

import android.hardware.SensorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class CalibrationPanelMode {
    NONE,
    AUTO,
    MANUAL,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QiblaScreen(
    uiState: PrayParationUiState,
    onManualOffsetChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val prayColors = LocalPrayColors.current
    val location = uiState.preferences.location
    val manualOffset = uiState.preferences.qiblaManualOffsetDegrees
    val qibla = uiState.qiblaInfo
    val haptic = LocalHapticFeedback.current

    var panelMode by remember { mutableStateOf(CalibrationPanelMode.NONE) }
    var calibrationSessionId by remember { mutableIntStateOf(0) }
    var autoCalibCompleted by remember { mutableStateOf(false) }

    val isAutoCalibrating = panelMode == CalibrationPanelMode.AUTO && !autoCalibCompleted

    val compass = rememberCompassState(
        latitude = location.latitude,
        longitude = location.longitude,
        calibrationSessionId = calibrationSessionId,
        isAutoCalibrating = isAutoCalibrating,
        onAutoCalibrationFinished = {
            autoCalibCompleted = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        },
    )

    val effectiveHeading = ((compass.azimuthDegrees + manualOffset) % 360f + 360f) % 360f

    // Smooth shortest-angle rotation for the compass dial (-effectiveHeading)
    var continuousDialAngle by remember { mutableFloatStateOf(-effectiveHeading) }
    LaunchedEffect(effectiveHeading) {
        val target = -effectiveHeading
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

    // Signed shortest difference from calibrated heading to Qibla bearing in [-180, 180]
    val rawDiff = ((qibla.bearingDegrees - effectiveHeading + 540f) % 360f) - 180f
    val canCompareHeading = compass.isSensorAvailable || abs(manualOffset) > 0.1f
    val isAligned = canCompareHeading && abs(rawDiff) <= 5f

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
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
                            .padding(horizontal = 20.dp, vertical = 20.dp),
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
                                    !canCompareHeading -> "${qibla.bearingDegrees.roundToInt()}° (${qibla.cardinalLabel(strings.language)})"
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

                        Spacer(modifier = Modifier.height(14.dp))

                        // Sensor Accuracy & Magnetic Field Chips
                        val accuracyText = when (compass.accuracy) {
                            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> strings.accuracyHigh
                            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> strings.accuracyMedium
                            else -> strings.accuracyLow
                        }
                        val hasInterference = compass.magneticFieldMicroTesla > 0f &&
                            (compass.magneticFieldMicroTesla < 22f || compass.magneticFieldMicroTesla > 75f)

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (compass.isSensorAvailable) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                ) {
                                    Text(
                                        text = strings.accuracyLabelFormat(accuracyText),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (compass.accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                                if (compass.magneticFieldMicroTesla > 0f) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (hasInterference) {
                                            MaterialTheme.colorScheme.errorContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                        },
                                    ) {
                                        Text(
                                            text = strings.magneticFieldFormat(compass.magneticFieldMicroTesla.roundToInt()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (hasInterference) {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                            if (abs(manualOffset) >= 0.5f) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = prayColors.sandCard,
                                ) {
                                    Text(
                                        text = strings.manualOffsetFormat(manualOffset.roundToInt()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        if (hasInterference) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.magneticInterferenceWarning,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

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
                                .fillMaxWidth(0.82f)
                                .widthIn(max = 285.dp)
                                .aspectRatio(1f),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val outerR = size.minDimension * 0.46f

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

                                val effectiveDialAngle = if (canCompareHeading) animatedDialAngle else 0f

                                rotate(degrees = effectiveDialAngle, pivot = center) {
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

                                    rotate(degrees = qibla.bearingDegrees, pivot = center) {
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

                                        val kaabaCenter = Offset(center.x, center.y - outerR * 0.87f)
                                        val ks = 16.dp.toPx()
                                        drawRect(
                                            color = Color(0xFF1A1A1A),
                                            topLeft = Offset(kaabaCenter.x - ks / 2f, kaabaCenter.y - ks / 2f),
                                            size = Size(ks, ks),
                                        )
                                        drawLine(
                                            color = Color(0xFFE9C46A),
                                            start = Offset(kaabaCenter.x - ks / 2f, kaabaCenter.y - ks * 0.18f),
                                            end = Offset(kaabaCenter.x + ks / 2f, kaabaCenter.y - ks * 0.18f),
                                            strokeWidth = 2.dp.toPx(),
                                        )
                                    }
                                }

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

                        Spacer(modifier = Modifier.height(14.dp))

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
                                        text = if (canCompareHeading) {
                                            "%.0f°".format(effectiveHeading)
                                        } else {
                                            "--°"
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (abs(manualOffset) >= 0.5f) {
                                            strings.calibratedHeadingLabel
                                        } else if (compass.isSensorAvailable) {
                                            "True North"
                                        } else {
                                            "No Sensor"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Automatic & Manual Calibration Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    if (panelMode == CalibrationPanelMode.AUTO) {
                                        panelMode = CalibrationPanelMode.NONE
                                    } else {
                                        autoCalibCompleted = false
                                        calibrationSessionId += 1
                                        panelMode = CalibrationPanelMode.AUTO
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("qibla_auto_calibrate_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoMode,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.autoCalibrateBtn,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    panelMode = if (panelMode == CalibrationPanelMode.MANUAL) {
                                        CalibrationPanelMode.NONE
                                    } else {
                                        CalibrationPanelMode.MANUAL
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("qibla_manual_calibrate_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.manualCalibrateBtn,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }

            // Expandable Automatic Calibration Card
            item {
                AnimatedVisibility(visible = panelMode == CalibrationPanelMode.AUTO) {
                    AutoCalibrationPanel(
                        progress = if (autoCalibCompleted) 1f else compass.autoCalibrationProgress,
                        completed = autoCalibCompleted,
                        onLockAndSync = {
                            calibrationSessionId += 1
                            autoCalibCompleted = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onClose = { panelMode = CalibrationPanelMode.NONE },
                    )
                }
            }

            // Expandable Manual Calibration Card
            item {
                AnimatedVisibility(visible = panelMode == CalibrationPanelMode.MANUAL) {
                    ManualCalibrationPanel(
                        rawHeadingDegrees = compass.azimuthDegrees,
                        effectiveHeadingDegrees = effectiveHeading,
                        qiblaBearingDegrees = qibla.bearingDegrees,
                        manualOffsetDegrees = manualOffset,
                        onOffsetChanged = onManualOffsetChanged,
                        onClose = { panelMode = CalibrationPanelMode.NONE },
                    )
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

@Composable
private fun AutoCalibrationPanel(
    progress: Float,
    completed: Boolean,
    onLockAndSync: () -> Unit,
    onClose: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val prayColors = LocalPrayColors.current

    val infiniteTransition = rememberInfiniteTransition(label = "figure8_anim")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "figure8_phase",
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
            .testTag("qibla_auto_calibration_panel"),
        shape = RoundedCornerShape(22.dp),
        color = prayColors.sageCard,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = strings.autoCalibTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )

            // Animated Figure-8 Motion Path Diagram
            val primaryColor = MaterialTheme.colorScheme.primary
            val goldColor = prayColors.goldAccent
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val rx = size.width * 0.28f
                val ry = size.height * 0.34f

                val path = Path()
                val steps = 80
                for (i in 0..steps) {
                    val t = (2.0 * PI * i / steps).toFloat()
                    val x = cx + rx * sin(t)
                    val y = cy + ry * sin(2f * t) * 0.85f
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = primaryColor.copy(alpha = 0.28f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )

                val dotX = cx + rx * sin(phase)
                val dotY = cy + ry * sin(2f * phase) * 0.85f
                drawCircle(
                    color = goldColor.copy(alpha = 0.35f),
                    radius = 12.dp.toPx(),
                    center = Offset(dotX, dotY),
                )
                drawCircle(
                    color = primaryColor,
                    radius = 6.dp.toPx(),
                    center = Offset(dotX, dotY),
                )
            }

            Text(
                text = if (completed) strings.autoCalibDoneMsg else strings.autoCalibInstruction,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
            )
            Text(
                text = "${(progress * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onLockAndSync,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("auto_calib_sync_btn"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.autoCalibCompleteBtn)
                }

                TextButton(
                    onClick = onClose,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text(strings.autoCalibCancelBtn)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManualCalibrationPanel(
    rawHeadingDegrees: Float,
    effectiveHeadingDegrees: Float,
    qiblaBearingDegrees: Float,
    manualOffsetDegrees: Float,
    onOffsetChanged: (Float) -> Unit,
    onClose: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val prayColors = LocalPrayColors.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, prayColors.goldAccent.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
            .testTag("qibla_manual_calibration_panel"),
        shape = RoundedCornerShape(22.dp),
        color = prayColors.sandCard,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.manualCalibTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextButton(onClick = onClose) {
                    Text(strings.closeBtn)
                }
            }

            Text(
                text = strings.manualCalibDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Live comparison readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(10.dp),
                    ) {
                        Text(
                            text = strings.rawHeadingLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "%.0f°".format(rawHeadingDegrees),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(10.dp),
                    ) {
                        Text(
                            text = strings.calibratedHeadingLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "%.0f°".format(effectiveHeadingDegrees),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Text(
                text = strings.manualOffsetFormat(manualOffsetDegrees.roundToInt()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("manual_offset_value_text"),
            )

            Slider(
                value = manualOffsetDegrees.coerceIn(-180f, 180f),
                onValueChange = { onOffsetChanged(it.roundToInt().toFloat()) },
                valueRange = -180f..180f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_calibration_slider"),
            )

            // Fine-tune nudge buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(-5f, -1f, 1f, 5f).forEach { step ->
                    OutlinedButton(
                        onClick = {
                            val next = normalizeSigned180(manualOffsetDegrees + step)
                            onOffsetChanged(next)
                        },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(if (step > 0) "+${step.toInt()}°" else "${step.toInt()}°")
                    }
                }
                FilledTonalButton(
                    onClick = { onOffsetChanged(0f) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .minimumInteractiveComponentSize()
                        .testTag("manual_calib_reset_btn"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(strings.resetOffsetBtn, maxLines = 1)
                }
            }

            // One-tap reference alignment buttons
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        onOffsetChanged(normalizeSigned180(-rawHeadingDegrees))
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("align_north_now_btn"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(strings.alignNorthNowBtn)
                }
                Button(
                    onClick = {
                        onOffsetChanged(normalizeSigned180(qiblaBearingDegrees - rawHeadingDegrees))
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("align_qibla_now_btn"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(strings.alignQiblaNowBtn)
                }
            }
        }
    }
}

private fun normalizeSigned180(degrees: Float): Float {
    val wrapped = ((degrees + 180f) % 360f + 360f) % 360f - 180f
    return wrapped.roundToInt().toFloat().coerceIn(-180f, 180f)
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
