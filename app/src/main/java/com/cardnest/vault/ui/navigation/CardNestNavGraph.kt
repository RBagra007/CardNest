package com.cardnest.vault.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cardnest.vault.AppContainer
import com.cardnest.vault.ui.screens.addedit.AddEditCardScreen
import com.cardnest.vault.ui.screens.addedit.AddEditCardViewModel
import com.cardnest.vault.ui.screens.banks.BanksScreen
import com.cardnest.vault.ui.screens.banks.BanksViewModel
import com.cardnest.vault.ui.screens.cashflow.CashflowScreen
import com.cardnest.vault.ui.screens.cashflow.CashflowViewModel
import com.cardnest.vault.ui.screens.detail.CardDetailScreen
import com.cardnest.vault.ui.screens.detail.CardDetailViewModel
import com.cardnest.vault.ui.screens.home.HomeScreen
import com.cardnest.vault.ui.screens.home.HomeViewModel
import com.cardnest.vault.ui.screens.loans.LoansScreen
import com.cardnest.vault.ui.screens.loans.LoansViewModel
import com.cardnest.vault.ui.screens.scanner.CardScannerScreen
import com.cardnest.vault.ui.screens.settings.SettingsScreen
import com.cardnest.vault.ui.screens.settings.SettingsViewModel
import com.cardnest.vault.ui.screens.subscriptions.SubscriptionsScreen
import com.cardnest.vault.ui.screens.subscriptions.SubscriptionsViewModel

object CardNestRoutes {
    const val HOME = "home"
    const val ADD_EDIT = "add_edit?cardId={cardId}"
    const val DETAIL = "detail/{cardId}"
    const val SCANNER = "scanner"
    const val BANKS = "banks"
    const val LOANS = "loans"
    const val SUBSCRIPTIONS = "subscriptions"
    const val CASHFLOW = "cashflow"
    const val SETTINGS = "settings"

    const val KEY_SCANNED_NUMBER = "scanned_number"
    const val KEY_SCANNED_MONTH = "scanned_month"
    const val KEY_SCANNED_YEAR = "scanned_year"

    const val EXTRA_SHORTCUT_ACTION = "extra_shortcut_action"
    const val SHORTCUT_ADD_CARD = "add_card"
    const val SHORTCUT_SCAN_CARD = "scan_card"
    const val SHORTCUT_UPCOMING_BILLS = "upcoming_bills"

    fun addEdit(cardId: Long? = null): String {
        return if (cardId != null && cardId > 0L) "add_edit?cardId=$cardId" else "add_edit?cardId=-1"
    }

    fun detail(cardId: Long): String = "detail/$cardId"
}

