package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.rounded.Brightness5
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AlarmSoundType
import com.example.model.PrayerType
import com.example.ui.LocalAppStrings
import com.example.ui.components.CalligraphyOrnamentHeader
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.components.MosqueSkylineCanvas
import com.example.ui.theme.ArabicCalligraphyFont
import com.example.ui.theme.DisplaySerifFont
import com.example.ui.theme.LocalPrayColors
import com.example.viewmodel.PrayParationUiState

@Composable
fun HomeScreen(
    uiState: PrayParationUiState,
    onTogglePrayerAlarm: (PrayerType, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val prayColors = LocalPrayColors.current
    val today = uiState.todaySchedule
    val nextInfo = uiState.nextPrayerInfo
    val method = uiState.preferences.calculationMethod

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
                    arabicPhrase = "حَيَّ عَلَى الصَّلَاةِ",
                    subtitle = strings.homeHeaderSubtitle,
                )
            }

            // Hero Card: Live Clock, Upcoming Prayer & Countdown, Hijri Date
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = prayColors.ornamentStroke.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(28.dp),
                        ),
                    shape = RoundedCornerShape(28.dp),
                    tonalElevation = 2.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(prayColors.heroStart, prayColors.heroEnd)
                                )
                            )
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_mosque_serenity),
                            contentDescription = "Ornamen masjid bernuansa tenang",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(if (prayColors.isDark) 0.12f else 0.16f),
                        )

                        MosqueSkylineCanvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                                .align(Alignment.BottomCenter),
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    prayColors.ornamentStroke.copy(alpha = 0.6f)
                                ),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = strings.activeLocationDesc,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = uiState.preferences.location.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = nextInfo?.activeWindowLabel ?: strings.prayerTimesTodayDefault,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )

                            Text(
                                text = uiState.currentClockFormatted,
                                fontFamily = DisplaySerifFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 54.sp,
                                lineHeight = 58.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.testTag("current_clock_text"),
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            if (nextInfo != null) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.13f),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier.testTag("next_prayer_banner"),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = strings.towardsPrayerFormat(
                                                nextInfo.nextPrayer.displayName,
                                                nextInfo.nextPrayerTime
                                            ),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Schedule,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = nextInfo.countdownLabel,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.secondary,
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            if (today != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    modifier = Modifier.testTag("hijri_date_card"),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.NightsStay,
                                                contentDescription = null,
                                                tint = prayColors.goldAccent,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = today.hijriDate.formattedIndonesian,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = today.hijriDate.monthArabic,
                                                fontFamily = ArabicCalligraphyFont,
                                                fontSize = 16.sp,
                                                color = prayColors.goldAccent,
                                            )
                                        }
                                        Text(
                                            text = today.gregorianLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Today's Prayer Schedule Table
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.todayScheduleTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = method.shortLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                prayColors.ornamentStroke.copy(alpha = 0.6f),
                                RoundedCornerShape(22.dp)
                            )
                            .testTag("today_prayer_table"),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(prayColors.sageCard)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = strings.colPrayerTime,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1.5f),
                                )
                                Text(
                                    text = strings.colHour,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.9f),
                                )
                                Text(
                                    text = strings.colAlarm,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.8f),
                                )
                            }

                            PrayerType.entries.forEachIndexed { index, prayerType ->
                                val entry = today?.times?.get(prayerType)
                                val alarmSetting = uiState.preferences.prayerAlarms[prayerType]
                                val isNext = nextInfo?.nextPrayer == prayerType
                                val rowBg = when {
                                    isNext -> prayColors.tableRowHighlight
                                    index % 2 == 1 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                    else -> Color.Transparent
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(rowBg)
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                        .testTag("prayer_row_${prayerType.name.lowercase()}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1.5f),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isNext) {
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                    } else {
                                                        prayColors.sandCard
                                                    }
                                                ),
                                        ) {
                                            Icon(
                                                imageVector = prayerIcon(prayerType),
                                                contentDescription = null,
                                                tint = if (isNext) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    prayColors.goldAccent
                                                },
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = prayerType.displayName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isNext) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                )
                                                if (isNext) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.primary,
                                                    ) {
                                                        Text(
                                                            text = strings.nextBadge,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = prayerType.arabicName,
                                                fontFamily = ArabicCalligraphyFont,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    Text(
                                        text = entry?.formattedTime ?: "--:--",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isNext) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(0.9f),
                                    )

                                    Box(
                                        contentAlignment = Alignment.CenterEnd,
                                        modifier = Modifier.weight(0.8f),
                                    ) {
                                        val isEnabled = alarmSetting?.enabled == true
                                        val soundLabel = if (isEnabled) {
                                            val rawSound = alarmSetting?.soundType ?: AlarmSoundType.ADZAN_1
                                            val effectiveSound = if (
                                                prayerType == PrayerType.SUBUH && rawSound != AlarmSoundType.BEEP
                                            ) {
                                                AlarmSoundType.ADZAN_SUBUH
                                            } else {
                                                rawSound
                                            }
                                            strings.soundDisplayName(effectiveSound)
                                        } else {
                                            strings.alarmOffShort
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onTogglePrayerAlarm(prayerType, !isEnabled) }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                                .testTag("home_alarm_toggle_${prayerType.name.lowercase()}"),
                                        ) {
                                            Text(
                                                text = soundLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isEnabled) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = if (isEnabled) {
                                                    Icons.Rounded.NotificationsActive
                                                } else {
                                                    Icons.Outlined.NotificationsOff
                                                },
                                                contentDescription = "Toggle alarm ${prayerType.displayName}",
                                                tint = if (isEnabled) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                                },
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }

                                if (index < PrayerType.entries.lastIndex) {
                                    HorizontalDivider(
                                        color = prayColors.subtleDivider.copy(alpha = 0.55f),
                                        thickness = 0.7.dp,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .testTag("calculation_method_note"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${strings.methodAttributionPrefix} ${strings.methodDisplayName(method)} (${strings.methodDescription(method)}).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

private fun prayerIcon(type: PrayerType): ImageVector = when (type) {
    PrayerType.IMSAK -> Icons.Rounded.NightsStay
    PrayerType.SUBUH -> Icons.Rounded.WbTwilight
    PrayerType.DHUHA -> Icons.Rounded.Brightness5
    PrayerType.DHUHUR -> Icons.Rounded.WbSunny
    PrayerType.ASHAR -> Icons.Rounded.WbSunny
    PrayerType.MAGHRIB -> Icons.Rounded.WbTwilight
    PrayerType.ISYA -> Icons.Rounded.NightsStay
}
