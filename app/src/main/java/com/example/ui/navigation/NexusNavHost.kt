package com.example.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.GameManagerScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.SettingsDiagnosticsScreen
import com.example.ui.screens.StorageManagerScreen
import com.example.ui.screens.VirtualAppsScreen
import com.example.ui.viewmodel.NexusViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun NexusAppShell(viewModel: NexusViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NexusDestination.Home.route

    val instances by viewModel.instances.collectAsStateWithLifecycle()
    val assets by viewModel.importedAssets.collectAsStateWithLifecycle()
    val folders by viewModel.authorizedFolders.collectAsStateWithLifecycle()
    val recentActivity by viewModel.recentActivity.collectAsStateWithLifecycle()
    val crashLogs by viewModel.crashLogs.collectAsStateWithLifecycle()
    val gameReports by viewModel.compatibilityReports.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val resources by viewModel.resources.collectAsStateWithLifecycle()
    val hostApps by viewModel.hostApps.collectAsStateWithLifecycle()
    val isScanningHostApps by viewModel.isScanningHostApps.collectAsStateWithLifecycle()
    val googleReport by viewModel.googleServicesReport.collectAsStateWithLifecycle()
    val capabilities by viewModel.capabilities.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val isScanningGames by viewModel.isScanningGames.collectAsStateWithLifecycle()
    val persistedSafCount by viewModel.persistedSafCount.collectAsStateWithLifecycle()

    var openAppsPicker by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    fun navigateTo(dest: NexusDestination) {
        if (currentRoute == dest.route) return
        runCatching {
            val startId = navController.graph.findStartDestination().id
            navController.navigate(dest.route) {
                popUpTo(startId) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = if (useRail) WindowInsets.safeDrawing else WindowInsets.navigationBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 0.dp
                    ) {
                        NexusDestination.all.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .then(if (!useRail) Modifier.statusBarsPadding() else Modifier)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.weight(0.2f))
                        NexusDestination.all.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = NexusDestination.Home.route,
                        enterTransition = { fadeIn(tween(180)) },
                        exitTransition = { fadeOut(tween(150)) }
                    ) {
                        composable(NexusDestination.Home.route) {
                            HomeDashboardScreen(
                                instances = instances,
                                hostApps = hostApps,
                                resources = resources,
                                googleServicesReport = googleReport,
                                capabilities = capabilities,
                                showGoogleSuiteCard = preferences.showGoogleSuiteCard,
                                secretInstanceIds = preferences.secretInstanceIds,
                                hasSecretPin = preferences.hasSecretPin,
                                onAddAppClick = {
                                    openAppsPicker = true
                                    viewModel.refreshHostApps()
                                    navigateTo(NexusDestination.Apps)
                                },
                                onOpenGamesClick = { navigateTo(NexusDestination.Games) },
                                onOpenStorageClick = { navigateTo(NexusDestination.Storage) },
                                onOpenSettingsClick = { navigateTo(NexusDestination.Settings) },
                                onLaunchInstance = viewModel::launchInstance,
                                onLaunchPlayStore = viewModel::openGooglePlayStore,
                                onToggleGoogleSuite = viewModel::toggleGoogleSuiteCard,
                                onAddGoogleAccount = viewModel::openAddGoogleAccount,
                                onKillAllClones = viewModel::killAllClones,
                                onGetDeviceSpecs = viewModel::getDeviceSpecs,
                                onSetSecretPin = viewModel::setSecretPin,
                                onVerifySecretPin = viewModel::verifySecretPin,
                                onToggleSecretInstance = viewModel::setSecretInstance
                            )
                        }
                        composable(NexusDestination.Apps.route) {
                            VirtualAppsScreen(
                                instances = instances,
                                hostApps = hostApps,
                                isScanningHostApps = isScanningHostApps,
                                openPickerInitially = openAppsPicker,
                                onPickerConsumed = { openAppsPicker = false },
                                onRefreshHostApps = viewModel::refreshHostApps,
                                onCreateInstance = viewModel::createInstance,
                                onLaunchInstance = viewModel::launchInstance,
                                onOpenSystemInfo = viewModel::openSystemAppInfo,
                                onDeleteInstance = viewModel::deleteInstance
                            )
                        }
                        composable(NexusDestination.Games.route) {
                            GameManagerScreen(
                                reports = gameReports,
                                googleServicesReport = googleReport,
                                isScanning = isScanningGames,
                                onRescanClick = viewModel::runGameCompatibilityScan,
                                onLaunchGame = viewModel::launchHostPackage,
                                onOpenStorageClick = { navigateTo(NexusDestination.Storage) }
                            )
                        }
                        composable(NexusDestination.Storage.route) {
                            StorageManagerScreen(
                                assets = assets,
                                folders = folders,
                                resources = resources,
                                importState = importState,
                                persistedSafCount = persistedSafCount,
                                onImportDocument = viewModel::importSafDocument,
                                onAuthorizeFolder = viewModel::authorizeSafFolder,
                                onRemoveFolder = viewModel::removeAuthorizedFolder,
                                onVerifyAsset = viewModel::verifyAsset,
                                onDeleteAsset = viewModel::deleteAsset,
                                onPurgeDuplicates = viewModel::purgeDuplicates,
                                onReclaimCache = viewModel::reclaimCache
                            )
                        }
                        composable(NexusDestination.Settings.route) {
                            SettingsDiagnosticsScreen(
                                preferences = preferences,
                                capabilities = capabilities,
                                crashLogs = crashLogs,
                                persistedSafCount = persistedSafCount,
                                onThemeModeChange = viewModel::setThemeMode,
                                onPerformanceProfileChange = viewModel::setPerformanceProfile,
                                onAutoVerifyChange = viewModel::setAutoVerifySha256,
                                onEncryptManifestsChange = viewModel::setEncryptManifests,
                                onPreferLandscapeChange = viewModel::setPreferLandscape,
                                onShowTechNoticesChange = viewModel::setShowTechnicalNotices,
                                onClearCrashLogs = viewModel::clearCrashLogs,
                                onClearActivityLogs = viewModel::clearActivityLogs
                            )
                        }
                    }
                }
            }
        }
    }
}
