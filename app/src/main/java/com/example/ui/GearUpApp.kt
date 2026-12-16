package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.CustomerHistoryScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DatabaseScreen
import com.example.ui.screens.InvoiceDetailScreen
import com.example.ui.screens.BillingScreen
import com.example.ui.screens.WorkshopSettingsScreen
import com.example.ui.theme.BrassHighlight
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.UnpaidRed
import kotlinx.coroutines.launch

enum class SidebarSection(
    val route: String,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", Icons.Default.Dashboard),
    NEW_BILLING("new_billing", Icons.Default.AddCircle),
    LEDGER("database", Icons.AutoMirrored.Filled.ReceiptLong),
    CUSTOMERS("customers", Icons.Default.People),
    SETTINGS("settings", Icons.Default.Settings);

    fun title(s: AppStrings): String = when (this) {
        DASHBOARD -> s.navHome
        NEW_BILLING -> s.navNewBill
        LEDGER -> s.navLedger
        CUSTOMERS -> s.navCustomers
        SETTINGS -> s.navSettings
    }

    fun shortLabel(s: AppStrings): String = when (this) {
        DASHBOARD -> s.navHomeShort
        NEW_BILLING -> s.navNewBillShort
        LEDGER -> s.navLedgerShort
        CUSTOMERS -> s.navCustomersShort
        SETTINGS -> s.navSettings
    }
}

