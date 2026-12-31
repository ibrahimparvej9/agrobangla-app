package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalSessionStore
import com.example.data.local.NetworkMonitor
import com.example.data.local.OfflineDataStore
import com.example.data.local.OfflineSnapshot
import com.example.data.local.PendingSyncOp
import com.example.data.model.*
import com.example.data.remote.GasApiClient
import com.example.data.seed.MarketPriceSeed
import com.example.data.seed.SeedData
import com.example.notifications.FarmReminderScheduler
import kotlin.math.roundToInt
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed class AuthFeedback {
    data object Idle : AuthFeedback()
    data class Success(val message: String, val id: Long = System.currentTimeMillis()) : AuthFeedback()
    data class Error(val message: String, val id: Long = System.currentTimeMillis()) : AuthFeedback()
}

data class AgroUiState(
    val language: AppLanguage = AppLanguage.BN,
    val darkMode: Boolean = false,
    val currentTab: MainTab = MainTab.DISCOVER,
    val farmModule: FarmModule = FarmModule.OVERVIEW,
    val adminModule: AdminModule = AdminModule.DASHBOARD,
    // Backend & offline status
    val isSyncing: Boolean = false,
    val isLiveConnected: Boolean = false,
    val isOnline: Boolean = true,
    val pendingSyncCount: Int = 0,
    val lastSyncNote: String = "",
    val backendUrl: String = DEFAULT_GAS_URL,
    // Auth
    val isAuthenticated: Boolean = true,
    val authToken: String? = null,
    val currentUser: UserProfile = SeedData.demoUsers.firstOrNull { it.role != "admin" }
        ?: UserProfile(id = "guest", name = "Farmer", email = "", role = "farmer"),
    // Discovery filters
    val searchQuery: String = "",
    val selectedCategoryId: String = "ALL",
    val selectedSubCategoryId: String = "ALL",
    val selectedDivision: String = "ALL",
    val selectedDistrict: String = "ALL",
    val selectedUpazila: String = "ALL",
    val detailCategory: AgroCategory? = null,
    // Core data
    val categories: List<AgroCategory> = SeedData.categories,
    val users: List<UserProfile> = SeedData.demoUsers,
    val farms: List<Farm> = SeedData.demoFarms,
    val selectedFarmId: String = SeedData.demoFarms.first().id,
    val inventory: List<InventoryItem> = SeedData.demoInventory,
    val feeds: List<FeedRecord> = SeedData.demoFeeds,
    val healthRecords: List<HealthVaccineRecord> = SeedData.demoHealth,
    val productionLogs: List<ProductionLog> = SeedData.demoProduction,
    val ledgerEntries: List<LedgerEntry> = SeedData.demoLedger,
    val routines: List<RoutineReminder> = SeedData.demoRoutines,
    val logbookEntries: List<LogbookEntry> = SeedData.demoLogbook,
    val employees: List<Employee> = SeedData.demoEmployees,
    val tasks: List<FarmTask> = SeedData.demoTasks,
    val notifications: List<AppNotification> = SeedData.demoNotifications,
    val cmsPosts: List<CmsPost> = SeedData.demoCmsPosts,
    val activityLogs: List<ActivityLog> = SeedData.demoActivityLogs,
    val settings: AppSettingsConfig = AppSettingsConfig(),
    val reportFilter: ReportFilter = ReportFilter(),
    // Market Price Tracker
    val marketPrices: List<MarketCommodity> = MarketPriceSeed.baselineCommodities,
    val marketPricesLive: Boolean = false,
    val marketLastUpdated: String = MarketPriceSeed.BASELINE_DATE,
    val isRefreshingMarkets: Boolean = false,
    // Modals
    val showNotificationsSheet: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val toast: ToastMessage? = null,
    val authFeedback: AuthFeedback = AuthFeedback.Idle
) {
    val activeFarm: Farm? get() = farms.find { it.id == selectedFarmId } ?: farms.firstOrNull()
    val unreadNotificationsCount: Int get() = notifications.count { !it.read }
}

@OptIn(FlowPreview::class)
class AgroViewModel(application: Application) : AndroidViewModel(application) {
    private val store = LocalSessionStore(application)
    private val offlineStore = OfflineDataStore(application)
    private val networkMonitor = NetworkMonitor(application)
    private val api = GasApiClient()

    private val syncMutex = Mutex()
    private val queueLock = Any()
    private var pendingQueue: List<PendingSyncOp> = emptyList()
    private var isHydrated = false
    private var lastObservedOnline = networkMonitor.isOnline.value

    private val _state = MutableStateFlow(
        AgroUiState(
            language = store.language,
            darkMode = store.darkMode,
            isOnline = networkMonitor.isOnline.value,
            backendUrl = store.gasWebAppUrl,
            authToken = store.token,
            currentUser = store.loadUser()
                ?: SeedData.demoUsers.firstOrNull { it.role != "admin" }
                ?: UserProfile(id = "guest", name = "Farmer", email = "", role = "farmer"),
            isAuthenticated = true, // Ready immediately with demo session or persisted token
            settings = AppSettingsConfig(gasWebAppUrl = store.gasWebAppUrl)
        )
    )
    val state: StateFlow<AgroUiState> = _state.asStateFlow()

