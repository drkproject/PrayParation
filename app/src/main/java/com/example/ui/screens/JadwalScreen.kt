package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.PrayerType
import com.example.ui.LocalAppStrings
import com.example.ui.components.AnimatedHijriMoonPhaseCard
import com.example.ui.components.CalligraphyOrnamentHeader
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.theme.LocalPrayColors
import com.example.viewmodel.PrayParationUiState
import kotlin.math.abs

@Composable
fun JadwalScreen(
    uiState: PrayParationUiState,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val prayColors = LocalPrayColors.current
    val location = uiState.preferences.location
    val method = uiState.preferences.calculationMethod
    val today = uiState.todaySchedule
    val weekly = uiState.weeklySchedule

    Box(modifier = modifier.fillMaxSize()) {
        IslamicGeometricBackground(modifier = Modifier.fillMaxSize())

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                CalligraphyOrnamentHeader(
                    arabicPhrase = "أَقِمِ الصَّلَاةَ",
                    subtitle = strings.jadwalHeaderSubtitle,
                )
            }

            // Location Info Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            prayColors.ornamentStroke.copy(alpha = 0.6f),
                            RoundedCornerShape(22.dp)
                        )
                        .testTag("jadwal_location_info"),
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
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (location.isAutoGps) {
                                        Icons.Rounded.GpsFixed
                                    } else {
                                        Icons.Rounded.LocationOn
                                    },
                                    contentDescription = strings.scheduleLocationTitle,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = strings.scheduleLocationTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = if (location.isAutoGps) strings.gpsAutoBadge else strings.manualBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = location.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val isEn = strings.language == AppLanguage.ENGLISH
                            val latHem = if (location.latitude >= 0) (if (isEn) "N" else "LU") else (if (isEn) "S" else "LS")
                            val lngHem = if (location.longitude >= 0) (if (isEn) "E" else "BT") else (if (isEn) "W" else "BB")
                            val latStr = "%.2f° %s".format(abs(location.latitude), latHem)
                            val lngStr = "%.2f° %s".format(abs(location.longitude), lngHem)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "$latStr, $lngStr • ${location.timezoneId}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (today != null) {
                item {
                    AnimatedHijriMoonPhaseCard(
                        hijriDate = today.hijriDate,
                        modifier = Modifier.testTag("hijri_moon_phase_card"),
                    )
                }
            }

            // Weekly Prayer Schedule Table
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.weeklyScheduleTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.weeklyScheduleHint(method.shortLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                prayColors.ornamentStroke.copy(alpha = 0.6f),
                                RoundedCornerShape(22.dp)
                            )
                            .testTag("weekly_schedule_table"),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                    ) {
                        val hScroll = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(hScroll)
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(prayColors.sageCard)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = strings.colDayDate,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.width(126.dp),
                                )
                                PrayerType.entries.forEach { type ->
                                    Text(
                                        text = type.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(68.dp),
                                    )
                                }
                            }

                            weekly.forEachIndexed { idx, daySchedule ->
                                val bg = when {
                                    daySchedule.isToday -> prayColors.tableRowHighlight
                                    idx % 2 == 1 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                    else -> Color.Transparent
                                }

                                Row(
                                    modifier = Modifier
                                        .background(bg)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.width(126.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = daySchedule.dayName,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = if (daySchedule.isToday) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (daySchedule.isToday) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                            if (daySchedule.isToday) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primary,
                                                ) {
                                                    Text(
                                                        text = strings.todayBadge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${daySchedule.shortDateLabel} • ${daySchedule.hijriDate.day} ${daySchedule.hijriDate.monthName.take(6)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    PrayerType.entries.forEach { type ->
                                        val timeStr = daySchedule.times[type]?.formattedTime ?: "--:--"
                                        Text(
                                            text = timeStr,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (daySchedule.isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = if (daySchedule.isToday) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.width(68.dp),
                                        )
                                    }
                                }

                                if (idx < weekly.lastIndex) {
                                    HorizontalDivider(
                                        color = prayColors.subtleDivider.copy(alpha = 0.55f),
                                        thickness = 0.7.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
