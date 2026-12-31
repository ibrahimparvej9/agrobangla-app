package com.example.data.model

enum class AppLanguage(val code: String, val label: String) {
    EN("en", "EN"),
    BN("bn", "বাং")
}

enum class MainTab {
    DISCOVER,
    FARMS,
    MARKETS,
    ADMIN,
    PROFILE
}

enum class FarmModule {
    OVERVIEW,
    INVENTORY,
    FEED,
    HEALTH,
    PRODUCTION,
    LEDGER,
    ROUTINES,
    LOGBOOK,
    STAFF,
    REPORTS
}

enum class AdminModule {
    DASHBOARD,
    USERS,
    CATEGORIES,
    FARMS,
    CMS,
    SETTINGS,
    BROADCAST,
    LOGS,
    BACKUP
}

data class UserProfile(
    val id: String,
    val name: String,
    val email: String,
    val phone: String = "",
    val role: String = "farmer", // "farmer" or "admin"
    val status: String = "active", // "active" or "suspended"
    val division: String = "Dhaka",
    val district: String = "Gazipur",
    val upazila: String = "Sreepur",
    val bio: String = "",
    val joinedDate: String = "2025-01-12"
) {
    val isAdmin: Boolean get() = role == "admin"
}

data class SubCategoryItem(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val slug: String = id,
    val iconKey: String = "crop",
    val descEn: String = "",
    val descBn: String = "",
    val isActive: Boolean = true
)

data class AgroCategory(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val descEn: String,
    val descBn: String,
    val guideEn: String,
    val guideBn: String,
    val seasonTipEn: String,
    val seasonTipBn: String,
    val avgRoiLabel: String,
    val iconKey: String,
    val accentHex: Long,
    val subCategories: List<SubCategoryItem>,
    val slug: String = id,
    val isActive: Boolean = true
) {
    fun name(lang: AppLanguage) = if (lang == AppLanguage.BN) nameBn else nameEn
    fun desc(lang: AppLanguage) = if (lang == AppLanguage.BN) descBn else descEn
    fun guide(lang: AppLanguage) = if (lang == AppLanguage.BN) guideBn else guideEn
    fun seasonTip(lang: AppLanguage) = if (lang == AppLanguage.BN) seasonTipBn else seasonTipEn
}

data class UpazilaOption(
    val nameEn: String,
    val nameBn: String
)

data class DistrictOption(
    val nameEn: String,
    val nameBn: String,
    val upazilas: List<UpazilaOption>
)

data class DivisionOption(
    val nameEn: String,
    val nameBn: String,
    val districts: List<DistrictOption>
)

data class Farm(
    val id: String,
    val ownerId: String,
    val name: String,
    val categoryId: String,
    val division: String,
    val district: String,
    val upazila: String,
    val areaLabel: String,
    val establishedDate: String = "2024-03-01",
    val notes: String = ""
)

data class InventoryItem(
    val id: String,
    val farmId: String,
    val name: String,
    val type: String, // Livestock, Crop, Aquaculture, Input
    val quantity: Double,
    val unit: String,
    val batchTag: String,
    val status: String = "Healthy",
    val updatedDate: String
)

data class FeedRecord(
    val id: String,
    val farmId: String,
    val feedName: String,
    val quantityKg: Double,
    val unitCost: Double,
    val totalCost: Double,
    val batchTag: String,
    val date: String,
    val notes: String = ""
)

data class HealthVaccineRecord(
    val id: String,
    val farmId: String,
    val targetBatch: String,
    val treatmentName: String,
    val type: String, // Vaccine, Medicine, Checkup
    val administeredDate: String,
    val nextDueDate: String,
    val cost: Double,
    val vetName: String = "",
    val status: String = "Scheduled" // Completed, Due Soon, Overdue, Scheduled
)

data class ProductionLog(
    val id: String,
    val farmId: String,
    val itemType: String, // Milk, Eggs, Harvest, Fish, Honey, Meat
    val quantity: Double,
    val unit: String,
    val unitPrice: Double,
    val totalValue: Double,
    val date: String,
    val notes: String = ""
)

data class LedgerEntry(
    val id: String,
    val farmId: String,
    val entryType: String, // Income, Expense, Credit, Due
    val category: String,
    val amount: Double,
    val counterparty: String,
    val date: String,
    val notes: String = "",
    val settled: Boolean = true,
    val dueAmount: Double = 0.0
)

