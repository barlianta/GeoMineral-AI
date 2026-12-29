package com.geomineral.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.geomineral.ai.ui.GeoMineralViewModel
import com.geomineral.ai.ui.screens.CatalogScreen
import com.geomineral.ai.ui.screens.HomeScreen
import com.geomineral.ai.ui.screens.ResultScreen
import com.geomineral.ai.ui.screens.ScannerScreen
import com.geomineral.ai.ui.screens.SettingsScreen
import com.geomineral.ai.ui.theme.GeoMineralTheme
import com.geomineral.ai.util.ImageStorageHelper
import com.geomineral.ai.util.LocationHelper

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GeoMineralTheme {
                GeoMineralRoot()
            }
        }
    }
}

private object Routes {
    const val HOME = "home"
    const val SCANNER = "scanner"
    const val CATALOG = "catalog"
    const val SETTINGS = "settings"
    const val RESULT = "result"
}

@Composable
private fun GeoMineralRoot(vm: GeoMineralViewModel = viewModel()) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val history by vm.history.collectAsState()
    val settings by vm.settings.collectAsState()
    val currentScan by vm.currentScan.collectAsState()
    val isAnalyzing by vm.isAnalyzing.collectAsState()
    val statusMessage by vm.statusMessage.collectAsState()

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusMessage()
        }
    }

    val quickGalleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val file = ImageStorageHelper.copyUriToSampleFile(context, uri)
            if (file != null) {
                val gps = LocationHelper.getLastKnownCoordinate(context)
                vm.analyzeSpecimen(
                    imagePath = file.absolutePath,
                    sampleCode = "",
                    latitude = gps?.latitude,
                    longitude = gps?.longitude,
                    fieldLocationName = "",
                    fieldNotes = ""
                ) {
                    navController.navigate(Routes.RESULT)
                }
            }
        }
    }

    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route

    val showBottomBar = currentRoute != Routes.RESULT

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == Routes.HOME,
                        onClick = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.HOME) { inclusive = true }
                            }
                        },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Beranda") },
                        label = { Text("Beranda") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.SCANNER,
                        onClick = { navController.navigate(Routes.SCANNER) },
                        icon = { Icon(Icons.Default.CameraAlt, contentDescription = "Scanner") },
                        label = { Text("Scanner") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.CATALOG,
                        onClick = { navController.navigate(Routes.CATALOG) },
                        icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Katalog") },
                        label = { Text("Katalog") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.SETTINGS,
                        onClick = { navController.navigate(Routes.SETTINGS) },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Pengaturan") },
                        label = { Text("Pengaturan") }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    settings = settings,
                    recentScans = history,
                    onOpenScanner = { navController.navigate(Routes.SCANNER) },
                    onPickFromGallery = { quickGalleryLauncher.launch("image/*") },
                    onOpenScanDetail = { scan ->
                        vm.selectScan(scan)
                        navController.navigate(Routes.RESULT)
                    },
                    onOpenCatalog = { navController.navigate(Routes.CATALOG) }
                )
            }

            composable(Routes.SCANNER) {
                ScannerScreen(
                    settings = settings,
                    isAnalyzing = isAnalyzing,
                    onImageReady = { path, code, lat, lon, locName, notes ->
                        vm.analyzeSpecimen(
                            imagePath = path,
                            sampleCode = code,
                            latitude = lat,
                            longitude = lon,
                            fieldLocationName = locName,
                            fieldNotes = notes
                        ) {
                            navController.navigate(Routes.RESULT)
                        }
                    }
                )
            }

            composable(Routes.CATALOG) {
                CatalogScreen(
                    scans = history,
                    onOpenScan = { scan ->
                        vm.selectScan(scan)
                        navController.navigate(Routes.RESULT)
                    },
                    onDeleteScan = { vm.deleteScan(it) }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    onSave = { vm.updateSettings(it) }
                )
            }

            composable(Routes.RESULT) {
                val activeScan = currentScan
                if (activeScan != null) {
                    ResultScreen(
                        scan = activeScan,
                        isAnalyzing = isAnalyzing,
                        onBack = { navController.popBackStack() },
                        onSubmitSupplementaryTests = { tests ->
                            vm.reEvaluateWithSupplementaryTests(activeScan, tests)
                        },
                        onSaveVerifiedLabel = { label ->
                            vm.saveVerifiedLabel(activeScan, label)
                        }
                    )
                } else {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                }
            }
        }
    }
}
