package com.budslab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.budslab.core.design.theme.BudsColors
import com.budslab.core.design.theme.BudsLabTheme
import com.budslab.feature.audiolab.AudioLabScreen
import com.budslab.feature.calibration.CalibrationScreen
import com.budslab.feature.dashboard.DashboardScreen
import com.budslab.feature.dashboard.OnboardingScreen
import com.budslab.feature.dashboard.SplashScreen
import com.budslab.feature.devicecontrol.BluetoothManagerScreen
import com.budslab.feature.devicecontrol.GalaxyBudsPanelScreen
import com.budslab.feature.diagnostics.DiagnosticsScreen
import com.budslab.feature.musicplayer.MusicPlayerScreen
import com.budslab.feature.presets.PresetLibraryScreen
import com.budslab.feature.settings.AboutPermissionsScreen
import com.budslab.feature.settings.SettingsScreen
import com.budslab.feature.soundstudio.BassLabScreen
import com.budslab.feature.soundstudio.DynamicsScreen
import com.budslab.feature.soundstudio.ParametricEqScreen
import com.budslab.feature.soundstudio.SoundStudioScreen
import com.budslab.feature.soundstudio.SpatialLabScreen
import com.budslab.feature.soundstudio.VocalLabScreen
import dagger.hilt.android.AndroidEntryPoint

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavTab("dashboard", "Home", Icons.Default.Home),
    BottomNavTab("sound_studio", "Equalizer", Icons.Default.Equalizer),
    BottomNavTab("buds_panel", "Devices", Icons.Default.Headphones),
    BottomNavTab("settings", "Settings", Icons.Default.Settings)
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BudsLabTheme {
                BudsLabRoot()
            }
        }
    }
}

@Composable
fun BudsLabRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BudsColors.Background,
        bottomBar = {
            if (showBottomBar) {
                Column(modifier = Modifier.background(BudsColors.Surface)) {
                    HorizontalDivider(thickness = 1.dp, color = BudsColors.Divider)
                    NavigationBar(
                        containerColor = BudsColors.Surface,
                        tonalElevation = 0.dp
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BudsColors.AccentRed,
                                    selectedTextColor = BudsColors.PrimaryText,
                                    unselectedIconColor = BudsColors.SecondaryText,
                                    unselectedTextColor = BudsColors.SecondaryText,
                                    indicatorColor = BudsColors.AccentRedDim
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "splash",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("splash") {
                SplashScreen(
                    onFinished = { onboardingDone ->
                        val dest = if (onboardingDone) "dashboard" else "onboarding"
                        navController.navigate(dest) {
                            popUpTo("splash") { inclusive = true }
                        }
                    }
                )
            }
            composable("onboarding") {
                OnboardingScreen(
                    onContinue = {
                        navController.navigate("dashboard") {
                            popUpTo("onboarding") { inclusive = true }
                        }
                    }
                )
            }
            composable("dashboard") {
                DashboardScreen(onNavigate = { route -> navController.navigate(route) })
            }
            composable("sound_studio") {
                SoundStudioScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateParametric = { navController.navigate("parametric_eq") },
                    onNavigateSubLab = { route -> navController.navigate(route) }
                )
            }
            composable("parametric_eq") {
                ParametricEqScreen(onBack = { navController.popBackStack() })
            }
            composable("bass_lab") {
                BassLabScreen(onBack = { navController.popBackStack() })
            }
            composable("vocal_lab") {
                VocalLabScreen(onBack = { navController.popBackStack() })
            }
            composable("spatial_lab") {
                SpatialLabScreen(onBack = { navController.popBackStack() })
            }
            composable("dynamics") {
                DynamicsScreen(onBack = { navController.popBackStack() })
            }
            composable("music_player") {
                MusicPlayerScreen(onBack = { navController.popBackStack() })
            }
            composable("audio_lab") {
                AudioLabScreen(onBack = { navController.popBackStack() })
            }
            composable("calibration") {
                CalibrationScreen(onBack = { navController.popBackStack() })
            }
            composable("bt_manager") {
                BluetoothManagerScreen(
                    onBack = { navController.popBackStack() },
                    onOpenBudsPanel = { navController.navigate("buds_panel") }
                )
            }
            composable("buds_panel") {
                GalaxyBudsPanelScreen(
                    onBack = { navController.popBackStack() },
                    onOpenBtManager = { navController.navigate("bt_manager") },
                    onOpenDiagnostics = { navController.navigate("diagnostics") }
                )
            }
            composable("diagnostics") {
                DiagnosticsScreen(onBack = { navController.popBackStack() })
            }
            composable("presets") {
                PresetLibraryScreen(onBack = { navController.popBackStack() })
            }
            composable("settings") {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAboutPermissions = { navController.navigate("about_permissions") }
                )
            }
            composable("about_permissions") {
                AboutPermissionsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
