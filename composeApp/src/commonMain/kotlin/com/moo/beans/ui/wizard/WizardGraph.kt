package com.moo.beans.ui.wizard

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.navArgument
import com.moo.beans.data.ReceiptSource
import com.moo.beans.ui.Screen
import com.moo.beans.ui.rememberImagePicker
import com.moo.beans.ui.wizard.steps.AssignStep
import com.moo.beans.ui.wizard.steps.ItemsStep
import com.moo.beans.ui.wizard.steps.PayerStep
import com.moo.beans.ui.wizard.steps.PeopleStep
import com.moo.beans.ui.wizard.steps.TaxStep
import com.moo.beans.ui.wizard.steps.TipStep
import com.moo.beans.ui.wizard.steps.TotalsStep
import com.moo.beans.viewmodel.WizardViewModel
import org.koin.compose.viewmodel.koinViewModel

/** Resolves the shared [WizardViewModel], scoped to the wizard graph back stack entry. */
@Composable
private fun NavBackStackEntry.wizardViewModel(navController: NavController): WizardViewModel {
    val parent = remember(this) { navController.getBackStackEntry(Screen.WIZARD_ROUTE_PATTERN) }
    return koinViewModel(viewModelStoreOwner = parent)
}

private fun NavController.exitWizard() {
    popBackStack(Screen.WIZARD_ROUTE_PATTERN, inclusive = true)
}

