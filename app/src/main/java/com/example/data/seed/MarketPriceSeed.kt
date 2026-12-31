package com.example.data.seed

import com.example.data.model.MarketCommodity
import com.example.data.model.MarketQuote
import kotlin.math.roundToInt

data class MarketHubDef(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val divisionEn: String,
    val divisionBn: String
)

object MarketPriceSeed {
    const val BASELINE_DATE = "2026-12-29"

    val hubs: List<MarketHubDef> = listOf(
        MarketHubDef("dhaka_karwan", "Karwan Bazar", "কারওয়ান বাজার", "Dhaka", "ঢাকা"),
        MarketHubDef("dhaka_shyambazar", "Shyambazar", "শ্যামবাজার", "Dhaka", "ঢাকা"),
        MarketHubDef("ctg_reazuddin", "Reazuddin Bazar", "রিয়াজউদ্দিন বাজার", "Chittagong", "চট্টগ্রাম"),
        MarketHubDef("ctg_khatunganj", "Khatunganj", "খাতুনগঞ্জ", "Chittagong", "চট্টগ্রাম"),
        MarketHubDef("raj_shaheb", "Shaheb Bazar", "সাহেব বাজার", "Rajshahi", "রাজশাহী"),
        MarketHubDef("khl_gallamari", "Gallamari Bazar", "গল্লামারী বাজার", "Khulna", "খুলনা"),
        MarketHubDef("bog_mahasthan", "Mahasthan Bazar", "মহাস্থান বাজার", "Bogura", "বগুড়া"),
        MarketHubDef("rng_city", "City Bazar", "সিটি বাজার", "Rangpur", "রংপুর"),
        MarketHubDef("syl_bandar", "Bandar Bazar", "বন্দর বাজার", "Sylhet", "সিলেট"),
        MarketHubDef("bar_port", "Port Road Bazar", "পোর্ট রোড বাজার", "Barishal", "বরিশাল"),
        MarketHubDef("mym_mechhua", "Mechhua Bazar", "মেছুয়া বাজার", "Mymensingh", "ময়মনসিংহ")
    )

    private fun q(
        hubId: String,
        min: Double,
        max: Double,
        date: String = BASELINE_DATE,
        source: String = "Reference"
    ): MarketQuote {
        val hub = hubs.first { it.id == hubId }
        val avg = ((min + max) / 2.0 * 10.0).roundToInt() / 10.0
        return MarketQuote(
            marketId = hub.id,
            marketEn = hub.nameEn,
            marketBn = hub.nameBn,
            divisionEn = hub.divisionEn,
            divisionBn = hub.divisionBn,
            minPrice = min,
            maxPrice = max,
            avgPrice = avg,
            updatedDate = date,
            source = source
        )
    }

