package com.moo.beans

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.moo.beans.ads.AdBanner
import com.moo.beans.data.ReceiptSource
import com.moo.beans.data.ThemeRepository
import com.moo.beans.ui.CalculatorScreen
import com.moo.beans.ui.CameraCaptureScreen
import com.moo.beans.ui.PeopleScreen
import com.moo.beans.ui.PlatformBackHandler
import com.moo.beans.ui.ProScreen
import com.moo.beans.ui.rememberAppExiter
import com.moo.beans.ui.ReceiptsScreen
import com.moo.beans.ui.Screen
import com.moo.beans.ui.SettingsListScreen
import com.moo.beans.ui.SplitRulesSettings
import com.moo.beans.ui.SupportScreen
import com.moo.beans.ui.TaxTipPreferencesScreen
import com.moo.beans.ui.TipCalculatorScreen
import com.moo.beans.ui.TipRangeSettings
import com.moo.beans.ui.components.DetailScaffold
import com.moo.beans.ui.components.ScreenHeader
import com.moo.beans.ui.nav.BeansBarHeight
import com.moo.beans.ui.nav.BeansBottomBar
import com.moo.beans.ui.nav.BeansFab
import com.moo.beans.ui.nav.BeansFabSize
import com.moo.beans.ui.theme.BeansTheme
import com.moo.beans.ui.wizard.wizardGraph
import com.moo.beans.util.toFixed2
import com.moo.beans.viewmodel.CalculatorViewModel
import com.moo.beans.viewmodel.PeopleViewModel
import com.moo.beans.viewmodel.ReceiptsViewModel
import com.moo.beans.viewmodel.SettingsViewModel
import com.moo.beans.viewmodel.WizardViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private val MAIN_TABS = listOf(
    Screen.Calculator,
    Screen.People,
    Screen.Receipts,
    Screen.Settings,
)

@Composable
fun BeansApp() {
    val themeRepository: ThemeRepository = koinInject()
    val darkPreference by themeRepository.darkPreference.collectAsStateWithLifecycle(
        initialValue = themeRepository.initialDarkPreference,
    )
    BeansTheme(darkPreference = darkPreference) {
        // Scanning runs through the cloud (Gemini), so there's no on-device model to download — the
        // app boots straight into the UI. The OfflineModelSplash gate is kept in the codebase for the
        // on-device revert path; re-add it here if you re-bind a NobodyWho ReceiptScanner.
        BeansNav()
    }
}

