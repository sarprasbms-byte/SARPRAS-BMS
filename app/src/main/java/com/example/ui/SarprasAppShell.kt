package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.InventoryItem
import com.example.ui.auth.signOutUser
import com.example.ui.components.SimSarprasBrandHeader
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LoansScreen
import com.example.ui.screens.MaintenanceScreen
import com.example.ui.screens.ReportsAndAdminScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusCrimson

enum class SarprasDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("Beranda", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    INVENTORY("Inventaris", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
    TRANSACTIONS("Transaksi", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    LOANS("Pinjaman", Icons.Rounded.PendingActions, Icons.Outlined.PendingActions),
    MAINTENANCE("Rawat", Icons.Rounded.Build, Icons.Outlined.Build),
    REPORTS("Laporan", Icons.Rounded.Assessment, Icons.Outlined.Assessment),
    ACCOUNT("Akun", Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
fun SarprasAppShell(
    viewModel: SarprasViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val inventory by viewModel.inventory.collectAsStateWithLifecycle()
    val purchases by viewModel.purchases.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val loans by viewModel.loans.collectAsStateWithLifecycle()
    val maintenance by viewModel.maintenance.collectAsStateWithLifecycle()
    val stockLogs by viewModel.stockLogs.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val isStaff = profile?.roleEnum?.isStaff == true

    val navItems = remember(isStaff) {
        if (isStaff) {
            listOf(
                SarprasDestination.DASHBOARD,
                SarprasDestination.INVENTORY,
                SarprasDestination.TRANSACTIONS,
                SarprasDestination.LOANS,
                SarprasDestination.MAINTENANCE,
                SarprasDestination.REPORTS
            )
        } else {
            listOf(
                SarprasDestination.DASHBOARD,
                SarprasDestination.INVENTORY,
                SarprasDestination.LOANS,
                SarprasDestination.ACCOUNT
            )
        }
    }

    var currentDestination by remember { mutableStateOf(SarprasDestination.DASHBOARD) }
    var reportsInitialTab by remember { mutableIntStateOf(0) }
    var preselectedBorrowItem by remember { mutableStateOf<InventoryItem?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            snackbarHostState.showSnackbar(event.message)
        }
    }

    // Ensure back returns to Dashboard from secondary destinations
    if (currentDestination != SarprasDestination.DASHBOARD) {
        BackHandler { currentDestination = SarprasDestination.DASHBOARD }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = NavyPrimary,
                        contentColor = PureWhite
                    )
                }
            },
            topBar = {
                Column(modifier = Modifier.statusBarsPadding()) {
                    SimSarprasBrandHeader(
                        profile = profile,
                        onProfileClick = {
                            if (isStaff) {
                                reportsInitialTab = 1
                                currentDestination = SarprasDestination.REPORTS
                            } else {
                                currentDestination = SarprasDestination.ACCOUNT
                            }
                        }
                    )
                    if (isBusy) {
                        LinearProgressIndicator(
                            color = GoldPrimary,
                            trackColor = NavySoft
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = PureWhite,
                        tonalElevation = 6.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { dest ->
                            val selected = currentDestination == dest ||
                                (dest == SarprasDestination.REPORTS && currentDestination == SarprasDestination.ACCOUNT && isStaff)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (dest == SarprasDestination.REPORTS) reportsInitialTab = 0
                                    currentDestination = dest
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NavyPrimary,
                                    selectedTextColor = NavyPrimary,
                                    indicatorColor = GoldBright.copy(alpha = 0.28f)
                                )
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
                if (useRail) {
                    NavigationRail(
                        containerColor = PureWhite,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (dest == SarprasDestination.REPORTS) reportsInitialTab = 0
                                    currentDestination = dest
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Crossfade(targetState = currentDestination, label = "sarpras_nav") { dest ->
                        when (dest) {
                            SarprasDestination.DASHBOARD -> DashboardScreen(
                                profile = profile,
                                metrics = metrics,
                                recentActivities = activityLogs,
                                myLoans = loans,
                                onGoInventory = { currentDestination = SarprasDestination.INVENTORY },
                                onGoTransactions = { currentDestination = SarprasDestination.TRANSACTIONS },
                                onGoLoans = { currentDestination = SarprasDestination.LOANS },
                                onGoMaintenance = { currentDestination = SarprasDestination.MAINTENANCE },
                                onGoReports = {
                                    reportsInitialTab = 0
                                    currentDestination = SarprasDestination.REPORTS
                                }
                            )

                            SarprasDestination.INVENTORY -> InventoryScreen(
                                profile = profile,
                                items = inventory,
                                onAddItem = viewModel::addInventoryItem,
                                onUpdateItem = viewModel::updateInventoryItem,
                                onDeleteItem = viewModel::deleteInventoryItem,
                                onRequestBorrow = { item ->
                                    preselectedBorrowItem = item
                                    currentDestination = SarprasDestination.LOANS
                                }
                            )

                            SarprasDestination.TRANSACTIONS -> TransactionsScreen(
                                profile = profile,
                                inventory = inventory,
                                purchases = purchases,
                                expenses = expenses,
                                stockLogs = stockLogs,
                                onAddPurchase = viewModel::addPurchase,
                                onDeletePurchase = viewModel::deletePurchase,
                                onAddExpense = viewModel::addExpense,
                                onDeleteExpense = viewModel::deleteExpense
                            )

                            SarprasDestination.LOANS -> LoansScreen(
                                profile = profile,
                                inventory = inventory,
                                loans = loans,
                                preselectedBorrowItem = preselectedBorrowItem,
                                onClearPreselectedItem = { preselectedBorrowItem = null },
                                onSubmitLoan = viewModel::submitLoan,
                                onApproveLoan = viewModel::approveLoan,
                                onRejectLoan = viewModel::rejectLoan,
                                onReturnLoan = viewModel::returnLoan,
                                onDeleteLoan = viewModel::deleteLoan
                            )

                            SarprasDestination.MAINTENANCE -> MaintenanceScreen(
                                inventory = inventory,
                                records = maintenance,
                                onAddMaintenance = viewModel::addMaintenance
                            )

                            SarprasDestination.REPORTS, SarprasDestination.ACCOUNT -> ReportsAndAdminScreen(
                                profile = profile,
                                inventory = inventory,
                                users = allUsers,
                                activityLogs = activityLogs,
                                buildReport = viewModel::buildReport,
                                buildBackupJson = viewModel::buildBackupJson,
                                onUpdateRole = viewModel::updateUserRole,
                                onUpdateOwnProfile = viewModel::updateProfile,
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                },
                                initialTab = if (dest == SarprasDestination.ACCOUNT) 1 else reportsInitialTab
                            )
                        }
                    }
                }
            }
        }
    }
}