/** Nested navigation graph for the add-receipt wizard. */
fun NavGraphBuilder.wizardGraph(
    navController: NavController,
    onReceiptSaved: () -> Unit = {},
    enterTransition: (androidx.compose.animation.AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition?)? = null,
    exitTransition: (androidx.compose.animation.AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition?)? = null,
    popEnterTransition: (androidx.compose.animation.AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition?)? = null,
    popExitTransition: (androidx.compose.animation.AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition?)? = null,
) {
    navigation(
        startDestination = Screen.WIZARD_ITEMS_ROUTE,
        route = Screen.WIZARD_ROUTE_PATTERN,
        arguments = listOf(
            navArgument(Screen.WIZARD_RECEIPT_ID_ARG) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument(Screen.WIZARD_SOURCE_ARG) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument(Screen.WIZARD_IMPORT_ARG) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        ),
        enterTransition = enterTransition,
        exitTransition = exitTransition,
        popEnterTransition = popEnterTransition,
        popExitTransition = popExitTransition,
    ) {
        val animDuration = 400

        fun NavGraphBuilder.wizardStep(
            route: String,
            content: @Composable (NavBackStackEntry) -> Unit
        ) {
            composable(
                route = route,
                enterTransition = {
                    if (initialState.destination.route?.startsWith("wizard/") == true) {
                        slideInHorizontally(
                            initialOffsetX = { it },
                            animationSpec = tween(animDuration)
                        ) + fadeIn(animationSpec = tween(animDuration))
                    } else null
                },
                exitTransition = {
                    if (targetState.destination.route?.startsWith("wizard/") == true) {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 3 },
                            animationSpec = tween(animDuration)
                        ) + fadeOut(animationSpec = tween(animDuration))
                    } else null
                },
                popEnterTransition = {
                    if (initialState.destination.route?.startsWith("wizard/") == true) {
                        slideInHorizontally(
                            initialOffsetX = { -it / 3 },
                            animationSpec = tween(animDuration)
                        ) + fadeIn(animationSpec = tween(animDuration))
                    } else null
                },
                popExitTransition = {
                    if (targetState.destination.route?.startsWith("wizard/") == true) {
                        slideOutHorizontally(
                            targetOffsetX = { it },
                            animationSpec = tween(animDuration)
                        ) + fadeOut(animationSpec = tween(animDuration))
                    } else null
                }
            ) { content(it) }
        }

        wizardStep(Screen.WIZARD_ITEMS_ROUTE) { entry ->
            // Items is the wizard's start step, so it seeds the shared view model from the launch
            // args: an existing receipt to edit, and/or the source chosen from the + sheet.
            val parent = remember(entry) { navController.getBackStackEntry(Screen.WIZARD_ROUTE_PATTERN) }
            val viewModel = koinViewModel<WizardViewModel>(viewModelStoreOwner = parent)
            val receiptId = parent.arguments?.getString(Screen.WIZARD_RECEIPT_ID_ARG)
            val sourceArg = parent.arguments?.getString(Screen.WIZARD_SOURCE_ARG)
            val importArg = parent.arguments?.getString(Screen.WIZARD_IMPORT_ARG)
            LaunchedEffect(receiptId) { viewModel.loadForEdit(receiptId) }
            LaunchedEffect(sourceArg) {
                sourceArg?.let { runCatching { ReceiptSource.valueOf(it) }.getOrNull()?.let(viewModel::setSource) }
            }
            // Photo-library import scans inline here instead of on its own page: the picker hands bytes
            // straight to the view model, which flips uiState.scanning and ItemsStep renders the load.
            val pickImage = rememberImagePicker { viewModel.scanImage(it) }
            // Auto-open the picker once when launched via the import route. rememberSaveable survives
            // navigating forward and back to Items, so it won't re-open after the user advances.
            var autoImportConsumed by rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                if (importArg == "true" && !autoImportConsumed) {
                    autoImportConsumed = true
                    pickImage()
                }
            }
            ItemsStep(
                viewModel = viewModel,
                onClose = { navController.exitWizard() },
                onScan = { navController.navigate(Screen.WIZARD_CAMERA_ROUTE) },
                onRetryImport = pickImage,
                onContinue = { navController.navigate(Screen.WIZARD_PEOPLE_ROUTE) },
            )
        }
        wizardStep(Screen.WIZARD_PEOPLE_ROUTE) { entry ->
            PeopleStep(
                viewModel = entry.wizardViewModel(navController),
                onClose = { navController.exitWizard() },
                onBack = { navController.popBackStack() },
                onContinue = { navController.navigate(Screen.WIZARD_PAYER_ROUTE) },
            )
        }
        wizardStep(Screen.WIZARD_PAYER_ROUTE) { entry ->
            PayerStep(
                viewModel = entry.wizardViewModel(navController),
                onClose = { navController.exitWizard() },
                onBack = { navController.popBackStack() },
                onContinue = { navController.navigate(Screen.WIZARD_ASSIGN_ROUTE) }
            )
        }
        wizardStep(Screen.WIZARD_ASSIGN_ROUTE) { entry ->
            AssignStep(
                viewModel = entry.wizardViewModel(navController),
                onClose = { navController.exitWizard() },
                onBack = { navController.popBackStack() },
                onContinue = { navController.navigate(Screen.WIZARD_TAX_ROUTE) },
            )
        }
        wizardStep(Screen.WIZARD_TAX_ROUTE) { entry ->
            TaxStep(
                viewModel = entry.wizardViewModel(navController),
                onClose = { navController.exitWizard() },
                onBack = { navController.popBackStack() },
                onContinue = { navController.navigate(Screen.WIZARD_TIP_ROUTE) },
            )
        }
        wizardStep(Screen.WIZARD_TIP_ROUTE) { entry ->
            TipStep(
                viewModel = entry.wizardViewModel(navController),
                onClose = { navController.exitWizard() },
                onBack = { navController.popBackStack() },
                onOpenCalculator = { navController.navigate(Screen.WIZARD_TIP_CALC_ROUTE) },
                onContinue = { navController.navigate(Screen.WIZARD_TOTALS_ROUTE) },
            )
        }
        wizardStep(Screen.WIZARD_TOTALS_ROUTE) { entry ->
            val viewModel = entry.wizardViewModel(navController)
            TotalsStep(
                viewModel = viewModel,
                onClose = { navController.exitWizard() },
                onBack = { navController.popBackStack() },
                onDone = {
                    viewModel.saveAndReset()
                    onReceiptSaved()
                    navController.popBackStack(Screen.WIZARD_ROUTE_PATTERN, inclusive = true)
                },
            )
        }
    }
}