@Composable
private fun BeansNav() {
    val rootNavController = rememberNavController()
    // Set when the wizard finishes so MainScreen can switch to the Receipts tab on return. The tab
    // NavController lives inside MainScreen, so a root-level navigate can't select it directly.
    var pendingTabRoute by rememberSaveable { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavHost(
            navController = rootNavController,
            startDestination = Screen.MAIN_ROUTE,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(
                route = Screen.MAIN_ROUTE,
                enterTransition = { fadeIn(tween(WizardAnimMillis)) },
                exitTransition = { fadeOut(tween(WizardAnimMillis)) },
            ) {
                MainScreen(
                    pendingTabRoute = pendingTabRoute,
                    onPendingTabConsumed = { pendingTabRoute = null },
                    onAddManual = {
                        rootNavController.navigate(Screen.wizardRoute(ReceiptSource.Manual)) {
                            launchSingleTop = true
                        }
                    },
                    onAddScan = {
                        // Push the wizard graph first so the camera can resolve the graph-scoped
                        // WizardViewModel, then slide the camera up over it.
                        rootNavController.navigate(Screen.wizardRoute(ReceiptSource.Scan)) {
                            launchSingleTop = true
                        }
                        rootNavController.navigate(Screen.WIZARD_CAMERA_ROUTE)
                    },
                    onAddImport = {
                        // Lands on the wizard's Items step, which auto-opens the photo picker and
                        // scans inline — no dedicated import page.
                        rootNavController.navigate(Screen.wizardImportRoute()) {
                            launchSingleTop = true
                        }
                    },
                    onEditReceipt = { id ->
                        rootNavController.navigate(Screen.wizardEditRoute(id)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenSettingsDetail = { route ->
                        rootNavController.navigate(route) { launchSingleTop = true }
                    },
                )
            }

            wizardGraph(
                navController = rootNavController,
                onReceiptSaved = { pendingTabRoute = Screen.Receipts.route },
                enterTransition = {
                    slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = tween(WizardAnimMillis)
                    ) + fadeIn(animationSpec = tween(WizardAnimMillis))
                },
                popExitTransition = {
                    slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(WizardAnimMillis),
                    ) + fadeOut(animationSpec = tween(WizardAnimMillis))
                },
            )

            composable(
                route = Screen.WIZARD_CAMERA_ROUTE,
                enterTransition = {
                    slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = tween(WizardAnimMillis)
                    ) + fadeIn(animationSpec = tween(WizardAnimMillis))
                },
                popExitTransition = {
                    slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(WizardAnimMillis),
                    ) + fadeOut(animationSpec = tween(WizardAnimMillis))
                },
            ) { entry ->
                val wizardEntry = remember(entry) {
                    rootNavController.getBackStackEntry(Screen.WIZARD_ROUTE_PATTERN)
                }
                val wizardViewModel = koinViewModel<WizardViewModel>(
                    viewModelStoreOwner = wizardEntry,
                )
                CameraCaptureScreen(
                    onReceiptParsed = { receipt ->
                        wizardViewModel.ingestParsedReceipt(receipt)
                        // Pop the camera to reveal whatever launched it: the wizard at People for an
                        // initial scan, or the Items step for a re-scan.
                        rootNavController.popBackStack()
                    },
                    onDone = { rootNavController.popBackStack() },
                )
            }

            composable(
                route = Screen.WIZARD_TIP_CALC_ROUTE,
                enterTransition = {
                    slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = tween(WizardAnimMillis)
                    ) + fadeIn(animationSpec = tween(WizardAnimMillis))
                },
                popExitTransition = {
                    slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(WizardAnimMillis),
                    ) + fadeOut(animationSpec = tween(WizardAnimMillis))
                },
            ) { entry ->
                val wizardEntry = remember(entry) {
                    rootNavController.getBackStackEntry(Screen.WIZARD_ROUTE_PATTERN)
                }
                val wizardViewModel = koinViewModel<WizardViewModel>(
                    viewModelStoreOwner = wizardEntry,
                )
                val wizardState by wizardViewModel.uiState.collectAsStateWithLifecycle()
                TipCalculatorScreen(
                    viewModel = koinViewModel<CalculatorViewModel>(),
                    subtotal = wizardState.itemsSubtotal.let { if (it > 0.0) it.toFixed2() else "" },
                    onApply = { tip ->
                        wizardViewModel.setTip(tip)
                        rootNavController.popBackStack()
                    },
                    onClose = { rootNavController.popBackStack() },
                )
            }

            settingsDetail(Screen.SETTINGS_TAX_TIP_ROUTE, "Tax/Tip Preferences", rootNavController) {
                TaxTipPreferencesScreen(onNavigate = { route ->
                    rootNavController.navigate(route) { launchSingleTop = true }
                })
            }
            settingsDetail(Screen.SETTINGS_TIP_RANGE_ROUTE, "Tip slider range", rootNavController) {
                TipRangeSettings(koinViewModel<SettingsViewModel>())
            }
            settingsDetail(Screen.SETTINGS_SPLIT_RULES_ROUTE, "Default split rules", rootNavController) {
                SplitRulesSettings(koinViewModel<SettingsViewModel>())
            }
            settingsDetail(Screen.SETTINGS_PRO_ROUTE, "Beans Pro", rootNavController) {
                ProScreen()
            }
            settingsDetail(Screen.SETTINGS_SUPPORT_ROUTE, "Support", rootNavController) {
                SupportScreen()
            }
        }
    }
}

/**
 * A full-screen settings drill-down destination in the root nav graph (renders over the tab bar).
 * Slides in from the right (right-to-left) and slides back out on pop.
 */
