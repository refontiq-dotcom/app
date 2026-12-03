package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.*
import com.example.ui.state.SejouraUiState
import com.example.ui.state.SejouraViewModel
import com.example.ui.theme.SejouraTheme
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: SejouraViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(vm) {
                vm.toastMessage.collectLatest { message ->
                    snackbarHostState.showSnackbar(message)
                }
            }

            SejouraTheme(darkTheme = state.prefs.darkTheme) {
                SejouraAppShell(
                    state = state,
                    vm = vm,
                    snackbarHostState = snackbarHostState
                )
            }
        }
    }
}

private data class NavTabItem(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SejouraAppShell(
    state: SejouraUiState,
    vm: SejouraViewModel,
    snackbarHostState: SnackbarHostState
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val isLoggedIn = !state.prefs.loggedInRole.isNullOrBlank()
    val startDestination: AppRoute = AppRoute.Auth

    // Auto-redirect when auth state changes
    LaunchedEffect(isLoggedIn, state.isHousekeeper) {
        if (!state.isReady) return@LaunchedEffect
        val isOnAuth = currentDest?.hasRoute(AppRoute.Auth::class) == true
        if (isLoggedIn && isOnAuth) {
            val target: AppRoute = if (state.isHousekeeper) AppRoute.Operations else AppRoute.Dashboard
            navController.navigate(target) {
                popUpTo(AppRoute.Auth) { inclusive = true }
            }
        } else if (!isLoggedIn && currentDest != null && !isOnAuth && currentDest.hasRoute(AppRoute.GuestPortal::class).not()) {
            navController.navigate(AppRoute.Auth) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    val navItems = remember(state.userRole) {
        when (state.userRole) {
            "menagere" -> listOf(
                NavTabItem(AppRoute.Operations, "Ménage", Icons.Rounded.CleaningServices, Icons.Outlined.CleaningServices, "nav_ops"),
                NavTabItem(AppRoute.More, "Paramètres", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_more")
            )
            "receptionniste" -> listOf(
                NavTabItem(AppRoute.Dashboard, "Accueil", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
                NavTabItem(AppRoute.Bookings, "Réservations", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_bookings"),
                NavTabItem(AppRoute.Operations, "Opérations", Icons.Rounded.MeetingRoom, Icons.Outlined.MeetingRoom, "nav_ops"),
                NavTabItem(AppRoute.More, "Plus", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_more")
            )
            else -> listOf(
                NavTabItem(AppRoute.Dashboard, "Accueil", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
                NavTabItem(AppRoute.Bookings, "Séjours", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_bookings"),
                NavTabItem(AppRoute.Operations, "Opérations", Icons.Rounded.MeetingRoom, Icons.Outlined.MeetingRoom, "nav_ops"),
                NavTabItem(AppRoute.Finance, "Finances", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_finance"),
                NavTabItem(AppRoute.More, "Gestion", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_more")
            )
        }
    }

    val showChrome = isLoggedIn && navItems.any { item -> currentDest?.hasRoute(item.route::class) == true }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                if (showChrome) {
                    TopAppBar(
                        title = {
                            val title = when {
                                currentDest?.hasRoute(AppRoute.Dashboard::class) == true -> "Tableau de bord"
                                currentDest?.hasRoute(AppRoute.Bookings::class) == true -> "Réservations"
                                currentDest?.hasRoute(AppRoute.Operations::class) == true ->
                                    if (state.isHousekeeper) "Ménage" else "Opérations"
                                currentDest?.hasRoute(AppRoute.Finance::class) == true -> "Comptabilité & Audit"
                                currentDest?.hasRoute(AppRoute.More::class) == true -> "Gestion & Paramètres"
                                else -> "Séjoura"
                            }
                            Text(title)
                        },
                        actions = {
                            IconButton(onClick = { vm.toggleDarkTheme(!state.prefs.darkTheme) }) {
                                Icon(
                                    imageVector = if (state.prefs.darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = "Changer le thème"
                                )
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (showChrome && !isWide) {
                    NavigationBar {
                        navItems.forEach { item ->
                            val selected = currentDest?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        launchSingleTop = true
                                        restoreState = true
                                        popUpTo(navItems.first().route) { saveState = true }
                                    }
                                },
                                icon = {
                                    Icon(
                                        if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag)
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
                if (showChrome && isWide) {
                    NavigationRail {
                        navItems.forEach { item ->
                            val selected = currentDest?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        launchSingleTop = true
                                        restoreState = true
                                        popUpTo(navItems.first().route) { saveState = true }
                                    }
                                },
                                icon = {
                                    Icon(
                                        if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = startDestination
                    ) {
                        composable<AppRoute.Auth> {
                            AuthScreen(
                                state = state,
                                onManagerLogin = vm::loginAsManager,
                                onStaffPinLogin = vm::loginWithPin,
                                onQuickStaffSwitch = vm::switchRoleDemo,
                                onOpenGuestPortal = { navController.navigate(AppRoute.GuestPortal) },
                                onToggleTheme = vm::toggleDarkTheme
                            )
                        }

                        composable<AppRoute.Dashboard> {
                            DashboardScreen(
                                state = state,
                                onSelectAccommodation = vm::setActiveAccommodation,
                                onCheckIn = { b, c, rm ->
                                    vm.checkInBooking(
                                        b, c, c?.fullName ?: "", c?.phone ?: "",
                                        c?.idType ?: "CNI", c?.idNumber ?: "", c?.nationality ?: "", rm.roomNumber
                                    )
                                },
                                onCheckOut = { b, rm, rtName, due ->
                                    vm.checkOutBooking(b, rm.roomNumber, rtName, due, "cash", "")
                                },
                                onRecordPayment = { b, amt, meth, op ->
                                    vm.recordBookingPayment(b, amt, meth, op, "Encaissement tableau de bord")
                                },
                                onProcessRequest = vm::processServiceRequest,
                                onOpenBookings = {
                                    navController.navigate(AppRoute.Bookings) { launchSingleTop = true }
                                },
                                onOpenClientProfile = { clientId ->
                                    navController.navigate(AppRoute.ClientProfile(clientId))
                                },
                                onOpenGuestPortal = { navController.navigate(AppRoute.GuestPortal) }
                            )
                        }

                        composable<AppRoute.Bookings> {
                            BookingsScreen(
                                state = state,
                                onCreateBooking = vm::createBooking,
                                onCheckIn = vm::checkInBooking,
                                onRecordPayment = vm::recordBookingPayment,
                                onCheckOut = vm::checkOutBooking,
                                onExtendStay = vm::extendBooking,
                                onCancelOrNoShow = vm::cancelOrNoShow,
                                onOpenClientProfile = { clientId ->
                                    navController.navigate(AppRoute.ClientProfile(clientId))
                                }
                            )
                        }

                        composable<AppRoute.Operations> {
                            OperationsScreen(
                                state = state,
                                onSelectAccommodation = vm::setActiveAccommodation,
                                onUpdateRoomStatus = vm::updateRoomStatus,
                                onClaimCleaning = vm::claimCleaningTask,
                                onCompleteCleaning = vm::completeCleaningTask,
                                onReopenCleaning = vm::reopenCleaningTask,
                                onReassignCleaning = vm::reassignCleaningTask,
                                onOpenShift = vm::openShift,
                                onRecordManualCash = vm::recordManualCash,
                                onCloseShift = vm::closeShift,
                                onSaveAccommodation = vm::saveAccommodation,
                                onOpenResidenceDetail = { accId ->
                                    navController.navigate(AppRoute.ResidenceDetail(accId))
                                }
                            )
                        }

                        composable<AppRoute.Finance> {
                            FinanceScreen(
                                state = state,
                                onAddExpense = vm::addExpense,
                                onDeleteExpense = vm::deleteExpense
                            )
                        }

                        composable<AppRoute.More> {
                            ManagementScreen(
                                state = state,
                                onSaveStaff = vm::saveStaff,
                                onDeleteStaff = vm::deleteStaff,
                                onToggleTrouvetou = vm::toggleTrouvetouListing,
                                onActivateBoostExpress = vm::activateBoostExpress,
                                onChangePlan = vm::setSubscriptionPlan,
                                onToggleDarkTheme = vm::toggleDarkTheme,
                                onChangeLanguage = vm::setLanguage,
                                onChangeCurrency = vm::setCurrency,
                                onUpdateCompanyName = vm::updateCompanyName,
                                onSwitchRole = vm::switchRoleDemo,
                                onOpenGuestPortal = { navController.navigate(AppRoute.GuestPortal) },
                                onLogout = vm::logout
                            )
                        }

                        composable<AppRoute.ResidenceDetail> { entry ->
                            val args = entry.toRoute<AppRoute.ResidenceDetail>()
                            ResidenceDetailScreen(
                                accommodationId = args.accommodationId,
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSaveRoomType = vm::saveRoomType,
                                onSaveRoom = vm::saveRoom
                            )
                        }

                        composable<AppRoute.ClientProfile> { entry ->
                            val args = entry.toRoute<AppRoute.ClientProfile>()
                            ClientProfileScreen(
                                clientId = args.clientId,
                                state = state,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<AppRoute.GuestPortal> {
                            GuestPortalScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSubmitRequest = vm::submitGuestServiceRequest
                            )
                        }
                    }
                }
            }
        }
    }
}