    init {
        FarmReminderScheduler.ensureChannel(application)
        viewModelScope.launch {
            // 1. Hydrate local snapshot & pending sync queue before enabling reactive saving
            val cached = offlineStore.loadSnapshot()
            val loadedQueue = offlineStore.loadQueue()
            synchronized(queueLock) { pendingQueue = loadedQueue }

            _state.update { s ->
                if (cached != null) {
                    val safeFarms = cached.farms
                    val safeSelected = cached.selectedFarmId
                        .takeIf { id -> safeFarms.any { it.id == id } }
                        ?: safeFarms.firstOrNull()?.id.orEmpty()
                    s.copy(
                        users = if (cached.users.isNotEmpty()) cached.users else s.users,
                        categories = if (cached.categories.isNotEmpty()) cached.categories else s.categories,
                        farms = safeFarms,
                        selectedFarmId = safeSelected,
                        inventory = cached.inventory,
                        feeds = cached.feeds,
                        healthRecords = cached.healthRecords,
                        productionLogs = cached.productionLogs,
                        ledgerEntries = cached.ledgerEntries,
                        routines = cached.routines,
                        logbookEntries = cached.logbookEntries,
                        employees = cached.employees,
                        tasks = cached.tasks,
                        notifications = cached.notifications,
                        cmsPosts = cached.cmsPosts,
                        activityLogs = cached.activityLogs,
                        settings = cached.settings.copy(gasWebAppUrl = store.gasWebAppUrl),
                        marketPrices = if (cached.marketPrices.isNotEmpty()) cached.marketPrices else MarketPriceSeed.baselineCommodities,
                        marketPricesLive = cached.marketPrices.any { c -> c.source == "Sheets" || c.quotes.any { it.source == "Sheets" } },
                        marketLastUpdated = cached.marketPrices.maxOfOrNull { it.updatedDate }?.takeIf { it.isNotBlank() } ?: MarketPriceSeed.BASELINE_DATE,
                        pendingSyncCount = loadedQueue.size,
                        isOnline = networkMonitor.isOnline.value
                    )
                } else {
                    s.copy(
                        pendingSyncCount = loadedQueue.size,
                        isOnline = networkMonitor.isOnline.value
                    )
                }
            }
            isHydrated = true

            // 2. If online on launch, flush queued offline changes then pull latest remote data
            if (networkMonitor.isOnline.value) {
                flushPendingSyncQueue(showSuccessToast = false)
                syncFromBackend(showToastOnFail = false)
                refreshMarketPrices(showToast = false)
            }
        }

        // 3. Auto-detect reconnect and flush pending offline queue automatically
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                val reconnected = !lastObservedOnline && online
                lastObservedOnline = online
                _state.update { it.copy(isOnline = online) }
                if (isHydrated && online && (reconnected || queueSnapshot().isNotEmpty())) {
                    flushPendingSyncQueue(showSuccessToast = true)
                    if (reconnected) {
                        syncFromBackend(showToastOnFail = false)
                        refreshMarketPrices(showToast = false)
                    }
                }
            }
        }

        // 4. Reactive debounced persistence to atomic local JSON snapshot
        viewModelScope.launch {
            _state
                .filter { isHydrated }
                .map { s ->
                    OfflineSnapshot(
                        users = s.users,
                        categories = s.categories,
                        farms = s.farms,
                        selectedFarmId = s.selectedFarmId,
                        inventory = s.inventory,
                        feeds = s.feeds,
                        healthRecords = s.healthRecords,
                        productionLogs = s.productionLogs,
                        ledgerEntries = s.ledgerEntries,
                        routines = s.routines,
                        logbookEntries = s.logbookEntries,
                        employees = s.employees,
                        tasks = s.tasks,
                        notifications = s.notifications,
                        cmsPosts = s.cmsPosts,
                        activityLogs = s.activityLogs,
                        settings = s.settings,
                        marketPrices = s.marketPrices
                    )
                }
                .distinctUntilChanged()
                .debounce(300)
                .collect { snapshot ->
                    offlineStore.saveSnapshot(snapshot)
                }
        }
    }

    override fun onCleared() {
        networkMonitor.unregister()
        super.onCleared()
    }

    private fun queueSnapshot(): List<PendingSyncOp> = synchronized(queueLock) { pendingQueue }

    private suspend fun enqueueOp(op: PendingSyncOp) {
        val updated = synchronized(queueLock) {
            pendingQueue = pendingQueue + op
            pendingQueue
        }
        _state.update { it.copy(pendingSyncCount = updated.size) }
        offlineStore.saveQueue(updated)
    }

    private suspend fun replaceQueue(updated: List<PendingSyncOp>) {
        synchronized(queueLock) { pendingQueue = updated }
        _state.update { it.copy(pendingSyncCount = updated.size) }
        offlineStore.saveQueue(updated)
    }

    private fun todayStr(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun nowStamp(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

    private fun newId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().take(6)}"

    fun showToast(text: String, isError: Boolean = false) {
        _state.update { it.copy(toast = ToastMessage(System.currentTimeMillis(), text, isError)) }
    }

    fun dismissToast() {
        _state.update { it.copy(toast = null) }
    }

    fun toggleLanguage() {
        val next = if (_state.value.language == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
        store.language = next
        _state.update { it.copy(language = next) }
    }

    fun setDarkMode(enabled: Boolean) {
        store.darkMode = enabled
        _state.update { it.copy(darkMode = enabled) }
    }

    fun setTab(tab: MainTab) = _state.update { s ->
        val safeTab = if (tab == MainTab.ADMIN && s.currentUser.role != "admin") MainTab.DISCOVER else tab
        s.copy(currentTab = safeTab)
    }
    fun setFarmModule(module: FarmModule) = _state.update { it.copy(farmModule = module) }
    fun setAdminModule(module: AdminModule) = _state.update { s ->
        if (s.currentUser.role == "admin") s.copy(adminModule = module) else s
    }

    fun setSearchQuery(q: String) = _state.update { it.copy(searchQuery = q) }
    fun setCategoryFilter(id: String) = _state.update {
        it.copy(selectedCategoryId = id, selectedSubCategoryId = "ALL")
    }
    fun setSubCategoryFilter(id: String) = _state.update { it.copy(selectedSubCategoryId = id) }

    fun setDivisionFilter(division: String) = _state.update {
        it.copy(selectedDivision = division, selectedDistrict = "ALL", selectedUpazila = "ALL")
    }

    fun setDistrictFilter(district: String) = _state.update {
        it.copy(selectedDistrict = district, selectedUpazila = "ALL")
    }

    fun setUpazilaFilter(upazila: String) = _state.update { it.copy(selectedUpazila = upazila) }

    fun clearDiscoveryFilters() = _state.update {
        it.copy(
            searchQuery = "",
            selectedCategoryId = "ALL",
            selectedSubCategoryId = "ALL",
            selectedDivision = "ALL",
            selectedDistrict = "ALL",
            selectedUpazila = "ALL"
        )
    }

    fun openCategoryDetail(category: AgroCategory?) = _state.update { it.copy(detailCategory = category) }
    fun setShowNotifications(show: Boolean) = _state.update { it.copy(showNotificationsSheet = show) }
    fun setShowSettings(show: Boolean) = _state.update { it.copy(showSettingsDialog = show) }

    fun markAllNotificationsRead() {
        _state.update { s -> s.copy(notifications = s.notifications.map { it.copy(read = true) }) }
    }

    fun addReminderNotification(title: String, body: String, type: String, dueDate: String) {
        if (title.isBlank()) return
        val note = AppNotification(
            id = newId("n"),
            titleEn = title.trim(),
            titleBn = title.trim(),
            bodyEn = body.trim().ifBlank { title.trim() },
            bodyBn = body.trim().ifBlank { title.trim() },
            type = type.ifBlank { "Alert" },
            date = dueDate.trim().ifBlank { todayStr() },
            read = false
        )
        _state.update { s -> s.copy(notifications = listOf(note) + s.notifications) }
        sendGasMutation("update_record", "Notifications", note.id, JSONObject().apply {
            put("id", note.id)
            put("title", note.titleEn)
            put("body", note.bodyEn)
            put("type", note.type)
            put("date", note.date)
            put("read", false)
        })
        recordActivity("ADD_REMINDER", note.titleEn)
        FarmReminderScheduler.scheduleOneTimeReminder(
            context = getApplication(),
            reminderId = note.id,
            title = note.titleEn,
            body = note.bodyEn,
            dueDate = note.date
        )
        showToast(
            if (_state.value.language == AppLanguage.BN) "রিমাইন্ডার সংরক্ষিত ও অ্যালার্ট সেট হয়েছে!"
            else "Reminder saved & alert scheduled!"
        )
    }

    fun dismissNotification(id: String) {
        _state.update { s -> s.copy(notifications = s.notifications.filterNot { it.id == id }) }
        FarmReminderScheduler.cancelReminder(getApplication(), "rem_$id")
        sendGasMutation("delete_record", "Notifications", id)
    }

    fun updateBackendUrl(url: String) {
        if (_state.value.currentUser.role != "admin") return
        val cleaned = url.trim().ifBlank { DEFAULT_GAS_URL }
        store.gasWebAppUrl = cleaned
        _state.update {
            it.copy(
                backendUrl = cleaned,
                settings = it.settings.copy(gasWebAppUrl = cleaned)
            )
        }
        syncFromBackend(showToastOnFail = true)
    }

    fun flushPendingNow() {
        viewModelScope.launch {
            if (!networkMonitor.isOnline.value) {
                showToast(
                    if (_state.value.language == AppLanguage.BN)
                        "অফলাইন মোড — ইন্টারনেট এলে স্বয়ংক্রিয়ভাবে সিঙ্ক হবে"
                    else "Offline — changes will auto-sync when back online"
                )
                return@launch
            }
            flushPendingSyncQueue(showSuccessToast = true)
            syncFromBackend(showToastOnFail = true)
        }
    }

    private suspend fun flushPendingSyncQueue(showSuccessToast: Boolean) {
        if (!networkMonitor.isOnline.value) return
        if (queueSnapshot().isEmpty()) return

        syncMutex.withLock {
            val url = _state.value.backendUrl
            val token = _state.value.authToken.orEmpty()
            var syncedCount = 0
            _state.update { it.copy(isSyncing = true) }

            while (networkMonitor.isOnline.value) {
                val current = queueSnapshot()
                val nextOp = current.firstOrNull() ?: break
                val res = when (nextOp.kind) {
                    "action" -> {
                        val payload = runCatching {
                            if (nextOp.payloadJson.isBlank()) JSONObject() else JSONObject(nextOp.payloadJson)
                        }.getOrDefault(JSONObject())
                        api.post(url, nextOp.action, payload, token)
                    }
                    else -> {
                        val envelope = JSONObject().apply {
                            put("action", nextOp.action)
                            put("token", token)
                            put("sheet", nextOp.sheet)
                            put("id", nextOp.id)
                            if (nextOp.payloadJson.isNotBlank()) {
                                runCatching { put("data", JSONObject(nextOp.payloadJson)) }
                            }
                        }
                        api.post(url, nextOp.action, envelope, token)
                    }
                }

                if (res.success) {
                    replaceQueue(current.drop(1))
                    syncedCount++
                } else {
                    val retried = nextOp.copy(retries = nextOp.retries + 1)
                    replaceQueue(listOf(retried) + current.drop(1))
                    break // Preserve FIFO order; retry on next reconnect/sync
                }
            }

            if (syncedCount > 0) {
                _state.update { it.copy(isLiveConnected = true) }
                if (queueSnapshot().isEmpty() && showSuccessToast) {
                    showToast(
                        if (_state.value.language == AppLanguage.BN)
                            "অফলাইনের $syncedCount টি তথ্য সফলভাবে সিঙ্ক হয়েছে!"
                        else "Synced $syncedCount offline changes!"
                    )
                }
            }
            _state.update { it.copy(isSyncing = false) }
        }
    }

    fun syncFromBackend(showToastOnFail: Boolean = true) {
        val url = _state.value.backendUrl
        val token = _state.value.authToken
        viewModelScope.launch {
            if (!networkMonitor.isOnline.value) {
                _state.update { it.copy(isSyncing = false, isOnline = false, isLiveConnected = false) }
                if (showToastOnFail) {
                    showToast(
                        if (_state.value.language == AppLanguage.BN)
                            "অফলাইন মোড — সব তথ্য ফোনে সংরক্ষিত আছে"
                        else "Offline mode — all data is saved locally"
                    )
                }
                return@launch
            }
            flushPendingSyncQueue(showSuccessToast = false)
            _state.update { it.copy(isSyncing = true) }
            val result = api.get(url, action = "bootstrap", token = token)
            if (result.success && result.rawJson.isNotBlank()) {
                val parsed = parseBootstrapData(result.rawJson)
                val queueEmpty = queueSnapshot().isEmpty()
                _state.update { s ->
                    s.copy(
                        isSyncing = false,
                        isLiveConnected = true,
                        lastSyncNote = result.message,
                        farms = if (queueEmpty) (parsed.farms ?: s.farms) else s.farms,
                        categories = if (queueEmpty) (parsed.categories ?: s.categories) else s.categories
                    )
                }
                if (showToastOnFail) {
                    showToast(
                        if (_state.value.language == AppLanguage.BN) "গুগল শিটের সাথে সিঙ্ক সম্পন্ন!"
                        else "Synced with Google Sheets backend!"
                    )
                }
            } else {
                // Retry lightweight ping endpoint in case Apps Script uses action=ping or default doGet
                val ping = api.get(url, action = "getCategories", token = token)
                val ok = ping.success
                _state.update {
                    it.copy(
                        isSyncing = false,
                        isLiveConnected = ok,
                        lastSyncNote = if (ok) "Connected" else ping.message
                    )
                }
                if (showToastOnFail) {
                    showToast(
                        if (ok) {
                            if (_state.value.language == AppLanguage.BN) "সার্ভারের সাথে সংযুক্ত!"
                            else "Connected to Apps Script backend!"
                        } else {
                            if (_state.value.language == AppLanguage.BN)
                                "ফোনের লোকাল মোডে চলছে (${ping.message})"
                            else "Running on local storage (${ping.message})"
                        },
                        isError = false
                    )
                }
            }
        }
    }

    private data class BootstrapPatch(
        val farms: List<Farm>? = null,
        val categories: List<AgroCategory>? = null
    )

    private fun parseBootstrapData(raw: String): BootstrapPatch {
        return runCatching {
            val obj = JSONObject(raw)
            val data = obj.optJSONObject("data") ?: obj
            val farmsArr = data.optJSONArray("farms")
            val parsedFarms = if (farmsArr != null && farmsArr.length() > 0) {
                (0 until farmsArr.length()).mapNotNull { i ->
                    val f = farmsArr.optJSONObject(i) ?: return@mapNotNull null
                    Farm(
                        id = f.optString("id", "f_remote_$i"),
                        ownerId = f.optString("ownerId", _state.value.currentUser.id),
                        name = f.optString("name", "Farm ${i + 1}"),
                        categoryId = f.optString("categoryId", "crop"),
                        division = f.optString("division", "Dhaka"),
                        district = f.optString("district", "Gazipur"),
                        upazila = f.optString("upazila", "Sreepur"),
                        areaLabel = f.optString("areaLabel", "1 Acre"),
                        establishedDate = f.optString("establishedDate", todayStr()),
                        notes = f.optString("notes", "")
                    )
                }
            } else null
            BootstrapPatch(farms = parsedFarms)
        }.getOrDefault(BootstrapPatch())
    }

    private fun pushAction(action: String, payload: JSONObject) {
        val url = _state.value.backendUrl
        val token = _state.value.authToken
        val payloadStr = payload.toString()
        viewModelScope.launch {
            val canSendNow = networkMonitor.isOnline.value && queueSnapshot().isEmpty()
            if (!canSendNow) {
                enqueueOp(
                    PendingSyncOp(
                        queueId = newId("q"),
                        kind = "action",
                        action = action,
                        payloadJson = payloadStr
                    )
                )
                return@launch
            }
            val res = api.post(url, action, payload, token)
            if (res.success) {
                _state.update { it.copy(isLiveConnected = true) }
            } else {
                enqueueOp(
                    PendingSyncOp(
                        queueId = newId("q"),
                        kind = "action",
                        action = action,
                        payloadJson = payloadStr
                    )
                )
            }
        }
    }

    private fun recordActivity(action: String, target: String) {
        val user = _state.value.currentUser
        val entry = ActivityLog(newId("al"), user.name, user.email, action, target, nowStamp())
        _state.update { it.copy(activityLogs = listOf(entry) + it.activityLogs) }
    }

    fun clearAuthFeedback() = _state.update { it.copy(authFeedback = AuthFeedback.Idle) }

    // AUTH
    fun login(email: String, password: String) {
        if (email.isBlank() || password.length < 4) {
            val msg = if (_state.value.language == AppLanguage.BN) "সঠিক ইমেইল ও পাসওয়ার্ড দিন"
                else "Enter a valid email and password (4+ chars)"
            _state.update { it.copy(authFeedback = AuthFeedback.Error(msg)) }
            showToast(msg, isError = true)
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSyncing = true) }
            val payload = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
            }
            val res = api.post(_state.value.backendUrl, "login", payload)
            val remoteToken = runCatching {
                JSONObject(res.rawJson).optString("token").takeIf { it.isNotBlank() }
            }.getOrNull()
            val matched = _state.value.users.find { it.email.equals(email.trim(), ignoreCase = true) }
            val user = matched ?: UserProfile(
                id = newId("u"),
                name = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                email = email.trim(),
                role = "farmer",
                division = "Dhaka",
                district = "Gazipur",
                upazila = "Sreepur",
                joinedDate = todayStr()
            )
            val finalToken = remoteToken ?: "local_${UUID.randomUUID().toString().take(12)}"
            store.token = finalToken
            store.saveUser(user)
            _state.update {
                it.copy(
                    isSyncing = false,
                    isAuthenticated = true,
                    authToken = finalToken,
                    currentUser = user,
                    isLiveConnected = res.success || it.isLiveConnected
                )
            }
            recordActivity("LOGIN", user.email)
            val msg = if (_state.value.language == AppLanguage.BN) "স্বাগতম, ${user.name}!"
                else "Welcome back, ${user.name}!"
            _state.update { it.copy(authFeedback = AuthFeedback.Success(msg)) }
            showToast(msg)
        }
    }

    fun register(name: String, email: String, phone: String, password: String, division: String, district: String) {
        if (name.isBlank() || email.isBlank() || password.length < 4) {
            val msg = if (_state.value.language == AppLanguage.BN) "সব প্রয়োজনীয় তথ্য পূরণ করুন"
                else "Please fill name, email, and password (4+ chars)"
            _state.update { it.copy(authFeedback = AuthFeedback.Error(msg)) }
            showToast(msg, isError = true)
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSyncing = true) }
            val user = UserProfile(
                id = newId("u"),
                name = name.trim(),
                email = email.trim(),
                phone = phone.trim(),
                role = "farmer",
                status = "active",
                division = division,
                district = district,
                joinedDate = todayStr()
            )
            val payload = JSONObject().apply {
                put("name", user.name)
                put("email", user.email)
                put("phone", user.phone)
                put("password", password)
                put("division", user.division)
                put("district", user.district)
            }
            val res = if (networkMonitor.isOnline.value) {
                api.post(_state.value.backendUrl, "register", payload)
            } else {
                BackendResult(success = false, message = "Offline")
            }
            val token = "local_${UUID.randomUUID().toString().take(12)}"
            store.token = token
            store.saveUser(user)
            _state.update {
                it.copy(
                    isSyncing = false,
                    isAuthenticated = true,
                    authToken = token,
                    currentUser = user,
                    users = listOf(user) + it.users,
                    isLiveConnected = res.success || it.isLiveConnected
                )
            }
            if (!res.success) {
                // Queue passwordless profile sync so we never store plaintext passwords on disk
                pushAction("updateProfile", JSONObject().apply {
                    put("id", user.id)
                    put("name", user.name)
                    put("email", user.email)
                    put("phone", user.phone)
                    put("division", user.division)
                    put("district", user.district)
                })
            }
            recordActivity("REGISTER", user.email)
            val msg = if (_state.value.language == AppLanguage.BN) "অ্যাকাউন্ট সফলভাবে তৈরি হয়েছে!"
                else "Account created successfully!"
            _state.update { it.copy(authFeedback = AuthFeedback.Success(msg)) }
            showToast(msg)
        }
    }

    fun resetPassword(email: String) {
        if (email.isBlank()) {
            val msg = if (_state.value.language == AppLanguage.BN) "আপনার ইমেইল লিখুন" else "Enter your email"
            _state.update { it.copy(authFeedback = AuthFeedback.Error(msg)) }
            showToast(msg, isError = true)
            return
        }
        pushAction("resetPassword", JSONObject().put("email", email.trim()))
        val msg = if (_state.value.language == AppLanguage.BN) "পাসওয়ার্ড রিসেট অনুরোধ পাঠানো হয়েছে"
            else "Password reset request sent for $email"
        _state.update { it.copy(authFeedback = AuthFeedback.Success(msg)) }
        showToast(msg)
    }

    fun updateProfile(name: String, phone: String, division: String, district: String, upazila: String, bio: String) {
        val updated = _state.value.currentUser.copy(
            name = name.trim().ifBlank { _state.value.currentUser.name },
            phone = phone.trim(),
            division = division,
            district = district,
            upazila = upazila,
            bio = bio.trim()
        )
        store.saveUser(updated)
        _state.update { s ->
            s.copy(
                currentUser = updated,
                users = s.users.map { if (it.id == updated.id) updated else it }
            )
        }
        val profileData = JSONObject().apply {
            put("id", updated.id)
            put("email", updated.email)
            put("name", updated.name)
            put("phone", updated.phone)
            put("role", updated.role)
            put("status", updated.status)
            put("division", updated.division)
            put("district", updated.district)
            put("upazila", updated.upazila)
            put("bio", updated.bio)
        }
        pushAction("updateProfile", profileData)
        sendGasMutation("update_record", "Users", updated.id, profileData)
        recordActivity("UPDATE_PROFILE", updated.name)
        showToast(
            if (_state.value.isOnline) {
                if (_state.value.language == AppLanguage.BN) "প্রোফাইল আপডেট ও সিঙ্ক হয়েছে" else "Profile updated & synced"
            } else {
                if (_state.value.language == AppLanguage.BN) "প্রোফাইল ফোনে সেভ হয়েছে (অনলাইনে সিঙ্ক হবে)" else "Profile saved offline (will sync online)"
            }
        )
    }

    fun changePassword(oldPass: String, newPass: String) {
        if (newPass.length < 4) {
            showToast(
                if (_state.value.language == AppLanguage.BN) "নতুন পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে"
                else "New password must be at least 4 characters",
                isError = true
            )
            return
        }
        if (!networkMonitor.isOnline.value) {
            showToast(
                if (_state.value.language == AppLanguage.BN) "পাসওয়ার্ড পরিবর্তন করতে ইন্টারনেট সংযোগ প্রয়োজন"
                else "Internet connection is required to change password",
                isError = true
            )
            return
        }
        val user = _state.value.currentUser
        val payload = JSONObject().apply {
            put("id", user.id)
            put("email", user.email)
            put("oldPassword", oldPass)
            put("newPassword", newPass)
        }
        viewModelScope.launch {
            _state.update { it.copy(isSyncing = true) }
            val res = api.post(_state.value.backendUrl, "changePassword", payload, _state.value.authToken)
            _state.update { it.copy(isSyncing = false, isLiveConnected = res.success || it.isLiveConnected) }
            recordActivity("CHANGE_PASSWORD", user.email)
            showToast(
                if (res.success) {
                    if (_state.value.language == AppLanguage.BN) "পাসওয়ার্ড সফলভাবে পরিবর্তন হয়েছে" else "Password updated successfully"
                } else {
                    if (_state.value.language == AppLanguage.BN) "পাসওয়ার্ড পরিবর্তনের অনুরোধ পাঠানো হয়েছে" else "Password update request submitted"
                }
            )
        }
    }

    fun logout() {
        store.clearAuth()
        _state.update { it.copy(isAuthenticated = false, authToken = null) }
    }

    private fun sanitizeNum(value: Double): Double =
        if (value.isNaN() || value.isInfinite()) 0.0 else value

    private fun sendGasMutation(action: String, sheet: String, id: String, data: JSONObject? = null) {
        val url = _state.value.backendUrl
        val token = _state.value.authToken.orEmpty()
        val dataJsonStr = data?.toString().orEmpty()
        viewModelScope.launch {
            val canSendNow = networkMonitor.isOnline.value && queueSnapshot().isEmpty()
            if (!canSendNow) {
                enqueueOp(
                    PendingSyncOp(
                        queueId = newId("q"),
                        kind = "mutation",
                        action = action,
                        sheet = sheet,
                        id = id,
                        payloadJson = dataJsonStr
                    )
                )
                return@launch
            }
            val envelope = JSONObject().apply {
                put("action", action)
                put("token", token)
                put("sheet", sheet)
                put("id", id)
                if (data != null) put("data", data)
            }
            val res = api.post(url, action, envelope, token)
            if (res.success) {
                _state.update { it.copy(isLiveConnected = true) }
                // Re-sync via dashboard GET after mutation only when queue is clear
                if (queueSnapshot().isEmpty()) {
                    val dash = api.get(url, action = "dashboard", token = token)
                    if (dash.success && dash.rawJson.isNotBlank() && queueSnapshot().isEmpty()) {
                        val parsed = parseBootstrapData(dash.rawJson)
                        _state.update { s ->
                            s.copy(
                                isLiveConnected = true,
                                farms = parsed.farms ?: s.farms,
                                categories = parsed.categories ?: s.categories
                            )
                        }
                    }
                }
            } else {
                enqueueOp(
                    PendingSyncOp(
                        queueId = newId("q"),
                        kind = "mutation",
                        action = action,
                        sheet = sheet,
                        id = id,
                        payloadJson = dataJsonStr
                    )
                )
            }
        }
    }

    private fun recordUpdatedToast() = showToast(
        if (_state.value.isOnline) {
            if (_state.value.language == AppLanguage.BN) "তথ্য হালনাগাদ ও সিঙ্ক হয়েছে" else "Record updated & synced"
        } else {
            if (_state.value.language == AppLanguage.BN) "ফোনে সেভ হয়েছে (অনলাইনে সিঙ্ক হবে)" else "Saved offline (will sync online)"
        }
    )

    private fun recordDeletedToast() = showToast(
        if (_state.value.isOnline) {
            if (_state.value.language == AppLanguage.BN) "তথ্য মুছে ফেলা ও সিঙ্ক হয়েছে" else "Record deleted & synced"
        } else {
            if (_state.value.language == AppLanguage.BN) "ফোন থেকে মুছে ফেলা হয়েছে (অনলাইনে সিঙ্ক হবে)" else "Deleted offline (will sync online)"
        }
    )

    // MULTI-FARM CRUD
    fun selectFarm(farmId: String) = _state.update { it.copy(selectedFarmId = farmId) }

    fun addFarm(name: String, categoryId: String, division: String, district: String, upazila: String, areaLabel: String, notes: String) {
        if (name.isBlank()) return
        val farm = Farm(
            id = newId("f"),
            ownerId = _state.value.currentUser.id,
            name = name.trim(),
            categoryId = categoryId,
            division = division,
            district = district,
            upazila = upazila,
            areaLabel = areaLabel.ifBlank { "1 Acre" },
            establishedDate = todayStr(),
            notes = notes.trim()
        )
        _state.update { it.copy(farms = listOf(farm) + it.farms, selectedFarmId = farm.id) }
        sendGasMutation("update_record", "Farms", farm.id, JSONObject().apply {
            put("id", farm.id); put("name", farm.name); put("categoryId", farm.categoryId)
            put("division", farm.division); put("district", farm.district); put("upazila", farm.upazila)
            put("areaLabel", farm.areaLabel); put("notes", farm.notes)
        })
        recordActivity("CREATE_FARM", farm.name)
        showToast(if (_state.value.language == AppLanguage.BN) "নতুন খামার তৈরি হয়েছে!" else "Farm created!")
    }

    fun updateFarm(id: String, name: String, categoryId: String, division: String, district: String, upazila: String, areaLabel: String, notes: String) {
        if (name.isBlank()) return
        val existing = _state.value.farms.find { it.id == id } ?: return
        val updated = existing.copy(
            name = name.trim(), categoryId = categoryId, division = division,
            district = district, upazila = upazila, areaLabel = areaLabel.ifBlank { existing.areaLabel },
            notes = notes.trim()
        )
        _state.update { s -> s.copy(farms = s.farms.map { if (it.id == id) updated else it }) }
        sendGasMutation("update_record", "Farms", id, JSONObject().apply {
            put("id", id); put("name", updated.name); put("categoryId", updated.categoryId)
            put("division", updated.division); put("district", updated.district); put("upazila", updated.upazila)
            put("areaLabel", updated.areaLabel); put("notes", updated.notes)
        })
        recordActivity("UPDATE_FARM", updated.name)
        recordUpdatedToast()
    }

    fun deleteFarm(id: String) {
        val target = _state.value.farms.find { it.id == id } ?: return
        _state.update { s ->
            val remaining = s.farms.filterNot { it.id == id }
            s.copy(
                farms = remaining,
                selectedFarmId = if (s.selectedFarmId == id) remaining.firstOrNull()?.id.orEmpty() else s.selectedFarmId,
                inventory = s.inventory.filterNot { it.farmId == id },
                feeds = s.feeds.filterNot { it.farmId == id },
                healthRecords = s.healthRecords.filterNot { it.farmId == id },
                productionLogs = s.productionLogs.filterNot { it.farmId == id },
                ledgerEntries = s.ledgerEntries.filterNot { it.farmId == id },
                routines = s.routines.filterNot { it.farmId == id },
                logbookEntries = s.logbookEntries.filterNot { it.farmId == id },
                employees = s.employees.filterNot { it.farmId == id },
                tasks = s.tasks.filterNot { it.farmId == id }
            )
        }
        sendGasMutation("delete_record", "Farms", id)
        recordActivity("DELETE_FARM", target.name)
        recordDeletedToast()
    }

    // INVENTORY (Livestock_Inventory)
    fun addInventory(name: String, type: String, qty: Double, unit: String, batchTag: String) {
        val farmId = _state.value.activeFarm?.id ?: return
        val q = sanitizeNum(qty)
        val item = InventoryItem(newId("i"), farmId, name.trim(), type, q, unit.trim(), batchTag.ifBlank { "BATCH-1" }, "Healthy", todayStr())
        _state.update { it.copy(inventory = listOf(item) + it.inventory) }
        sendGasMutation("update_record", "Livestock_Inventory", item.id, JSONObject().apply {
            put("farmId", farmId); put("name", item.name); put("type", item.type)
            put("quantity", q); put("unit", item.unit); put("batchTag", item.batchTag); put("status", item.status)
        })
        recordActivity("ADD_INVENTORY", "${item.name} ($q ${item.unit})")
        showToast(if (_state.value.language == AppLanguage.BN) "মজুদ সংরক্ষিত" else "Inventory saved")
    }

    fun updateInventory(id: String, name: String, type: String, qty: Double, unit: String, batchTag: String, status: String) {
        val q = sanitizeNum(qty)
        _state.update { s ->
            s.copy(inventory = s.inventory.map {
                if (it.id == id) it.copy(name = name.trim(), type = type, quantity = q, unit = unit.trim(), batchTag = batchTag.trim(), status = status, updatedDate = todayStr()) else it
            })
        }
        sendGasMutation("update_record", "Livestock_Inventory", id, JSONObject().apply {
            put("name", name.trim()); put("type", type); put("quantity", q); put("unit", unit.trim()); put("batchTag", batchTag.trim()); put("status", status)
        })
        recordActivity("UPDATE_INVENTORY", name)
        recordUpdatedToast()
    }

    fun deleteInventory(id: String) {
        _state.update { it.copy(inventory = it.inventory.filterNot { x -> x.id == id }) }
        sendGasMutation("delete_record", "Livestock_Inventory", id)
        recordActivity("DELETE_INVENTORY", id)
        recordDeletedToast()
    }

    // FEED (Feed_Logs)
    fun addFeed(
        feedName: String,
        qtyKg: Double,
        unitCost: Double,
        batchTag: String,
        notes: String,
        autoPostToLedger: Boolean = true
    ) {
        val farmId = _state.value.activeFarm?.id ?: return
        val q = sanitizeNum(qtyKg)
        val uc = sanitizeNum(unitCost)
        val total = q * uc
        val rec = FeedRecord(newId("fd"), farmId, feedName.trim(), q, uc, total, batchTag.trim(), todayStr(), notes.trim())
        _state.update { it.copy(feeds = listOf(rec) + it.feeds) }
        sendGasMutation("update_record", "Feed_Logs", rec.id, JSONObject().apply {
            put("farmId", farmId); put("feedName", rec.feedName); put("quantity", q); put("unitCost", uc); put("cost", total); put("batchTag", rec.batchTag); put("notes", rec.notes)
        })
        if (autoPostToLedger && total > 0.0) {
            val isBn = _state.value.language == AppLanguage.BN
            addLedger(
                entryType = "Expense",
                category = if (isBn) "খাদ্য" else "Feed",
                amount = total,
                counterparty = rec.batchTag.ifBlank { "Feed Supplier" },
                notes = "${rec.feedName} (${q}kg × ৳${uc.toInt()}) ${rec.notes}".trim(),
                showFeedback = false
            )
        }
        recordActivity("LOG_FEED", "${rec.feedName} (${q}kg)")
        showToast(
            if (_state.value.language == AppLanguage.BN) {
                if (autoPostToLedger && total > 0.0) "খাদ্য লগ ও খরচের হিসাব সংরক্ষিত!"
                else "খাদ্য লগ সংরক্ষিত"
            } else {
                if (autoPostToLedger && total > 0.0) "Feed logged & expense posted to P&L!"
                else "Feed record saved"
            }
        )
    }

    fun updateFeed(id: String, feedName: String, qtyKg: Double, unitCost: Double, batchTag: String, notes: String) {
        val q = sanitizeNum(qtyKg)
        val uc = sanitizeNum(unitCost)
        val total = q * uc
        _state.update { s ->
            s.copy(feeds = s.feeds.map {
                if (it.id == id) it.copy(feedName = feedName.trim(), quantityKg = q, unitCost = uc, totalCost = total, batchTag = batchTag.trim(), notes = notes.trim()) else it
            })
        }
        sendGasMutation("update_record", "Feed_Logs", id, JSONObject().apply {
            put("feedName", feedName.trim()); put("quantity", q); put("unitCost", uc); put("cost", total); put("batchTag", batchTag.trim()); put("notes", notes.trim())
        })
        recordActivity("UPDATE_FEED", "$feedName (৳${total.toInt()})")
        recordUpdatedToast()
    }

    fun deleteFeed(id: String) {
        _state.update { it.copy(feeds = it.feeds.filterNot { x -> x.id == id }) }
        sendGasMutation("delete_record", "Feed_Logs", id)
        recordActivity("DELETE_FEED", id)
        recordDeletedToast()
    }

    // HEALTH / VACCINE (Health_Vaccines)
    fun addHealth(
        targetBatch: String,
        treatment: String,
        type: String,
        nextDueDate: String,
        cost: Double,
        vet: String,
        autoPostToLedger: Boolean = true
    ) {
        val farmId = _state.value.activeFarm?.id ?: return
        val c = sanitizeNum(cost)
        val rec = HealthVaccineRecord(newId("h"), farmId, targetBatch.trim(), treatment.trim(), type, todayStr(), nextDueDate.trim(), c, vet.trim(), "Scheduled")
        _state.update { it.copy(healthRecords = listOf(rec) + it.healthRecords) }
        sendGasMutation("update_record", "Health_Vaccines", rec.id, JSONObject().apply {
            put("farmId", farmId); put("targetBatch", rec.targetBatch); put("treatmentName", rec.treatmentName); put("type", type); put("nextDueDate", rec.nextDueDate); put("cost", c); put("vetName", rec.vetName); put("status", rec.status)
        })
        val isBn = _state.value.language == AppLanguage.BN
        FarmReminderScheduler.scheduleVaccineAlert(
            context = getApplication(),
            recordId = rec.id,
            treatmentName = rec.treatmentName,
            targetBatch = rec.targetBatch,
            dueDate = rec.nextDueDate,
            isBn = isBn
        )
        if (autoPostToLedger && c > 0.0) {
            addLedger(
                entryType = "Expense",
                category = if (isBn) "টিকা ও ওষুধ" else "Medicine",
                amount = c,
                counterparty = rec.vetName.ifBlank { "Vet / Pharmacy" },
                notes = "${rec.type}: ${rec.treatmentName} (${rec.targetBatch})",
                showFeedback = false
            )
        }
        recordActivity("ADD_HEALTH", "$treatment ($targetBatch)")
        showToast(
            if (isBn) {
                if (autoPostToLedger && c > 0.0) "টিকা সংরক্ষিত, অ্যালার্ট ও খরচের হিসাব যুক্ত!"
                else "টিকা/স্বাস্থ্য রেকর্ড ও অ্যালার্ট সংরক্ষিত"
            } else {
                if (autoPostToLedger && c > 0.0) "Health saved, alert set & expense posted!"
                else "Health record & alert saved"
            }
        )
    }

    fun updateHealth(id: String, targetBatch: String, treatment: String, type: String, nextDueDate: String, cost: Double, vet: String, status: String) {
        val c = sanitizeNum(cost)
        _state.update { s ->
            s.copy(healthRecords = s.healthRecords.map {
                if (it.id == id) it.copy(targetBatch = targetBatch.trim(), treatmentName = treatment.trim(), type = type, nextDueDate = nextDueDate.trim(), cost = c, vetName = vet.trim(), status = status) else it
            })
        }
        sendGasMutation("update_record", "Health_Vaccines", id, JSONObject().apply {
            put("targetBatch", targetBatch.trim()); put("treatmentName", treatment.trim()); put("type", type); put("nextDueDate", nextDueDate.trim()); put("cost", c); put("vetName", vet.trim()); put("status", status)
        })
        if (status == "Completed") {
            FarmReminderScheduler.cancelReminder(getApplication(), "vac_$id")
        } else {
            FarmReminderScheduler.scheduleVaccineAlert(
                context = getApplication(),
                recordId = id,
                treatmentName = treatment.trim(),
                targetBatch = targetBatch.trim(),
                dueDate = nextDueDate.trim(),
                isBn = _state.value.language == AppLanguage.BN
            )
        }
        recordActivity("UPDATE_HEALTH", treatment)
        recordUpdatedToast()
    }

    fun deleteHealth(id: String) {
        _state.update { it.copy(healthRecords = it.healthRecords.filterNot { x -> x.id == id }) }
        FarmReminderScheduler.cancelReminder(getApplication(), "vac_$id")
        sendGasMutation("delete_record", "Health_Vaccines", id)
        recordActivity("DELETE_HEALTH", id)
        recordDeletedToast()
    }

    fun markHealthCompleted(id: String) {
        _state.update { s -> s.copy(healthRecords = s.healthRecords.map { if (it.id == id) it.copy(status = "Completed") else it }) }
        FarmReminderScheduler.cancelReminder(getApplication(), "vac_$id")
        sendGasMutation("update_record", "Health_Vaccines", id, JSONObject().put("status", "Completed"))
    }

    // PRODUCTION (Production_Logs)
    fun addProduction(itemType: String, qty: Double, unit: String, unitPrice: Double, notes: String) {
        val farmId = _state.value.activeFarm?.id ?: return
        val q = sanitizeNum(qty)
        val up = sanitizeNum(unitPrice)
        val total = q * up
        val rec = ProductionLog(newId("p"), farmId, itemType, q, unit.trim(), up, total, todayStr(), notes.trim())
        _state.update { it.copy(productionLogs = listOf(rec) + it.productionLogs) }
        sendGasMutation("update_record", "Production_Logs", rec.id, JSONObject().apply {
            put("farmId", farmId); put("itemType", itemType); put("quantity", q); put("unit", rec.unit); put("unitPrice", up); put("amount", total); put("notes", rec.notes)
        })
        recordActivity("LOG_PRODUCTION", "$itemType ($q $unit)")
        showToast(if (_state.value.language == AppLanguage.BN) "উৎপাদন সংরক্ষিত" else "Production logged")
    }

    fun updateProduction(id: String, itemType: String, qty: Double, unit: String, unitPrice: Double, notes: String) {
        val q = sanitizeNum(qty)
        val up = sanitizeNum(unitPrice)
        val total = q * up
        _state.update { s ->
            s.copy(productionLogs = s.productionLogs.map {
                if (it.id == id) it.copy(itemType = itemType, quantity = q, unit = unit.trim(), unitPrice = up, totalValue = total, notes = notes.trim()) else it
            })
        }
        sendGasMutation("update_record", "Production_Logs", id, JSONObject().apply {
            put("itemType", itemType); put("quantity", q); put("unit", unit.trim()); put("unitPrice", up); put("amount", total); put("notes", notes.trim())
        })
        recordActivity("UPDATE_PRODUCTION", "$itemType ($q $unit)")
        recordUpdatedToast()
    }

    fun deleteProduction(id: String) {
        _state.update { it.copy(productionLogs = it.productionLogs.filterNot { x -> x.id == id }) }
        sendGasMutation("delete_record", "Production_Logs", id)
        recordActivity("DELETE_PRODUCTION", id)
        recordDeletedToast()
    }

    // LEDGER (Transactions)
    fun addLedger(
        entryType: String,
        category: String,
        amount: Double,
        counterparty: String,
        notes: String,
        dueAmount: Double = 0.0,
        date: String = todayStr(),
        showFeedback: Boolean = true
    ) {
        val farmId = _state.value.activeFarm?.id ?: return
        val amt = sanitizeNum(amount)
        val due = sanitizeNum(dueAmount)
        val entryDate = date.trim().ifBlank { todayStr() }
        val settled = (entryType == "Income" || entryType == "Expense") && due <= 0.0
        val rec = LedgerEntry(newId("l"), farmId, entryType, category.trim(), amt, counterparty.trim(), entryDate, notes.trim(), settled, due)
        _state.update { it.copy(ledgerEntries = listOf(rec) + it.ledgerEntries) }
        sendGasMutation("update_record", "Transactions", rec.id, JSONObject().apply {
            put("farmId", farmId); put("entryType", entryType); put("category", rec.category)
            put("amount", amt); put("due_amount", due); put("counterparty", rec.counterparty)
            put("date", entryDate); put("notes", rec.notes); put("settled", settled)
        })
        recordActivity("ADD_LEDGER", "$entryType ৳${amt.toInt()}")
        if (showFeedback) {
            showToast(
                if (_state.value.isOnline) {
                    if (_state.value.language == AppLanguage.BN) "হিসাব সংরক্ষিত ও সিঙ্ক হয়েছে" else "Transaction saved & synced"
                } else {
                    if (_state.value.language == AppLanguage.BN) "ফোনে সেভ হয়েছে (অনলাইনে সিঙ্ক হবে)" else "Saved offline (will sync online)"
                }
            )
        }
    }

    fun updateLedger(id: String, entryType: String, category: String, amount: Double, counterparty: String, notes: String, dueAmount: Double, settled: Boolean) {
        val amt = sanitizeNum(amount)
        val due = sanitizeNum(dueAmount)
        _state.update { s ->
            s.copy(ledgerEntries = s.ledgerEntries.map {
                if (it.id == id) it.copy(entryType = entryType, category = category.trim(), amount = amt, counterparty = counterparty.trim(), notes = notes.trim(), dueAmount = due, settled = settled) else it
            })
        }
        sendGasMutation("update_record", "Transactions", id, JSONObject().apply {
            put("entryType", entryType); put("category", category.trim()); put("amount", amt); put("due_amount", due); put("counterparty", counterparty.trim()); put("notes", notes.trim()); put("settled", settled)
        })
        recordActivity("UPDATE_LEDGER", "$entryType ৳${amt.toInt()}")
        recordUpdatedToast()
    }

    fun deleteLedger(id: String) {
        _state.update { it.copy(ledgerEntries = it.ledgerEntries.filterNot { x -> x.id == id }) }
        sendGasMutation("delete_record", "Transactions", id)
        recordActivity("DELETE_LEDGER", id)
        recordDeletedToast()
    }

    fun settleLedger(id: String) {
        val target = _state.value.ledgerEntries.find { it.id == id } ?: return
        val nextType = if (target.entryType == "Credit") "Income" else if (target.entryType == "Due") "Expense" else target.entryType
        _state.update { s ->
            s.copy(ledgerEntries = s.ledgerEntries.map {
                if (it.id == id) it.copy(settled = true, dueAmount = 0.0, entryType = nextType) else it
            })
        }
        sendGasMutation("update_record", "Transactions", id, JSONObject().apply {
            put("entryType", nextType); put("settled", true); put("due_amount", 0.0)
        })
        showToast(if (_state.value.language == AppLanguage.BN) "বাকি পরিশোধিত চিহ্নিত" else "Marked as settled")
    }

    // ROUTINES (Routines_Reminders)
    fun addRoutine(title: String, schedule: String, timeLabel: String, category: String) {
        val farmId = _state.value.activeFarm?.id ?: return
        val r = RoutineReminder(newId("r"), farmId, title.trim(), schedule.trim(), timeLabel.trim(), category.trim(), false)
        _state.update { it.copy(routines = listOf(r) + it.routines) }
        sendGasMutation("update_record", "Routines_Reminders", r.id, JSONObject().apply {
            put("farmId", farmId); put("title", r.title); put("schedule", r.schedule); put("timeLabel", r.timeLabel); put("category", r.category); put("completed", false)
        })
        FarmReminderScheduler.scheduleDailyRoutine(
            context = getApplication(),
            routineId = r.id,
            title = r.title,
            timeLabel = r.timeLabel,
            category = r.category,
            isBn = _state.value.language == AppLanguage.BN
        )
        showToast(if (_state.value.language == AppLanguage.BN) "রুটিন ও দৈনিক অ্যালার্ট সেট হয়েছে" else "Routine & daily alert scheduled")
    }

    fun updateRoutine(id: String, title: String, schedule: String, timeLabel: String, category: String) {
        _state.update { s ->
            s.copy(routines = s.routines.map {
                if (it.id == id) it.copy(title = title.trim(), schedule = schedule.trim(), timeLabel = timeLabel.trim(), category = category.trim()) else it
            })
        }
        sendGasMutation("update_record", "Routines_Reminders", id, JSONObject().apply {
            put("title", title.trim()); put("schedule", schedule.trim()); put("timeLabel", timeLabel.trim()); put("category", category.trim())
        })
        FarmReminderScheduler.scheduleDailyRoutine(
            context = getApplication(),
            routineId = id,
            title = title.trim(),
            timeLabel = timeLabel.trim(),
            category = category.trim(),
            isBn = _state.value.language == AppLanguage.BN
        )
        recordUpdatedToast()
    }

    fun deleteRoutine(id: String) {
        _state.update { it.copy(routines = it.routines.filterNot { x -> x.id == id }) }
        FarmReminderScheduler.cancelReminder(getApplication(), "rtn_$id")
        sendGasMutation("delete_record", "Routines_Reminders", id)
        recordDeletedToast()
    }

    fun toggleRoutine(id: String) {
        var nextDone = false
        var targetRoutine: RoutineReminder? = null
        _state.update { s ->
            s.copy(routines = s.routines.map {
                if (it.id == id) {
                    nextDone = !it.completed
                    val updated = it.copy(completed = nextDone)
                    targetRoutine = updated
                    updated
                } else it
            })
        }
        targetRoutine?.let { r ->
            if (nextDone) {
                FarmReminderScheduler.cancelReminder(getApplication(), "rtn_${r.id}")
            } else {
                FarmReminderScheduler.scheduleDailyRoutine(
                    context = getApplication(),
                    routineId = r.id,
                    title = r.title,
                    timeLabel = r.timeLabel,
                    category = r.category,
                    isBn = _state.value.language == AppLanguage.BN
                )
            }
        }
        sendGasMutation("update_record", "Routines_Reminders", id, JSONObject().put("completed", nextDone))
    }

    // LOGBOOK (Farm_Logbook)
    fun addLogbook(title: String, weather: String, details: String) {
        val farmId = _state.value.activeFarm?.id ?: return
        val log = LogbookEntry(newId("lg"), farmId, todayStr(), weather.ifBlank { "Sunny • 24°C" }, title.trim(), details.trim(), _state.value.currentUser.name)
        _state.update { it.copy(logbookEntries = listOf(log) + it.logbookEntries) }
        sendGasMutation("update_record", "Farm_Logbook", log.id, JSONObject().apply {
            put("farmId", farmId); put("date", log.date); put("weather", log.weather); put("title", log.title); put("details", log.details); put("author", log.author)
        })
        showToast(if (_state.value.language == AppLanguage.BN) "লগবুক সংরক্ষিত" else "Logbook entry saved")
    }

    fun updateLogbook(id: String, title: String, weather: String, details: String) {
        _state.update { s ->
            s.copy(logbookEntries = s.logbookEntries.map {
                if (it.id == id) it.copy(title = title.trim(), weather = weather.trim(), details = details.trim()) else it
            })
        }
        sendGasMutation("update_record", "Farm_Logbook", id, JSONObject().apply {
            put("title", title.trim()); put("weather", weather.trim()); put("details", details.trim())
        })
        recordUpdatedToast()
    }

    fun deleteLogbook(id: String) {
        _state.update { it.copy(logbookEntries = it.logbookEntries.filterNot { x -> x.id == id }) }
        sendGasMutation("delete_record", "Farm_Logbook", id)
        recordDeletedToast()
    }

    // EMPLOYEES & TASKS (Employees / Farm_Tasks)
    fun addEmployee(name: String, role: String, phone: String, salary: Double) {
        val farmId = _state.value.activeFarm?.id ?: return
        val sal = sanitizeNum(salary)
        val emp = Employee(newId("e"), farmId, name.trim(), role.trim(), phone.trim(), sal, "Active")
        _state.update { it.copy(employees = listOf(emp) + it.employees) }
        sendGasMutation("update_record", "Employees", emp.id, JSONObject().apply {
            put("farmId", farmId); put("name", emp.name); put("role", emp.role); put("phone", emp.phone); put("salary", sal); put("status", emp.status)
        })
        showToast(if (_state.value.language == AppLanguage.BN) "কর্মী যোগ হয়েছে" else "Employee added")
    }

    fun updateEmployee(id: String, name: String, role: String, phone: String, salary: Double, status: String) {
        val sal = sanitizeNum(salary)
        _state.update { s ->
            s.copy(employees = s.employees.map {
                if (it.id == id) it.copy(name = name.trim(), role = role.trim(), phone = phone.trim(), monthlySalary = sal, status = status) else it
            })
        }
        sendGasMutation("update_record", "Employees", id, JSONObject().apply {
            put("name", name.trim()); put("role", role.trim()); put("phone", phone.trim()); put("salary", sal); put("status", status)
        })
        recordUpdatedToast()
    }

    fun deleteEmployee(id: String) {
        _state.update { it.copy(employees = it.employees.filterNot { x -> x.id == id }) }
        sendGasMutation("delete_record", "Employees", id)
        recordDeletedToast()
    }

    fun addTask(title: String, assignee: String, dueDate: String, priority: String) {
        val farmId = _state.value.activeFarm?.id ?: return
        val task = FarmTask(newId("t"), farmId, title.trim(), assignee.trim(), dueDate.ifBlank { todayStr() }, priority, "Pending")
        _state.update { it.copy(tasks = listOf(task) + it.tasks) }
        sendGasMutation("update_record", "Farm_Tasks", task.id, JSONObject().apply {
            put("farmId", farmId); put("title", task.title); put("assignee", task.assigneeName); put("dueDate", task.dueDate); put("priority", task.priority); put("status", task.status)
        })
        showToast(if (_state.value.language == AppLanguage.BN) "কাজ নির্ধারিত হয়েছে" else "Task assigned")
    }

    fun updateTask(id: String, title: String, assignee: String, dueDate: String, priority: String, status: String) {
        _state.update { s ->
            s.copy(tasks = s.tasks.map {
                if (it.id == id) it.copy(title = title.trim(), assigneeName = assignee.trim(), dueDate = dueDate.trim(), priority = priority, status = status) else it
            })
        }
        sendGasMutation("update_record", "Farm_Tasks", id, JSONObject().apply {
            put("title", title.trim()); put("assignee", assignee.trim()); put("dueDate", dueDate.trim()); put("priority", priority); put("status", status)
        })
        recordUpdatedToast()
    }

    fun deleteTask(id: String) {
        _state.update { it.copy(tasks = it.tasks.filterNot { x -> x.id == id }) }
        sendGasMutation("delete_record", "Farm_Tasks", id)
        recordDeletedToast()
    }

    fun cycleTaskStatus(id: String) {
        var nextStatus = "Pending"
        _state.update { s ->
            s.copy(tasks = s.tasks.map { t ->
                if (t.id == id) {
                    nextStatus = when (t.status) { "Pending" -> "In Progress"; "In Progress" -> "Done"; else -> "Pending" }
                    t.copy(status = nextStatus)
                } else t
            })
        }
        sendGasMutation("update_record", "Farm_Tasks", id, JSONObject().put("status", nextStatus))
    }

    // ADMIN ACTIONS (admin_upsert / admin_delete)
    fun toggleUserStatus(userId: String) {
        var next = "active"
        _state.update { s ->
            s.copy(users = s.users.map {
                if (it.id == userId) { next = if (it.status == "active") "suspended" else "active"; it.copy(status = next) } else it
            })
        }
        sendGasMutation("admin_upsert", "Users", userId, JSONObject().put("status", next))
        recordActivity("TOGGLE_USER_STATUS", userId)
    }

    fun toggleUserRole(userId: String) {
        var nextRole = "farmer"
        _state.update { s ->
            s.copy(users = s.users.map {
                if (it.id == userId) { nextRole = if (it.isAdmin) "farmer" else "admin"; it.copy(role = nextRole) } else it
            })
        }
        sendGasMutation("admin_upsert", "Users", userId, JSONObject().put("role", nextRole))
        recordActivity("TOGGLE_USER_ROLE", userId)
    }

    fun updateUser(id: String, name: String, phone: String, role: String, status: String) {
        _state.update { s ->
            s.copy(users = s.users.map {
                if (it.id == id) it.copy(name = name.trim(), phone = phone.trim(), role = role, status = status) else it
            })
        }
        sendGasMutation("admin_upsert", "Users", id, JSONObject().apply {
            put("name", name.trim()); put("phone", phone.trim()); put("role", role); put("status", status)
        })
        recordUpdatedToast()
    }

    fun deleteUser(id: String) {
        _state.update { it.copy(users = it.users.filterNot { u -> u.id == id }) }
        sendGasMutation("admin_delete", "Users", id)
        recordActivity("DELETE_USER", id)
        recordDeletedToast()
    }

    fun addCategory(nameEn: String, nameBn: String, descEn: String, subCsv: String, slug: String = "", iconKey: String = "crop", isActive: Boolean = true) {
        if (nameEn.isBlank()) return
        val finalSlug = slug.trim().ifBlank { nameEn.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_') }
        val subs = subCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
            .mapIndexed { idx, s -> SubCategoryItem("sub_${finalSlug}_$idx", s, s, s.lowercase().replace(Regex("[^a-z0-9]+"), "_")) }
        val cat = AgroCategory(
            id = finalSlug,
            nameEn = nameEn.trim(),
            nameBn = nameBn.trim().ifBlank { nameEn.trim() },
            descEn = descEn.trim().ifBlank { "Custom agro sector" },
            descBn = descEn.trim().ifBlank { "কাস্টম কৃষি খাত" },
            guideEn = "Follow standard biosecurity and daily recordkeeping.",
            guideBn = "নিয়মিত হিসাবরক্ষণ ও জৈব-নিরাপত্তা অনুসরণ করুন।",
            seasonTipEn = "Adapt schedule based on local rainfall and market prices.",
            seasonTipBn = "স্থানীয় আবহাওয়া ও বাজারদর অনুযায়ী পরিকল্পনা করুন।",
            avgRoiLabel = "20–35%",
            iconKey = iconKey.ifBlank { "crop" },
            accentHex = 0xFF15803D,
            subCategories = subs,
            slug = finalSlug,
            isActive = isActive
        )
        _state.update { it.copy(categories = it.categories + cat) }
        sendGasMutation("admin_upsert", "Categories", cat.id, JSONObject().apply {
            put("id", cat.id); put("name_en", cat.nameEn); put("name_bn", cat.nameBn)
            put("slug", cat.slug); put("icon", cat.iconKey); put("description", cat.descEn); put("is_active", cat.isActive)
        })
        recordActivity("ADD_CATEGORY", cat.nameEn)
        recordUpdatedToast()
    }

    fun updateCategory(id: String, nameEn: String, nameBn: String, slug: String, iconKey: String, descEn: String, descBn: String, isActive: Boolean) {
        val cleanSlug = slug.trim().ifBlank { id }
        _state.update { s ->
            s.copy(categories = s.categories.map {
                if (it.id == id) it.copy(
                    nameEn = nameEn.trim().ifBlank { it.nameEn },
                    nameBn = nameBn.trim().ifBlank { it.nameBn },
                    slug = cleanSlug,
                    iconKey = iconKey.trim().ifBlank { it.iconKey },
                    descEn = descEn.trim(),
                    descBn = descBn.trim().ifBlank { descEn.trim() },
                    isActive = isActive
                ) else it
            })
        }
        sendGasMutation("admin_upsert", "Categories", id, JSONObject().apply {
            put("id", id); put("name_en", nameEn.trim()); put("name_bn", nameBn.trim())
            put("slug", cleanSlug); put("icon", iconKey.trim()); put("description", descEn.trim()); put("is_active", isActive)
        })
        recordActivity("UPDATE_CATEGORY", nameEn)
        recordUpdatedToast()
    }

    fun deleteCategory(id: String) {
        _state.update { it.copy(categories = it.categories.filterNot { c -> c.id == id }) }
        sendGasMutation("admin_delete", "Categories", id)
        recordActivity("DELETE_CATEGORY", id)
        recordDeletedToast()
    }

    fun addSubCategory(categoryId: String, nameEn: String, nameBn: String, slug: String, iconKey: String, description: String, isActive: Boolean) {
        if (nameEn.isBlank()) return
        val subSlug = slug.trim().ifBlank { nameEn.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_') }
        val sub = SubCategoryItem(newId("sub"), nameEn.trim(), nameBn.trim().ifBlank { nameEn.trim() }, subSlug, iconKey.ifBlank { "crop" }, description.trim(), description.trim(), isActive)
        _state.update { s ->
            s.copy(categories = s.categories.map { if (it.id == categoryId) it.copy(subCategories = it.subCategories + sub) else it })
        }
        sendGasMutation("admin_upsert", "Subcategories", sub.id, JSONObject().apply {
            put("category_id", categoryId); put("name_en", sub.nameEn); put("name_bn", sub.nameBn)
            put("slug", sub.slug); put("icon", sub.iconKey); put("description", description.trim()); put("is_active", isActive)
        })
        recordUpdatedToast()
    }

    fun updateSubCategory(categoryId: String, subId: String, nameEn: String, nameBn: String, slug: String, iconKey: String, description: String, isActive: Boolean) {
        _state.update { s ->
            s.copy(categories = s.categories.map { c ->
                if (c.id == categoryId) {
                    c.copy(subCategories = c.subCategories.map { sc ->
                        if (sc.id == subId) sc.copy(
                            nameEn = nameEn.trim(), nameBn = nameBn.trim().ifBlank { nameEn.trim() },
                            slug = slug.trim().ifBlank { sc.slug }, iconKey = iconKey.trim().ifBlank { sc.iconKey },
                            descEn = description.trim(), descBn = description.trim(), isActive = isActive
                        ) else sc
                    })
                } else c
            })
        }
        sendGasMutation("admin_upsert", "Subcategories", subId, JSONObject().apply {
            put("category_id", categoryId); put("name_en", nameEn.trim()); put("name_bn", nameBn.trim())
            put("slug", slug.trim()); put("icon", iconKey.trim()); put("description", description.trim()); put("is_active", isActive)
        })
        recordUpdatedToast()
    }

    fun deleteSubCategory(categoryId: String, subId: String) {
        _state.update { s ->
            s.copy(categories = s.categories.map { c ->
                if (c.id == categoryId) c.copy(subCategories = c.subCategories.filterNot { it.id == subId }) else c
            })
        }
        sendGasMutation("admin_delete", "Subcategories", subId)
        recordDeletedToast()
    }

    fun addCmsPost(titleEn: String, titleBn: String, bodyEn: String, categoryId: String) {
        if (titleEn.isBlank()) return
        val post = CmsPost(newId("cms"), titleEn.trim(), titleBn.ifBlank { titleEn.trim() }, bodyEn.trim(), bodyEn.trim(), categoryId, true, todayStr())
        _state.update { it.copy(cmsPosts = listOf(post) + it.cmsPosts) }
        sendGasMutation("admin_upsert", "CMS_Content", post.id, JSONObject().apply {
            put("title_en", post.titleEn); put("title_bn", post.titleBn); put("body_en", post.bodyEn); put("category_id", post.categoryId); put("published", true)
        })
        recordActivity("CMS_PUBLISH", titleEn)
        recordUpdatedToast()
    }

    fun updateCmsPost(id: String, titleEn: String, titleBn: String, bodyEn: String, categoryId: String, published: Boolean) {
        _state.update { s ->
            s.copy(cmsPosts = s.cmsPosts.map {
                if (it.id == id) it.copy(titleEn = titleEn.trim(), titleBn = titleBn.trim().ifBlank { titleEn.trim() }, bodyEn = bodyEn.trim(), bodyBn = bodyEn.trim(), categoryId = categoryId, published = published, updatedDate = todayStr()) else it
            })
        }
        sendGasMutation("admin_upsert", "CMS_Content", id, JSONObject().apply {
            put("title_en", titleEn.trim()); put("title_bn", titleBn.trim()); put("body_en", bodyEn.trim()); put("category_id", categoryId); put("published", published)
        })
        recordUpdatedToast()
    }

    fun deleteCmsPost(id: String) {
        _state.update { it.copy(cmsPosts = it.cmsPosts.filterNot { p -> p.id == id }) }
        sendGasMutation("admin_delete", "CMS_Content", id)
        recordDeletedToast()
    }

    fun toggleCmsPublished(id: String) {
        var pub = true
        _state.update { s -> s.copy(cmsPosts = s.cmsPosts.map { if (it.id == id) { pub = !it.published; it.copy(published = pub) } else it }) }
        sendGasMutation("admin_upsert", "CMS_Content", id, JSONObject().put("published", pub))
    }

    fun updateAdminSettings(titleEn: String, titleBn: String, phone: String, maintenance: Boolean, gasUrl: String) {
        if (_state.value.currentUser.role != "admin") return
        val cleanedUrl = gasUrl.trim().ifBlank { DEFAULT_GAS_URL }
        store.gasWebAppUrl = cleanedUrl
        _state.update {
            it.copy(
                backendUrl = cleanedUrl,
                settings = it.settings.copy(
                    appTitleEn = titleEn.ifBlank { "AgroBangla" },
                    appTitleBn = titleBn.ifBlank { "কৃষি বাংলা" },
                    supportPhone = phone,
                    maintenanceMode = maintenance,
                    gasWebAppUrl = cleanedUrl
                )
            )
        }
        sendGasMutation("admin_upsert", "App_Settings", "global", JSONObject().apply {
            put("app_title_en", titleEn); put("app_title_bn", titleBn); put("support_phone", phone); put("maintenance_mode", maintenance)
        })
        recordActivity("UPDATE_SETTINGS", "App Settings")
        showToast(if (_state.value.language == AppLanguage.BN) "সেটিংস সংরক্ষিত" else "Settings saved")
    }

    fun broadcastNotification(title: String, body: String) {
        if (title.isBlank() || body.isBlank()) return
        val note = AppNotification(newId("n"), title.trim(), title.trim(), body.trim(), body.trim(), "Broadcast", todayStr(), false)
        _state.update { it.copy(notifications = listOf(note) + it.notifications) }
        sendGasMutation("admin_upsert", "Notifications", note.id, JSONObject().put("title", title).put("body", body).put("type", "Broadcast"))
        recordActivity("BROADCAST", title)
        showToast(if (_state.value.language == AppLanguage.BN) "বার্তা প্রচার সম্পন্ন!" else "Broadcast sent to all users!")
    }

    fun markBackupCompleted() {
        _state.update { it.copy(settings = it.settings.copy(lastBackupDate = nowStamp())) }
        recordActivity("JSON_BACKUP", "Full snapshot exported")
    }

    fun updateReportFilter(filter: ReportFilter) = _state.update { it.copy(reportFilter = filter) }

    fun buildFarmCsvData(farm: Farm?): Pair<List<String>, List<List<String>>> {
        val headers = listOf("Date", "Farm", "Type", "Category", "Party", "Amount (BDT)", "Due (BDT)", "Status", "Notes")
        val targetEntries = if (farm != null) _state.value.ledgerEntries.filter { it.farmId == farm.id } else _state.value.ledgerEntries
        val rows = targetEntries.map { l ->
            val fName = _state.value.farms.find { it.id == l.farmId }?.name ?: l.farmId
            listOf(l.date, fName, l.entryType, l.category, l.counterparty, l.amount.toInt().toString(), l.dueAmount.toInt().toString(), if (l.settled) "Settled" else "Pending", l.notes)
        }
        return headers to rows
    }

    // WHOLESALE MARKET PRICE TRACKER
    fun refreshMarketPrices(showToast: Boolean = true) {
        val url = _state.value.backendUrl
        val token = _state.value.authToken
        viewModelScope.launch {
            if (!networkMonitor.isOnline.value) {
                _state.update { it.copy(isRefreshingMarkets = false, isOnline = false) }
                if (showToast) {
                    showToast(
                        if (_state.value.language == AppLanguage.BN)
                            "অফলাইন — সংরক্ষিত রেফারেন্স বাজার দর দেখানো হচ্ছে"
                        else "Offline — showing cached reference market rates"
                    )
                }
                return@launch
            }
            _state.update { it.copy(isRefreshingMarkets = true) }
            val res = api.get(url, action = "marketPrices", token = token)
            val parsed = if (res.success && res.rawJson.isNotBlank()) parseRemoteMarketPrices(res.rawJson) else emptyList()
            if (parsed.isNotEmpty()) {
                val merged = mergeRemoteMarketPrices(_state.value.marketPrices, parsed)
                val latestDate = merged.maxOfOrNull { it.updatedDate }.orEmpty().ifBlank { todayStr() }
                _state.update {
                    it.copy(
                        marketPrices = merged,
                        marketPricesLive = true,
                        marketLastUpdated = latestDate,
                        isRefreshingMarkets = false,
                        isLiveConnected = true
                    )
                }
                if (showToast) {
                    showToast(
                        if (_state.value.language == AppLanguage.BN)
                            "গুগল শিট থেকে বাজার দর হালনাগাদ হয়েছে!"
                        else "Wholesale market rates synced!"
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        isRefreshingMarkets = false,
                        marketPricesLive = it.marketPrices.any { c -> c.source == "Sheets" || c.quotes.any { q -> q.source == "Sheets" } }
                    )
                }
                if (showToast) {
                    showToast(
                        if (_state.value.language == AppLanguage.BN)
                            "রেফারেন্স বাজার দর সক্রিয় (সার্ভারে নতুন দর নেই)"
                        else "Showing reference baseline (no remote market rows yet)"
                    )
                }
            }
        }
    }

    fun submitLocalMarketPrice(
        commodityId: String,
        marketId: String,
        minPrice: Double,
        maxPrice: Double
    ) {
        val lo = sanitizeNum(minPrice.coerceAtLeast(1.0))
        val hi = sanitizeNum(maxPrice.coerceAtLeast(lo))
        val avg = ((lo + hi) / 2.0 * 10.0).roundToInt() / 10.0
        val hub = MarketPriceSeed.hubs.find { it.id == marketId } ?: return
        val today = todayStr()

        var updatedCommodityName = ""
        _state.update { s ->
            val nextList = s.marketPrices.map { commodity ->
                if (commodity.id != commodityId) commodity
                else {
                    updatedCommodityName = commodity.name(s.language)
                    val oldAvg = commodity.avgPrice
                    val hasMarket = commodity.quotes.any { it.marketId == marketId }
                    val newQuote = MarketQuote(
                        marketId = hub.id,
                        marketEn = hub.nameEn,
                        marketBn = hub.nameBn,
                        divisionEn = hub.divisionEn,
                        divisionBn = hub.divisionBn,
                        minPrice = lo,
                        maxPrice = hi,
                        avgPrice = avg,
                        updatedDate = today,
                        source = "Sheets"
                    )
                    val nextQuotes = if (hasMarket) {
                        commodity.quotes.map { if (it.marketId == marketId) newQuote else it }
                    } else {
                        listOf(newQuote) + commodity.quotes
                    }
                    val nextAvg = nextQuotes.map { it.avgPrice }.average()
                    val nextHistory = (commodity.history7d.takeLast(6) + ((nextAvg * 10.0).roundToInt() / 10.0))
                    commodity.copy(
                        prevAvgPrice = if (oldAvg > 0.0) oldAvg else commodity.prevAvgPrice,
                        history7d = nextHistory,
                        updatedDate = today,
                        source = "Sheets",
                        quotes = nextQuotes
                    )
                }
            }
            s.copy(
                marketPrices = nextList,
                marketPricesLive = true,
                marketLastUpdated = today
            )
        }

        val rowId = "${commodityId}_${marketId}"
        sendGasMutation("update_record", "Market_Prices", rowId, JSONObject().apply {
            put("id", rowId)
            put("commodityId", commodityId)
            put("marketId", hub.id)
            put("marketEn", hub.nameEn)
            put("marketBn", hub.nameBn)
            put("divisionEn", hub.divisionEn)
            put("divisionBn", hub.divisionBn)
            put("minPrice", lo)
            put("maxPrice", hi)
            put("avgPrice", avg)
            put("updatedDate", today)
            put("source", "Sheets")
        })
        recordActivity("UPDATE_MARKET_PRICE", "$updatedCommodityName @ ${hub.nameEn}: ৳${avg.toInt()}")
        showToast(
            if (_state.value.isOnline) {
                if (_state.value.language == AppLanguage.BN) "বাজার দর আপডেট ও সিঙ্ক হয়েছে!"
                else "Market rate updated & synced!"
            } else {
                if (_state.value.language == AppLanguage.BN) "বাজার দর ফোনে সেভ হয়েছে (অনলাইনে সিঙ্ক হবে)"
                else "Rate saved offline (will sync when online)"
            }
        )
    }

    private fun parseRemoteMarketPrices(raw: String): List<MarketQuoteRow> {
        return runCatching {
            val trimmed = raw.trimStart()
            val arr: JSONArray? = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                val obj = JSONObject(trimmed)
                val data = obj.optJSONObject("data")
                obj.optJSONArray("marketPrices")
                    ?: obj.optJSONArray("prices")
                    ?: data?.optJSONArray("marketPrices")
                    ?: data?.optJSONArray("prices")
                    ?: obj.optJSONArray("data")
            }
            if (arr == null) return emptyList()
            (0 until arr.length()).mapNotNull { i ->
                val j = arr.optJSONObject(i) ?: return@mapNotNull null
                val cId = j.optString("commodityId").ifBlank { j.optString("id").substringBeforeLast("_", "") }
                val mId = j.optString("marketId")
                val minP = sanitizeNum(j.optDouble("minPrice", 0.0))
                val maxP = sanitizeNum(j.optDouble("maxPrice", minP))
                val avgP = sanitizeNum(j.optDouble("avgPrice", (minP + maxP) / 2.0))
                if (cId.isBlank() || mId.isBlank() || avgP <= 0.0) return@mapNotNull null
                MarketQuoteRow(
                    commodityId = cId,
                    marketId = mId,
                    marketEn = j.optString("marketEn"),
                    marketBn = j.optString("marketBn"),
                    divisionEn = j.optString("divisionEn"),
                    divisionBn = j.optString("divisionBn"),
                    minPrice = if (minP > 0.0) minP else avgP,
                    maxPrice = if (maxP > 0.0) maxP else avgP,
                    avgPrice = avgP,
                    updatedDate = j.optString("updatedDate", todayStr())
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun mergeRemoteMarketPrices(
        current: List<MarketCommodity>,
        remoteRows: List<MarketQuoteRow>
    ): List<MarketCommodity> {
        val grouped = remoteRows.groupBy { it.commodityId }
        return current.map { commodity ->
            val rows = grouped[commodity.id] ?: return@map commodity
            var nextQuotes = commodity.quotes
            var latestDate = commodity.updatedDate
            rows.forEach { row ->
                val hub = MarketPriceSeed.hubs.find { it.id == row.marketId }
                val quote = MarketQuote(
                    marketId = row.marketId,
                    marketEn = row.marketEn.ifBlank { hub?.nameEn ?: row.marketId },
                    marketBn = row.marketBn.ifBlank { hub?.nameBn ?: row.marketId },
                    divisionEn = row.divisionEn.ifBlank { hub?.divisionEn ?: "Regional" },
                    divisionBn = row.divisionBn.ifBlank { hub?.divisionBn ?: "আঞ্চলিক" },
                    minPrice = row.minPrice,
                    maxPrice = row.maxPrice,
                    avgPrice = row.avgPrice,
                    updatedDate = row.updatedDate,
                    source = "Sheets"
                )
                if (quote.updatedDate > latestDate) latestDate = quote.updatedDate
                nextQuotes = if (nextQuotes.any { it.marketId == quote.marketId }) {
                    nextQuotes.map { if (it.marketId == quote.marketId) quote else it }
                } else {
                    nextQuotes + quote
                }
            }
            val nextAvg = nextQuotes.map { it.avgPrice }.average()
            commodity.copy(
                prevAvgPrice = commodity.avgPrice,
                history7d = (commodity.history7d.takeLast(6) + ((nextAvg * 10.0).roundToInt() / 10.0)),
                updatedDate = latestDate,
                source = "Sheets",
                quotes = nextQuotes
            )
        }
    }

    private data class MarketQuoteRow(
        val commodityId: String,
        val marketId: String,
        val marketEn: String,
        val marketBn: String,
        val divisionEn: String,
        val divisionBn: String,
        val minPrice: Double,
        val maxPrice: Double,
        val avgPrice: Double,
        val updatedDate: String
    )
}