private fun NavGraphBuilder.settingsDetail(
    route: String,
    title: String,
    navController: androidx.navigation.NavController,
    content: @Composable () -> Unit,
) {
    composable(
        route = route,
        // The incoming screen slides in from the right; the one being left fades out (and fades back
        // in on pop). Same treatment as MAIN -> Tax/Tip, so detail -> detail behaves identically.
        enterTransition = {
            slideInHorizontally(animationSpec = tween(WizardAnimMillis), initialOffsetX = { it }) +
                fadeIn(animationSpec = tween(WizardAnimMillis))
        },
        exitTransition = { fadeOut(animationSpec = tween(WizardAnimMillis)) },
        popEnterTransition = { fadeIn(animationSpec = tween(WizardAnimMillis)) },
        popExitTransition = {
            slideOutHorizontally(animationSpec = tween(WizardAnimMillis), targetOffsetX = { it }) +
                fadeOut(animationSpec = tween(WizardAnimMillis))
        },
    ) {
        DetailScaffold(title = title, onBack = { navController.popBackStack() }) {
            content()
        }
    }
}

@Composable
private fun MainScreen(
    pendingTabRoute: String?,
    onPendingTabConsumed: () -> Unit,
    onAddManual: () -> Unit,
    onAddScan: () -> Unit,
    onAddImport: () -> Unit,
    onEditReceipt: (String) -> Unit,
    onOpenSettingsDetail: (String) -> Unit,
) {
    val tabNavController = rememberNavController()
    val navBackStackEntry by tabNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // System back on a top-level tab prompts to exit instead of hopping back to the Calculator tab.
    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    // Add-receipt menu, shown as a modal bottom sheet. The sheet manages its own show/hide animation,
    // so a single boolean is all the state we need (vs. the old hand-rolled speed-dial sequencing).
    var addMenuExpanded by rememberSaveable { mutableStateOf(false) }

    val exitApp = rememberAppExiter()
    // System back closes the add menu first if it's open, otherwise prompts to exit.
    PlatformBackHandler(enabled = true) {
        if (addMenuExpanded) addMenuExpanded = false else showExitDialog = true
    }

    // Honor a tab switch requested while away from MainScreen (e.g. after the wizard saves).
    LaunchedEffect(pendingTabRoute) {
        val target = pendingTabRoute ?: return@LaunchedEffect
        if (currentRoute != target) {
            tabNavController.navigate(target) {
                popUpTo(Screen.Calculator.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        onPendingTabConsumed()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                BeansBottomBar(
                    tabs = MAIN_TABS,
                    currentRoute = currentRoute,
                    onTabSelected = { screen ->
                        if (currentRoute != screen.route) {
                            tabNavController.navigate(screen.route) {
                                popUpTo(Screen.Calculator.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
            }
        ) { paddingValues ->
            Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = tabNavController,
                    startDestination = Screen.Calculator.route,
                    modifier = Modifier.fillMaxSize(),
                    enterTransition = { fadeIn(tween(WizardAnimMillis)) },
                    exitTransition = { fadeOut(tween(WizardAnimMillis)) },
                ) {
                    val tabBottomPadding = paddingValues.calculateBottomPadding() + AdHeight
                    composable(Screen.Calculator.route) {
                        TabScaffold("Tip Calculator", tabBottomPadding) {
                            CalculatorScreen(koinViewModel<CalculatorViewModel>())
                        }
                    }
                    composable(Screen.People.route) {
                        TabScaffold("Balance Overview", tabBottomPadding) {
                            PeopleScreen(koinViewModel<PeopleViewModel>())
                        }
                    }
                    composable(Screen.Receipts.route) {
                        TabScaffold("Receipts", tabBottomPadding) {
                            ReceiptsScreen(
                                viewModel = koinViewModel<ReceiptsViewModel>(),
                                onEdit = onEditReceipt,
                            )
                        }
                    }
                    composable(Screen.Settings.route) {
                        TabScaffold("Settings", tabBottomPadding) {
                            SettingsListScreen(
                                viewModel = koinViewModel<SettingsViewModel>(),
                                onNavigate = onOpenSettingsDetail,
                            )
                        }
                    }
                }

                AdBanner(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = paddingValues.calculateBottomPadding())
                )
            }
        }

        if (addMenuExpanded) {
            AddReceiptSheet(
                onDismiss = { addMenuExpanded = false },
                onAction = { action ->
                    addMenuExpanded = false
                    when (action) {
                        AddAction.Scan -> onAddScan()
                        AddAction.Import -> onAddImport()
                        AddAction.Manual -> onAddManual()
                    }
                },
            )
        }

        // The + is a persistent overlay above everything (incl. the scrim), so it stays crisp and
        // its +→× rotation is one continuous animation rather than a swap with the bar's FAB.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = (BeansBarHeight - BeansFabSize) / 2),
        ) {
            BeansFab(
                onClick = { addMenuExpanded = !addMenuExpanded },
                expanded = addMenuExpanded,
            )
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Exit app?") },
            text = { Text("Are you sure you want to close the app?") },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    exitApp()
                }) { Text("Exit") }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) { Text("Cancel") }
            },
        )
    }

}

