package com.example.data.local

import android.content.Context
import com.example.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class PendingSyncOp(
    val queueId: String,
    val kind: String, // "action" | "mutation"
    val action: String,
    val sheet: String = "",
    val id: String = "",
    val payloadJson: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val retries: Int = 0
)

data class OfflineSnapshot(
    val users: List<UserProfile>,
    val categories: List<AgroCategory>,
    val farms: List<Farm>,
    val selectedFarmId: String,
    val inventory: List<InventoryItem>,
    val feeds: List<FeedRecord>,
    val healthRecords: List<HealthVaccineRecord>,
    val productionLogs: List<ProductionLog>,
    val ledgerEntries: List<LedgerEntry>,
    val routines: List<RoutineReminder>,
    val logbookEntries: List<LogbookEntry>,
    val employees: List<Employee>,
    val tasks: List<FarmTask>,
    val notifications: List<AppNotification>,
    val cmsPosts: List<CmsPost>,
    val activityLogs: List<ActivityLog>,
    val settings: AppSettingsConfig,
    val marketPrices: List<MarketCommodity> = emptyList(),
    val savedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Atomic JSON file persistence for offline-first farm records and FIFO pending sync queue.
 * All writes use temp-file + atomic rename on Dispatchers.IO so crashes never corrupt data.
 */
class OfflineDataStore(context: Context) {
    private val cacheFile = File(context.filesDir, "agrobangla_offline_cache.json")
    private val queueFile = File(context.filesDir, "agrobangla_sync_queue.json")
    private val ioLock = Any()

    private fun safeDouble(v: Double): Double = if (v.isNaN() || v.isInfinite()) 0.0 else v

    private fun writeAtomic(target: File, content: String) {
        synchronized(ioLock) {
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeText(content, Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(content, Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    private fun readSafe(target: File): String? = synchronized(ioLock) {
        if (!target.exists() || target.length() == 0L) return null
        runCatching { target.readText(Charsets.UTF_8) }.getOrNull()
    }

    suspend fun saveSnapshot(snapshot: OfflineSnapshot) = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject().apply {
                put("version", 1)
                put("savedAtMillis", snapshot.savedAtMillis)
                put("selectedFarmId", snapshot.selectedFarmId)
                put("users", encodeUsers(snapshot.users))
                put("categories", encodeCategories(snapshot.categories))
                put("farms", encodeFarms(snapshot.farms))
                put("inventory", encodeInventory(snapshot.inventory))
                put("feeds", encodeFeeds(snapshot.feeds))
                put("healthRecords", encodeHealth(snapshot.healthRecords))
                put("productionLogs", encodeProduction(snapshot.productionLogs))
                put("ledgerEntries", encodeLedger(snapshot.ledgerEntries))
                put("routines", encodeRoutines(snapshot.routines))
                put("logbookEntries", encodeLogbook(snapshot.logbookEntries))
                put("employees", encodeEmployees(snapshot.employees))
                put("tasks", encodeTasks(snapshot.tasks))
                put("notifications", encodeNotifications(snapshot.notifications))
                put("cmsPosts", encodeCmsPosts(snapshot.cmsPosts))
                put("activityLogs", encodeActivityLogs(snapshot.activityLogs))
                put("settings", encodeSettings(snapshot.settings))
                put("marketPrices", encodeMarketPrices(snapshot.marketPrices))
            }
            writeAtomic(cacheFile, root.toString())
        }
    }

    suspend fun loadSnapshot(): OfflineSnapshot? = withContext(Dispatchers.IO) {
        val raw = readSafe(cacheFile) ?: return@withContext null
        runCatching {
            val r = JSONObject(raw)
            val farms = decodeFarms(r.optJSONArray("farms"))
            val selectedFarmId = r.optString("selectedFarmId", "")
                .takeIf { id -> farms.any { it.id == id } }
                ?: farms.firstOrNull()?.id.orEmpty()
            OfflineSnapshot(
                users = decodeUsers(r.optJSONArray("users")),
                categories = decodeCategories(r.optJSONArray("categories")),
                farms = farms,
                selectedFarmId = selectedFarmId,
                inventory = decodeInventory(r.optJSONArray("inventory")),
                feeds = decodeFeeds(r.optJSONArray("feeds")),
                healthRecords = decodeHealth(r.optJSONArray("healthRecords")),
                productionLogs = decodeProduction(r.optJSONArray("productionLogs")),
                ledgerEntries = decodeLedger(r.optJSONArray("ledgerEntries")),
                routines = decodeRoutines(r.optJSONArray("routines")),
                logbookEntries = decodeLogbook(r.optJSONArray("logbookEntries")),
                employees = decodeEmployees(r.optJSONArray("employees")),
                tasks = decodeTasks(r.optJSONArray("tasks")),
                notifications = decodeNotifications(r.optJSONArray("notifications")),
                cmsPosts = decodeCmsPosts(r.optJSONArray("cmsPosts")),
                activityLogs = decodeActivityLogs(r.optJSONArray("activityLogs")),
                settings = decodeSettings(r.optJSONObject("settings")),
                marketPrices = decodeMarketPrices(r.optJSONArray("marketPrices")),
                savedAtMillis = r.optLong("savedAtMillis", 0L)
            )
        }.getOrNull()
    }

    suspend fun saveQueue(ops: List<PendingSyncOp>) = withContext(Dispatchers.IO) {
        runCatching {
            val arr = JSONArray()
            ops.forEach { op ->
                arr.put(JSONObject().apply {
                    put("queueId", op.queueId)
                    put("kind", op.kind)
                    put("action", op.action)
                    put("sheet", op.sheet)
                    put("id", op.id)
                    put("payloadJson", op.payloadJson)
                    put("createdAt", op.createdAt)
                    put("retries", op.retries)
                })
            }
            writeAtomic(queueFile, arr.toString())
        }
    }

    suspend fun loadQueue(): List<PendingSyncOp> = withContext(Dispatchers.IO) {
        val raw = readSafe(queueFile) ?: return@withContext emptyList()
        runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val j = arr.optJSONObject(i) ?: return@mapNotNull null
                val queueId = j.optString("queueId")
                val action = j.optString("action")
                if (queueId.isBlank() || action.isBlank()) return@mapNotNull null
                PendingSyncOp(
                    queueId = queueId,
                    kind = j.optString("kind", "mutation"),
                    action = action,
                    sheet = j.optString("sheet", ""),
                    id = j.optString("id", ""),
                    payloadJson = j.optString("payloadJson", ""),
                    createdAt = j.optLong("createdAt", 0L),
                    retries = j.optInt("retries", 0)
                )
            }
        }.getOrDefault(emptyList())
    }

    // --- Encoders ---

    private fun encodeUsers(list: List<UserProfile>) = JSONArray().apply {
        list.forEach { u ->
            put(JSONObject().apply {
                put("id", u.id); put("name", u.name); put("email", u.email)
                put("phone", u.phone); put("role", u.role); put("status", u.status)
                put("division", u.division); put("district", u.district); put("upazila", u.upazila)
                put("bio", u.bio); put("joinedDate", u.joinedDate)
            })
        }
    }

    private fun encodeCategories(list: List<AgroCategory>) = JSONArray().apply {
        list.forEach { c ->
            put(JSONObject().apply {
                put("id", c.id); put("nameEn", c.nameEn); put("nameBn", c.nameBn)
                put("descEn", c.descEn); put("descBn", c.descBn)
                put("guideEn", c.guideEn); put("guideBn", c.guideBn)
                put("seasonTipEn", c.seasonTipEn); put("seasonTipBn", c.seasonTipBn)
                put("avgRoiLabel", c.avgRoiLabel); put("iconKey", c.iconKey)
                put("accentHex", c.accentHex); put("slug", c.slug); put("isActive", c.isActive)
                put("subCategories", JSONArray().apply {
                    c.subCategories.forEach { sc ->
                        put(JSONObject().apply {
                            put("id", sc.id); put("nameEn", sc.nameEn); put("nameBn", sc.nameBn)
                            put("slug", sc.slug); put("iconKey", sc.iconKey)
                            put("descEn", sc.descEn); put("descBn", sc.descBn); put("isActive", sc.isActive)
                        })
                    }
                })
            })
        }
    }

    private fun encodeFarms(list: List<Farm>) = JSONArray().apply {
        list.forEach { f ->
            put(JSONObject().apply {
                put("id", f.id); put("ownerId", f.ownerId); put("name", f.name)
                put("categoryId", f.categoryId); put("division", f.division)
                put("district", f.district); put("upazila", f.upazila)
                put("areaLabel", f.areaLabel); put("establishedDate", f.establishedDate)
                put("notes", f.notes)
            })
        }
    }

    private fun encodeInventory(list: List<InventoryItem>) = JSONArray().apply {
        list.forEach { x ->
            put(JSONObject().apply {
                put("id", x.id); put("farmId", x.farmId); put("name", x.name)
                put("type", x.type); put("quantity", safeDouble(x.quantity))
                put("unit", x.unit); put("batchTag", x.batchTag)
                put("status", x.status); put("updatedDate", x.updatedDate)
            })
        }
    }

    private fun encodeFeeds(list: List<FeedRecord>) = JSONArray().apply {
        list.forEach { x ->
            put(JSONObject().apply {
                put("id", x.id); put("farmId", x.farmId); put("feedName", x.feedName)
                put("quantityKg", safeDouble(x.quantityKg)); put("unitCost", safeDouble(x.unitCost))
                put("totalCost", safeDouble(x.totalCost)); put("batchTag", x.batchTag)
                put("date", x.date); put("notes", x.notes)
            })
        }
    }

    private fun encodeHealth(list: List<HealthVaccineRecord>) = JSONArray().apply {
        list.forEach { x ->
            put(JSONObject().apply {
                put("id", x.id); put("farmId", x.farmId); put("targetBatch", x.targetBatch)
                put("treatmentName", x.treatmentName); put("type", x.type)
                put("administeredDate", x.administeredDate); put("nextDueDate", x.nextDueDate)
                put("cost", safeDouble(x.cost)); put("vetName", x.vetName); put("status", x.status)
            })
        }
    }

    private fun encodeProduction(list: List<ProductionLog>) = JSONArray().apply {
        list.forEach { x ->
            put(JSONObject().apply {
                put("id", x.id); put("farmId", x.farmId); put("itemType", x.itemType)
                put("quantity", safeDouble(x.quantity)); put("unit", x.unit)
                put("unitPrice", safeDouble(x.unitPrice)); put("totalValue", safeDouble(x.totalValue))
                put("date", x.date); put("notes", x.notes)
            })
        }
    }

    private fun encodeLedger(list: List<LedgerEntry>) = JSONArray().apply {
        list.forEach { x ->
            put(JSONObject().apply {
                put("id", x.id); put("farmId", x.farmId); put("entryType", x.entryType)
                put("category", x.category); put("amount", safeDouble(x.amount))
                put("counterparty", x.counterparty); put("date", x.date)
                put("notes", x.notes); put("settled", x.settled)
                put("dueAmount", safeDouble(x.dueAmount))
            })
        }
    }

    private fun encodeRoutines(list: List<RoutineReminder>) = JSONArray().apply {
        list.forEach { x ->
            put(JSONObject().apply {
                put("id", x.id); put("farmId", x.farmId); put("title", x.title)
                put("schedule", x.schedule); put("timeLabel", x.timeLabel)
                put("category", x.category); put("completed", x.completed)
            })
        }
    }

    private fun encodeLogbook(list: List<LogbookEntry>) = JSONArray().apply {
        list.forEach { x ->
            put(JSONObject().apply {
                put("id", x.id); put("farmId", x.farmId); put("date", x.date)
                put("weather", x.weather); put("title", x.title)
                put("details", x.details); put("author", x.author)
            })
        }
    }

    private fun encodeEmployees(list: List<Employee>) = JSONArray().apply {
        list.forEach { x ->
            put(JSONObject().apply {
                put("id", x.id); put("farmId", x.farmId); put("name", x.name)
                put("role", x.role); put("phone", x.phone)
                put("monthlySalary", safeDouble(x.monthlySalary)); put("status", x.status)
            })
        }
    }

    private fun encodeTasks(list: List<FarmTask>) = JSONArray().apply {
        list.forEach { x ->
            put(JSONObject().apply {
                put("id", x.id); put("farmId", x.farmId); put("title", x.title)
                put("assigneeName", x.assigneeName); put("dueDate", x.dueDate)
                put("priority", x.priority); put("status", x.status)
            })
        }
    }

    private fun encodeNotifications(list: List<AppNotification>) = JSONArray().apply {
        list.forEach { x ->
            put(JSONObject().apply {
                put("id", x.id); put("titleEn", x.titleEn); put("titleBn", x.titleBn)
                put("bodyEn", x.bodyEn); put("bodyBn", x.bodyBn)
                put("type", x.type); put("date", x.date); put("read", x.read)
            })
        }
    }

    private fun encodeCmsPosts(list: List<CmsPost>) = JSONArray().apply {
        list.forEach { x ->
            put(JSONObject().apply {
                put("id", x.id); put("titleEn", x.titleEn); put("titleBn", x.titleBn)
                put("bodyEn", x.bodyEn); put("bodyBn", x.bodyBn)
                put("categoryId", x.categoryId); put("published", x.published)
                put("updatedDate", x.updatedDate)
            })
        }
    }

    private fun encodeActivityLogs(list: List<ActivityLog>) = JSONArray().apply {
        list.take(200).forEach { x ->
            put(JSONObject().apply {
                put("id", x.id); put("userName", x.userName); put("userEmail", x.userEmail)
                put("action", x.action); put("target", x.target); put("timestamp", x.timestamp)
            })
        }
    }

    private fun encodeSettings(s: AppSettingsConfig) = JSONObject().apply {
        put("appTitleEn", s.appTitleEn)
        put("appTitleBn", s.appTitleBn)
        put("gasWebAppUrl", s.gasWebAppUrl)
        put("maintenanceMode", s.maintenanceMode)
        put("supportPhone", s.supportPhone)
        put("lastBackupDate", s.lastBackupDate)
    }

    // --- Decoders ---

    private fun decodeUsers(arr: JSONArray?): List<UserProfile> = mapArray(arr) { j ->
        UserProfile(
            id = j.optString("id"),
            name = j.optString("name"),
            email = j.optString("email"),
            phone = j.optString("phone"),
            role = j.optString("role", "farmer").ifBlank { "farmer" },
            status = j.optString("status", "active"),
            division = j.optString("division", "Dhaka"),
            district = j.optString("district", "Gazipur"),
            upazila = j.optString("upazila", "Sreepur"),
            bio = j.optString("bio"),
            joinedDate = j.optString("joinedDate", "2025-01-12")
        )
    }

    private fun decodeCategories(arr: JSONArray?): List<AgroCategory> = mapArray(arr) { j ->
        val subs = mapArray(j.optJSONArray("subCategories")) { s ->
            SubCategoryItem(
                id = s.optString("id"),
                nameEn = s.optString("nameEn"),
                nameBn = s.optString("nameBn"),
                slug = s.optString("slug", s.optString("id")),
                iconKey = s.optString("iconKey", "crop"),
                descEn = s.optString("descEn"),
                descBn = s.optString("descBn"),
                isActive = s.optBoolean("isActive", true)
            )
        }
        AgroCategory(
            id = j.optString("id"),
            nameEn = j.optString("nameEn"),
            nameBn = j.optString("nameBn"),
            descEn = j.optString("descEn"),
            descBn = j.optString("descBn"),
            guideEn = j.optString("guideEn"),
            guideBn = j.optString("guideBn"),
            seasonTipEn = j.optString("seasonTipEn"),
            seasonTipBn = j.optString("seasonTipBn"),
            avgRoiLabel = j.optString("avgRoiLabel", "20–35%"),
            iconKey = j.optString("iconKey", "crop"),
            accentHex = j.optLong("accentHex", 0xFF2ECC71L),
            subCategories = subs,
            slug = j.optString("slug", j.optString("id")),
            isActive = j.optBoolean("isActive", true)
        )
    }

    private fun decodeFarms(arr: JSONArray?): List<Farm> = mapArray(arr) { j ->
        Farm(
            id = j.optString("id"),
            ownerId = j.optString("ownerId"),
            name = j.optString("name"),
            categoryId = j.optString("categoryId", "crop"),
            division = j.optString("division", "Dhaka"),
            district = j.optString("district", "Gazipur"),
            upazila = j.optString("upazila", "Sreepur"),
            areaLabel = j.optString("areaLabel", "1 Acre"),
            establishedDate = j.optString("establishedDate"),
            notes = j.optString("notes")
        )
    }

    private fun decodeInventory(arr: JSONArray?): List<InventoryItem> = mapArray(arr) { j ->
        InventoryItem(
            id = j.optString("id"),
            farmId = j.optString("farmId"),
            name = j.optString("name"),
            type = j.optString("type"),
            quantity = safeDouble(j.optDouble("quantity", 0.0)),
            unit = j.optString("unit"),
            batchTag = j.optString("batchTag"),
            status = j.optString("status", "Healthy"),
            updatedDate = j.optString("updatedDate")
        )
    }

    private fun decodeFeeds(arr: JSONArray?): List<FeedRecord> = mapArray(arr) { j ->
        FeedRecord(
            id = j.optString("id"),
            farmId = j.optString("farmId"),
            feedName = j.optString("feedName"),
            quantityKg = safeDouble(j.optDouble("quantityKg", 0.0)),
            unitCost = safeDouble(j.optDouble("unitCost", 0.0)),
            totalCost = safeDouble(j.optDouble("totalCost", 0.0)),
            batchTag = j.optString("batchTag"),
            date = j.optString("date"),
            notes = j.optString("notes")
        )
    }

    private fun decodeHealth(arr: JSONArray?): List<HealthVaccineRecord> = mapArray(arr) { j ->
        HealthVaccineRecord(
            id = j.optString("id"),
            farmId = j.optString("farmId"),
            targetBatch = j.optString("targetBatch"),
            treatmentName = j.optString("treatmentName"),
            type = j.optString("type"),
            administeredDate = j.optString("administeredDate"),
            nextDueDate = j.optString("nextDueDate"),
            cost = safeDouble(j.optDouble("cost", 0.0)),
            vetName = j.optString("vetName"),
            status = j.optString("status", "Scheduled")
        )
    }

    private fun decodeProduction(arr: JSONArray?): List<ProductionLog> = mapArray(arr) { j ->
        ProductionLog(
            id = j.optString("id"),
            farmId = j.optString("farmId"),
            itemType = j.optString("itemType"),
            quantity = safeDouble(j.optDouble("quantity", 0.0)),
            unit = j.optString("unit"),
            unitPrice = safeDouble(j.optDouble("unitPrice", 0.0)),
            totalValue = safeDouble(j.optDouble("totalValue", 0.0)),
            date = j.optString("date"),
            notes = j.optString("notes")
        )
    }

    private fun decodeLedger(arr: JSONArray?): List<LedgerEntry> = mapArray(arr) { j ->
        LedgerEntry(
            id = j.optString("id"),
            farmId = j.optString("farmId"),
            entryType = j.optString("entryType"),
            category = j.optString("category"),
            amount = safeDouble(j.optDouble("amount", 0.0)),
            counterparty = j.optString("counterparty"),
            date = j.optString("date"),
            notes = j.optString("notes"),
            settled = j.optBoolean("settled", true),
            dueAmount = safeDouble(j.optDouble("dueAmount", 0.0))
        )
    }

    private fun decodeRoutines(arr: JSONArray?): List<RoutineReminder> = mapArray(arr) { j ->
        RoutineReminder(
            id = j.optString("id"),
            farmId = j.optString("farmId"),
            title = j.optString("title"),
            schedule = j.optString("schedule"),
            timeLabel = j.optString("timeLabel"),
            category = j.optString("category"),
            completed = j.optBoolean("completed", false)
        )
    }

    private fun decodeLogbook(arr: JSONArray?): List<LogbookEntry> = mapArray(arr) { j ->
        LogbookEntry(
            id = j.optString("id"),
            farmId = j.optString("farmId"),
            date = j.optString("date"),
            weather = j.optString("weather"),
            title = j.optString("title"),
            details = j.optString("details"),
            author = j.optString("author")
        )
    }

    private fun decodeEmployees(arr: JSONArray?): List<Employee> = mapArray(arr) { j ->
        Employee(
            id = j.optString("id"),
            farmId = j.optString("farmId"),
            name = j.optString("name"),
            role = j.optString("role"),
            phone = j.optString("phone"),
            monthlySalary = safeDouble(j.optDouble("monthlySalary", 0.0)),
            status = j.optString("status", "Active")
        )
    }

    private fun decodeTasks(arr: JSONArray?): List<FarmTask> = mapArray(arr) { j ->
        FarmTask(
            id = j.optString("id"),
            farmId = j.optString("farmId"),
            title = j.optString("title"),
            assigneeName = j.optString("assigneeName"),
            dueDate = j.optString("dueDate"),
            priority = j.optString("priority", "Medium"),
            status = j.optString("status", "Pending")
        )
    }

    private fun decodeNotifications(arr: JSONArray?): List<AppNotification> = mapArray(arr) { j ->
        AppNotification(
            id = j.optString("id"),
            titleEn = j.optString("titleEn"),
            titleBn = j.optString("titleBn"),
            bodyEn = j.optString("bodyEn"),
            bodyBn = j.optString("bodyBn"),
            type = j.optString("type", "Alert"),
            date = j.optString("date"),
            read = j.optBoolean("read", false)
        )
    }

    private fun decodeCmsPosts(arr: JSONArray?): List<CmsPost> = mapArray(arr) { j ->
        CmsPost(
            id = j.optString("id"),
            titleEn = j.optString("titleEn"),
            titleBn = j.optString("titleBn"),
            bodyEn = j.optString("bodyEn"),
            bodyBn = j.optString("bodyBn"),
            categoryId = j.optString("categoryId"),
            published = j.optBoolean("published", true),
            updatedDate = j.optString("updatedDate")
        )
    }

    private fun decodeActivityLogs(arr: JSONArray?): List<ActivityLog> = mapArray(arr) { j ->
        ActivityLog(
            id = j.optString("id"),
            userName = j.optString("userName"),
            userEmail = j.optString("userEmail"),
            action = j.optString("action"),
            target = j.optString("target"),
            timestamp = j.optString("timestamp")
        )
    }

    private fun decodeSettings(j: JSONObject?): AppSettingsConfig =
        if (j == null) AppSettingsConfig()
        else AppSettingsConfig(
            appTitleEn = j.optString("appTitleEn", "AgroBangla"),
            appTitleBn = j.optString("appTitleBn", "কৃষি বাংলা"),
            gasWebAppUrl = j.optString("gasWebAppUrl", DEFAULT_GAS_URL).ifBlank { DEFAULT_GAS_URL },
            maintenanceMode = j.optBoolean("maintenanceMode", false),
            supportPhone = j.optString("supportPhone", "+880 1700-000000"),
            lastBackupDate = j.optString("lastBackupDate", "Never")
        )

    private fun encodeMarketPrices(list: List<MarketCommodity>) = JSONArray().apply {
        list.forEach { c ->
            put(JSONObject().apply {
                put("id", c.id)
                put("nameEn", c.nameEn)
                put("nameBn", c.nameBn)
                put("category", c.category)
                put("unitEn", c.unitEn)
                put("unitBn", c.unitBn)
                put("supportsMaund", c.supportsMaund)
                put("prevAvgPrice", safeDouble(c.prevAvgPrice))
                put("history7d", JSONArray().apply { c.history7d.forEach { put(safeDouble(it)) } })
                put("updatedDate", c.updatedDate)
                put("source", c.source)
                put("quotes", JSONArray().apply {
                    c.quotes.forEach { q ->
                        put(JSONObject().apply {
                            put("marketId", q.marketId)
                            put("marketEn", q.marketEn)
                            put("marketBn", q.marketBn)
                            put("divisionEn", q.divisionEn)
                            put("divisionBn", q.divisionBn)
                            put("minPrice", safeDouble(q.minPrice))
                            put("maxPrice", safeDouble(q.maxPrice))
                            put("avgPrice", safeDouble(q.avgPrice))
                            put("updatedDate", q.updatedDate)
                            put("source", q.source)
                        })
                    }
                })
            })
        }
    }

    private fun decodeMarketPrices(arr: JSONArray?): List<MarketCommodity> = mapArray(arr) { j ->
        val histArr = j.optJSONArray("history7d")
        val hist = if (histArr != null) {
            (0 until histArr.length()).map { idx -> safeDouble(histArr.optDouble(idx, 0.0)) }
        } else emptyList()
        val quotes = mapArray(j.optJSONArray("quotes")) { q ->
            MarketQuote(
                marketId = q.optString("marketId"),
                marketEn = q.optString("marketEn"),
                marketBn = q.optString("marketBn"),
                divisionEn = q.optString("divisionEn"),
                divisionBn = q.optString("divisionBn"),
                minPrice = safeDouble(q.optDouble("minPrice", 0.0)),
                maxPrice = safeDouble(q.optDouble("maxPrice", 0.0)),
                avgPrice = safeDouble(q.optDouble("avgPrice", 0.0)),
                updatedDate = q.optString("updatedDate"),
                source = q.optString("source", "Reference")
            )
        }
        MarketCommodity(
            id = j.optString("id"),
            nameEn = j.optString("nameEn"),
            nameBn = j.optString("nameBn"),
            category = j.optString("category", "CROP"),
            unitEn = j.optString("unitEn", "kg"),
            unitBn = j.optString("unitBn", "কেজি"),
            supportsMaund = j.optBoolean("supportsMaund", false),
            prevAvgPrice = safeDouble(j.optDouble("prevAvgPrice", 0.0)),
            history7d = hist,
            updatedDate = j.optString("updatedDate"),
            source = j.optString("source", "Reference"),
            quotes = quotes
        )
    }

    private inline fun <T> mapArray(arr: JSONArray?, mapper: (JSONObject) -> T): List<T> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { runCatching { mapper(it) }.getOrNull() }
        }
    }
}