    val baselineCommodities: List<MarketCommodity> = listOf(
        // --- CROPS ---
        MarketCommodity(
            id = "rice_miniket",
            nameEn = "Miniket Rice",
            nameBn = "মিনিকেট চাল",
            category = "CROP",
            unitEn = "kg",
            unitBn = "কেজি",
            supportsMaund = true,
            prevAvgPrice = 73.5,
            history7d = listOf(72.0, 72.5, 73.0, 73.2, 73.5, 74.0, 74.5),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_karwan", 74.0, 78.0),
                q("dhaka_shyambazar", 72.0, 76.0),
                q("ctg_khatunganj", 73.0, 77.0),
                q("raj_shaheb", 70.0, 73.0),
                q("khl_gallamari", 72.0, 75.0),
                q("syl_bandar", 76.0, 80.0),
                q("bar_port", 73.0, 76.0)
            )
        ),
        MarketCommodity(
            id = "rice_brri28",
            nameEn = "BRRI-28 Rice",
            nameBn = "ব্রি-২৮ চাল",
            category = "CROP",
            unitEn = "kg",
            unitBn = "কেজি",
            supportsMaund = true,
            prevAvgPrice = 61.0,
            history7d = listOf(60.0, 60.5, 60.5, 61.0, 61.0, 60.8, 60.6),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_karwan", 60.0, 64.0),
                q("dhaka_shyambazar", 59.0, 62.0),
                q("ctg_khatunganj", 60.0, 63.0),
                q("rng_city", 57.0, 60.0),
                q("bog_mahasthan", 58.0, 61.0),
                q("mym_mechhua", 58.0, 61.0),
                q("syl_bandar", 62.0, 65.0)
            )
        ),
        MarketCommodity(
            id = "mustard_seed",
            nameEn = "Mustard Oilseed",
            nameBn = "সরিষা (শুকনো)",
            category = "CROP",
            unitEn = "kg",
            unitBn = "কেজি",
            supportsMaund = true,
            prevAvgPrice = 104.0,
            history7d = listOf(102.0, 102.5, 103.0, 103.5, 104.0, 105.0, 106.0),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_shyambazar", 106.0, 112.0),
                q("ctg_khatunganj", 108.0, 114.0),
                q("raj_shaheb", 100.0, 105.0),
                q("bog_mahasthan", 98.0, 104.0),
                q("rng_city", 97.0, 102.0),
                q("mym_mechhua", 102.0, 108.0)
            )
        ),
        MarketCommodity(
            id = "lentil_deshi",
            nameEn = "Deshi Lentil (Masoor)",
            nameBn = "দেশি মসুর ডাল",
            category = "CROP",
            unitEn = "kg",
            unitBn = "কেজি",
            supportsMaund = true,
            prevAvgPrice = 132.0,
            history7d = listOf(130.0, 130.5, 131.0, 131.5, 132.0, 132.0, 131.5),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_karwan", 130.0, 138.0),
                q("ctg_khatunganj", 128.0, 135.0),
                q("raj_shaheb", 126.0, 132.0),
                q("khl_gallamari", 129.0, 135.0),
                q("syl_bandar", 134.0, 140.0),
                q("bar_port", 130.0, 136.0)
            )
        ),

        // --- VEGETABLES ---
        MarketCommodity(
            id = "potato_diamond",
            nameEn = "Potato (Diamond)",
            nameBn = "আলু (ডায়মন্ড)",
            category = "VEG",
            unitEn = "kg",
            unitBn = "কেজি",
            supportsMaund = true,
            prevAvgPrice = 44.0,
            history7d = listOf(48.0, 46.5, 45.5, 45.0, 44.0, 42.5, 41.0),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_karwan", 40.0, 44.0),
                q("dhaka_shyambazar", 38.0, 42.0),
                q("ctg_reazuddin", 42.0, 46.0),
                q("bog_mahasthan", 34.0, 38.0),
                q("rng_city", 33.0, 37.0),
                q("khl_gallamari", 40.0, 44.0),
                q("syl_bandar", 44.0, 48.0)
            )
        ),
        MarketCommodity(
            id = "onion_deshi",
            nameEn = "Deshi Onion",
            nameBn = "দেশি পেঁয়াজ",
            category = "VEG",
            unitEn = "kg",
            unitBn = "কেজি",
            supportsMaund = true,
            prevAvgPrice = 78.0,
            history7d = listOf(84.0, 82.0, 81.0, 79.5, 78.0, 76.5, 75.0),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_shyambazar", 72.0, 78.0),
                q("dhaka_karwan", 75.0, 80.0),
                q("ctg_khatunganj", 74.0, 79.0),
                q("raj_shaheb", 68.0, 74.0),
                q("bog_mahasthan", 70.0, 75.0),
                q("syl_bandar", 78.0, 84.0),
                q("bar_port", 74.0, 80.0)
            )
        ),
        MarketCommodity(
            id = "green_chili",
            nameEn = "Green Chili",
            nameBn = "কাঁচামরিচ",
            category = "VEG",
            unitEn = "kg",
            unitBn = "কেজি",
            supportsMaund = true,
            prevAvgPrice = 112.0,
            history7d = listOf(96.0, 100.0, 105.0, 108.0, 112.0, 116.0, 120.0),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_karwan", 118.0, 132.0),
                q("ctg_reazuddin", 122.0, 136.0),
                q("bog_mahasthan", 96.0, 108.0),
                q("raj_shaheb", 104.0, 114.0),
                q("khl_gallamari", 115.0, 126.0),
                q("syl_bandar", 128.0, 142.0),
                q("mym_mechhua", 108.0, 118.0)
            )
        ),
        MarketCommodity(
            id = "tomato_ripe",
            nameEn = "Ripe Tomato",
            nameBn = "পাকা টমেটো",
            category = "VEG",
            unitEn = "kg",
            unitBn = "কেজি",
            supportsMaund = true,
            prevAvgPrice = 56.0,
            history7d = listOf(64.0, 62.0, 60.0, 58.0, 56.0, 53.0, 51.0),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_karwan", 50.0, 56.0),
                q("ctg_reazuddin", 52.0, 58.0),
                q("raj_shaheb", 42.0, 48.0),
                q("bog_mahasthan", 40.0, 46.0),
                q("rng_city", 42.0, 48.0),
                q("syl_bandar", 56.0, 64.0)
            )
        ),

        // --- LIVESTOCK & POULTRY ---
        MarketCommodity(
            id = "broiler_chicken",
            nameEn = "Broiler Chicken (Live)",
            nameBn = "ব্রয়লার মুরগি (জীবন্ত)",
            category = "LIVESTOCK",
            unitEn = "kg",
            unitBn = "কেজি",
            supportsMaund = false,
            prevAvgPrice = 178.0,
            history7d = listOf(172.0, 174.0, 175.0, 176.5, 178.0, 181.0, 183.0),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_karwan", 182.0, 190.0),
                q("ctg_reazuddin", 180.0, 188.0),
                q("mym_mechhua", 174.0, 182.0),
                q("bog_mahasthan", 172.0, 180.0),
                q("raj_shaheb", 175.0, 183.0),
                q("khl_gallamari", 178.0, 186.0),
                q("syl_bandar", 186.0, 194.0)
            )
        ),
        MarketCommodity(
            id = "sonali_chicken",
            nameEn = "Sonali Chicken (Live)",
            nameBn = "সোনালি মুরগি (জীবন্ত)",
            category = "LIVESTOCK",
            unitEn = "kg",
            unitBn = "কেজি",
            supportsMaund = false,
            prevAvgPrice = 285.0,
            history7d = listOf(278.0, 280.0, 282.0, 284.0, 285.0, 289.0, 292.0),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_karwan", 290.0, 305.0),
                q("ctg_reazuddin", 292.0, 306.0),
                q("mym_mechhua", 275.0, 290.0),
                q("bog_mahasthan", 270.0, 284.0),
                q("raj_shaheb", 278.0, 292.0),
                q("syl_bandar", 298.0, 312.0),
                q("bar_port", 282.0, 296.0)
            )
        ),
        MarketCommodity(
            id = "beef_wholesale",
            nameEn = "Beef (Fresh Wholesale)",
            nameBn = "গরুর মাংস",
            category = "LIVESTOCK",
            unitEn = "kg",
            unitBn = "কেজি",
            supportsMaund = false,
            prevAvgPrice = 735.0,
            history7d = listOf(730.0, 730.0, 732.0, 735.0, 735.0, 738.0, 740.0),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_karwan", 730.0, 760.0),
                q("ctg_reazuddin", 750.0, 780.0),
                q("raj_shaheb", 700.0, 730.0),
                q("rng_city", 690.0, 720.0),
                q("khl_gallamari", 710.0, 740.0),
                q("syl_bandar", 760.0, 790.0)
            )
        ),
        MarketCommodity(
            id = "goat_mutton",
            nameEn = "Mutton (Goat)",
            nameBn = "খাসির মাংস",
            category = "LIVESTOCK",
            unitEn = "kg",
            unitBn = "কেজি",
            supportsMaund = false,
            prevAvgPrice = 1080.0,
            history7d = listOf(1070.0, 1075.0, 1075.0, 1080.0, 1080.0, 1085.0, 1090.0),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_karwan", 1080.0, 1140.0),
                q("ctg_reazuddin", 1100.0, 1150.0),
                q("raj_shaheb", 1020.0, 1080.0),
                q("khl_gallamari", 1050.0, 1100.0),
                q("syl_bandar", 1100.0, 1160.0),
                q("bar_port", 1040.0, 1090.0)
            )
        ),

        // --- DAIRY & EGGS ---
        MarketCommodity(
            id = "farm_eggs",
            nameEn = "Farm Eggs (Brown)",
            nameBn = "ফার্মের ডিম (লাল)",
            category = "DAIRY",
            unitEn = "hali (4 pcs)",
            unitBn = "হালি (৪টি)",
            supportsMaund = false,
            prevAvgPrice = 48.0,
            history7d = listOf(49.5, 49.0, 48.8, 48.2, 48.0, 47.4, 46.8),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_karwan", 46.0, 48.0),
                q("ctg_reazuddin", 47.0, 49.0),
                q("mym_mechhua", 44.0, 46.0),
                q("bog_mahasthan", 44.0, 46.0),
                q("raj_shaheb", 45.0, 47.0),
                q("khl_gallamari", 46.0, 48.0),
                q("syl_bandar", 48.0, 50.0)
            )
        ),
        MarketCommodity(
            id = "cow_milk",
            nameEn = "Fresh Cow Milk",
            nameBn = "খাঁটি গরুর দুধ",
            category = "DAIRY",
            unitEn = "liter",
            unitBn = "লিটার",
            supportsMaund = false,
            prevAvgPrice = 76.0,
            history7d = listOf(75.0, 75.0, 75.5, 76.0, 76.0, 76.5, 77.0),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_karwan", 78.0, 84.0),
                q("ctg_reazuddin", 80.0, 86.0),
                q("raj_shaheb", 68.0, 74.0),
                q("bog_mahasthan", 66.0, 72.0),
                q("khl_gallamari", 72.0, 78.0),
                q("syl_bandar", 82.0, 88.0),
                q("bar_port", 70.0, 76.0)
            )
        ),

        // --- FISH ---
        MarketCommodity(
            id = "rui_fish",
            nameEn = "Rui Fish (1.5–2 kg)",
            nameBn = "রুই মাছ (মাঝারি)",
            category = "FISH",
            unitEn = "kg",
            unitBn = "কেজি",
            supportsMaund = false,
            prevAvgPrice = 345.0,
            history7d = listOf(338.0, 340.0, 342.0, 344.0, 345.0, 348.0, 352.0),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_karwan", 345.0, 375.0),
                q("ctg_reazuddin", 355.0, 385.0),
                q("mym_mechhua", 320.0, 345.0),
                q("raj_shaheb", 330.0, 355.0),
                q("khl_gallamari", 335.0, 360.0),
                q("bar_port", 325.0, 350.0),
                q("syl_bandar", 360.0, 390.0)
            )
        ),
        MarketCommodity(
            id = "pangas_fish",
            nameEn = "Pangas Fish",
            nameBn = "পাঙ্গাস মাছ",
            category = "FISH",
            unitEn = "kg",
            unitBn = "কেজি",
            supportsMaund = false,
            prevAvgPrice = 186.0,
            history7d = listOf(188.0, 188.0, 187.0, 186.5, 186.0, 184.0, 182.0),
            updatedDate = BASELINE_DATE,
            quotes = listOf(
                q("dhaka_karwan", 180.0, 195.0),
                q("ctg_reazuddin", 185.0, 200.0),
                q("mym_mechhua", 162.0, 178.0),
                q("bog_mahasthan", 168.0, 182.0),
                q("khl_gallamari", 174.0, 188.0),
                q("bar_port", 172.0, 186.0),
                q("syl_bandar", 188.0, 202.0)
            )
        )
    )
}