private enum class AddAction { Scan, Import, Manual }

private data class AddMenuItem(val icon: ImageVector, val label: String, val action: AddAction)

/** Add-receipt sources, in the order shown in the sheet. */
private val AddMenuItems = listOf(
    AddMenuItem(Icons.Filled.CameraAlt, "Scan with Camera", AddAction.Scan),
    AddMenuItem(Icons.Filled.PhotoLibrary, "Import from Photos", AddAction.Import),
    AddMenuItem(Icons.Filled.Edit, "Manual Entry", AddAction.Manual),
)

/**
 * Add-receipt menu as a Material 3 [ModalBottomSheet]: full-width rows that grow with the font scale
 * (the old fixed-width speech bubble cramped/wrapped under large dynamic fonts). Once the sheet is up,
 * the rows bubble in top→bottom with a bouncy spring. Picking an option animates the sheet closed
 * first, then fires the action so the transition into the wizard is clean.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddReceiptSheet(
    onDismiss: () -> Unit,
    onAction: (AddAction) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    // Animate the sheet out, then run the action once it's actually hidden.
    fun dismissThen(block: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) block()
        }
    }
    // Stagger the rows in top→bottom after the sheet has settled.
    val rowsShown = remember { mutableStateListOf(*Array(AddMenuItems.size) { false }) }
    LaunchedEffect(Unit) {
        delay(120) // let the sheet rise before the rows pop
        AddMenuItems.indices.forEach { i ->
            rowsShown[i] = true
            delay(60)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Add a receipt",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            )
            AddMenuItems.forEachIndexed { i, item ->
                val progress by animateFloatAsState(
                    targetValue = if (rowsShown.getOrElse(i) { false }) 1f else 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow,
                    ),
                    label = "addRow$i",
                )
                AddReceiptOption(
                    icon = item.icon,
                    label = item.label,
                    onClick = { dismissThen { onAction(item.action) } },
                    modifier = Modifier.graphicsLayer {
                        alpha = progress
                        val scale = 0.85f + 0.15f * progress
                        scaleX = scale
                        scaleY = scale
                        translationY = (1f - progress) * 24.dp.toPx()
                    },
                )
            }
        }
    }
}

/** A single rounded action row inside the add-receipt sheet. */
@Composable
private fun AddReceiptOption(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/**
 * Shared chrome for every top-level tab: a bold [ScreenHeader] pinned at the top with the screen
 * [content] filling the rest. Centralizing the header here keeps its placement identical across
 * tabs and applies the status-bar inset + bottom (nav + ad) inset once.
 */
@Composable
private fun TabScaffold(
    title: String,
    bottomPadding: Dp,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(bottom = bottomPadding),
    ) {
        ScreenHeader(title)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            content()
        }
    }
}

private val AdHeight = 50.dp
private const val WizardAnimMillis = 400
