package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.example.notifications.FarmReminderScheduler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.i18n.stringsFor
import com.example.data.model.AppLanguage
import com.example.data.model.MainTab
import com.example.ui.components.AgroTopHeader
import com.example.ui.components.StatusPill
import com.example.ui.motion.Agro3DBottomBar
import com.example.ui.motion.Agro3DModalDialog
import com.example.ui.motion.AgroSyncShimmerStrip
import com.example.ui.motion.EmeraldGlassAtmosphereBackdrop
import com.example.ui.motion.rememberDeviceTilt
import com.example.ui.motion.rememberPrefersReducedMotion
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.FarmManagementScreen
import com.example.ui.screens.HomeDiscoveryScreen
import com.example.ui.screens.MarketPricesScreen
import com.example.ui.screens.ProfileAuthScreen
import com.example.ui.state.AgroViewModel
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.components.SimpleDropdownField
import com.example.ui.components.agroGlassButtonBorder
import com.example.ui.components.agroGlassOutlinedButtonColors
import com.example.ui.components.agroOrangeButtonColors
import com.example.ui.components.agroSolidGreenButtonColors
import com.example.ui.components.agroTextFieldColors
import com.example.ui.theme.AgroBanglaTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.theme.AgroErrorLight
import com.example.ui.theme.AgroTextMuted
import com.example.ui.theme.AgroTextSecondary
import com.example.ui.theme.EmeraldBrightPill
import com.example.ui.theme.EmeraldGlowMint
import com.example.ui.theme.HarvestGold

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AgroViewModel = viewModel()
            val state by vm.state.collectAsStateWithLifecycle()
            val strings = remember(state.language) { stringsFor(state.language) }
            val snackbarHostState = remember { SnackbarHostState() }
            var pendingNewFarmCategory by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(state.toast?.id) {
                state.toast?.let { t ->
                    snackbarHostState.showSnackbar(t.text, duration = SnackbarDuration.Short)
                    vm.dismissToast()
                }
            }

            BackHandler(enabled = state.currentTab != MainTab.DISCOVER) {
                vm.setTab(MainTab.DISCOVER)
            }

            AgroBanglaTheme(
                darkTheme = state.darkMode,
                useBengaliFont = state.language == AppLanguage.BN
            ) {
                val isStrictAdmin = state.currentUser.role == "admin"
                LaunchedEffect(state.currentTab, isStrictAdmin) {
                    if (state.currentTab == MainTab.ADMIN && !isStrictAdmin) {
                        vm.setTab(MainTab.DISCOVER)
                    }
                }

                val navItems = buildList {
                    add(Triple(MainTab.DISCOVER, strings.navDiscover, Icons.Filled.Explore to Icons.Outlined.Explore))
                    add(Triple(MainTab.FARMS, strings.navFarms, Icons.Filled.Agriculture to Icons.Outlined.Agriculture))
                    add(Triple(MainTab.MARKETS, strings.navMarkets, Icons.Filled.ShowChart to Icons.Outlined.ShowChart))
                    if (isStrictAdmin) {
                        add(Triple(MainTab.ADMIN, strings.navAdmin, Icons.Filled.AdminPanelSettings to Icons.Outlined.AdminPanelSettings))
                    }
                    add(Triple(MainTab.PROFILE, strings.navProfile, Icons.Filled.Person to Icons.Outlined.Person))
                }

                val reducedMotionGlobal = rememberPrefersReducedMotion()
                val deviceTilt by rememberDeviceTilt(enabled = !reducedMotionGlobal)
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    // Persistent deep forest emerald atmosphere with drifting leaves, golden wheat & glowing pollen
                    EmeraldGlassAtmosphereBackdrop(
                        tilt = deviceTilt,
                        darkTheme = state.darkMode,
                        modifier = Modifier.fillMaxSize()
                    )

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentColor = Color.White,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            Column {
                                AgroTopHeader(
                                    strings = strings,
                                    language = state.language,
                                    isLiveConnected = state.isLiveConnected,
                                    isSyncing = state.isSyncing,
                                    unreadCount = state.unreadNotificationsCount,
                                    onToggleLanguage = { vm.toggleLanguage() },
                                    onOpenNotifications = { vm.setShowNotifications(true) },
                                    onOpenSettings = { vm.setShowSettings(true) }
                                )
                                AgroSyncShimmerStrip(isSyncing = state.isSyncing)
                                AnimatedVisibility(
                                    visible = !state.isOnline || state.pendingSyncCount > 0,
                                    enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                                    exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
                                ) {
                                    val offlineLabel = if (!state.isOnline) {
                                        if (state.language == AppLanguage.BN) {
                                            if (state.pendingSyncCount > 0) "অফলাইন মোড • ফোনে সেভ হচ্ছে (${state.pendingSyncCount}টি বাকি)"
                                            else "অফলাইন মোড • ফোনে সেভ হচ্ছে"
                                        } else {
                                            if (state.pendingSyncCount > 0) "Offline • Saving locally (${state.pendingSyncCount} pending)"
                                            else "Offline • Saving locally"
                                        }
                                    } else {
                                        if (state.language == AppLanguage.BN)
                                            "অটো-সিঙ্ক অপেক্ষমাণ (${state.pendingSyncCount}টি) • এখনই চেষ্টা করুন"
                                        else "Auto-sync pending (${state.pendingSyncCount}) • Tap to retry"
                                    }
                                    val accent = if (!state.isOnline) HarvestGold else EmeraldGlowMint
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color(0xCC0D3321),
                                            contentColor = Color.White,
                                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("offline_sync_banner")
                                                .clickable(enabled = state.isOnline && state.pendingSyncCount > 0) {
                                                    vm.flushPendingNow()
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (!state.isOnline) Icons.Outlined.CloudOff else Icons.Outlined.CloudSync,
                                                    contentDescription = offlineLabel,
                                                    tint = accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = offlineLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = Color.White,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        bottomBar = {
                            if (!useRail) {
                                Agro3DBottomBar(
                                    navItems = navItems,
                                    selectedTab = state.currentTab,
                                    onSelect = { vm.setTab(it) }
                                )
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
                                    containerColor = Color(0xB30F3D28),
                                    contentColor = Color.White
                                ) {
                                    Spacer(Modifier.height(12.dp))
                                    navItems.forEach { (tab, label, icons) ->
                                        val selected = state.currentTab == tab
                                        val icon: ImageVector = if (selected) icons.first else icons.second
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { vm.setTab(tab) },
                                            icon = { Icon(icon, contentDescription = label) },
                                            label = { Text(label, maxLines = 1) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = Color(0xFF052E16),
                                                selectedTextColor = Color.White,
                                                indicatorColor = EmeraldBrightPill,
                                                unselectedIconColor = AgroTextSecondary,
                                                unselectedTextColor = AgroTextSecondary
                                            )
                                        )
                                    }
                                }
                            }

                            val reducedMotion = rememberPrefersReducedMotion()
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                AnimatedContent(
                                    targetState = state.currentTab,
                                    transitionSpec = {
                                        if (reducedMotion) {
                                            fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                                        } else {
                                            val forward = targetState.ordinal >= initialState.ordinal
                                            (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { w -> if (forward) w / 5 else -w / 5 } +
                                                fadeIn(tween(240)) +
                                                scaleIn(initialScale = 0.94f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow))) togetherWith
                                                (slideOutHorizontally(tween(200)) { w -> if (forward) -w / 6 else w / 6 } +
                                                    fadeOut(tween(180)) +
                                                    scaleOut(targetScale = 0.96f, animationSpec = tween(200)))
                                        }
                                    },
                                    label = "main_tab_3d_transition"
                                ) { targetTab ->
                                    when (targetTab) {
                                        MainTab.DISCOVER -> HomeDiscoveryScreen(
                                            state = state,
                                            strings = strings,
                                            onSearchChange = vm::setSearchQuery,
                                            onDivisionChange = vm::setDivisionFilter,
                                            onDistrictChange = vm::setDistrictFilter,
                                            onUpazilaChange = vm::setUpazilaFilter,
                                            onCategoryFilterChange = vm::setCategoryFilter,
                                            onSubCategoryChange = vm::setSubCategoryFilter,
                                            onClearFilters = vm::clearDiscoveryFilters,
                                            onOpenCategory = vm::openCategoryDetail,
                                            onCloseCategory = { vm.openCategoryDetail(null) },
                                            onGoToFarms = { vm.setTab(MainTab.FARMS) },
                                            onCreateFarmInCategory = { cat ->
                                                pendingNewFarmCategory = cat.id
                                                vm.setTab(MainTab.FARMS)
                                            },
                                            onOpenMarkets = { vm.setTab(MainTab.MARKETS) }
                                        )

                                        MainTab.FARMS -> FarmManagementScreen(
                                            state = state,
                                            strings = strings,
                                            vm = vm,
                                            initialNewFarmCatId = pendingNewFarmCategory,
                                            onConsumeInitialCat = { pendingNewFarmCategory = null }
                                        )

                                        MainTab.MARKETS -> MarketPricesScreen(
                                            state = state,
                                            strings = strings,
                                            onRefresh = { vm.refreshMarketPrices(showToast = true) },
                                            onSubmitRate = vm::submitLocalMarketPrice
                                        )

                                        MainTab.ADMIN -> {
                                            if (isStrictAdmin) {
                                                AdminPanelScreen(
                                                    state = state,
                                                    strings = strings,
                                                    vm = vm,
                                                    onRedirectHome = { vm.setTab(MainTab.DISCOVER) }
                                                )
                                            } else {
                                                LaunchedEffect(Unit) { vm.setTab(MainTab.DISCOVER) }
                                            }
                                        }

                                        MainTab.PROFILE -> ProfileAuthScreen(
                                            state = state,
                                            strings = strings,
                                            onLogin = vm::login,
                                            onRegister = vm::register,
                                            onResetPassword = vm::resetPassword,
                                            onUpdateProfile = vm::updateProfile,
                                            onChangePassword = vm::changePassword,
                                            onToggleLanguage = vm::toggleLanguage,
                                            onToggleDarkMode = vm::setDarkMode,
                                            onTestSync = { vm.syncFromBackend(true) },
                                            onLogout = vm::logout,
                                            onClearAuthFeedback = vm::clearAuthFeedback
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Notifications & Reminders 3D Glass Drawer
                    if (state.showNotificationsSheet) {
                        val context = LocalContext.current
                        var notifGranted by remember {
                            mutableStateOf(FarmReminderScheduler.hasNotificationPermission(context))
                        }
                        val notifPermLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.RequestPermission()
                        ) { granted -> notifGranted = granted }

                        var showAddReminder by remember { mutableStateOf(false) }
                        var remTitle by remember { mutableStateOf("") }
                        var remBody by remember { mutableStateOf("") }
                        var remType by remember { mutableStateOf("Vaccine") }
                        val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
                        var remDate by remember { mutableStateOf(todayStr) }
                        val isBn = state.language == AppLanguage.BN

                        // Live derived farm alerts (vaccination due/overdue & low stock / sick inventory)
                        val activeFarmId = state.activeFarm?.id.orEmpty()
                        val vaccineDueAlerts = remember(state.healthRecords, activeFarmId) {
                            state.healthRecords.filter {
                                (activeFarmId.isEmpty() || it.farmId == activeFarmId) &&
                                    (it.status == "Overdue" || it.status == "Due Soon")
                            }
                        }
                        val lowStockAlerts = remember(state.inventory, activeFarmId) {
                            state.inventory.filter {
                                (activeFarmId.isEmpty() || it.farmId == activeFarmId) &&
                                    (it.quantity <= 5.0 || it.status.equals("Sick", ignoreCase = true))
                            }
                        }

                        Agro3DModalDialog(onDismissRequest = { vm.setShowNotifications(false) }) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isBn) "রিমাইন্ডার ও সতর্কতা" else strings.notifications,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = vm::markAllNotificationsRead,
                                        colors = ButtonDefaults.textButtonColors(contentColor = EmeraldGlowMint),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(strings.markAllRead, color = EmeraldGlowMint)
                                    }
                                }

                                // Phone push-alert permission banner (API 33+ when not yet granted)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                                    Surface(
                                        onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0x332ECC71),
                                        border = BorderStroke(1.dp, EmeraldBrightPill.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("enable_phone_alerts_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = EmeraldGlowMint, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = if (isBn) "টিকা ও রুটিন অ্যালার্ট পেতে নোটিফিকেশন চালু করুন" else "Tap to enable phone push alerts",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                // Toggle Add Reminder Form
                                OutlinedButton(
                                    onClick = { showAddReminder = !showAddReminder },
                                    colors = agroGlassOutlinedButtonColors(),
                                    border = agroGlassButtonBorder(),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("toggle_add_reminder_button")
                                ) {
                                    Icon(
                                        imageVector = if (showAddReminder) Icons.Filled.Close else Icons.Filled.AddAlert,
                                        contentDescription = null,
                                        tint = EmeraldGlowMint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (showAddReminder) {
                                            if (isBn) "ফর্ম বন্ধ করুন" else "Hide Form"
                                        } else {
                                            if (isBn) "+ নতুন রিমাইন্ডার যোগ করুন" else "+ Add Farm Reminder"
                                        },
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                AnimatedVisibility(visible = showAddReminder) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = 0.08f),
                                        contentColor = Color.White,
                                        border = BorderStroke(1.dp, EmeraldBrightPill.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = remTitle,
                                                onValueChange = { remTitle = it },
                                                label = { Text(if (isBn) "রিমাইন্ডার শিরোনাম" else "Reminder Title") },
                                                singleLine = true,
                                                colors = agroTextFieldColors(),
                                                modifier = Modifier.fillMaxWidth().testTag("reminder_title_input")
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                SimpleDropdownField(
                                                    label = if (isBn) "ধরন" else "Type",
                                                    selectedText = remType,
                                                    options = listOf(
                                                        "Vaccine" to if (isBn) "টিকা (Vaccine)" else "Vaccine",
                                                        "Harvest" to if (isBn) "ফসল সংগ্রহ (Harvest)" else "Harvest",
                                                        "Low Stock" to if (isBn) "কম মজুদ (Low Stock)" else "Low Stock",
                                                        "Alert" to if (isBn) "সাধারণ সতর্কতা" else "General Alert"
                                                    ),
                                                    onSelect = { remType = it },
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OutlinedTextField(
                                                    value = remDate,
                                                    onValueChange = { remDate = it },
                                                    label = { Text(strings.date) },
                                                    singleLine = true,
                                                    colors = agroTextFieldColors(),
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            OutlinedTextField(
                                                value = remBody,
                                                onValueChange = { remBody = it },
                                                label = { Text(if (isBn) "বিস্তারিত" else "Details") },
                                                maxLines = 2,
                                                colors = agroTextFieldColors(),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Button(
                                                onClick = {
                                                    if (remTitle.isNotBlank()) {
                                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                                                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                        }
                                                        vm.addReminderNotification(remTitle, remBody, remType, remDate)
                                                        remTitle = ""
                                                        remBody = ""
                                                        showAddReminder = false
                                                    }
                                                },
                                                colors = agroSolidGreenButtonColors(),
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_reminder_button")
                                            ) {
                                                Text(strings.save, color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                // Live Auto-Alerts from active farm health & inventory
                                if (vaccineDueAlerts.isNotEmpty() || lowStockAlerts.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0x33F59E0B),
                                        contentColor = Color.White,
                                        border = BorderStroke(1.dp, HarvestGold.copy(alpha = 0.55f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = if (isBn) "লাইভ খামার সতর্কতা" else "Live Farm Alerts",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = HarvestGold,
                                                fontWeight = FontWeight.Bold
                                            )
                                            vaccineDueAlerts.take(2).forEach { v ->
                                                Text(
                                                    text = "• ${if (isBn) "টিকা" else "Vaccine"}: ${v.treatmentName} (${v.targetBatch}) — ${v.status}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color.White
                                                )
                                            }
                                            lowStockAlerts.take(2).forEach { item ->
                                                Text(
                                                    text = "• ${if (isBn) "মজুদ সতর্কতা" else "Stock Alert"}: ${item.name} (${item.quantity.toInt()} ${item.unit} • ${item.status})",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = AgroTextSecondary
                                                )
                                            }
                                        }
                                    }
                                }

                                LazyColumn(
                                    modifier = Modifier.heightIn(max = 280.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (state.notifications.isEmpty()) {
                                        item {
                                            Text(
                                                text = if (isBn) "কোনো রিমাইন্ডার নেই।" else "No reminders right now.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = AgroTextMuted,
                                                modifier = Modifier.padding(vertical = 12.dp)
                                            )
                                        }
                                    }
                                    items(state.notifications, key = { it.id }) { n ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            contentColor = Color.White,
                                            border = BorderStroke(
                                                1.dp,
                                                if (n.read) Color.White.copy(alpha = 0.14f) else EmeraldBrightPill.copy(alpha = 0.45f)
                                            ),
                                            color = if (n.read) Color.White.copy(alpha = 0.08f) else Color(0x332ECC71)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 10.dp, end = 4.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        StatusPill(
                                                            n.type,
                                                            when (n.type) {
                                                                "Alert", "Low Stock" -> AgroErrorLight
                                                                "Vaccine" -> HarvestGold
                                                                else -> EmeraldGlowMint
                                                            }
                                                        )
                                                        Text(n.date, style = MaterialTheme.typography.labelSmall, color = AgroTextMuted)
                                                    }
                                                    IconButton(
                                                        onClick = { vm.dismissNotification(n.id) },
                                                        modifier = Modifier.testTag("dismiss_notification_${n.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Close,
                                                            contentDescription = strings.delete,
                                                            tint = AgroTextMuted,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    if (isBn) n.titleBn else n.titleEn,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(end = 8.dp)
                                                )
                                                Text(
                                                    if (isBn) n.bodyBn else n.bodyEn,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = AgroTextSecondary,
                                                    modifier = Modifier.padding(end = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(
                                        onClick = { vm.setShowNotifications(false) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text(strings.close, color = Color.White) }
                                }
                            }
                        }
                    }

                    // Backend & App Settings Modal (3D Flip/Scale; Apps Script URL strictly restricted to role == "admin")
                    if (state.showSettingsDialog) {
                        var urlDraft by remember(state.backendUrl, isStrictAdmin) {
                            mutableStateOf(if (isStrictAdmin) state.backendUrl else "")
                        }
                        Agro3DModalDialog(onDismissRequest = { vm.setShowSettings(false) }) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(strings.settings, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                                if (isStrictAdmin) {
                                    OutlinedTextField(
                                        value = urlDraft,
                                        onValueChange = { urlDraft = it },
                                        label = { Text(strings.backendUrlLabel) },
                                        colors = agroTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth().testTag("gas_url_input"),
                                        minLines = 2,
                                        maxLines = 4
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(strings.darkMode, color = Color.White)
                                    Switch(checked = state.darkMode, onCheckedChange = vm::setDarkMode)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(strings.language, color = Color.White)
                                    TextButton(
                                        onClick = vm::toggleLanguage,
                                        colors = ButtonDefaults.textButtonColors(contentColor = EmeraldGlowMint),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(if (state.language == AppLanguage.BN) "Switch to EN" else "বাংলায় দেখুন", color = EmeraldGlowMint)
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = { vm.setShowSettings(false) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text(strings.close, color = Color.White) }
                                    Button(
                                        onClick = {
                                            if (isStrictAdmin) {
                                                vm.updateBackendUrl(urlDraft)
                                            } else {
                                                vm.syncFromBackend(showToastOnFail = true)
                                            }
                                            vm.setShowSettings(false)
                                        },
                                        colors = agroOrangeButtonColors(),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Text(strings.testConnection, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
