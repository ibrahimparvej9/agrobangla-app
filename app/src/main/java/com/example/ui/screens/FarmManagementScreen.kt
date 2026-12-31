package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import com.example.notifications.FarmReminderScheduler
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.export.ReportExporter
import com.example.data.i18n.AppStrings
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.motion.*
import com.example.ui.state.AgroUiState
import com.example.ui.state.AgroViewModel
import com.example.ui.theme.*

private data class PendingDelete(
    val title: String,
    val label: String,
    val onConfirm: () -> Unit
)

@Composable
fun FarmManagementScreen(
    state: AgroUiState,
    strings: AppStrings,
    vm: AgroViewModel,
    initialNewFarmCatId: String? = null,
    onConsumeInitialCat: () -> Unit = {}
) {
    val context = LocalContext.current
    val farm = state.activeFarm
    val farmId = farm?.id.orEmpty()
    val lang = state.language
    val reducedMotion = rememberPrefersReducedMotion()
    val tilt by rememberDeviceTilt(enabled = !reducedMotion)

    var showAddFarm by remember { mutableStateOf(false) }
    var editingFarm by remember { mutableStateOf<Farm?>(null) }
    var preselectedCat by remember { mutableStateOf("dairy") }
    var activeModal by remember { mutableStateOf<String?>(null) }

    // Pre-filled Edit targets
    var editingInv by remember { mutableStateOf<InventoryItem?>(null) }
    var editingFeed by remember { mutableStateOf<FeedRecord?>(null) }
    var editingHealth by remember { mutableStateOf<HealthVaccineRecord?>(null) }
    var editingProd by remember { mutableStateOf<ProductionLog?>(null) }
    var editingLedger by remember { mutableStateOf<LedgerEntry?>(null) }
    var editingRoutine by remember { mutableStateOf<RoutineReminder?>(null) }
    var editingLogbook by remember { mutableStateOf<LogbookEntry?>(null) }
    var editingEmployee by remember { mutableStateOf<Employee?>(null) }
    var editingTask by remember { mutableStateOf<FarmTask?>(null) }
    var pendingDelete by remember { mutableStateOf<PendingDelete?>(null) }
    var quickAccountType by remember { mutableStateOf<String?>(null) }
    var showMonthlyExport by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully; alarms still schedule cleanly */ }

    fun requestNotifPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !FarmReminderScheduler.hasNotificationPermission(context)
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(initialNewFarmCatId) {
        if (!initialNewFarmCatId.isNullOrBlank()) {
            preselectedCat = initialNewFarmCatId
            editingFarm = null
            showAddFarm = true
            onConsumeInitialCat()
        }
    }

    val farmInv = remember(state.inventory, farmId) { state.inventory.filter { it.farmId == farmId } }
    val farmFeeds = remember(state.feeds, farmId) { state.feeds.filter { it.farmId == farmId } }
    val farmHealth = remember(state.healthRecords, farmId) { state.healthRecords.filter { it.farmId == farmId } }
    val farmProd = remember(state.productionLogs, farmId) { state.productionLogs.filter { it.farmId == farmId } }
    val farmLedger = remember(state.ledgerEntries, farmId) { state.ledgerEntries.filter { it.farmId == farmId } }
    val farmRoutines = remember(state.routines, farmId) { state.routines.filter { it.farmId == farmId } }
    val farmLogs = remember(state.logbookEntries, farmId) { state.logbookEntries.filter { it.farmId == farmId } }
    val farmStaff = remember(state.employees, farmId) { state.employees.filter { it.farmId == farmId } }
    val farmTasks = remember(state.tasks, farmId) { state.tasks.filter { it.farmId == farmId } }

    val totalIncome = remember(farmLedger) { farmLedger.filter { it.entryType == "Income" }.sumOf { it.amount } }
    val totalExpense = remember(farmLedger) { farmLedger.filter { it.entryType == "Expense" }.sumOf { it.amount } }
    val totalDues = remember(farmLedger) {
        farmLedger.sumOf { if (!it.settled) (if (it.dueAmount > 0.0) it.dueAmount else it.amount) else 0.0 }
    }
    val netProfit = totalIncome - totalExpense
    val totalProdVal = remember(farmProd) { farmProd.sumOf { it.totalValue } }
    val totalFeedCost = remember(farmFeeds) { farmFeeds.sumOf { it.totalCost } }
    val vaccineAlerts = remember(farmHealth) { farmHealth.count { it.status == "Overdue" || it.status == "Due Soon" } }

    val moduleList = listOf(
        FarmModule.OVERVIEW to strings.modOverview,
        FarmModule.INVENTORY to strings.modInventory,
        FarmModule.FEED to strings.modFeed,
        FarmModule.HEALTH to strings.modHealth,
        FarmModule.PRODUCTION to strings.modProduction,
        FarmModule.LEDGER to strings.modLedger,
        FarmModule.ROUTINES to strings.modRoutines,
        FarmModule.LOGBOOK to strings.modLogbook,
        FarmModule.STAFF to strings.modStaff,
        FarmModule.REPORTS to strings.modReports
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active Farm Card with Edit & Delete Farm buttons
        item {
            StaggeredEntrance(index = 0) {
                FarmHeaderCard(
                    farm = farm,
                    farms = state.farms,
                    categories = state.categories,
                    lang = lang,
                    strings = strings,
                    tilt = tilt,
                    reducedMotion = reducedMotion,
                    onSelectFarm = { vm.selectFarm(it) },
                    onNewFarm = {
                        editingFarm = null
                        preselectedCat = farm?.categoryId ?: "dairy"
                        showAddFarm = true
                    },
                    onEditFarm = {
                        if (farm != null) {
                            editingFarm = farm
                            showAddFarm = true
                        }
                    },
                    onDeleteFarm = {
                        if (farm != null) {
                            pendingDelete = PendingDelete(
                                title = strings.deleteFarm,
                                label = farm.name,
                                onConfirm = { vm.deleteFarm(farm.id) }
                            )
                        }
                    }
                )
            }
        }

        // 3D Emerald Glass Profit & Loss Summary Card (above stock/inventory & module content)
        if (state.farmModule == FarmModule.OVERVIEW || state.farmModule == FarmModule.INVENTORY || state.farmModule == FarmModule.LEDGER) {
            item {
                StaggeredEntrance(index = 1) {
                    ProfitLossSummaryCard(
                        totalIncome = totalIncome,
                        totalExpense = totalExpense,
                        netProfit = netProfit,
                        strings = strings,
                        lang = lang,
                        tilt = tilt,
                        reducedMotion = reducedMotion,
                        onAddIncome = { quickAccountType = "Income" },
                        onAddExpense = { quickAccountType = "Expense" },
                        onExportMonthly = { showMonthlyExport = true }
                    )
                }
            }
        }

        // Module Segmented Horizontal Bar
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(moduleList) { (mod, label) ->
                    val selected = state.farmModule == mod
                    FilterChip(
                        selected = selected,
                        onClick = { vm.setFarmModule(mod) },
                        colors = agroFilterChipColors(),
                        border = agroFilterChipBorder(selected),
                        label = { Text(label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("farm_module_${mod.name.lowercase()}")
                    )
                }
            }
        }

        when (state.farmModule) {
            FarmModule.OVERVIEW -> {
                item {
                    StaggeredEntrance(index = 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiCard(strings.totalIncome, "${strings.currency}${"%,.0f".format(totalIncome)}", Icons.Filled.TrendingUp, AgroSuccess, Modifier.weight(1f))
                                KpiCard(strings.totalExpense, "${strings.currency}${"%,.0f".format(totalExpense)}", Icons.Filled.TrendingDown, AgroErrorLight, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiCard(strings.netProfit, "${strings.currency}${"%,.0f".format(netProfit)}", Icons.Filled.AccountBalanceWallet, EmeraldGlowMint, Modifier.weight(1f))
                                KpiCard(strings.creditDues, "${strings.currency}${"%,.0f".format(totalDues)}", Icons.Filled.PendingActions, HarvestGold, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiCard(strings.feedCost, "${strings.currency}${"%,.0f".format(totalFeedCost)}", Icons.Filled.Grain, HarvestGold, Modifier.weight(1f))
                                KpiCard(strings.productionValue, "${strings.currency}${"%,.0f".format(totalProdVal)}", Icons.Filled.Inventory, PondCyanLight, Modifier.weight(1f), subtitle = "${strings.dueVaccines}: $vaccineAlerts")
                            }
                        }
                    }
                }
                item {
                    StaggeredEntrance(index = 2) {
                        MultiMonthPnlChart(
                            title = if (lang == AppLanguage.BN) "মাসিক লাভ-ক্ষতি তুলনা" else "Multi-Month P&L Comparison",
                            entries = farmLedger,
                            lang = lang,
                            currency = strings.currency
                        )
                    }
                }
                item { StaggeredEntrance(index = 3) { ProductionBarChart(strings.chartProduction, farmProd, strings.currency) } }
                item { StaggeredEntrance(index = 4) { ExpenseDonutChart(strings.chartExpenses, farmLedger, strings.currency) } }
                item { StaggeredEntrance(index = 5) { ProfitComparisonChart(strings.chartProfitLoss, totalIncome, totalExpense, totalDues, strings) } }

                // Summary Recent Entries with Edit & Delete
                item {
                    Text(strings.recentSummaryEntries, style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                items(farmLedger.take(3)) { l ->
                    RecordCard(
                        title = l.category,
                        subtitle = "${strings.modLedger} • ${l.counterparty} • ${l.date}",
                        trailingValue = "${strings.currency}${"%,.0f".format(l.amount)}",
                        badge = l.entryType,
                        badgeColor = when (l.entryType) { "Income" -> AgroSuccess; "Expense" -> AgroErrorLight; else -> HarvestGold },
                        strings = strings,
                        onEdit = { editingLedger = l; activeModal = "ledger" },
                        onDelete = { pendingDelete = PendingDelete(strings.confirmDeleteTitle, "${l.category} (${strings.currency}${l.amount.toInt()})", { vm.deleteLedger(l.id) }) },
                        testTagPrefix = "summary_ledger_${l.id}"
                    )
                }
                items(farmFeeds.take(2)) { fd ->
                    RecordCard(
                        title = fd.feedName,
                        subtitle = "${strings.modFeed} • ${fd.quantityKg} kg • ${fd.date}",
                        trailingValue = "${strings.currency}${"%,.0f".format(fd.totalCost)}",
                        badge = fd.batchTag,
                        badgeColor = HarvestGold,
                        strings = strings,
                        onEdit = { editingFeed = fd; activeModal = "feed" },
                        onDelete = { pendingDelete = PendingDelete(strings.confirmDeleteTitle, fd.feedName, { vm.deleteFeed(fd.id) }) },
                        testTagPrefix = "summary_feed_${fd.id}"
                    )
                }
                items(farmProd.take(2)) { p ->
                    RecordCard(
                        title = "${p.itemType} (${p.quantity} ${p.unit})",
                        subtitle = "${strings.modProduction} • ${p.date}",
                        trailingValue = "${strings.currency}${"%,.0f".format(p.totalValue)}",
                        badge = p.itemType,
                        badgeColor = PondCyanLight,
                        strings = strings,
                        onEdit = { editingProd = p; activeModal = "production" },
                        onDelete = { pendingDelete = PendingDelete(strings.confirmDeleteTitle, "${p.itemType} ${p.quantity} ${p.unit}", { vm.deleteProduction(p.id) }) },
                        testTagPrefix = "summary_prod_${p.id}"
                    )
                }
            }

            FarmModule.INVENTORY -> {
                item {
                    ModuleActionHeader(strings.modInventory, strings.addInventory) { editingInv = null; activeModal = "inventory" }
                }
                if (state.isSyncing && farmInv.isEmpty()) {
                    items(3) { AgroShimmerCard(height = 88.dp) }
                } else if (farmInv.isEmpty()) item { EmptyStateCard(strings.emptyListTip) }
                items(farmInv) { item ->
                    RecordCard(
                        title = item.name,
                        subtitle = "${item.type} • ${item.batchTag} • ${item.updatedDate}",
                        trailingValue = "${item.quantity.toInt()} ${item.unit}",
                        badge = item.status,
                        badgeColor = AgroSuccess,
                        strings = strings,
                        onEdit = { editingInv = item; activeModal = "inventory" },
                        onDelete = { pendingDelete = PendingDelete(strings.confirmDeleteTitle, item.name, { vm.deleteInventory(item.id) }) },
                        testTagPrefix = "inv_${item.id}"
                    )
                }
            }

            FarmModule.FEED -> {
                item {
                    KpiCard(strings.feedCost, "${strings.currency}${"%,.0f".format(totalFeedCost)}", Icons.Filled.Grain, HarvestGold, Modifier.fillMaxWidth())
                }
                item {
                    ModuleActionHeader(strings.modFeed, strings.addFeed) { editingFeed = null; activeModal = "feed" }
                }
                if (state.isSyncing && farmFeeds.isEmpty()) {
                    items(3) { AgroShimmerCard(height = 88.dp) }
                } else if (farmFeeds.isEmpty()) item { EmptyStateCard(strings.emptyListTip) }
                items(farmFeeds) { fd ->
                    RecordCard(
                        title = fd.feedName,
                        subtitle = "${fd.quantityKg} kg × ${strings.currency}${fd.unitCost} • ${fd.batchTag} • ${fd.date}",
                        trailingValue = "${strings.currency}${"%,.0f".format(fd.totalCost)}",
                        badge = fd.batchTag,
                        badgeColor = HarvestGold,
                        strings = strings,
                        onEdit = { editingFeed = fd; activeModal = "feed" },
                        onDelete = { pendingDelete = PendingDelete(strings.confirmDeleteTitle, "${fd.feedName} (${strings.currency}${fd.totalCost.toInt()})", { vm.deleteFeed(fd.id) }) },
                        testTagPrefix = "feed_${fd.id}"
                    )
                }
            }

            FarmModule.HEALTH -> {
                item {
                    ModuleActionHeader(strings.modHealth, strings.addHealth) { editingHealth = null; activeModal = "health" }
                }
                if (state.isSyncing && farmHealth.isEmpty()) {
                    items(3) { AgroShimmerCard(height = 96.dp) }
                } else if (farmHealth.isEmpty()) item { EmptyStateCard(strings.emptyListTip) }
                items(farmHealth) { rec ->
                    val color = when (rec.status) {
                        "Overdue" -> AgroErrorLight
                        "Due Soon" -> HarvestGold
                        "Completed" -> AgroSuccess
                        else -> PondCyanLight
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GlassCardBg,
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(rec.treatmentName, style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.weight(1f))
                                StatusPill(rec.status, color)
                            }
                            Text("${rec.type} • ${rec.targetBatch} • ${strings.nextDueDate}: ${rec.nextDueDate}", style = MaterialTheme.typography.bodySmall, color = AgroTextSecondary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${strings.currency}${"%,.0f".format(rec.cost)} • ${rec.vetName.ifBlank { "Vet" }}", style = MaterialTheme.typography.labelMedium, color = AgroTextMuted)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (rec.status != "Completed") {
                                        TextButton(
                                            onClick = { vm.markHealthCompleted(rec.id) },
                                            colors = ButtonDefaults.textButtonColors(contentColor = EmeraldGlowMint)
                                        ) { Text(strings.markDone, color = EmeraldGlowMint) }
                                    }
                                    EditDeleteActions(
                                        onEdit = { editingHealth = rec; activeModal = "health" },
                                        onDelete = { pendingDelete = PendingDelete(strings.confirmDeleteTitle, rec.treatmentName, { vm.deleteHealth(rec.id) }) },
                                        strings = strings,
                                        testTagPrefix = "health_${rec.id}"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            FarmModule.PRODUCTION -> {
                item {
                    ModuleActionHeader(strings.modProduction, strings.addProduction) { editingProd = null; activeModal = "production" }
                }
                item { ProductionBarChart(strings.chartProduction, farmProd, strings.currency) }
                if (state.isSyncing && farmProd.isEmpty()) {
                    items(3) { AgroShimmerCard(height = 88.dp) }
                } else if (farmProd.isEmpty()) item { EmptyStateCard(strings.emptyListTip) }
                items(farmProd) { p ->
                    RecordCard(
                        title = "${p.itemType} (${p.quantity} ${p.unit})",
                        subtitle = "${p.date} • ${strings.currency}${p.unitPrice}/${p.unit} • ${p.notes}",
                        trailingValue = "${strings.currency}${"%,.0f".format(p.totalValue)}",
                        badge = p.itemType,
                        badgeColor = PondCyanLight,
                        strings = strings,
                        onEdit = { editingProd = p; activeModal = "production" },
                        onDelete = { pendingDelete = PendingDelete(strings.confirmDeleteTitle, "${p.itemType} (${p.quantity} ${p.unit})", { vm.deleteProduction(p.id) }) },
                        testTagPrefix = "prod_${p.id}"
                    )
                }
            }

            FarmModule.LEDGER -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard(strings.income, "${strings.currency}${"%,.0f".format(totalIncome)}", Icons.Filled.ArrowUpward, AgroSuccess, Modifier.weight(1f))
                        KpiCard(strings.expense, "${strings.currency}${"%,.0f".format(totalExpense)}", Icons.Filled.ArrowDownward, AgroErrorLight, Modifier.weight(1f))
                    }
                }
                item {
                    ModuleActionHeader(strings.modLedger, strings.addLedger) { editingLedger = null; activeModal = "ledger" }
                }
                if (state.isSyncing && farmLedger.isEmpty()) {
                    items(3) { AgroShimmerCard(height = 92.dp) }
                } else if (farmLedger.isEmpty()) item { EmptyStateCard(strings.emptyListTip) }
                items(farmLedger) { l ->
                    val c = when (l.entryType) { "Income" -> AgroSuccess; "Expense" -> AgroErrorLight; else -> HarvestGold }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GlassCardBg,
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(l.category, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("${l.counterparty} • ${l.date}", style = MaterialTheme.typography.bodySmall, color = AgroTextSecondary)
                                }
                                Text("${strings.currency}${"%,.0f".format(l.amount)}", style = MaterialTheme.typography.titleMedium, color = c, fontWeight = FontWeight.Bold)
                            }
                            if (l.notes.isNotBlank() || l.dueAmount > 0.0) {
                                Text(
                                    text = listOfNotNull(
                                        l.notes.takeIf { it.isNotBlank() },
                                        if (l.dueAmount > 0.0) "${strings.due}: ${strings.currency}${"%,.0f".format(l.dueAmount)}" else null
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AgroTextMuted
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                if (!l.settled) {
                                    TextButton(
                                        onClick = { vm.settleLedger(l.id) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = EmeraldGlowMint)
                                    ) { Text(strings.markSettled, color = EmeraldGlowMint) }
                                } else {
                                    StatusPill(l.entryType, c)
                                }
                                EditDeleteActions(
                                    onEdit = { editingLedger = l; activeModal = "ledger" },
                                    onDelete = { pendingDelete = PendingDelete(strings.confirmDeleteTitle, "${l.category} (${strings.currency}${l.amount.toInt()})", { vm.deleteLedger(l.id) }) },
                                    strings = strings,
                                    testTagPrefix = "ledger_${l.id}"
                                )
                            }
                        }
                    }
                }
            }

            FarmModule.ROUTINES -> {
                item { ModuleActionHeader(strings.modRoutines, strings.addRoutine) { editingRoutine = null; activeModal = "routine" } }
                if (farmRoutines.isEmpty()) item { EmptyStateCard(strings.emptyListTip) }
                items(farmRoutines) { r ->
                    Surface(
                        onClick = { vm.toggleRoutine(r.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = GlassCardBg,
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = r.completed,
                                onCheckedChange = { vm.toggleRoutine(r.id) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = EmeraldBrightPill,
                                    checkmarkColor = Color(0xFF052E16),
                                    uncheckedColor = AgroTextSecondary
                                )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text("${r.schedule} • ${r.timeLabel} • ${r.category}", style = MaterialTheme.typography.bodySmall, color = AgroTextSecondary)
                            }
                            EditDeleteActions(
                                onEdit = { editingRoutine = r; activeModal = "routine" },
                                onDelete = { pendingDelete = PendingDelete(strings.confirmDeleteTitle, r.title, { vm.deleteRoutine(r.id) }) },
                                strings = strings,
                                testTagPrefix = "routine_${r.id}"
                            )
                        }
                    }
                }
            }

            FarmModule.LOGBOOK -> {
                item { ModuleActionHeader(strings.modLogbook, strings.addLog) { editingLogbook = null; activeModal = "logbook" } }
                if (farmLogs.isEmpty()) item { EmptyStateCard(strings.emptyListTip) }
                items(farmLogs) { lg ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GlassCardBg,
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(lg.date, style = MaterialTheme.typography.labelMedium, color = EmeraldGlowMint)
                                StatusPill(lg.weather, PondCyanLight)
                            }
                            Text(lg.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(lg.details, style = MaterialTheme.typography.bodySmall, color = AgroTextSecondary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("— ${lg.author}", style = MaterialTheme.typography.labelSmall, color = AgroTextMuted)
                                EditDeleteActions(
                                    onEdit = { editingLogbook = lg; activeModal = "logbook" },
                                    onDelete = { pendingDelete = PendingDelete(strings.confirmDeleteTitle, lg.title, { vm.deleteLogbook(lg.id) }) },
                                    strings = strings,
                                    testTagPrefix = "logbook_${lg.id}"
                                )
                            }
                        }
                    }
                }
            }

            FarmModule.STAFF -> {
                item { ModuleActionHeader(strings.employees, strings.addEmployee) { editingEmployee = null; activeModal = "employee" } }
                items(farmStaff) { emp ->
                    RecordCard(
                        title = emp.name,
                        subtitle = "${emp.role} • ${emp.phone}",
                        trailingValue = "${strings.currency}${"%,.0f".format(emp.monthlySalary)}",
                        badge = emp.status,
                        badgeColor = if (emp.status == "Active") AgroSuccess else HarvestGold,
                        strings = strings,
                        onEdit = { editingEmployee = emp; activeModal = "employee" },
                        onDelete = { pendingDelete = PendingDelete(strings.confirmDeleteTitle, emp.name, { vm.deleteEmployee(emp.id) }) },
                        testTagPrefix = "emp_${emp.id}"
                    )
                }
                item { ModuleActionHeader(strings.tasks, strings.addTask) { editingTask = null; activeModal = "task" } }
                items(farmTasks) { t ->
                    val tc = when (t.status) { "Done" -> AgroSuccess; "In Progress" -> PondCyanLight; else -> HarvestGold }
                    Surface(
                        onClick = { vm.cycleTaskStatus(t.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = GlassCardBg,
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Text("${t.assigneeName} • Due: ${t.dueDate} • ${t.priority}", style = MaterialTheme.typography.bodySmall, color = AgroTextSecondary)
                                }
                                StatusPill(t.status, tc)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                EditDeleteActions(
                                    onEdit = { editingTask = t; activeModal = "task" },
                                    onDelete = { pendingDelete = PendingDelete(strings.confirmDeleteTitle, t.title, { vm.deleteTask(t.id) }) },
                                    strings = strings,
                                    testTagPrefix = "task_${t.id}"
                                )
                            }
                        }
                    }
                }
            }

            FarmModule.REPORTS -> {
                item {
                    MultiMonthPnlChart(
                        title = if (lang == AppLanguage.BN) "মাসিক লাভ-ক্ষতি তুলনা" else "Multi-Month P&L Comparison",
                        entries = farmLedger,
                        lang = lang,
                        currency = strings.currency
                    )
                }
                item { ProfitComparisonChart(strings.chartProfitLoss, totalIncome, totalExpense, totalDues, strings) }
                item { ExpenseDonutChart(strings.chartExpenses, farmLedger, strings.currency) }
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = GlassCardBg,
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (lang == AppLanguage.BN) "রিপোর্ট ডাউনলোড ও শেয়ার করুন" else "Export & Share Farm Report",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Button(
                                onClick = { showMonthlyExport = true },
                                colors = agroSolidGreenButtonColors(),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_monthly_report_button")
                            ) {
                                Icon(Icons.Outlined.Assessment, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (lang == AppLanguage.BN) "মাসিক লাভ-ক্ষতি রিপোর্ট (PDF / CSV)" else "Monthly P&L Report (PDF / CSV)",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = {
                                    val (h, r) = vm.buildFarmCsvData(farm)
                                    ReportExporter.exportCsv(context, "${farm?.name ?: "Farm"} Ledger Report", h, r)
                                    vm.showToast("CSV exported with UTF-8 BOM")
                                },
                                colors = agroOrangeButtonColors(),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.exportCsv, color = Color.White)
                            }
                            OutlinedButton(
                                onClick = {
                                    val (h, r) = vm.buildFarmCsvData(farm)
                                    ReportExporter.exportExcelSpreadsheet(context, "${farm?.name ?: "Farm"} Report", farm?.name ?: "Report", h, r)
                                    vm.showToast("Excel (.xls) exported")
                                },
                                colors = agroGlassOutlinedButtonColors(),
                                border = agroGlassButtonBorder(),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.GridOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.exportExcel, color = Color.White)
                            }
                            OutlinedButton(
                                onClick = {
                                    ReportExporter.exportPdfReport(context, lang, "${farm?.name ?: "Farm"} Summary", farm, totalIncome, totalExpense, totalDues, farmLedger, farmProd)
                                    vm.showToast("PDF report generated")
                                },
                                colors = agroGlassOutlinedButtonColors(),
                                border = agroGlassButtonBorder(),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.exportPdf, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    // Create / Edit Farm Modal
    if (showAddFarm) {
        AddFarmDialog(
            strings = strings,
            lang = lang,
            categories = state.categories,
            preselectedCategoryId = preselectedCat,
            existing = editingFarm,
            onDismiss = { showAddFarm = false; editingFarm = null },
            onCreate = { n, c, d, dist, u, a, notes ->
                val cur = editingFarm
                if (cur != null) vm.updateFarm(cur.id, n, c, d, dist, u, a, notes)
                else vm.addFarm(n, c, d, dist, u, a, notes)
            }
        )
    }

    // Pre-filled Record Edit / Add Modals
    when (activeModal) {
        "inventory" -> AddInventoryDialog(strings, editingInv, { activeModal = null; editingInv = null }, lang = lang) { n, t, q, u, b, st ->
            val cur = editingInv
            if (cur != null) vm.updateInventory(cur.id, n, t, q, u, b, st)
            else vm.addInventory(n, t, q, u, b)
        }
        "feed" -> AddFeedDialog(strings, editingFeed, { activeModal = null; editingFeed = null }, lang = lang) { f, q, uc, b, no, autoPost ->
            val cur = editingFeed
            if (cur != null) vm.updateFeed(cur.id, f, q, uc, b, no)
            else vm.addFeed(f, q, uc, b, no, autoPostToLedger = autoPost)
        }
        "health" -> AddHealthDialog(strings, editingHealth, { activeModal = null; editingHealth = null }, lang = lang) { b, tr, ty, nd, c, v, st, autoPost ->
            val cur = editingHealth
            if (st != "Completed") requestNotifPermissionIfNeeded()
            if (cur != null) vm.updateHealth(cur.id, b, tr, ty, nd, c, v, st)
            else vm.addHealth(b, tr, ty, nd, c, v, autoPostToLedger = autoPost)
        }
        "production" -> AddProductionDialog(strings, editingProd, { activeModal = null; editingProd = null }, lang = lang) { ty, q, u, p, no ->
            val cur = editingProd
            if (cur != null) vm.updateProduction(cur.id, ty, q, u, p, no)
            else vm.addProduction(ty, q, u, p, no)
        }
        "ledger" -> AddLedgerDialog(strings, editingLedger, { activeModal = null; editingLedger = null }, lang = lang) { ty, ca, am, pa, no, due, set ->
            val cur = editingLedger
            if (cur != null) vm.updateLedger(cur.id, ty, ca, am, pa, no, due, set)
            else vm.addLedger(ty, ca, am, pa, no, due)
        }
        "routine" -> RoutineFormDialog(strings, editingRoutine, { activeModal = null; editingRoutine = null }, lang = lang) { ti, sc, tm, ca ->
            val cur = editingRoutine
            requestNotifPermissionIfNeeded()
            if (cur != null) vm.updateRoutine(cur.id, ti, sc, tm, ca)
            else vm.addRoutine(ti, sc, tm, ca)
        }
        "logbook" -> LogbookFormDialog(strings, editingLogbook, { activeModal = null; editingLogbook = null }, lang = lang) { ti, w, de ->
            val cur = editingLogbook
            if (cur != null) vm.updateLogbook(cur.id, ti, w, de)
            else vm.addLogbook(ti, w, de)
        }
        "employee" -> EmployeeFormDialog(strings, editingEmployee, { activeModal = null; editingEmployee = null }) { n, r, ph, sal, st ->
            val cur = editingEmployee
            if (cur != null) vm.updateEmployee(cur.id, n, r, ph, sal, st)
            else vm.addEmployee(n, r, ph, sal)
        }
        "task" -> TaskFormDialog(strings, farmStaff.firstOrNull()?.name ?: "Staff", editingTask, { activeModal = null; editingTask = null }, lang = lang) { ti, asg, dd, pr, st ->
            val cur = editingTask
            if (cur != null) vm.updateTask(cur.id, ti, asg, dd, pr, st)
            else vm.addTask(ti, asg, dd, pr)
        }
    }

    quickAccountType?.let { initialType ->
        QuickAccountEntryDialog(
            initialType = initialType,
            strings = strings,
            lang = lang,
            onDismiss = { quickAccountType = null },
            onSave = { ty, ca, am, dt, pa, no ->
                vm.addLedger(entryType = ty, category = ca, amount = am, counterparty = pa, notes = no, date = dt)
            }
        )
    }

    if (showMonthlyExport) {
        MonthlyReportExportDialog(
            farm = farm,
            ledger = farmLedger,
            production = farmProd,
            feeds = farmFeeds,
            strings = strings,
            lang = lang,
            onDismiss = { showMonthlyExport = false },
            onExportPdf = { summary ->
                runCatching {
                    ReportExporter.exportMonthlyPdf(context, lang, farm, summary)
                    vm.showToast(
                        if (lang == AppLanguage.BN) "${summary.monthLabel} PDF রিপোর্ট তৈরি হয়েছে!"
                        else "${summary.monthLabel} PDF report exported!"
                    )
                }.onFailure {
                    vm.showToast(
                        if (lang == AppLanguage.BN) "PDF এক্সপোর্টে সমস্যা হয়েছে" else "Failed to export PDF",
                        isError = true
                    )
                }
            },
            onExportCsv = { summary ->
                runCatching {
                    ReportExporter.exportMonthlyCsv(context, lang, farm, summary)
                    vm.showToast(
                        if (lang == AppLanguage.BN) "${summary.monthLabel} CSV রিপোর্ট তৈরি হয়েছে!"
                        else "${summary.monthLabel} CSV report exported!"
                    )
                }.onFailure {
                    vm.showToast(
                        if (lang == AppLanguage.BN) "CSV এক্সপোর্টে সমস্যা হয়েছে" else "Failed to export CSV",
                        isError = true
                    )
                }
            }
        )
    }

    pendingDelete?.let { pd ->
        ConfirmDeleteDialog(
            title = pd.title,
            itemLabel = pd.label,
            strings = strings,
            onDismiss = { pendingDelete = null },
            onConfirm = pd.onConfirm
        )
    }
}

