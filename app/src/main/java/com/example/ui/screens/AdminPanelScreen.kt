package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.export.ReportExporter
import com.example.data.i18n.AppStrings
import com.example.data.model.*
import com.example.data.seed.SeedData
import com.example.ui.components.*
import com.example.ui.motion.*
import com.example.ui.state.AgroUiState
import com.example.ui.state.AgroViewModel
import com.example.ui.theme.*

@Composable
fun AdminPanelScreen(
    state: AgroUiState,
    strings: AppStrings,
    vm: AgroViewModel,
    onRedirectHome: () -> Unit
) {
    val context = LocalContext.current
    val lang = state.language

    if (state.currentUser.role != "admin") {
        LaunchedEffect(Unit) {
            onRedirectHome()
        }
        return
    }

    val modules = listOf(
        AdminModule.DASHBOARD to strings.adminDashboard,
        AdminModule.USERS to strings.adminUsers,
        AdminModule.CATEGORIES to strings.adminCategories,
        AdminModule.FARMS to strings.adminFarms,
        AdminModule.CMS to strings.adminCms,
        AdminModule.SETTINGS to strings.adminSettings,
        AdminModule.BROADCAST to strings.adminBroadcast,
        AdminModule.LOGS to strings.adminLogs,
        AdminModule.BACKUP to strings.adminBackup
    )

    val filter = state.reportFilter
    val filteredFarms = remember(state.farms, filter) {
        state.farms.filter { f ->
            (filter.categoryId == "ALL" || f.categoryId == filter.categoryId) &&
                (filter.division == "ALL" || f.division == filter.division) &&
                (filter.district == "ALL" || f.district == filter.district)
        }
    }
    val farmIdSet = remember(filteredFarms) { filteredFarms.map { it.id }.toSet() }
    val filteredLedger = remember(state.ledgerEntries, farmIdSet, filter) {
        state.ledgerEntries.filter { l ->
            l.farmId in farmIdSet && l.date >= filter.fromDate && l.date <= filter.toDate
        }
    }
    val filteredProd = remember(state.productionLogs, farmIdSet, filter) {
        state.productionLogs.filter { p ->
            p.farmId in farmIdSet && p.date >= filter.fromDate && p.date <= filter.toDate
        }
    }
    val totalIncome = remember(filteredLedger) { filteredLedger.filter { it.entryType == "Income" }.sumOf { it.amount } }
    val totalExpense = remember(filteredLedger) { filteredLedger.filter { it.entryType == "Expense" }.sumOf { it.amount } }
    val totalDues = remember(filteredLedger) {
        filteredLedger.sumOf { if (!it.settled) (if (it.dueAmount > 0.0) it.dueAmount else it.amount) else 0.0 }
    }

    // Dialog states
    var showCatDialog by remember { mutableStateOf(false) }
    var editingCat by remember { mutableStateOf<AgroCategory?>(null) }
    var expandedCatId by remember { mutableStateOf<String?>(null) }
    var subParentCat by remember { mutableStateOf<AgroCategory?>(null) }
    var editingSub by remember { mutableStateOf<SubCategoryItem?>(null) }

    var showCmsDialog by remember { mutableStateOf(false) }
    var editingCms by remember { mutableStateOf<CmsPost?>(null) }
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }
    var editingFarm by remember { mutableStateOf<Farm?>(null) }
    var deleteConfirm by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(strings.adminPanelTitle, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text(strings.securityStatus + " • Role: ADMIN", style = MaterialTheme.typography.labelSmall, color = HarvestGold)
                }
                StatusPill("ADMIN", HarvestGold)
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(modules) { (mod, label) ->
                    val selected = state.adminModule == mod
                    FilterChip(
                        selected = selected,
                        onClick = { vm.setAdminModule(mod) },
                        colors = agroFilterChipColors(),
                        border = agroFilterChipBorder(selected),
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_module_${mod.name.lowercase()}")
                    )
                }
            }
        }

        when (state.adminModule) {
            AdminModule.DASHBOARD -> {
                item {
                    StaggeredEntrance(index = 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiCard(strings.totalUsers, state.users.size.toString(), Icons.Filled.People, PondCyanLight, Modifier.weight(1f))
                                KpiCard(strings.totalFarms, filteredFarms.size.toString(), Icons.Filled.Agriculture, EmeraldGlowMint, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiCard(strings.totalIncome, "${strings.currency}${"%,.0f".format(totalIncome)}", Icons.Filled.TrendingUp, AgroSuccess, Modifier.weight(1f))
                                KpiCard(strings.totalExpense, "${strings.currency}${"%,.0f".format(totalExpense)}", Icons.Filled.TrendingDown, AgroErrorLight, Modifier.weight(1f))
                            }
                        }
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = GlassCardBg,
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (lang == AppLanguage.BN) "রিপোর্ট ফিল্টার" else "Analytics & Export Filters", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = filter.fromDate,
                                    onValueChange = { vm.updateReportFilter(filter.copy(fromDate = it)) },
                                    label = { Text(strings.filterDateFrom) },
                                    colors = agroTextFieldColors(),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = filter.toDate,
                                    onValueChange = { vm.updateReportFilter(filter.copy(toDate = it)) },
                                    label = { Text(strings.filterDateTo) },
                                    colors = agroTextFieldColors(),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SimpleDropdownField(
                                    label = "Category",
                                    selectedText = if (filter.categoryId == "ALL") strings.allCategories else state.categories.find { it.id == filter.categoryId }?.name(lang) ?: filter.categoryId,
                                    options = listOf("ALL" to strings.allCategories) + state.categories.map { it.id to it.name(lang) },
                                    onSelect = { vm.updateReportFilter(filter.copy(categoryId = it)) },
                                    modifier = Modifier.weight(1f)
                                )
                                SimpleDropdownField(
                                    label = "Division",
                                    selectedText = if (filter.division == "ALL") strings.allDivisions else filter.division,
                                    options = listOf("ALL" to strings.allDivisions) + SeedData.bangladeshDivisions.map { it.nameEn to it.nameEn },
                                    onSelect = { vm.updateReportFilter(filter.copy(division = it, district = "ALL")) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val headers = listOf("Date", "Type", "Category", "Party", "Amount", "Due", "Status")
                                        val rows = filteredLedger.map { listOf(it.date, it.entryType, it.category, it.counterparty, it.amount.toInt().toString(), it.dueAmount.toInt().toString(), if (it.settled) "Settled" else "Pending") }
                                        ReportExporter.exportCsv(context, "AgroBangla Admin Report", headers, rows)
                                        vm.showToast("Admin CSV (UTF-8 BOM) exported")
                                    },
                                    colors = agroOrangeButtonColors(),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("CSV", color = Color.White) }
                                OutlinedButton(
                                    onClick = {
                                        val headers = listOf("Date", "Type", "Category", "Party", "Amount", "Due", "Status")
                                        val rows = filteredLedger.map { listOf(it.date, it.entryType, it.category, it.counterparty, it.amount.toInt().toString(), it.dueAmount.toInt().toString(), if (it.settled) "Settled" else "Pending") }
                                        ReportExporter.exportExcelSpreadsheet(context, "AgroBangla Admin Report", "AdminReport", headers, rows)
                                        vm.showToast("Admin Excel (.xls) exported")
                                    },
                                    colors = agroGlassOutlinedButtonColors(),
                                    border = agroGlassButtonBorder(),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Excel", color = Color.White) }
                                OutlinedButton(
                                    onClick = {
                                        ReportExporter.exportPdfReport(context, lang, "AgroBangla Admin Report", null, totalIncome, totalExpense, totalDues, filteredLedger, filteredProd)
                                        vm.showToast("Admin PDF generated")
                                    },
                                    colors = agroGlassOutlinedButtonColors(),
                                    border = agroGlassButtonBorder(),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("PDF", color = Color.White) }
                            }
                        }
                    }
                }
                item { StaggeredEntrance(index = 2) { ProfitComparisonChart(strings.chartProfitLoss, totalIncome, totalExpense, totalDues, strings) } }
                item { StaggeredEntrance(index = 3) { ProductionBarChart(strings.chartProduction, filteredProd, strings.currency) } }
                item { StaggeredEntrance(index = 4) { ExpenseDonutChart(strings.chartExpenses, filteredLedger, strings.currency) } }
            }

            AdminModule.USERS -> {
                items(state.users) { u ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GlassCardBg,
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("${u.email} • ${u.district}", style = MaterialTheme.typography.bodySmall, color = AgroTextSecondary)
                                }
                                StatusPill(if (u.status == "active") strings.active else strings.suspended, if (u.status == "active") AgroSuccess else AgroErrorLight)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { vm.toggleUserRole(u.id) },
                                        colors = agroGlassOutlinedButtonColors(),
                                        border = agroGlassButtonBorder(),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(u.role.uppercase(), color = Color.White)
                                    }
                                    FilledTonalButton(
                                        onClick = { vm.toggleUserStatus(u.id) },
                                        colors = if (u.status == "active") agroDangerButtonColors() else agroSolidGreenButtonColors(),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(if (u.status == "active") "Suspend" else "Activate", color = Color.White)
                                    }
                                }
                                EditDeleteActions(
                                    onEdit = { editingUser = u },
                                    onDelete = { deleteConfirm = Triple(strings.confirmDeleteTitle, u.name) { vm.deleteUser(u.id) } },
                                    strings = strings,
                                    testTagPrefix = "user_${u.id}"
                                )
                            }
                        }
                    }
                }
            }

            AdminModule.CATEGORIES -> {
                item {
                    Button(
                        onClick = { editingCat = null; showCatDialog = true },
                        colors = agroOrangeButtonColors(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add_category_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.addCategory, color = Color.White)
                    }
                }
                items(state.categories) { c ->
                    val isExpanded = expandedCatId == c.id
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GlassCardBg,
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedCatId = if (isExpanded) null else c.id },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(categoryIconFor(c.iconKey), contentDescription = null, tint = agroHighContrastAccent(Color(c.accentHex)), modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${c.nameEn} / ${c.nameBn}", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Text("${c.slug} • ${c.subCategories.size} subcategories", style = MaterialTheme.typography.labelSmall, color = AgroTextMuted)
                                }
                                StatusPill(if (c.isActive) strings.activeLabel else strings.inactiveLabel, if (c.isActive) AgroSuccess else HarvestGold)
                                EditDeleteActions(
                                    onEdit = { editingCat = c; showCatDialog = true },
                                    onDelete = { deleteConfirm = Triple(strings.confirmDeleteTitle, "${c.nameEn} / ${c.nameBn}") { vm.deleteCategory(c.id) } },
                                    strings = strings,
                                    testTagPrefix = "cat_${c.id}"
                                )
                            }

                            // Expandable Subcategories CRUD
                            if (isExpanded) {
                                HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(strings.subcategories, style = MaterialTheme.typography.labelLarge, color = EmeraldGlowMint)
                                    TextButton(
                                        onClick = { subParentCat = c; editingSub = null },
                                        colors = ButtonDefaults.textButtonColors(contentColor = EmeraldGlowMint),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmeraldGlowMint)
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.addSubcategory, color = EmeraldGlowMint)
                                    }
                                }
                                c.subCategories.forEach { sc ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = 0.10f),
                                        contentColor = Color.White,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${sc.nameEn} / ${sc.nameBn}", style = MaterialTheme.typography.bodySmall, color = Color.White)
                                                Text("${sc.slug} • ${if (sc.isActive) strings.activeLabel else strings.inactiveLabel}", style = MaterialTheme.typography.labelSmall, color = AgroTextMuted)
                                            }
                                            EditDeleteActions(
                                                onEdit = { subParentCat = c; editingSub = sc },
                                                onDelete = { deleteConfirm = Triple(strings.confirmDeleteTitle, "${sc.nameEn} (${c.nameEn})") { vm.deleteSubCategory(c.id, sc.id) } },
                                                strings = strings,
                                                testTagPrefix = "sub_${sc.id}"
                                            )
                                        }
                                    }
                                }
                            } else {
                                TextButton(
                                    onClick = { expandedCatId = c.id },
                                    colors = ButtonDefaults.textButtonColors(contentColor = EmeraldGlowMint),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("${strings.subcategories} (${c.subCategories.size}) • ${strings.edit}", color = EmeraldGlowMint)
                                }
                            }
                        }
                    }
                }
            }

            AdminModule.FARMS -> {
                items(state.farms) { f ->
                    val fInc = state.ledgerEntries.filter { it.farmId == f.id && it.entryType == "Income" }.sumOf { it.amount }
                    val fExp = state.ledgerEntries.filter { it.farmId == f.id && it.entryType == "Expense" }.sumOf { it.amount }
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
                                    Text(f.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("${f.upazila}, ${f.district}, ${f.division} • ${f.areaLabel}", style = MaterialTheme.typography.bodySmall, color = AgroTextSecondary)
                                }
                                EditDeleteActions(
                                    onEdit = { editingFarm = f },
                                    onDelete = { deleteConfirm = Triple(strings.deleteFarm, f.name) { vm.deleteFarm(f.id) } },
                                    strings = strings,
                                    testTagPrefix = "admin_farm_${f.id}"
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill("Inc: ${strings.currency}${fInc.toInt()}", AgroSuccess)
                                StatusPill("Exp: ${strings.currency}${fExp.toInt()}", AgroErrorLight)
                            }
                        }
                    }
                }
            }

            AdminModule.CMS -> {
                item {
                    Button(
                        onClick = { editingCms = null; showCmsDialog = true },
                        colors = agroOrangeButtonColors(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.addCmsPost, color = Color.White)
                    }
                }
                items(state.cmsPosts) { p ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GlassCardBg,
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (lang == AppLanguage.BN) p.titleBn else p.titleEn, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Text("${p.categoryId} • ${p.updatedDate}", style = MaterialTheme.typography.labelSmall, color = AgroTextMuted)
                                }
                                Switch(checked = p.published, onCheckedChange = { vm.toggleCmsPublished(p.id) })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                EditDeleteActions(
                                    onEdit = { editingCms = p; showCmsDialog = true },
                                    onDelete = { deleteConfirm = Triple(strings.confirmDeleteTitle, p.titleEn) { vm.deleteCmsPost(p.id) } },
                                    strings = strings,
                                    testTagPrefix = "cms_${p.id}"
                                )
                            }
                        }
                    }
                }
            }

            AdminModule.SETTINGS -> {
                item {
                    var titleEn by remember(state.settings) { mutableStateOf(state.settings.appTitleEn) }
                    var titleBn by remember(state.settings) { mutableStateOf(state.settings.appTitleBn) }
                    var phone by remember(state.settings) { mutableStateOf(state.settings.supportPhone) }
                    var gasUrl by remember(state.settings) { mutableStateOf(state.backendUrl) }
                    var maint by remember(state.settings) { mutableStateOf(state.settings.maintenanceMode) }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = GlassCardBg,
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("App Title (EN)") }, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = titleBn, onValueChange = { titleBn = it }, label = { Text("App Title (BN)") }, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Support Phone") }, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = gasUrl, onValueChange = { gasUrl = it }, label = { Text(strings.backendUrlLabel) }, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth(), maxLines = 3)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(strings.maintenanceMode, color = Color.White)
                                Switch(checked = maint, onCheckedChange = { maint = it })
                            }
                            Button(
                                onClick = { vm.updateAdminSettings(titleEn, titleBn, phone, maint, gasUrl) },
                                colors = agroOrangeButtonColors(),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text(strings.save, color = Color.White) }
                        }
                    }
                }
            }

            AdminModule.BROADCAST -> {
                item {
                    var title by remember { mutableStateOf("") }
                    var body by remember { mutableStateOf("") }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = GlassCardBg,
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(strings.broadcastTitle) }, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(strings.broadcastMessage) }, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth(), minLines = 3)
                            Button(
                                onClick = {
                                    vm.broadcastNotification(title, body)
                                    title = ""; body = ""
                                },
                                colors = agroOrangeButtonColors(),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.sendBroadcast, color = Color.White)
                            }
                        }
                    }
                }
            }

            AdminModule.LOGS -> {
                items(state.activityLogs) { log ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GlassCardBg,
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(log.action, style = MaterialTheme.typography.labelLarge, color = EmeraldGlowMint)
                                Text(log.timestamp, style = MaterialTheme.typography.labelSmall, color = AgroTextMuted)
                            }
                            Text("${log.userName} • ${log.target}", style = MaterialTheme.typography.bodySmall, color = AgroTextSecondary)
                        }
                    }
                }
            }

            AdminModule.BACKUP -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = GlassCardBg,
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(strings.adminBackup, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                            Text("Last Backup: ${state.settings.lastBackupDate}", style = MaterialTheme.typography.bodyMedium, color = AgroTextSecondary)
                            Text("Security: Local token persistence + role-based admin gating + Apps Script UTF-8 transport.", style = MaterialTheme.typography.bodySmall, color = AgroTextMuted)
                            Button(
                                onClick = {
                                    val json = ReportExporter.buildBackupJson(state.farms, state.ledgerEntries, state.productionLogs, state.backendUrl)
                                    ReportExporter.exportJsonBackup(context, json)
                                    vm.markBackupCompleted()
                                    vm.showToast("JSON Backup exported!")
                                },
                                colors = agroOrangeButtonColors(),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.triggerBackup, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    // Dialogs
    if (showCatDialog) {
        CategoryEditDialog(strings, editingCat, { showCatDialog = false; editingCat = null }) { nEn, nBn, slug, icon, dEn, dBn, active, subCsv ->
            val cur = editingCat
            if (cur != null) vm.updateCategory(cur.id, nEn, nBn, slug, icon, dEn, dBn, active)
            else vm.addCategory(nEn, nBn, dEn, subCsv, slug, icon, active)
        }
    }
    subParentCat?.let { parent ->
        SubCategoryEditDialog(strings, parent.name(lang), editingSub, { subParentCat = null; editingSub = null }) { nEn, nBn, slug, icon, desc, active ->
            val cur = editingSub
            if (cur != null) vm.updateSubCategory(parent.id, cur.id, nEn, nBn, slug, icon, desc, active)
            else vm.addSubCategory(parent.id, nEn, nBn, slug, icon, desc, active)
        }
    }
    if (showCmsDialog) {
        CmsPostEditDialog(strings, editingCms, { showCmsDialog = false; editingCms = null }) { tEn, tBn, body, catId, pub ->
            val cur = editingCms
            if (cur != null) vm.updateCmsPost(cur.id, tEn, tBn, body, catId, pub)
            else vm.addCmsPost(tEn, tBn, body, catId)
        }
    }
    editingUser?.let { u ->
        UserEditDialog(strings, u, { editingUser = null }) { n, p, r, st -> vm.updateUser(u.id, n, p, r, st) }
    }
    editingFarm?.let { f ->
        AddFarmDialog(strings, lang, state.categories, f.categoryId, existing = f, onDismiss = { editingFarm = null }) { n, c, d, dist, u, a, notes ->
            vm.updateFarm(f.id, n, c, d, dist, u, a, notes)
        }
    }
    deleteConfirm?.let { (title, label, onConfirm) ->
        ConfirmDeleteDialog(title, label, strings, { deleteConfirm = null }, onConfirm)
    }
}
