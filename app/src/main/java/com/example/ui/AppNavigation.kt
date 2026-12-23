package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LibraryBooks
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.ui.screens.DrillHubScreen
import com.example.ui.screens.DrillRunnerScreen
import com.example.ui.screens.ImportGenerateSheet
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.SettingsModalSheet
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.LocalVignetteColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val ROUTE_LIBRARY = "library"
const val ROUTE_DRILL = "drill"
const val ROUTE_STATS = "stats"
const val ROUTE_READER = "reader/{moduleId}"
const val ROUTE_DRILL_RUNNER = "drill_runner"

private data class TopLevelTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TOP_LEVEL_TABS = listOf(
    TopLevelTab(ROUTE_LIBRARY, R.string.nav_library, Icons.Rounded.LibraryBooks, Icons.Outlined.LibraryBooks),
    TopLevelTab(ROUTE_DRILL, R.string.nav_drill, Icons.Rounded.Bolt, Icons.Outlined.Bolt),
    TopLevelTab(ROUTE_STATS, R.string.nav_stats, Icons.Rounded.BarChart, Icons.Outlined.BarChart)
)

@Composable
fun VignetteAppShell(viewModel: VignetteViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = LocalVignetteColors.current

    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val preferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val modules by viewModel.modules.collectAsStateWithLifecycle()
    val sectionsByModule by viewModel.sectionsByModule.collectAsStateWithLifecycle()
    val localStats by viewModel.localStats.collectAsStateWithLifecycle()
    val importForm by viewModel.importForm.collectAsStateWithLifecycle()
    val preferredDrillMode by viewModel.preferredDrillMode.collectAsStateWithLifecycle()
    val drillState by viewModel.drillState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showImportSheet by rememberSaveable { mutableStateOf(false) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.buildExportJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: throw IllegalStateException("Could not open export destination.")
                    }
                }.onSuccess {
                    viewModel.showMessage("Offline vault exported successfully.")
                }.onFailure { err ->
                    viewModel.showMessage(err.localizedMessage ?: "Export failed.")
                }
            }
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isTopLevelRoute = currentRoute in setOf(ROUTE_LIBRARY, ROUTE_DRILL, ROUTE_STATS)

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateToDrillRunner() {
        navController.navigate(ROUTE_DRILL_RUNNER) {
            launchSingleTop = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (isTopLevelRoute && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        TOP_LEVEL_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ext.emerald,
                                    selectedTextColor = ext.emerald,
                                    indicatorColor = ext.emeraldSurface,
                                    unselectedIconColor = ext.mutedText,
                                    unselectedTextColor = ext.mutedText
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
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
            ) {
                if (isTopLevelRoute && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TOP_LEVEL_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ext.emerald,
                                    selectedTextColor = ext.emerald,
                                    indicatorColor = ext.emeraldSurface,
                                    unselectedIconColor = ext.mutedText,
                                    unselectedTextColor = ext.mutedText
                                ),
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_LIBRARY
                    ) {
                        composable(ROUTE_LIBRARY) {
                            LibraryScreen(
                                modules = modules,
                                isOnline = isOnline,
                                onModuleClick = { moduleId ->
                                    navController.navigate("reader/$moduleId")
                                },
                                onOpenImportSheet = {
                                    viewModel.resetImportGenerationState()
                                    showImportSheet = true
                                },
                                onOfflineImportBlocked = {
                                    viewModel.showMessage(context.getString(R.string.import_disabled_offline))
                                },
                                onDeleteModule = { viewModel.deleteModule(it) },
                                onOpenSettings = { showSettingsSheet = true }
                            )
                        }

                        composable(ROUTE_DRILL) {
                            DrillHubScreen(
                                modules = modules,
                                sectionsByModule = sectionsByModule,
                                preferredMode = preferredDrillMode,
                                weakSpotCount = localStats.weakSpotCount,
                                isOnline = isOnline,
                                onModeSelected = { viewModel.setPreferredDrillMode(it) },
                                onStartWeakSpots = {
                                    viewModel.startWeakSpotsDrill(onLaunched = ::navigateToDrillRunner)
                                },
                                onStartModuleDrill = { mod ->
                                    viewModel.startModuleDrill(mod.id, mod.title, onLaunched = ::navigateToDrillRunner)
                                },
                                onStartSectionDrill = { mod, sec ->
                                    viewModel.startSectionDrill(
                                        moduleId = mod.id,
                                        sectionId = sec.id,
                                        title = "Sec ${sec.sectionOrder}: ${sec.title}",
                                        onLaunched = ::navigateToDrillRunner
                                    )
                                },
                                onOpenSettings = { showSettingsSheet = true }
                            )
                        }

                        composable(ROUTE_STATS) {
                            StatsScreen(
                                stats = localStats,
                                isOnline = isOnline,
                                onDrillMissedAll = {
                                    viewModel.startWeakSpotsDrill(onLaunched = ::navigateToDrillRunner)
                                },
                                onDrillWeakSection = { sectionId ->
                                    viewModel.startWeakSpotsDrill(
                                        sectionIdFilter = sectionId,
                                        onLaunched = ::navigateToDrillRunner
                                    )
                                },
                                onOpenSettings = { showSettingsSheet = true }
                            )
                        }

                        composable(
                            route = ROUTE_READER,
                            arguments = listOf(navArgument("moduleId") { type = NavType.LongType })
                        ) { entry ->
                            val moduleId = entry.arguments?.getLong("moduleId") ?: -1L
                            val module = modules.firstOrNull { it.id == moduleId }
                            val sections = sectionsByModule[moduleId].orEmpty()
                            ReaderScreen(
                                module = module,
                                sections = sections,
                                isOnline = isOnline,
                                onNavigateBack = { navController.popBackStack() },
                                onToggleSectionCompleted = { viewModel.toggleSectionCompleted(it) },
                                onDrillSection = { sec ->
                                    viewModel.startSectionDrill(
                                        moduleId = moduleId,
                                        sectionId = sec.id,
                                        title = "Sec ${sec.sectionOrder}: ${sec.title}",
                                        onLaunched = ::navigateToDrillRunner
                                    )
                                },
                                onDrillEntireModule = {
                                    if (module != null) {
                                        viewModel.startModuleDrill(
                                            moduleId = module.id,
                                            title = module.title,
                                            onLaunched = ::navigateToDrillRunner
                                        )
                                    }
                                }
                            )
                        }

                        composable(ROUTE_DRILL_RUNNER) {
                            DrillRunnerScreen(
                                state = drillState,
                                onSelectOption = { q, idx -> viewModel.selectAnswerOption(q, idx) },
                                onToggleStrikethrough = { qId, idx -> viewModel.toggleOptionStrikethrough(qId, idx) },
                                onToggleFlag = { q -> viewModel.toggleFlagCurrentQuestion(q) },
                                onNextOrFinish = { viewModel.advanceToNextQuestion() },
                                onExitDrill = {
                                    viewModel.closeDrillSession()
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showImportSheet) {
        ImportGenerateSheet(
            formState = importForm,
            isOnline = isOnline,
            onDismiss = { showImportSheet = false },
            onSourceModeChange = { viewModel.updateImportSourceMode(it) },
            onPdfPicked = { viewModel.onPdfSelected(it) },
            onUseAllPagesChange = { viewModel.updateUseAllPages(it) },
            onPageRangeChange = { s, e -> viewModel.updatePageRange(s, e) },
            onPastedTextChange = { viewModel.updatePastedText(it) },
            onSubjectTagChange = { viewModel.updateSubjectTag(it) },
            onDifficultyChange = { viewModel.updateDifficulty(it) },
            onQuestionCountChange = { viewModel.updateQuestionCount(it) },
            onGenerateClick = {
                viewModel.startModuleGeneration { newModuleId ->
                    showImportSheet = false
                    navController.navigate("reader/$newModuleId")
                }
            }
        )
    }

    if (showSettingsSheet) {
        SettingsModalSheet(
            preferences = preferences,
            onDismiss = { showSettingsSheet = false },
            onThemeSelected = { viewModel.setTheme(it) },
            onFontScaleSelected = { viewModel.setFontScale(it) },
            onExportLocalVault = {
                exportLauncher.launch("vignette_offline_vault.json")
            },
            onRestoreSampleModule = { viewModel.restoreSampleModule() },
            onClearAllLocalData = { viewModel.clearAllLocalData() }
        )
    }
}