@Composable
private fun ProfitLossSummaryCard(
    totalIncome: Double,
    totalExpense: Double,
    netProfit: Double,
    strings: AppStrings,
    lang: AppLanguage,
    tilt: Offset,
    reducedMotion: Boolean,
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit,
    onExportMonthly: () -> Unit
) {
    val isProfit = netProfit >= 0.0
    val netColor = if (isProfit) EmeraldGlowMint else AgroErrorLight
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xCC113B28),
        contentColor = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .agroTouchTilt3D(
                deviceTilt = tilt,
                maxTiltDeg = 5.5f,
                baseElevation = 8.dp,
                activeElevation = 16.dp,
                shape = RoundedCornerShape(22.dp),
                reducedMotion = reducedMotion
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.42f),
                        EmeraldBrightPill.copy(alpha = 0.35f),
                        HarvestGold.copy(alpha = 0.25f)
                    )
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .testTag("profit_loss_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (lang == AppLanguage.BN) "লাভ / ক্ষতি সারসংক্ষেপ" else "Profit & Loss Summary",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(
                    label = if (lang == AppLanguage.BN) {
                        if (isProfit) "নিট লাভ" else "নিট ক্ষতি"
                    } else {
                        if (isProfit) "Profit" else "Loss"
                    },
                    color = netColor
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Total Income
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    contentColor = Color.White,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(strings.totalIncome, style = MaterialTheme.typography.labelSmall, color = AgroTextMuted, maxLines = 1)
                        Text(
                            text = "${strings.currency}${"%,.0f".format(totalIncome)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = AgroSuccess,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                // Total Expense
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    contentColor = Color.White,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(strings.totalExpense, style = MaterialTheme.typography.labelSmall, color = AgroTextMuted, maxLines = 1)
                        Text(
                            text = "${strings.currency}${"%,.0f".format(totalExpense)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = AgroErrorLight,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                // Net Profit / Loss
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isProfit) Color(0x332ECC71) else Color(0x33DC2626),
                    contentColor = Color.White,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (lang == AppLanguage.BN) (if (isProfit) "নিট লাভ" else "নিট ক্ষতি") else (if (isProfit) "Net Profit" else "Net Loss"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                        Text(
                            text = "${if (!isProfit) "-" else ""}${strings.currency}${"%,.0f".format(kotlin.math.abs(netProfit))}",
                            style = MaterialTheme.typography.titleSmall,
                            color = netColor,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddIncome,
                    colors = agroSolidGreenButtonColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("quick_add_income_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (lang == AppLanguage.BN) "আয়/বিক্রয়" else "Income",
                        color = Color.White,
                        maxLines = 1,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = onAddExpense,
                    colors = agroOrangeButtonColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("quick_add_expense_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (lang == AppLanguage.BN) "খরচ" else "Expense",
                        color = Color.White,
                        maxLines = 1,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            OutlinedButton(
                onClick = onExportMonthly,
                colors = agroGlassOutlinedButtonColors(),
                border = agroGlassButtonBorder(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("pnl_export_monthly_report_button")
            ) {
                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmeraldGlowMint)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (lang == AppLanguage.BN) "মাসিক রিপোর্ট এক্সপোর্ট (PDF / CSV)" else "Export Monthly Report (PDF / CSV)",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FarmHeaderCard(
    farm: Farm?,
    farms: List<Farm>,
    categories: List<AgroCategory>,
    lang: AppLanguage,
    strings: AppStrings,
    tilt: Offset,
    reducedMotion: Boolean,
    onSelectFarm: (String) -> Unit,
    onNewFarm: () -> Unit,
    onEditFarm: () -> Unit,
    onDeleteFarm: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_farm_banner) else null
    val cat = categories.find { it.id == farm?.categoryId }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(184.dp)
            .agroTouchTilt3D(
                deviceTilt = tilt,
                maxTiltDeg = 6f,
                baseElevation = 8.dp,
                activeElevation = 18.dp,
                shape = RoundedCornerShape(22.dp),
                reducedMotion = reducedMotion
            )
            .clip(RoundedCornerShape(22.dp))
    ) {
        AsyncImage(
            model = R.drawable.img_farm_banner,
            contentDescription = farm?.name ?: strings.myFarms,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0x55082313), Color(0xDD0A2D18))))
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = Color.White.copy(alpha = 0.22f), shape = RoundedCornerShape(50.dp)) {
                    Text(
                        text = cat?.name(lang) ?: strings.myFarms,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (farm != null) {
                        EditDeleteActions(
                            onEdit = onEditFarm,
                            onDelete = onDeleteFarm,
                            strings = strings,
                            tintOverride = Color.White,
                            testTagPrefix = "active_farm"
                        )
                    }
                    FilledTonalButton(
                        onClick = onNewFarm,
                        colors = agroOrangeButtonColors(),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("add_farm_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addFarm, color = Color.White)
                    }
                }
            }
            Column {
                Text(
                    text = farm?.name ?: strings.myFarms,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (farm != null) "${farm.upazila}, ${farm.district} • ${farm.areaLabel}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = AgroTextSecondary
                    )
                    Box {
                        TextButton(onClick = { expanded = true }) {
                            Text(strings.switchFarm, color = Color(0xFFFDE68A), fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = Color(0xFFFDE68A))
                        }
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            containerColor = DropdownSurfaceEmerald
                        ) {
                            farms.forEach { f ->
                                DropdownMenuItem(
                                    text = { Text("${f.name} (${f.district})", color = Color.White) },
                                    onClick = { onSelectFarm(f.id); expanded = false }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleActionHeader(title: String, buttonText: String, onAdd: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
        OutlinedButton(
            onClick = onAdd,
            colors = agroGlassOutlinedButtonColors(),
            border = agroGlassButtonBorder(),
            shape = RoundedCornerShape(50.dp),
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
            Spacer(Modifier.width(4.dp))
            Text(buttonText, maxLines = 1, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun RecordCard(
    title: String,
    subtitle: String,
    trailingValue: String,
    badge: String,
    badgeColor: Color,
    strings: AppStrings,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    testTagPrefix: String
) {
    val reducedMotion = rememberPrefersReducedMotion()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassCardBg,
        contentColor = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .agroTouchTilt3D(
                maxTiltDeg = 5.5f,
                baseElevation = 5.dp,
                activeElevation = 13.dp,
                shape = RoundedCornerShape(18.dp),
                reducedMotion = reducedMotion
            )
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AgroTextSecondary, maxLines = 2)
                }
                Text(trailingValue, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EmeraldGlowMint)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(badge, badgeColor)
                EditDeleteActions(
                    onEdit = onEdit,
                    onDelete = onDelete,
                    strings = strings,
                    testTagPrefix = testTagPrefix
                )
            }
        }
    }
}