@Composable
fun CardNestNavGraph(
    container: AppContainer,
    flagSecureGlobal: Boolean,
    initialDeepLinkCardId: Long? = null,
    initialShortcutAction: String? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()

    LaunchedEffect(initialDeepLinkCardId, initialShortcutAction) {
        if (initialDeepLinkCardId != null && initialDeepLinkCardId > 0L) {
            navController.navigate(CardNestRoutes.detail(initialDeepLinkCardId)) {
                launchSingleTop = true
            }
            onDeepLinkConsumed()
        } else if (!initialShortcutAction.isNullOrBlank()) {
            when (initialShortcutAction) {
                CardNestRoutes.SHORTCUT_ADD_CARD -> navController.navigate(CardNestRoutes.addEdit()) {
                    launchSingleTop = true
                }
                CardNestRoutes.SHORTCUT_SCAN_CARD -> {
                    navController.navigate(CardNestRoutes.addEdit()) { launchSingleTop = true }
                    navController.navigate(CardNestRoutes.SCANNER) { launchSingleTop = true }
                }
                CardNestRoutes.SHORTCUT_UPCOMING_BILLS -> {
                    navController.navigate(CardNestRoutes.CASHFLOW) { launchSingleTop = true }
                }
            }
            onDeepLinkConsumed()
        }
    }

    NavHost(
        navController = navController,
        startDestination = CardNestRoutes.HOME
    ) {
        composable(CardNestRoutes.HOME) {
            val vm: HomeViewModel = viewModel(
                factory = HomeViewModel.Factory(container.cardRepository)
            )
            HomeScreen(
                viewModel = vm,
                onAddCardClick = { navController.navigate(CardNestRoutes.addEdit()) },
                onScanCardClick = {
                    navController.navigate(CardNestRoutes.addEdit())
                    navController.navigate(CardNestRoutes.SCANNER)
                },
                onManageBanksClick = { navController.navigate(CardNestRoutes.BANKS) },
                onManageLoansClick = { navController.navigate(CardNestRoutes.LOANS) },
                onOpenSubscriptionsClick = { navController.navigate(CardNestRoutes.SUBSCRIPTIONS) },
                onOpenCashflowClick = { navController.navigate(CardNestRoutes.CASHFLOW) },
                onCardClick = { cardId -> navController.navigate(CardNestRoutes.detail(cardId)) },
                onSettingsClick = { navController.navigate(CardNestRoutes.SETTINGS) },
                onLockNowClick = { container.autoLockManager.lockNow() }
            )
        }

        composable(CardNestRoutes.SUBSCRIPTIONS) {
            val vm: SubscriptionsViewModel = viewModel(
                factory = SubscriptionsViewModel.Factory(container.cardRepository)
            )
            SubscriptionsScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(CardNestRoutes.CASHFLOW) {
            val vm: CashflowViewModel = viewModel(
                factory = CashflowViewModel.Factory(container.cardRepository)
            )
            CashflowScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onCardClick = { cardId -> navController.navigate(CardNestRoutes.detail(cardId)) }
            )
        }

        composable(CardNestRoutes.LOANS) {
            val vm: LoansViewModel = viewModel(
                factory = LoansViewModel.Factory(container.cardRepository)
            )
            LoansScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(CardNestRoutes.BANKS) {
            val vm: BanksViewModel = viewModel(
                factory = BanksViewModel.Factory(container.cardRepository)
            )
            BanksScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = CardNestRoutes.ADD_EDIT,
            arguments = listOf(
                navArgument("cardId") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { backStackEntry ->
            val cardIdArg = backStackEntry.arguments?.getLong("cardId")?.takeIf { it > 0L }
            val vm: AddEditCardViewModel = viewModel(
                factory = AddEditCardViewModel.Factory(container.cardRepository, cardIdArg)
            )

            val savedStateHandle = backStackEntry.savedStateHandle
            LaunchedEffect(
                savedStateHandle.get<String>(CardNestRoutes.KEY_SCANNED_NUMBER),
                savedStateHandle.get<Int>(CardNestRoutes.KEY_SCANNED_MONTH),
                savedStateHandle.get<Int>(CardNestRoutes.KEY_SCANNED_YEAR)
            ) {
                val scannedNum = savedStateHandle.remove<String>(CardNestRoutes.KEY_SCANNED_NUMBER)
                val scannedMonth = savedStateHandle.remove<Int>(CardNestRoutes.KEY_SCANNED_MONTH)
                val scannedYear = savedStateHandle.remove<Int>(CardNestRoutes.KEY_SCANNED_YEAR)
                if (scannedNum != null || scannedMonth != null || scannedYear != null) {
                    vm.applyScannedResult(scannedNum, scannedMonth, scannedYear)
                }
            }

            AddEditCardScreen(
                viewModel = vm,
                flagSecureGlobal = flagSecureGlobal,
                onBack = { navController.popBackStack() },
                onScanCardClick = { navController.navigate(CardNestRoutes.SCANNER) },
                onManageBanksClick = { navController.navigate(CardNestRoutes.BANKS) }
            )
        }

        composable(CardNestRoutes.SCANNER) {
            CardScannerScreen(
                flagSecureGlobal = flagSecureGlobal,
                onBack = { navController.popBackStack() },
                onCardScanned = { cardNumber, expiryMonth, expiryYear ->
                    navController.previousBackStackEntry?.savedStateHandle?.apply {
                        if (cardNumber != null) set(CardNestRoutes.KEY_SCANNED_NUMBER, cardNumber)
                        if (expiryMonth != null) set(CardNestRoutes.KEY_SCANNED_MONTH, expiryMonth)
                        if (expiryYear != null) set(CardNestRoutes.KEY_SCANNED_YEAR, expiryYear)
                    }
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = CardNestRoutes.DETAIL,
            arguments = listOf(navArgument("cardId") { type = NavType.LongType })
        ) { backStackEntry ->
            val cardId = backStackEntry.arguments?.getLong("cardId") ?: 0L
            val vm: CardDetailViewModel = viewModel(
                factory = CardDetailViewModel.Factory(container.cardRepository, cardId)
            )
            CardDetailScreen(
                viewModel = vm,
                clipboardManager = container.clipboardManager,
                clipboardAutoClearSeconds = container.appPreferences.getSettingsSnapshot().clipboardAutoClearSeconds.toLong(),
                flagSecureGlobal = flagSecureGlobal,
                onBack = { navController.popBackStack() },
                onEditCard = { id -> navController.navigate(CardNestRoutes.addEdit(id)) }
            )
        }

        composable(CardNestRoutes.SETTINGS) {
            val vm: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(
                    appPreferences = container.appPreferences,
                    autoLockManager = container.autoLockManager,
                    repository = container.cardRepository,
                    onDestroyVault = { container.destroyAllVaultData() }
                )
            )
            SettingsScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