data class RoutineReminder(
    val id: String,
    val farmId: String,
    val title: String,
    val schedule: String,
    val timeLabel: String,
    val category: String,
    val completed: Boolean = false
)

data class LogbookEntry(
    val id: String,
    val farmId: String,
    val date: String,
    val weather: String,
    val title: String,
    val details: String,
    val author: String
)

data class Employee(
    val id: String,
    val farmId: String,
    val name: String,
    val role: String,
    val phone: String,
    val monthlySalary: Double,
    val status: String = "Active"
)

data class FarmTask(
    val id: String,
    val farmId: String,
    val title: String,
    val assigneeName: String,
    val dueDate: String,
    val priority: String = "Medium", // Low, Medium, High
    val status: String = "Pending" // Pending, In Progress, Done
)

data class AppNotification(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val bodyEn: String,
    val bodyBn: String,
    val type: String, // Vaccine, Alert, Broadcast, Finance, Task
    val date: String,
    val read: Boolean = false
)

data class CmsPost(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val bodyEn: String,
    val bodyBn: String,
    val categoryId: String,
    val published: Boolean = true,
    val updatedDate: String
)

data class ActivityLog(
    val id: String,
    val userName: String,
    val userEmail: String,
    val action: String,
    val target: String,
    val timestamp: String
)

data class AppSettingsConfig(
    val appTitleEn: String = "AgroBangla",
    val appTitleBn: String = "কৃষি বাংলা",
    val gasWebAppUrl: String = DEFAULT_GAS_URL,
    val maintenanceMode: Boolean = false,
    val supportPhone: String = "+880 1700-000000",
    val lastBackupDate: String = "Never"
)

data class ReportFilter(
    val fromDate: String = "2026-01-01",
    val toDate: String = "2026-12-31",
    val categoryId: String = "ALL",
    val division: String = "ALL",
    val district: String = "ALL"
)

data class ToastMessage(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val isError: Boolean = false
)

data class BackendResult(
    val success: Boolean,
    val rawJson: String = "",
    val message: String = "",
    val usedDemoFallback: Boolean = false
)

data class MarketQuote(
    val marketId: String,
    val marketEn: String,
    val marketBn: String,
    val divisionEn: String,
    val divisionBn: String,
    val minPrice: Double,
    val maxPrice: Double,
    val avgPrice: Double,
    val updatedDate: String,
    val source: String = "Reference" // "Reference" or "Sheets"
) {
    fun marketName(lang: AppLanguage) = if (lang == AppLanguage.BN) marketBn else marketEn
    fun divisionName(lang: AppLanguage) = if (lang == AppLanguage.BN) divisionBn else divisionEn
}

data class MarketCommodity(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val category: String, // CROP, VEG, LIVESTOCK, DAIRY, FISH
    val unitEn: String,
    val unitBn: String,
    val supportsMaund: Boolean = false,
    val prevAvgPrice: Double,
    val history7d: List<Double>,
    val updatedDate: String,
    val source: String = "Reference", // "Reference" or "Sheets"
    val quotes: List<MarketQuote>
) {
    fun name(lang: AppLanguage) = if (lang == AppLanguage.BN) nameBn else nameEn
    fun unit(lang: AppLanguage, asMaund: Boolean = false): String =
        if (asMaund && supportsMaund) {
            if (lang == AppLanguage.BN) "মণ (৪০ কেজি)" else "Maund (40kg)"
        } else {
            if (lang == AppLanguage.BN) unitBn else unitEn
        }

    val avgPrice: Double
        get() = if (quotes.isEmpty()) 0.0 else quotes.map { it.avgPrice }.average()

    val highestQuote: MarketQuote?
        get() = quotes.maxByOrNull { it.avgPrice }

    val lowestQuote: MarketQuote?
        get() = quotes.minByOrNull { it.avgPrice }

    val spread: Double
        get() = ((highestQuote?.avgPrice ?: 0.0) - (lowestQuote?.avgPrice ?: 0.0)).coerceAtLeast(0.0)

    val changePercent: Double
        get() = if (prevAvgPrice <= 0.0) 0.0 else ((avgPrice - prevAvgPrice) / prevAvgPrice) * 100.0
}

const val DEFAULT_GAS_URL =
    "https://script.google.com/macros/s/AKfycby5UixzIEqomwJKQqPHF5HfqaA33cB_ktDhXngHW31kJ29C8MupjrZIEhvFfM5jPEf-/exec"
