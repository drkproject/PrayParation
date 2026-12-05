package com.example.ui.screens

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.alarm.PreviewAudioOption
import com.example.domain.PresetCities
import com.example.model.AlarmSoundType
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.CalculationMethod
import com.example.model.CityPreset
import com.example.model.PrayerAlarmSetting
import com.example.model.PrayerType
import com.example.ui.LocalAppStrings
import com.example.ui.components.CalligraphyOrnamentHeader
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkPrimary
import com.example.ui.theme.DarkSecondary
import com.example.ui.theme.LocalPrayColors
import com.example.ui.theme.PastelBackground
import com.example.ui.theme.PastelPrimary
import com.example.ui.theme.PastelSecondary
import com.example.viewmodel.PrayParationUiState
import com.example.widget.PrayerScheduleWidgetProvider

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingScreen(
    uiState: PrayParationUiState,
    onThemeChanged: (AppThemeMode) -> Unit,
    onLanguageChanged: (AppLanguage) -> Unit,
    onMethodChanged: (CalculationMethod) -> Unit,
    onAlarmEnabledChanged: (PrayerType, Boolean) -> Unit,
    onAlarmSoundChanged: (PrayerType, AlarmSoundType) -> Unit,
    onPreviewSound: (PreviewAudioOption) -> Unit,
    onDetectGps: () -> Unit,
    onGpsDeniedMessage: (String) -> Unit,
    onSelectPresetCity: (CityPreset) -> Unit,
    onSearchManualCity: (String) -> Unit,
    onSaveCustomCoordinates: (String, Double, Double, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val prayColors = LocalPrayColors.current
    val prefs = uiState.preferences

    var showManualLocationDialog by remember { mutableStateOf(false) }
    var showChangelogDialog by remember { mutableStateOf(false) }
    var widgetPinMessage by remember { mutableStateOf<String?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val fine = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fine || coarse) {
            onDetectGps()
        } else {
            onGpsDeniedMessage(strings.permissionDeniedMsg)
        }
    }

    var pendingAlarmPrayer by remember { mutableStateOf<PrayerType?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        pendingAlarmPrayer?.let { onAlarmEnabledChanged(it, true) }
        pendingAlarmPrayer = null
    }

    fun requestGpsDetection() {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            onDetectGps()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }

    fun handleAlarmSwitch(type: PrayerType, enabled: Boolean) {
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingAlarmPrayer = type
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        onAlarmEnabledChanged(type, enabled)
    }

    Box(modifier = modifier.fillMaxSize()) {
        IslamicGeometricBackground(modifier = Modifier.fillMaxSize())

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                CalligraphyOrnamentHeader(
                    arabicPhrase = "بِسْمِ اللَّهِ",
                    subtitle = strings.settingHeaderSubtitle,
                )
            }

            // 1. Theme Selector (Pastel & Dark Theme)
            item {
                SettingSectionCard(title = strings.themeSectionTitle, icon = Icons.Rounded.LightMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ThemePreviewCard(
                            title = strings.pastelThemeTitle,
                            subtitle = strings.pastelThemeSubtitle,
                            selected = prefs.themeMode == AppThemeMode.PASTEL,
                            swatchColors = listOf(PastelBackground, PastelPrimary, PastelSecondary),
                            icon = Icons.Rounded.LightMode,
                            onClick = { onThemeChanged(AppThemeMode.PASTEL) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_pastel_option"),
                        )
                        ThemePreviewCard(
                            title = strings.darkThemeTitle,
                            subtitle = strings.darkThemeSubtitle,
                            selected = prefs.themeMode == AppThemeMode.DARK,
                            swatchColors = listOf(DarkBackground, DarkPrimary, DarkSecondary),
                            icon = Icons.Rounded.DarkMode,
                            onClick = { onThemeChanged(AppThemeMode.DARK) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_dark_option"),
                        )
                    }
                }
            }

            // 2. Language Selector (Bahasa Indonesia & English)
            item {
                SettingSectionCard(
                    title = strings.languageSectionTitle,
                    icon = Icons.Rounded.Language,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = prefs.language == lang
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) {
                                    prayColors.sageCard
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                },
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        prayColors.subtleDivider
                                    },
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onLanguageChanged(lang) }
                                    .testTag("language_option_${lang.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = lang.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Calculation Method Selector
            item {
                SettingSectionCard(
                    title = strings.methodSectionTitle,
                    icon = Icons.Rounded.Calculate,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CalculationMethod.entries.forEach { method ->
                            val selected = prefs.calculationMethod == method
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) {
                                    prayColors.sageCard
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        prayColors.subtleDivider
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onMethodChanged(method) }
                                    .testTag("method_option_${method.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { onMethodChanged(method) },
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.methodDisplayName(method),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = strings.methodDescription(method),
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

            // 4. Location Settings (Auto GPS & Manual)
            item {
                SettingSectionCard(
                    title = strings.locationSectionTitle,
                    icon = Icons.Rounded.LocationOn,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = prayColors.sandCard,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = strings.currentLocationLabel(prefs.location.isAutoGps),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = prefs.location.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Lat: %.4f, Lng: %.4f • %s".format(
                                        prefs.location.latitude,
                                        prefs.location.longitude,
                                        prefs.location.timezoneId,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { requestGpsDetection() },
                                enabled = !uiState.isDetectingLocation,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("detect_gps_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                if (uiState.isDetectingLocation) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.GpsFixed,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.autoGpsButton)
                            }

                            OutlinedButton(
                                onClick = { showManualLocationDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("manual_location_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditLocationAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.manualLocationButton)
                            }
                        }

                        if (!uiState.locationStatusMessage.isNullOrBlank()) {
                            Text(
                                text = uiState.locationStatusMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("location_status_message"),
                            )
                        }
                    }
                }
            }

            // 5. Per-Prayer Alarm Settings (ON/OFF + Beep or Adzan + Sound Test)
            item {
                SettingSectionCard(
                    title = strings.alarmSectionTitle,
                    icon = Icons.Rounded.NotificationsActive,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                        ) {
                            Text(
                                text = strings.testSoundLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val previewItems = listOf(
                                    PreviewAudioOption.ADZAN_SUBUH to strings.soundDisplayName(AlarmSoundType.ADZAN_SUBUH),
                                    PreviewAudioOption.ADZAN_1 to strings.soundDisplayName(AlarmSoundType.ADZAN_1),
                                    PreviewAudioOption.ADZAN_2 to strings.soundDisplayName(AlarmSoundType.ADZAN_2),
                                    PreviewAudioOption.BEEP to strings.soundDisplayName(AlarmSoundType.BEEP),
                                )
                                previewItems.forEach { (option, label) ->
                                    val playing = uiState.activePreviewOption == option
                                    FilterChip(
                                        selected = playing,
                                        onClick = { onPreviewSound(option) },
                                        label = {
                                            Text(
                                                if (playing) {
                                                    strings.stopSoundFormat(label)
                                                } else {
                                                    strings.testSoundFormat(label)
                                                }
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (playing) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        modifier = Modifier.testTag("preview_sound_${option.name.lowercase()}"),
                                    )
                                }
                            }
                        }

                        PrayerType.entries.forEachIndexed { index, prayerType ->
                            val setting = prefs.prayerAlarms[prayerType] ?: PrayerAlarmSetting()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    val activeSoundLabel = strings.soundDisplayName(
                                        if (prayerType == PrayerType.SUBUH && setting.soundType != AlarmSoundType.BEEP) {
                                            AlarmSoundType.ADZAN_SUBUH
                                        } else {
                                            setting.soundType
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prayerType.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = if (setting.enabled) {
                                                strings.alarmActiveFormat(activeSoundLabel)
                                            } else {
                                                strings.alarmMutedLabel
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    Switch(
                                        checked = setting.enabled,
                                        onCheckedChange = { handleAlarmSwitch(prayerType, it) },
                                        modifier = Modifier.testTag("alarm_switch_${prayerType.name.lowercase()}"),
                                    )
                                }

                                if (setting.enabled) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val availableSounds = AlarmSoundType.optionsFor(prayerType)
                                    val effectiveSelected = if (prayerType == PrayerType.SUBUH && setting.soundType != AlarmSoundType.BEEP) {
                                        AlarmSoundType.ADZAN_SUBUH
                                    } else {
                                        setting.soundType
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        availableSounds.forEach { sound ->
                                            val isSelected = effectiveSelected == sound
                                            val soundLabel = strings.soundDisplayName(sound)
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { onAlarmSoundChanged(prayerType, sound) },
                                                label = { Text(strings.soundOptionFormat(soundLabel)) },
                                                leadingIcon = if (isSelected) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                } else null,
                                                modifier = Modifier.testTag(
                                                    "alarm_sound_${prayerType.name.lowercase()}_${sound.id}"
                                                ),
                                            )
                                        }
                                    }
                                    if (prayerType == PrayerType.SUBUH) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = strings.subuhDedicatedAdzanNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }

                            if (index < PrayerType.entries.lastIndex) {
                                HorizontalDivider(color = prayColors.subtleDivider.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }

            // 6. Home Screen Widget Section
            item {
                SettingSectionCard(
                    title = strings.widgetSectionTitle,
                    icon = Icons.Rounded.Widgets,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.widgetSectionDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    val appWidgetManager = AppWidgetManager.getInstance(context)
                                    val provider = ComponentName(context, PrayerScheduleWidgetProvider::class.java)
                                    if (appWidgetManager.isRequestPinAppWidgetSupported) {
                                        appWidgetManager.requestPinAppWidget(provider, null, null)
                                        widgetPinMessage = strings.widgetPinRequestedMsg
                                    } else {
                                        widgetPinMessage = strings.widgetUnsupportedPinMsg
                                    }
                                } else {
                                    widgetPinMessage = strings.widgetUnsupportedPinMsg
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("add_home_widget_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.addWidgetBtn)
                        }

                        if (!widgetPinMessage.isNullOrBlank()) {
                            Text(
                                text = widgetPinMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("widget_pin_status_message"),
                            )
                        }
                    }
                }
            }

            // 7. Small App Info Section ("Developed by drkproject" + GPL License + Info Popup Changelog)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, prayColors.subtleDivider.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showChangelogDialog = true }
                        .testTag("app_info_section"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.appInfoSectionTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.appVersionText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("app_version_text"),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { showChangelogDialog = true },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_changelog_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.viewChangelogBtn,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = strings.developedByText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("developed_by_text"),
                        )
                        Text(
                            text = strings.licenseText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("license_gpl_text"),
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showChangelogDialog) {
        AlertDialog(
            onDismissRequest = { showChangelogDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = {
                Text(
                    text = strings.changelogTitle,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("changelog_dialog"),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = prayColors.sageCard,
                    ) {
                        Text(
                            text = strings.appVersionText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    strings.changelogItems.forEach { entry ->
                        Text(
                            text = entry,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    HorizontalDivider(
                        color = prayColors.subtleDivider.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Text(
                        text = "${strings.developedByText} • ${strings.licenseText}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showChangelogDialog = false },
                    modifier = Modifier.testTag("close_changelog_button"),
                ) {
                    Text(strings.closeBtn)
                }
            },
        )
    }

    if (showManualLocationDialog) {
        ManualLocationDialog(
            currentName = prefs.location.name,
            currentLat = prefs.location.latitude,
            currentLng = prefs.location.longitude,
            currentTz = prefs.location.timezoneId,
            onDismiss = { showManualLocationDialog = false },
            onSelectPreset = { city ->
                onSelectPresetCity(city)
                showManualLocationDialog = false
            },
            onSearchCity = { query ->
                onSearchManualCity(query)
                showManualLocationDialog = false
            },
            onSaveCustom = { name, lat, lng, tz ->
                onSaveCustomCoordinates(name, lat, lng, tz)
                showManualLocationDialog = false
            },
        )
    }
}

@Composable
private fun SettingSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit,
) {
    val prayColors = LocalPrayColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, prayColors.ornamentStroke.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun ThemePreviewCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    swatchColors: List<Color>,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val prayColors = LocalPrayColors.current
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) prayColors.sageCard else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else prayColors.subtleDivider,
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    swatchColors.forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(0.7.dp, Color.Gray.copy(alpha = 0.4f), CircleShape)
                        )
                    }
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ManualLocationDialog(
    currentName: String,
    currentLat: Double,
    currentLng: Double,
    currentTz: String,
    onDismiss: () -> Unit,
    onSelectPreset: (CityPreset) -> Unit,
    onSearchCity: (String) -> Unit,
    onSaveCustom: (String, Double, Double, String) -> Unit,
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var customMode by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf(currentName) }
    var customLat by remember { mutableStateOf(currentLat.toString()) }
    var customLng by remember { mutableStateOf(currentLng.toString()) }
    var customTz by remember { mutableStateOf(currentTz) }

    val filteredCities = remember(searchQuery) {
        if (searchQuery.isBlank()) PresetCities.list
        else PresetCities.list.filter {
            it.fullName.contains(searchQuery, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (customMode) strings.manualCoordTitle else strings.chooseManualLocTitle,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !customMode,
                        onClick = { customMode = false },
                        label = { Text(strings.cityListTab) },
                    )
                    FilterChip(
                        selected = customMode,
                        onClick = { customMode = true },
                        label = { Text(strings.customCoordTab) },
                    )
                }

                if (!customMode) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text(strings.searchCityHint) },
                        singleLine = true,
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { onSearchCity(searchQuery) }) {
                                    Icon(Icons.Rounded.Search, contentDescription = null)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(filteredCities.size) { index ->
                            val city = filteredCities[index]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectPreset(city) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = city.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "${city.country} • ${city.timezoneId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            HorizontalDivider(thickness = 0.5.dp)
                        }
                    }

                    if (searchQuery.isNotBlank()) {
                        TextButton(
                            onClick = { onSearchCity(searchQuery) },
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text(strings.searchOnlineFormat(searchQuery))
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text(strings.locNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = customLat,
                        onValueChange = { customLat = it },
                        label = { Text(strings.latLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = customLng,
                        onValueChange = { customLng = it },
                        label = { Text(strings.lngLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = customTz,
                        onValueChange = { customTz = it },
                        label = { Text(strings.tzLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            if (customMode) {
                Button(
                    onClick = {
                        val lat = customLat.toDoubleOrNull() ?: currentLat
                        val lng = customLng.toDoubleOrNull() ?: currentLng
                        onSaveCustom(customName, lat, lng, customTz)
                    }
                ) {
                    Text(strings.saveBtn)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.closeBtn)
            }
        },
    )
}
