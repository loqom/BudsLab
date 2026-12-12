package com.budslab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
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

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BudsLabTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = BudsColors.Background
                ) { innerPadding ->
                    BudsLabNavHost(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun BudsLabNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "splash",
        modifier = modifier
    ) {
        // 1. Splash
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
        // 2. Onboarding
        composable("onboarding") {
            OnboardingScreen(
                onContinue = {
                    navController.navigate("dashboard") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                }
            )
        }
        // 3. Dashboard
        composable("dashboard") {
            DashboardScreen(onNavigate = { route -> navController.navigate(route) })
        }
        // 4. Sound Studio (20-band Graphic EQ)
        composable("sound_studio") {
            SoundStudioScreen(
                onBack = { navController.popBackStack() },
                onNavigateParametric = { navController.navigate("parametric_eq") }
            )
        }
        // 5. Parametric EQ
        composable("parametric_eq") {
            ParametricEqScreen(onBack = { navController.popBackStack() })
        }
        // 6. Bass Laboratory
        composable("bass_lab") {
            BassLabScreen(onBack = { navController.popBackStack() })
        }
        // 7. Vocal & Clarity Laboratory
        composable("vocal_lab") {
            VocalLabScreen(onBack = { navController.popBackStack() })
        }
        // 8. Spatial Audio Laboratory
        composable("spatial_lab") {
            SpatialLabScreen(onBack = { navController.popBackStack() })
        }
        // 9. Dynamic Processing
        composable("dynamics") {
            DynamicsScreen(onBack = { navController.popBackStack() })
        }
        // 10. Music Player
        composable("music_player") {
            MusicPlayerScreen(onBack = { navController.popBackStack() })
        }
        // 11. Audio Visualiser & Testing Tools
        composable("audio_lab") {
            AudioLabScreen(onBack = { navController.popBackStack() })
        }
        // 12. Personal Sound Calibration
        composable("calibration") {
            CalibrationScreen(onBack = { navController.popBackStack() })
        }
        // 13. Bluetooth Device Manager
        composable("bt_manager") {
            BluetoothManagerScreen(
                onBack = { navController.popBackStack() },
                onOpenBudsPanel = { navController.navigate("buds_panel") }
            )
        }
        // 14. Galaxy Buds Core Control Panel
        composable("buds_panel") {
            GalaxyBudsPanelScreen(onBack = { navController.popBackStack() })
        }
        // 15. Audio Diagnostics
        composable("diagnostics") {
            DiagnosticsScreen(onBack = { navController.popBackStack() })
        }
        // 16. Preset Library
        composable("presets") {
            PresetLibraryScreen(onBack = { navController.popBackStack() })
        }
        // 17. Settings
        composable("settings") {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenAboutPermissions = { navController.navigate("about_permissions") }
            )
        }
        // 18. About & Permissions
        composable("about_permissions") {
            AboutPermissionsScreen(onBack = { navController.popBackStack() })
        }
    }
}
