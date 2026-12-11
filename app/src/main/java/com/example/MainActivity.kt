package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.LocalAppStrings
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JadwalScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.SettingScreen
import com.example.ui.theme.LocalPrayColors
import com.example.ui.theme.PrayParationTheme
import com.example.viewmodel.PrayParationUiState
import com.example.viewmodel.PrayParationViewModel

const val ROUTE_HOME = "home"
const val ROUTE_JADWAL = "jadwal"
const val ROUTE_QIBLA = "qibla"
const val ROUTE_SETTING = "setting"

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: PrayParationViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            PrayParationTheme(
                themeMode = uiState.preferences.themeMode,
                language = uiState.preferences.language,
            ) {
                var splashFinished by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    if (!splashFinished) {
                        kotlinx.coroutines.delay(1500L)
                        splashFinished = true
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    PrayParationAppShell(
                        viewModel = viewModel,
                        uiState = uiState,
                    )

                    AnimatedVisibility(
                        visible = !splashFinished,
                        exit = fadeOut(animationSpec = tween(durationMillis = 450)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFFBF7EB))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { splashFinished = true },
                                )
                                .testTag("splash_launch_screen"),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_splash_launcher),
                                contentDescription = "PrayParation Splash Screen",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayParationAppShell(
    viewModel: PrayParationViewModel,
    uiState: PrayParationUiState,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val prayColors = LocalPrayColors.current
    val strings = LocalAppStrings.current

    val navItems = listOf(
        NavDestinationItem(
            route = ROUTE_HOME,
            label = strings.navHome,
            selectedIcon = Icons.Rounded.Home,
            unselectedIcon = Icons.Outlined.Home,
            testTag = "nav_home",
        ),
        NavDestinationItem(
            route = ROUTE_JADWAL,
            label = strings.navJadwal,
            selectedIcon = Icons.Rounded.CalendarMonth,
            unselectedIcon = Icons.Outlined.CalendarMonth,
            testTag = "nav_jadwal",
        ),
        NavDestinationItem(
            route = ROUTE_QIBLA,
            label = strings.navQibla,
            selectedIcon = Icons.Rounded.Explore,
            unselectedIcon = Icons.Outlined.Explore,
            testTag = "nav_qibla",
        ),
        NavDestinationItem(
            route = ROUTE_SETTING,
            label = strings.navSetting,
            selectedIcon = Icons.Rounded.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            testTag = "nav_setting",
        ),
    )

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = prayColors.sageCard,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars),
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = prayColors.sageCard,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            uiState = uiState,
                            onTogglePrayerAlarm = viewModel::togglePrayerAlarm,
                        )
                    }
                    composable(ROUTE_JADWAL) {
                        JadwalScreen(uiState = uiState)
                    }
                    composable(ROUTE_QIBLA) {
                        QiblaScreen(
                            uiState = uiState,
                            onManualOffsetChanged = viewModel::setQiblaManualOffset,
                        )
                    }
                    composable(ROUTE_SETTING) {
                        SettingScreen(
                            uiState = uiState,
                            onThemeChanged = viewModel::setThemeMode,
                            onLanguageChanged = viewModel::setLanguage,
                            onMethodChanged = viewModel::setCalculationMethod,
                            onAlarmEnabledChanged = viewModel::togglePrayerAlarm,
                            onAlarmSoundChanged = viewModel::setPrayerAlarmSound,
                            onPreviewSound = viewModel::toggleSoundPreview,
                            onDetectGps = viewModel::detectLocationByGps,
                            onGpsDeniedMessage = viewModel::setLocationStatusMessage,
                            onSelectPresetCity = viewModel::selectPresetCity,
                            onSearchManualCity = viewModel::searchAndSetManualCity,
                            onSaveCustomCoordinates = viewModel::setManualCoordinates,
                        )
                    }
                }
            }
        }
    }
}