private const val ROUTE_INVOICE_DETAIL = "invoice_detail/{invoiceId}"
private const val ROUTE_CUSTOMER_HISTORY = "customer_history/{customerId}"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GearUpApp(viewModel: GearUpViewModel) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = remember(language) { stringsFor(language) }

    val workshopProfile by viewModel.workshopProfile.collectAsStateWithLifecycle()
    val dashboardStats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val allInvoices by viewModel.allInvoices.collectAsStateWithLifecycle()
    val allUdhariRecords by viewModel.allUdhariRecords.collectAsStateWithLifecycle()
    val allPaidRecords by viewModel.allPaidRecords.collectAsStateWithLifecycle()
    val allDailySalesRecords by viewModel.allDailySalesRecords.collectAsStateWithLifecycle()
    val customersWithVehicles by viewModel.customersWithVehicles.collectAsStateWithLifecycle()
    val billingState by viewModel.billingState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var ledgerInitialTab by remember { mutableIntStateOf(0) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshCurrentDate()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: SidebarSection.DASHBOARD.route

    val currentTitle = remember(currentRoute, billingState.editingInvoiceId, strings) {
        when {
            currentRoute == SidebarSection.NEW_BILLING.route && billingState.editingInvoiceId != null ->
                strings.navEditInvoice
            currentRoute.startsWith("invoice_detail") -> strings.navInvoiceDetail
            currentRoute.startsWith("customer_history") -> strings.navCustomerHistory
            else -> SidebarSection.entries.firstOrNull { it.route == currentRoute }?.title(strings)
                ?: strings.appName
        }
    }

    fun navigateToSection(section: SidebarSection, ledgerTab: Int? = null) {
        if (ledgerTab != null) {
            ledgerInitialTab = ledgerTab
        }
        scope.launch { drawerState.close() }
        navController.navigate(section.route) {
            popUpTo(SidebarSection.DASHBOARD.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val outstandingCount = remember(allUdhariRecords) {
        allUdhariRecords.count { it.balanceUdhariPaise > 0L }
    }

    CompositionLocalProvider(
        LocalAppLanguage provides language,
        LocalAppStrings provides strings
    ) {
        val drawerContent: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp)
            ) {
                Surface(
                    color = NavyPrimary,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BrassHighlight.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(BrassHighlight.copy(alpha = 0.18f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Build,
                                contentDescription = strings.appName,
                                tint = BrassHighlight,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = workshopProfile?.workshopName?.takeIf { it.isNotBlank() }
                                    ?: strings.executiveTagline,
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassHighlight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Spacer(Modifier.height(8.dp))

                SidebarSection.entries.forEach { section ->
                    val selected = currentRoute == section.route
                    val label = section.title(strings)
                    NavigationDrawerItem(
                        icon = { Icon(section.icon, contentDescription = label) },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        badge = if (section == SidebarSection.LEDGER && outstandingCount > 0) {
                            {
                                Badge(containerColor = UnpaidRed, contentColor = Color.White) {
                                    Text(outstandingCount.toString())
                                }
                            }
                        } else null,
                        selected = selected,
                        onClick = {
                            if (section == SidebarSection.NEW_BILLING && billingState.editingInvoiceId != null) {
                                viewModel.startNewBilling()
                            }
                            navigateToSection(section, if (section == SidebarSection.LEDGER) 0 else null)
                        },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("sidebar_item_${section.route}")
                    )
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedScreen = maxWidth >= 840.dp

            val mainScaffold: @Composable () -> Unit = {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        Column {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = currentTitle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                },
                                navigationIcon = {
                                    if (!isExpandedScreen) {
                                        IconButton(
                                            onClick = { scope.launch { drawerState.open() } },
                                            modifier = Modifier.testTag("sidebar_menu_button")
                                        ) {
                                            Icon(Icons.Default.Menu, contentDescription = strings.menuOpenDesc)
                                        }
                                    }
                                },
                                actions = {
                                    // Instant 1-tap EN / हिं Language Switcher
                                    OutlinedButton(
                                        onClick = { viewModel.toggleLanguage() },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, BrassHighlight.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .padding(end = 4.dp)
                                            .height(34.dp)
                                            .testTag("topbar_language_toggle")
                                    ) {
                                        Text(
                                            text = if (language == AppLanguage.ENGLISH) "हिन्दी" else "English",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    if (currentRoute != SidebarSection.NEW_BILLING.route) {
                                        IconButton(
                                            onClick = {
                                                viewModel.startNewBilling()
                                                navigateToSection(SidebarSection.NEW_BILLING)
                                            },
                                            modifier = Modifier.testTag("topbar_new_bill_button")
                                        ) {
                                            Icon(
                                                Icons.Default.AddCircle,
                                                contentDescription = strings.navNewBill,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    titleContentColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    },
                    bottomBar = {
                        if (!isExpandedScreen &&
                            !currentRoute.startsWith("invoice_detail") &&
                            !currentRoute.startsWith("customer_history")
                        ) {
                            val bottomItems = listOf(
                                SidebarSection.DASHBOARD,
                                SidebarSection.NEW_BILLING,
                                SidebarSection.LEDGER,
                                SidebarSection.CUSTOMERS
                            )
                            Column {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 0.dp
                                ) {
                                    bottomItems.forEach { item ->
                                        NavigationBarItem(
                                            selected = currentRoute == item.route,
                                            onClick = {
                                                navigateToSection(
                                                    item,
                                                    if (item == SidebarSection.LEDGER) 0 else null
                                                )
                                            },
                                            icon = { Icon(item.icon, contentDescription = item.title(strings)) },
                                            label = { Text(item.shortLabel(strings), maxLines = 1) }
                                        )
                                    }
                                }
                            }
                        }
                    },
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = NavyPrimary,
                                contentColor = Color.White,
                                actionColor = PaidGreen
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = SidebarSection.DASHBOARD.route,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 960.dp)
                        ) {
                            composable(SidebarSection.DASHBOARD.route) {
                                DashboardScreen(
                                    stats = dashboardStats,
                                    workshop = workshopProfile,
                                    recentInvoices = allInvoices,
                                    onNewBilling = {
                                        viewModel.startNewBilling()
                                        navigateToSection(SidebarSection.NEW_BILLING)
                                    },
                                    onOpenDailySales = {
                                        navigateToSection(SidebarSection.LEDGER, ledgerTab = 3)
                                    },
                                    onOpenOutstanding = {
                                        navigateToSection(SidebarSection.LEDGER, ledgerTab = 1)
                                    },
                                    onOpenSettings = { navigateToSection(SidebarSection.SETTINGS) },
                                    onOpenInvoiceDetail = { invoiceId ->
                                        navController.navigate("invoice_detail/$invoiceId")
                                    },
                                    onOpenAllInvoices = {
                                        navigateToSection(SidebarSection.LEDGER, ledgerTab = 0)
                                    }
                                )
                            }

                            composable(SidebarSection.NEW_BILLING.route) {
                                BillingScreen(
                                    state = billingState,
                                    existingCustomers = customersWithVehicles,
                                    onUpdateField = viewModel::updateBillingField,
                                    onSelectExistingCustomer = viewModel::applyCustomerAndVehicleSelection,
                                    onClearSelectedCustomer = viewModel::clearSelectedCustomer,
                                    onAddPart = viewModel::addPartRow,
                                    onUpdatePart = viewModel::updatePartRow,
                                    onRemovePart = viewModel::removePartRow,
                                    onAddService = viewModel::addServiceRow,
                                    onUpdateService = viewModel::updateServiceRow,
                                    onRemoveService = viewModel::removeServiceRow,
                                    onResetNewBill = { viewModel.startNewBilling() },
                                    onSaveInvoice = { generatePdf ->
                                        viewModel.saveBillingInvoice(generatePdf) { savedId, _ ->
                                            navController.navigate("invoice_detail/$savedId") {
                                                launchSingleTop = true
                                            }
                                        }
                                    }
                                )
                            }

                            composable(SidebarSection.CUSTOMERS.route) {
                                CustomersScreen(
                                    customers = customersWithVehicles,
                                    allInvoices = allInvoices,
                                    onOpenCustomerHistory = { id -> navController.navigate("customer_history/$id") },
                                    onCreateBillForCustomer = { cw ->
                                        viewModel.startNewBilling(preselectedCustomer = cw)
                                        navigateToSection(SidebarSection.NEW_BILLING)
                                    },
                                    onSaveCustomer = { input -> viewModel.saveCustomerAndVehicle(input) }
                                )
                            }

                            composable(SidebarSection.LEDGER.route) {
                                DatabaseScreen(
                                    invoices = allInvoices,
                                    udhariRecords = allUdhariRecords,
                                    paidRecords = allPaidRecords,
                                    dailySalesRecords = allDailySalesRecords,
                                    dashboardStats = dashboardStats,
                                    workshop = workshopProfile,
                                    initialTab = ledgerInitialTab,
                                    onViewDetails = { id -> navController.navigate("invoice_detail/$id") },
                                    onEditInvoice = { id ->
                                        viewModel.loadInvoiceForEditing(id)
                                        navigateToSection(SidebarSection.NEW_BILLING)
                                    },
                                    onDeleteInvoice = viewModel::deleteInvoice,
                                    onRecordPayment = { id, amt, method, note ->
                                        viewModel.recordAdditionalPayment(id, amt, method, note)
                                    },
                                    onAddStandaloneUdhari = { name, mobile, plate, bike, desc, amt, notes ->
                                        viewModel.addStandaloneUdhari(name, mobile, plate, bike, desc, amt, notes = notes)
                                    },
                                    onRecordUdhariPayment = { udhariId, amt, method, note ->
                                        viewModel.recordUdhariPayment(udhariId, amt, method, note)
                                    },
                                    onDeleteUdhari = viewModel::deleteUdhariRecord,
                                    onDeletePaid = viewModel::deletePaidRecord,
                                    onExportPdfToUri = viewModel::exportPdfToUserUri
                                )
                            }

                            composable(SidebarSection.SETTINGS.route) {
                                WorkshopSettingsScreen(
                                    profile = workshopProfile,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onCopyLogoUri = viewModel::copyLogoToInternalStorage,
                                    onSaveProfile = viewModel::saveWorkshopProfile,
                                    onExportBackupJson = viewModel::exportJsonBackupToUri,
                                    onRestoreBackupJson = viewModel::restoreJsonBackupFromUri,
                                    onExportCsv = viewModel::exportInvoicesCsvToUri
                                )
                            }

                            composable(
                                route = ROUTE_INVOICE_DETAIL,
                                arguments = listOf(navArgument("invoiceId") { type = NavType.LongType })
                            ) { entry ->
                                val invoiceId = entry.arguments?.getLong("invoiceId") ?: 0L
                                val record by viewModel.observeInvoice(invoiceId)
                                    .collectAsStateWithLifecycle(initialValue = null)
                                InvoiceDetailScreen(
                                    record = record,
                                    workshop = workshopProfile,
                                    onBack = { navController.popBackStack() },
                                    onEditInvoice = { id ->
                                        viewModel.loadInvoiceForEditing(id)
                                        navigateToSection(SidebarSection.NEW_BILLING)
                                    },
                                    onDeleteInvoice = viewModel::deleteInvoice,
                                    onRecordPayment = { id, amt, method, note ->
                                        viewModel.recordAdditionalPayment(id, amt, method, note)
                                    },
                                    onSavePdfInDb = viewModel::generateAndSaveInvoicePdf,
                                    onExportPdfToUri = viewModel::exportPdfToUserUri,
                                    onOpenCustomerHistory = { custId ->
                                        navController.navigate("customer_history/$custId")
                                    }
                                )
                            }

                            composable(
                                route = ROUTE_CUSTOMER_HISTORY,
                                arguments = listOf(navArgument("customerId") { type = NavType.LongType })
                            ) { entry ->
                                val customerId = entry.arguments?.getLong("customerId") ?: 0L
                                val custWithVehicles by viewModel.observeCustomer(customerId)
                                    .collectAsStateWithLifecycle(initialValue = null)
                                val custInvoices by viewModel.observeCustomerInvoices(customerId)
                                    .collectAsStateWithLifecycle(initialValue = emptyList())
                                CustomerHistoryScreen(
                                    customerWithVehicles = custWithVehicles,
                                    customerInvoices = custInvoices,
                                    onBack = { navController.popBackStack() },
                                    onCreateBillForVehicle = { cw, veh ->
                                        viewModel.startNewBilling(preselectedCustomer = cw, preselectedVehicle = veh)
                                        navigateToSection(SidebarSection.NEW_BILLING)
                                    },
                                    onOpenInvoiceDetail = { invId ->
                                        navController.navigate("invoice_detail/$invId")
                                    },
                                    onSaveCustomerUpdate = { input -> viewModel.saveCustomerAndVehicle(input) },
                                    onDeleteCustomer = viewModel::deleteCustomer
                                )
                            }
                        }

                        if (isBusy) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Row(
                                        modifier = Modifier.padding(20.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                        Text(strings.processing, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isExpandedScreen) {
                PermanentNavigationDrawer(
                    drawerContent = {
                        PermanentDrawerSheet(
                            modifier = Modifier.width(270.dp),
                            drawerContainerColor = MaterialTheme.colorScheme.surface
                        ) {
                            drawerContent()
                        }
                    }
                ) {
                    mainScaffold()
                }
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            modifier = Modifier.width(290.dp),
                            drawerContainerColor = MaterialTheme.colorScheme.surface
                        ) {
                            drawerContent()
                        }
                    }
                ) {
                    mainScaffold()
                }
            }
        }
    }
}
