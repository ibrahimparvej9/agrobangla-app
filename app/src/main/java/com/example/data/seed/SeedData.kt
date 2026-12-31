package com.example.data.seed

import com.example.data.model.*

object SeedData {

    val bangladeshDivisions: List<DivisionOption> = listOf(
        DivisionOption(
            "Dhaka", "ঢাকা", listOf(
                DistrictOption("Dhaka", "ঢাকা", listOf(
                    UpazilaOption("Savar", "সাভার"),
                    UpazilaOption("Dhamrai", "ধামরাই"),
                    UpazilaOption("Keraniganj", "কেরানীগঞ্জ"),
                    UpazilaOption("Dohar", "দোহার")
                )),
                DistrictOption("Gazipur", "গাজীপুর", listOf(
                    UpazilaOption("Sreepur", "শ্রীপুর"),
                    UpazilaOption("Kaliakair", "কালিয়াকৈর"),
                    UpazilaOption("Kapasia", "কাপাসিয়া"),
                    UpazilaOption("Kaliganj", "কালীগঞ্জ")
                )),
                DistrictOption("Narayanganj", "নারায়ণগঞ্জ", listOf(
                    UpazilaOption("Sonargaon", "সোনারগাঁও"),
                    UpazilaOption("Rupganj", "রূপগঞ্জ"),
                    UpazilaOption("Araihazar", "আড়াইহাজার")
                )),
                DistrictOption("Tangail", "টাঙ্গাইল", listOf(
                    UpazilaOption("Madhupur", "মধুপুর"),
                    UpazilaOption("Sakhipur", "সখীপুর"),
                    UpazilaOption("Kalihati", "কালিহাতী")
                )),
                DistrictOption("Narsingdi", "নরসিংদী", listOf(
                    UpazilaOption("Shibpur", "শিবপুর"),
                    UpazilaOption("Raipura", "রায়পুরা"),
                    UpazilaOption("Belabo", "বেলাবো")
                ))
            )
        ),
        DivisionOption(
            "Chattogram", "চট্টগ্রাম", listOf(
                DistrictOption("Chattogram", "চট্টগ্রাম", listOf(
                    UpazilaOption("Patiya", "পটিয়া"),
                    UpazilaOption("Raozan", "রাউজান"),
                    UpazilaOption("Mirsharai", "মীরসরাই"),
                    UpazilaOption("Sitakunda", "সীতাকুণ্ড")
                )),
                DistrictOption("Cumilla", "কুমিল্লা", listOf(
                    UpazilaOption("Daudkandi", "দাউদকান্দি"),
                    UpazilaOption("Chandina", "চান্দিনা"),
                    UpazilaOption("Laksam", "লাকসাম"),
                    UpazilaOption("Muradnagar", "মুরাদনগর")
                )),
                DistrictOption("Noakhali", "নোয়াখালী", listOf(
                    UpazilaOption("Subarnachar", "সুবর্ণচর"),
                    UpazilaOption("Begumganj", "বেগমগঞ্জ"),
                    UpazilaOption("Hatiya", "হাতিয়া")
                )),
                DistrictOption("Cox's Bazar", "কক্সবাজার", listOf(
                    UpazilaOption("Chakaria", "চকরিয়া"),
                    UpazilaOption("Ramu", "রামু"),
                    UpazilaOption("Teknaf", "টেকনাফ")
                ))
            )
        ),
        DivisionOption(
            "Rajshahi", "রাজশাহী", listOf(
                DistrictOption("Rajshahi", "রাজশাহী", listOf(
                    UpazilaOption("Godagari", "গোদাগাড়ী"),
                    UpazilaOption("Paba", "পবা"),
                    UpazilaOption("Bagha", "বাঘা"),
                    UpazilaOption("Charghat", "চারঘাট")
                )),
                DistrictOption("Bogura", "বগুড়া", listOf(
                    UpazilaOption("Shibganj", "শিবগঞ্জ"),
                    UpazilaOption("Sherpur", "শেরপুর"),
                    UpazilaOption("Sariakandi", "সারিয়াকান্দি")
                )),
                DistrictOption("Naogaon", "নওগাঁ", listOf(
                    UpazilaOption("Sapahar", "সাপাহার"),
                    UpazilaOption("Porsha", "পোরশা"),
                    UpazilaOption("Mohadevpur", "মহাদেবপুর")
                )),
                DistrictOption("Natore", "নাটোর", listOf(
                    UpazilaOption("Singra", "সিংড়া"),
                    UpazilaOption("Lalpur", "লালপুর"),
                    UpazilaOption("Baraigram", "বড়াইগ্রাম")
                ))
            )
        ),
        DivisionOption(
            "Khulna", "খুলনা", listOf(
                DistrictOption("Khulna", "খুলনা", listOf(
                    UpazilaOption("Dumuria", "ডুমুরিয়া"),
                    UpazilaOption("Batiaghata", "বটিয়াঘাটা"),
                    UpazilaOption("Paikgachha", "পাইকগাছা")
                )),
                DistrictOption("Jashore", "যশোর", listOf(
                    UpazilaOption("Jhikargachha", "ঝিকরগাছা"),
                    UpazilaOption("Keshabpur", "কেশবপুর"),
                    UpazilaOption("Manirampur", "মণিরামপুর")
                )),
                DistrictOption("Satkhira", "সাতক্ষীরা", listOf(
                    UpazilaOption("Shyamnagar", "শ্যামনগর"),
                    UpazilaOption("Tala", "তালা"),
                    UpazilaOption("Kalaroa", "কলারোয়া")
                )),
                DistrictOption("Kushtia", "কুষ্টিয়া", listOf(
                    UpazilaOption("Kumarkhali", "কুমারখালী"),
                    UpazilaOption("Mirpur", "মিরপুর"),
                    UpazilaOption("Bheramara", "ভেড়ামারা")
                ))
            )
        ),
        DivisionOption(
            "Barishal", "বরিশাল", listOf(
                DistrictOption("Barishal", "বরিশাল", listOf(
                    UpazilaOption("Bakerganj", "বাকেরগঞ্জ"),
                    UpazilaOption("Babuganj", "বাবুগঞ্জ"),
                    UpazilaOption("Banaripara", "বানারীপাড়া")
                )),
                DistrictOption("Patuakhali", "পটুয়াখালী", listOf(
                    UpazilaOption("Kalapara", "কলাপাড়া"),
                    UpazilaOption("Galachipa", "গলাচিপা"),
                    UpazilaOption("Bauphal", "বাউফল")
                )),
                DistrictOption("Bhola", "ভোলা", listOf(
                    UpazilaOption("Char Fasson", "চরফ্যাশন"),
                    UpazilaOption("Lalmohan", "লালমোহন"),
                    UpazilaOption("Daulatkhan", "দৌলতখান")
                ))
            )
        ),
        DivisionOption(
            "Sylhet", "সিলেট", listOf(
                DistrictOption("Sylhet", "সিলেট", listOf(
                    UpazilaOption("Beanibazar", "বিয়ানীবাজার"),
                    UpazilaOption("Golapganj", "গোলাপগঞ্জ"),
                    UpazilaOption("Jaintiapur", "জৈন্তাপুর")
                )),
                DistrictOption("Moulvibazar", "মৌলভীবাজার", listOf(
                    UpazilaOption("Sreemangal", "শ্রীমঙ্গল"),
                    UpazilaOption("Kamalganj", "কমলগঞ্জ"),
                    UpazilaOption("Kulaura", "কুলাউড়া")
                )),
                DistrictOption("Habiganj", "হবিগঞ্জ", listOf(
                    UpazilaOption("Chunarughat", "চুনারুঘাট"),
                    UpazilaOption("Madhabpur", "মাধবপুর"),
                    UpazilaOption("Bahubal", "বাহুবল")
                ))
            )
        ),
        DivisionOption(
            "Rangpur", "রংপুর", listOf(
                DistrictOption("Rangpur", "রংপুর", listOf(
                    UpazilaOption("Mithapukur", "মিঠাপুকুর"),
                    UpazilaOption("Pirganj", "পীরগঞ্জ"),
                    UpazilaOption("Badarganj", "বদরগঞ্জ")
                )),
                DistrictOption("Dinajpur", "দিনাজপুর", listOf(
                    UpazilaOption("Birganj", "বীরগঞ্জ"),
                    UpazilaOption("Fulbari", "ফুলবাড়ী"),
                    UpazilaOption("Parbatipur", "পার্বতীপুর")
                )),
                DistrictOption("Gaibandha", "গাইবান্ধা", listOf(
                    UpazilaOption("Gobindaganj", "গোবিন্দগঞ্জ"),
                    UpazilaOption("Sundarganj", "সুন্দরগঞ্জ"),
                    UpazilaOption("Palashbari", "পলাশবাড়ী")
                ))
            )
        ),
        DivisionOption(
            "Mymensingh", "ময়মনসিংহ", listOf(
                DistrictOption("Mymensingh", "ময়মনসিংহ", listOf(
                    UpazilaOption("Trishal", "ত্রিশাল"),
                    UpazilaOption("Bhaluka", "ভালুকা"),
                    UpazilaOption("Muktagachha", "মুক্তাগাছা")
                )),
                DistrictOption("Jamalpur", "জামালপুর", listOf(
                    UpazilaOption("Sarishabari", "সরিষাবাড়ী"),
                    UpazilaOption("Islampur", "ইসলামপুর"),
                    UpazilaOption("Dewanganj", "দেওয়ানগঞ্জ")
                )),
                DistrictOption("Netrokona", "নেত্রকোণা", listOf(
                    UpazilaOption("Durgapur", "দুর্গাপুর"),
                    UpazilaOption("Kendua", "কেন্দুয়া"),
                    UpazilaOption("Mohanganj", "মোহনগঞ্জ")
                ))
            )
        )
    )

    val categories: List<AgroCategory> = listOf(
        AgroCategory("poultry", "Poultry", "পোল্ট্রি",
            "Broiler, Layer, and Sonali poultry farming with biosecurity.",
            "ব্রয়লার, লেয়ার ও সোনালী মুরগি পালন ও জৈব-নিরাপত্তা।",
            "Maintain dry litter, clean drinker lines daily, keep brooding at 32–35°C in week 1, and strictly follow Ranikhet/Gumboro vaccine schedule.",
            "শুষ্ক লিটার রাখুন, প্রতিদিন পানির পাত্র পরিষ্কার করুন, প্রথম সপ্তাহে ৩২–৩৫°সে তাপমাত্রা বজায় রাখুন এবং রানীক্ষেত ও গামবোরো টিকা নিশ্চিত করুন।",
            "Extra ventilation & electrolytes needed during hot summer months.",
            "গরমকালে অতিরিক্ত বায়ুচলাচল ও ইলেকট্রোলাইট স্যালাইন ব্যবহার করুন।",
            "18–26%", "poultry", 0xFFD97706, listOf(
                SubCategoryItem("broiler", "Broiler", "ব্রয়লার"),
                SubCategoryItem("layer", "Layer", "লেয়ার"),
                SubCategoryItem("sonali", "Sonali", "সোনালী"),
                SubCategoryItem("hatchery", "Hatchery", "হ্যাচারি")
            )),
        AgroCategory("dairy", "Dairy", "ডেইরি",
            "Commercial milk production, cow comfort, and silage nutrition.",
            "বাণিজ্যিক দুগ্ধ উৎপাদন, গাভী পরিচর্যা ও সাইলেজ পুষ্টি।",
            "Provide 40–60L clean water daily, balance green fodder with concentrate, sanitize udders pre/post milking, and track heat cycles.",
            "দৈনিক ৪০–৬০ লিটার পরিষ্কার পানি, পর্যাপ্ত কাঁচা ঘাস ও দানাদার খাদ্য দিন, দোহনের আগে ও পরে ওলান জীবাণুমুক্ত করুন।",
            "Deworm before monsoon and vaccinate against FMD & Anthrax.",
            "বর্ষার আগে কৃমিনাশক এবং ক্ষুরারোগ ও তড়কা টিকা প্রদান করুন।",
            "20–30%", "dairy", 0xFF0284C7, listOf(
                SubCategoryItem("milk_cow", "Milk Cow", "দুগ্ধবতী গাভী"),
                SubCategoryItem("calf_care", "Calf Care", "বাছুর পরিচর্যা"),
                SubCategoryItem("milk_proc", "Milk Chilling", "দুধ সংরক্ষণ")
            )),
        AgroCategory("cattle", "Cattle", "গরু মোটাতাজাকরণ",
            "Healthy beef cattle fattening with balanced rations.",
            "সুষম খাদ্যে স্বাস্থ্যসম্মত গরু মোটাতাজাকরণ।",
            "Target 2–3% dry matter intake of body weight using urea-treated straw, green Napier grass, and mustard oil cake without harmful steroids.",
            "স্টেরয়েডমুক্ত উপায়ে দৈহিক ওজনের ২–৩% শুষ্ক খাদ্য, নেপিয়ার ঘাস ও খৈল দিয়ে সুস্থ মোটাতাজাকরণ করুন।",
            "Peak market demand aligns 4–6 months ahead of Eid-ul-Adha.",
            "ঈদুল আজহার ৪–৬ মাস আগে ক্রয় ও পুষ্টি পরিকল্পনা করুন।",
            "22–32%", "cattle", 0xFF9A3412, listOf(
                SubCategoryItem("fattening", "Beef Fattening", "মোটাতাজাকরণ"),
                SubCategoryItem("native_breed", "Deshi / Shahiwal", "দেশি / শাহীওয়াল"),
                SubCategoryItem("bull_care", "Bull Breeding", "ষাঁড় প্রজনন")
            )),
        AgroCategory("goat_sheep", "Goat & Sheep", "ছাগল ও ভেড়া",
            "Black Bengal goat & Garole sheep semi-intensive sheds.",
            "ব্ল্যাক বেঙ্গল ছাগল ও ভেড়া পালনের আধুনিক মাচা পদ্ধতি।",
            "Raise slatted floors 3 feet above ground to stay dry and parasite-free. Provide PPR vaccination at 4 months of age.",
            "মাটির ৩ ফুট উপরে মাচা ঘর তৈরি করুন যাতে পরজীবী কম হয়। ৪ মাস বয়সে পিপিআর টিকা নিশ্চিত করুন।",
            "Protect kids from cold drafts and damp bedding during winter & rain.",
            "শীত ও বর্ষায় বাচ্চাদের ঠান্ডা বাতাস ও ভেজা স্থান থেকে রক্ষা করুন।",
            "25–38%", "goat", 0xFF7C3AED, listOf(
                SubCategoryItem("black_bengal", "Black Bengal", "ব্ল্যাক বেঙ্গল"),
                SubCategoryItem("jamunapari", "Jamunapari", "যমুনাপাড়ি"),
                SubCategoryItem("sheep", "Garole Sheep", "গাড়ল ভেড়া")
            )),
        AgroCategory("fish", "Fish", "মৎস্য চাষ",
            "Pond aquaculture for carp, pangas, tilapia, and shrimp.",
            "রুই, কাতলা, পাঙাশ, তেলাপিয়া ও চিংড়ি চাষ।",
            "Monitor pH (7.2–8.5) and dissolved oxygen (>5 mg/L). Apply lime before stocking and split floating feed into morning & afternoon.",
            "পানির pH ৭.২–৮.৫ ও অক্সিজেন ৫ মি.গ্রা./লি. এর উপরে রাখুন। পোনা ছাড়ার আগে চুন প্রয়োগ করুন।",
            "Watch ammonia spikes in cloudy humid weather; keep aerators ready.",
            "মেঘলা ও গুমোট আবহাওয়ায় এয়ারেটর প্রস্তুত রাখুন।",
            "24–40%", "fish", 0xFF0E7490, listOf(
                SubCategoryItem("carp", "Carp Polyculture", "মিশ্র কার্প চাষ"),
                SubCategoryItem("tilapia", "Tilapia / Pangas", "তেলাপিয়া / পাঙাশ"),
                SubCategoryItem("shrimp", "Shrimp / Prawn", "চিংড়ি / গলদা"),
                SubCategoryItem("biofloc", "Biofloc", "বায়োফ্লক")
            )),
        AgroCategory("duck", "Duck", "হাঁস পালন",
            "Free-range & shed farming for Khaki Campbell & Jinding.",
            "খাকি ক্যাম্পবেল ও জেন্ডিং হাঁসের মুক্ত ও শেড পদ্ধতিতে চাষ।",
            "Keep dry bedding inside night shelters while allowing foraging access. Vaccinate against Duck Plague and Duck Cholera.",
            "রাতের আশ্রয়ে শুষ্ক বিছানা রাখুন এবং ডাক প্লেগ ও ডাক কলেরা টিকা সময়মতো দিন।",
            "Ideal for haor, beel, and post-harvest paddy wetlands.",
            "হাওর, বিল ও ধান কাটার পর পতিত জমিতে হাঁস পালন অত্যন্ত লাভজনক।",
            "20–30%", "duck", 0xFF0D9488, listOf(
                SubCategoryItem("campbell", "Khaki Campbell", "খাকি ক্যাম্পবেল"),
                SubCategoryItem("jinding", "Jinding", "জেন্ডিং"),
                SubCategoryItem("muscovy", "Muscovy", "চিনা হাঁস")
            )),
        AgroCategory("quail_bird", "Quail & Bird", "কোয়েল ও পাখি",
            "Fast-return quail, pigeon, and turkey micro-farms.",
            "স্বল্প পুঁজিতে কোয়েল, কবুতর ও টার্কি পালন।",
            "Ensure 16 hours of gentle lighting for egg layers and keep cages draft-free with 24% protein starter mash.",
            "ডিম পাড়া কোয়েলের জন্য দৈনিক ১৬ ঘণ্টা আলো এবং ২৪% প্রোটিনযুক্ত স্টার্টার খাদ্য দিন।",
            "Quick 42-day meat cycle provides rapid cash flow year-round.",
            "মাত্র ৪২ দিনে বাজারজাত করা যায় বলে সারা বছর নগদ প্রবাহ থাকে।",
            "28–42%", "bird", 0xFFEA580C, listOf(
                SubCategoryItem("quail", "Japanese Quail", "জাপানি কোয়েল"),
                SubCategoryItem("pigeon", "Fancy Pigeon", "কবুতর"),
                SubCategoryItem("turkey", "Turkey", "টার্কি")
            )),
        AgroCategory("crop", "Crop", "শস্য উৎপাদন",
            "Rice, wheat, maize, potato, jute, and oilseeds.",
            "ধান, গম, ভুট্টা, আলু, পাট ও তৈলবীজ চাষ।",
            "Use certified seeds, soil-test based balanced NPK + zinc/boron, and Alternate Wetting & Drying (AWD) irrigation for Boro rice.",
            "প্রত্যয়িত বীজ, মাটি পরীক্ষার ভিত্তিতে সার এবং বোরো ধানে এডব্লিউডি সেচ পদ্ধতি ব্যবহার করুন।",
            "Rotate legumes after cereals to naturally replenish soil nitrogen.",
            "মাটির উর্বরতা ধরে রাখতে শস্যের পর ডাল জাতীয় ফসল চাষ করুন।",
            "20–35%", "crop", 0xFF15803D, listOf(
                SubCategoryItem("rice", "Paddy / Rice", "ধান"),
                SubCategoryItem("maize", "Maize / Wheat", "ভুট্টা / গম"),
                SubCategoryItem("potato", "Potato", "আলু"),
                SubCategoryItem("jute", "Jute / Pulse", "পাট / ডাল")
            )),
        AgroCategory("vegetable", "Vegetable", "সবজি চাষ",
            "High-value seasonal, off-season, and polyhouse vegetables.",
            "মৌসুমি, অমৌসুমি ও পলিহাউজ সবজি চাষ।",
            "Install pheromone traps & yellow sticky sheets to cut chemical sprays by 60% and use raised mulched beds for drainage.",
            "ফেরোমন ফাঁদ ও হলুদ আঠালো ফাঁদ ব্যবহার করে রাসায়নিক স্প্রে কমান এবং মালচিং বেডে চাষ করুন।",
            "Off-season tomato, capsicum, and summer cauliflower fetch 2x prices.",
            "অমৌসুমি টমেটো, ক্যাপসিকাম ও ফুলকপিতে দ্বিগুণ বাজারদর মেলে।",
            "30–55%", "vegetable", 0xFF16A34A, listOf(
                SubCategoryItem("leafy", "Leafy Greens", "শাকসবজি"),
                SubCategoryItem("gourd", "Gourds / Creeper", "লতানো সবজি"),
                SubCategoryItem("high_value", "Capsicum / Tomato", "টমেটো / ক্যাপসিকাম")
            )),
        AgroCategory("organic", "Organic", "জৈব কৃষি",
            "Chemical-free GAP certified crops and natural pest control.",
            "রাসায়নিকমুক্ত নিরাপদ ও জৈব ফসল উৎপাদন।",
            "Build soil humus using vermicompost, Trichoderma, and neem oil emulsions. Document buffer zones for buyer trust.",
            "ভার্মিকম্পোস্ট, ট্রাইকোডার্মা ও নিম তেল ব্যবহার করুন এবং নিরাপদ উৎপাদনের রেকর্ড রাখুন।",
            "Target urban subscription boxes and organic retail hubs.",
            "শহরের নিরাপদ খাদ্য বাজার ও অনলাইন ক্রেতাদের সাথে সরাসরি যুক্ত হোন।",
            "28–45%", "organic", 0xFF2E7D32, listOf(
                SubCategoryItem("gap_crop", "Safe GAP Crops", "নিরাপদ ফসল"),
                SubCategoryItem("bio_pest", "Bio-Pesticides", "জৈব বালাইনাশক"),
                SubCategoryItem("organic_fruit", "Organic Fruits", "জৈব ফল")
            )),
        AgroCategory("compost", "Compost & Fertilizer", "কম্পোস্ট ও সার",
            "Vermicompost, tricho-compost, and biochar production.",
            "কেঁচো সার, ট্রাইকো-কম্পোস্ট ও জৈব সার উৎপাদন।",
            "Keep composting beds shaded at 55–65% moisture using cow dung and chopped dry leaves; harvest dark crumbly castings in 45 days.",
            "ছায়াযুক্ত স্থানে ৫৫–৬৫% আর্দ্রতায় গোবর ও পচা পাতা দিয়ে কেঁচো সার ৪৫ দিনে সংগ্রহ করুন।",
            "Bundle packaged compost with urban rooftop gardeners.",
            "ছাদবাগানীদের জন্য ৫ কেজি ও ১০ কেজির প্যাকেজিং ভালো বিক্রি হয়।",
            "35–60%", "compost", 0xFF65A30D, listOf(
                SubCategoryItem("vermi", "Vermicompost", "কেঁচো সার"),
                SubCategoryItem("tricho", "Tricho-Compost", "ট্রাইকো-কম্পোস্ট"),
                SubCategoryItem("liquid_bio", "Liquid Bio-Fertilizer", "তরল জৈব সার")
            )),
        AgroCategory("smart_agri", "Smart Agriculture", "স্মার্ট কৃষি",
            "IoT soil sensors, drip irrigation, and weather-driven farming.",
            "আইওটি সেন্সর, ড্রিপ সেচ ও আধুনিক কৃষি প্রযুক্তি।",
            "Automate drip schedules based on root-zone moisture thresholds to save 45% water and boost fertilizer efficiency.",
            "মাটির আর্দ্রতা সেন্সরের মাধ্যমে ড্রিপ সেচ দিলে ৪৫% পর্যন্ত পানি সাশ্রয় হয়।",
            "Combine weather forecast alerts with preventive fungicide timing.",
            "আবহাওয়ার পূর্বাভাস দেখে রোগবালাইয়ের আগাম ব্যবস্থা নিন।",
            "22–38%", "smart", 0xFF2563EB, listOf(
                SubCategoryItem("drip", "Drip Irrigation", "ড্রিপ সেচ"),
                SubCategoryItem("iot", "Soil & IoT Sensors", "আইওটি সেন্সর"),
                SubCategoryItem("drone", "Drone Spraying", "ড্রোন স্প্রে")
            )),
        AgroCategory("hydroponics", "Hydroponics", "হাইড্রোপনিক্স",
            "Soilless NFT, Dutch bucket, and rooftop urban greens.",
            "মাটিবিহীন এনএফটি, ডাচ বাকেট ও ছাদকৃষি।",
            "Maintain nutrient EC (1.2–2.2 mS/cm) and pH (5.8–6.4) daily. Sanitize reservoirs every 2 weeks to prevent root rot.",
            "নিউট্রিয়েন্ট ইসি ১.২–২.২ এবং pH ৫.৮–৬.৪ বজায় রাখুন এবং ২ সপ্তাহ পরপর ট্যাংক পরিষ্কার করুন।",
            "Ideal for lettuce, basil, cherry tomato, and strawberry.",
            "লেট্যুস, বেসিল, চেরি টমেটো ও স্ট্রবেরির জন্য অত্যন্ত উপযোগী।",
            "30–50%", "hydroponics", 0xFF0891B2, listOf(
                SubCategoryItem("nft", "NFT Leafy Greens", "এনএফটি পদ্ধতি"),
                SubCategoryItem("dutch_bucket", "Dutch Bucket", "ডাচ বাকেট"),
                SubCategoryItem("aquaponics", "Aquaponics", "অ্যাকোয়াপনিক্স")
            )),
        AgroCategory("farm_mgmt", "Farm Management", "খামার ব্যবস্থাপনা",
            "Accounting, inventory, SOPs, and profitability coaching.",
            "হিসাবরক্ষণ, মজুদ, SOP ও লাভ-ক্ষতি বিশ্লেষণ।",
            "Record daily feed, labor, medicine, and sales separately per batch so you can pinpoint exact cost-per-kg output.",
            "প্রতিটি ব্যাচের খাদ্য, ওষুধ, শ্রম ও বিক্রির হিসাব আলাদা রাখুন যাতে প্রকৃত উৎপাদন খরচ বোঝা যায়।",
            "Review cash flow & dues every Friday to prevent bad debts.",
            "বকেয়া আদায় ও নগদ প্রবাহ ঠিক রাখতে প্রতি সপ্তাহে হিসাব মেলান।",
            "15–25%", "management", 0xFF475569, listOf(
                SubCategoryItem("accounting", "Farm Accounting", "খামার হিসাব"),
                SubCategoryItem("sop", "Biosecurity SOP", "জৈব-নিরাপত্তা SOP"),
                SubCategoryItem("staff_kpi", "Labor Planning", "শ্রম ব্যবস্থাপনা")
            )),
        AgroCategory("apiculture", "Apiculture & Honey", "মৌমাছি ও মধু",
            "Box beekeeping for mustard, lychee, and black seed honey.",
            "সরিষা, লিচু ও কালোজিরা ফুলের খাঁটি মধু চাষ।",
            "Inspect frames every 7–10 days during nectar flow, avoid overheating boxes, and harvest only capped ripe honeycombs.",
            "ফুলের মৌসুমে ৭–১০ দিন পরপর বাক্স পরীক্ষা করুন এবং সিলকৃত পাকা মধু সংগ্রহ করুন।",
            "Migrate hives to mustard fields (Dec–Jan) and lychee orchards (Mar).",
            "ডিসেম্বর–জানুয়ারিতে সরিষা ও মার্চে লিচু বাগানে মৌবাক্স স্থাপন করুন।",
            "30–50%", "honey", 0xFFCA8A04, listOf(
                SubCategoryItem("mustard_honey", "Mustard Honey", "সরিষা মধু"),
                SubCategoryItem("lychee_honey", "Lychee Honey", "লিচু মধু"),
                SubCategoryItem("royal_jelly", "Beeswax / Propolis", "মোম ও প্রোপলিস")
            )),
        AgroCategory("nursery", "Nursery & Forestry", "নার্সারি ও বনায়ন",
            "Grafted fruit saplings, timber seedlings, and ornamentals.",
            "কলম ফলের চারা, বনজ ও সৌন্দর্যবর্ধক চারা উৎপাদন।",
            "Use sterilized coco-peat polybags for root health, label mother-tree varieties accurately, and harden seedlings before sale.",
            "জীবাণুমুক্ত কোকোপিট পলিবেগ ব্যবহার করুন এবং বিক্রির আগে চারা রোদে অভ্যস্ত করুন।",
            "Peak sapling sales boom during June–August tree plantation drives.",
            "জুন–আগস্ট বৃক্ষরোপণ মৌসুমে চারার সর্বোচ্চ চাহিদা থাকে।",
            "32–55%", "nursery", 0xFF059669, listOf(
                SubCategoryItem("fruit_graft", "Fruit Grafts", "ফলের কলম চারা"),
                SubCategoryItem("timber", "Timber Saplings", "বনজ চারা"),
                SubCategoryItem("flower", "Ornamentals", "ফুল ও শোভাবর্ধন")
            )),
        AgroCategory("agro_proc", "Agro Processing", "কৃষি প্রক্রিয়াজাতকরণ",
            "Drying, spice milling, dairy products, and food packaging.",
            "শুকানো, মশলা গুঁড়া, দুগ্ধজাত পণ্য ও প্যাকেজিং।",
            "Obtain BSTI hygiene compliance, maintain moisture below 10% for dried spices, and seal food-grade pouches with batch dates.",
            "খাদ্যমান বজায় রেখে আর্দ্রতা ১০% এর নিচে রাখুন এবং ফুড-গ্রেড প্যাকেজিংয়ে ব্যাচ তারিখ উল্লেখ করুন।",
            "Value-added ghee, mustard oil, and dehydrated ginger raise margins 2x.",
            "ঘি, খাঁটি সরিষার তেল ও শুকনো মশলায় লাভ দ্বিগুণ হয়।",
            "28–48%", "processing", 0xFFBE123C, listOf(
                SubCategoryItem("spice", "Spice & Oil Mill", "মশলা ও তেল মিল"),
                SubCategoryItem("dairy_proc", "Ghee / Yogurt", "ঘি ও দই"),
                SubCategoryItem("dried_food", "Solar Drying", "সৌর শুকানো")
            )),
        AgroCategory("fodder", "Fodder & Silage", "গো-খাদ্য ও সাইলেজ",
            "Napier grass, corn silage, and hydroponic fodder trays.",
            "নেপিয়ার ঘাস, ভুট্টার সাইলেজ ও হাইড্রোপনিক ঘাস।",
            "Harvest maize at milk-dough stage (65–70% moisture), chop finely, pack airtight to exclude oxygen, and ferment 21 days.",
            "দুধেল অবস্থায় ভুট্টা কেটে বায়ুরোধী ড্রাম বা পিটে ২১ দিন সংরক্ষণ করে সাইলেজ তৈরি করুন।",
            "Commercial baled silage solves monsoon green fodder shortages.",
            "বর্ষাকালে কাঁচা ঘাসের সংকটে সাইলেজ অত্যন্ত লাভজনক পণ্য।",
            "25–40%", "fodder", 0xFF4D7C0F, listOf(
                SubCategoryItem("napier", "Pakchong / Napier", "পাকচং / নেপিয়ার"),
                SubCategoryItem("corn_silage", "Corn Silage", "ভুট্টা সাইলেজ"),
                SubCategoryItem("azolla", "Azolla / Hydro Fodder", "অ্যাজোলা ঘাস")
            ))
    )

    val demoUsers: List<UserProfile> = listOf(
        UserProfile("u1", "Md. Ibrahim Parvej", "ibrahimparvej9@gmail.com", "+880 1711-234567", "admin", "active", "Dhaka", "Gazipur", "Sreepur", "Integrated Dairy & Smart Poultry Entrepreneur", "2024-02-10"),
        UserProfile("u2", "Salma Akter", "salma.agro@example.com", "+880 1812-345678", "farmer", "active", "Rajshahi", "Bogura", "Shibganj", "Safe vegetable & vermicompost grower", "2024-06-18"),
        UserProfile("u3", "Kamrul Hasan", "kamrul.fish@example.com", "+880 1913-456789", "farmer", "active", "Mymensingh", "Mymensingh", "Trishal", "Carp & tilapia pond aquaculture", "2024-09-02"),
        UserProfile("u4", "Nusrat Jahan", "nusrat.dairy@example.com", "+880 1614-567890", "farmer", "suspended", "Chattogram", "Cumilla", "Daudkandi", "Smallholder dairy & silage farmer", "2025-01-22")
    )

    val demoFarms: List<Farm> = listOf(
        Farm("f1", "u1", "Green Valley Integrated Farm", "dairy", "Dhaka", "Gazipur", "Sreepur", "4.5 Acres", "2024-03-01", "Dairy + Poultry + Fish pond"),
        Farm("f2", "u1", "Padma Gold Aquaculture", "fish", "Mymensingh", "Mymensingh", "Trishal", "2.2 Acres", "2024-08-15", "3 carp & tilapia ponds"),
        Farm("f3", "u2", "Bogura Organic Greens", "vegetable", "Rajshahi", "Bogura", "Shibganj", "1.4 Acres", "2025-01-05", "Polyhouse capsicum & tomato")
    )

    val demoInventory: List<InventoryItem> = listOf(
        InventoryItem("i1", "f1", "Holstein Friesian Cows", "Livestock", 14.0, "Heads", "DRY-01", "Healthy", "2026-12-20"),
        InventoryItem("i2", "f1", "Sonali Chicken Batch A", "Livestock", 1200.0, "Birds", "PLT-A4", "Growing", "2026-12-24"),
        InventoryItem("i3", "f1", "Napier Pakchong Plot", "Crop", 65.0, "Decimal", "FOD-02", "Ready", "2026-12-18"),
        InventoryItem("i4", "f2", "Rui & Catla Fingerlings", "Aquaculture", 4800.0, "Fish", "PND-01", "Healthy", "2026-12-22"),
        InventoryItem("i5", "f3", "Sweet Capsicum Plants", "Crop", 850.0, "Plants", "VEG-C1", "Flowering", "2026-12-25")
    )

    val demoFeeds: List<FeedRecord> = listOf(
        FeedRecord("fd1", "f1", "Balanced Dairy Concentrate", 250.0, 56.0, 14000.0, "DRY-01", "2026-12-24", "Morning & evening milking ration"),
        FeedRecord("fd2", "f1", "Sonali Grower Pellet", 180.0, 62.0, 11160.0, "PLT-A4", "2026-12-22", "Week 5 batch"),
        FeedRecord("fd3", "f1", "Corn Silage Bales", 400.0, 14.0, 5600.0, "DRY-01", "2026-12-18", "Fermented home pit"),
        FeedRecord("fd4", "f2", "Floating Fish Feed (3mm)", 300.0, 68.0, 20400.0, "PND-01", "2026-12-23", "30% protein")
    )

    val demoHealth: List<HealthVaccineRecord> = listOf(
        HealthVaccineRecord("h1", "f1", "DRY-01", "FMD Booster Vaccine", "Vaccine", "2026-06-28", "2026-12-28", 3500.0, "Dr. Rafiqul Islam", "Due Soon"),
        HealthVaccineRecord("h2", "f1", "PLT-A4", "Ranikhet RDV Vaccine", "Vaccine", "2026-12-10", "2027-01-10", 1200.0, "Dr. Tania Rahman", "Completed"),
        HealthVaccineRecord("h3", "f1", "DRY-01", "Deworming Albendazole", "Medicine", "2026-09-12", "2026-12-12", 1800.0, "Dr. Rafiqul Islam", "Overdue"),
        HealthVaccineRecord("h4", "f2", "PND-01", "Water Lime & Zeolite", "Checkup", "2026-12-15", "2027-01-15", 2400.0, "Fisheries Officer", "Scheduled")
    )

    val demoProduction: List<ProductionLog> = listOf(
        ProductionLog("p1", "f1", "Milk", 142.0, "Liter", 85.0, 12070.0, "2026-12-26", "Morning + evening yield"),
        ProductionLog("p2", "f1", "Milk", 138.0, "Liter", 85.0, 11730.0, "2026-12-25", "Good weather"),
        ProductionLog("p3", "f1", "Eggs", 420.0, "Pcs", 12.5, 5250.0, "2026-12-24", "Local retailer pickup"),
        ProductionLog("p4", "f1", "Milk", 135.0, "Liter", 85.0, 11475.0, "2026-12-22", "Steady output"),
        ProductionLog("p5", "f1", "Eggs", 390.0, "Pcs", 12.5, 4875.0, "2026-12-20", "Farm gate sales"),
        ProductionLog("p6", "f2", "Fish", 310.0, "Kg", 265.0, 82150.0, "2026-12-21", "Partial harvest pond 1"),
        ProductionLog("p7", "f3", "Harvest", 185.0, "Kg", 220.0, 40700.0, "2026-12-24", "Capsicum Grade-A")
    )

    val demoLedger: List<LedgerEntry> = listOf(
        LedgerEntry("l1", "f1", "Income", "Milk Sales", 48500.0, "Sreepur Dairy Hub", "2026-12-26", "Weekly payout", true),
        LedgerEntry("l2", "f1", "Income", "Egg & Poultry", 34200.0, "Local Market Traders", "2026-12-23", "Batch invoice #108", true),
        LedgerEntry("l3", "f1", "Credit", "Milk Wholesale", 14500.0, "Mirpur Sweet House", "2026-12-25", "Receivable in 5 days", false),
        LedgerEntry("l4", "f1", "Expense", "Feed & Silage", 30760.0, "Kazi Agro Feed", "2026-12-24", "Concentrate + pellet", true),
        LedgerEntry("l5", "f1", "Expense", "Labor Salary", 18000.0, "Farm Staff", "2026-12-05", "Monthly payroll", true),
        LedgerEntry("l6", "f1", "Expense", "Vet & Vaccine", 6500.0, "Gazipur Vet Care", "2026-12-18", "Booster & tonic", true),
        LedgerEntry("l7", "f1", "Due", "Medicine Supplier", 4200.0, "Renata Dealer", "2026-12-20", "Payable next week", false),
        LedgerEntry("l8", "f2", "Income", "Fish Harvest", 82150.0, "Trishal Arotdar", "2026-12-21", "310kg Rui/Catla", true),
        LedgerEntry("l9", "f2", "Expense", "Fish Feed", 20400.0, "Mega Feed", "2026-12-23", "Floating pellet", true)
    )

    val demoRoutines: List<RoutineReminder> = listOf(
        RoutineReminder("r1", "f1", "Morning milking & udder sanitization", "Daily", "05:30 AM", "Dairy", true),
        RoutineReminder("r2", "f1", "Clean poultry water lines & check brooder", "Daily", "07:00 AM", "Poultry", false),
        RoutineReminder("r3", "f1", "Record milk yield & feed leftovers", "Daily", "06:00 PM", "Accounting", false),
        RoutineReminder("r4", "f1", "Check cow shed drainage & disinfection", "Weekly (Fri)", "09:00 AM", "Health", false),
        RoutineReminder("r5", "f2", "Measure pond dissolved oxygen & pH", "Daily", "06:30 AM", "Aquaculture", true)
    )

    val demoLogbook: List<LogbookEntry> = listOf(
        LogbookEntry("lg1", "f1", "2026-12-26", "Sunny • 24°C", "Peak milk yield reached", "Cows responded well to extra chopped Napier grass. Collected 142L across two milkings.", "Md. Ibrahim"),
        LogbookEntry("lg2", "f1", "2026-12-24", "Foggy • 16°C", "Winter curtain adjustment", "Lowered side tarps on Sonali shed before dusk to avoid cold draft stress.", "Sohel Rana"),
        LogbookEntry("lg3", "f2", "2026-12-21", "Clear • 23°C", "Successful pond netting", "Harvested 310kg healthy carp averaging 1.4kg each with zero mortality.", "Kamrul Hasan")
    )

    val demoEmployees: List<Employee> = listOf(
        Employee("e1", "f1", "Sohel Rana", "Farm Supervisor", "+880 1722-111222", 14000.0, "Active"),
        Employee("e2", "f1", "Mizanur Rahman", "Dairy Hand", "+880 1733-222333", 10500.0, "Active"),
        Employee("e3", "f1", "Amina Begum", "Poultry Caretaker", "+880 1744-333444", 9500.0, "Active"),
        Employee("e4", "f2", "Faruk Mia", "Pond Guard", "+880 1755-444555", 9000.0, "Active")
    )

    val demoTasks: List<FarmTask> = listOf(
        FarmTask("t1", "f1", "Prepare FMD vaccine cold box", "Sohel Rana", "2026-12-28", "High", "Pending"),
        FarmTask("t2", "f1", "Unload 15 bags dairy concentrate", "Mizanur Rahman", "2026-12-27", "Medium", "Done"),
        FarmTask("t3", "f1", "Replace dry rice husk litter bay 2", "Amina Begum", "2026-12-29", "High", "In Progress"),
        FarmTask("t4", "f2", "Apply agricultural lime on west bank", "Faruk Mia", "2026-12-28", "Medium", "Pending")
    )

    val demoNotifications: List<AppNotification> = listOf(
        AppNotification("n1", "Vaccine Due Soon", "টিকার তারিখ আসন্ন", "FMD Booster for DRY-01 is due on 2026-12-28.", "DRY-01 ব্যাচের ক্ষুরারোগ টিকা ২০২৬-১২-২৮ তারিখে প্রদেয়।", "Vaccine", "2026-12-27", false),
        AppNotification("n2", "Overdue Deworming", "কৃমিনাশক মেয়াদোত্তীর্ণ", "Albendazole deworming for DRY-01 is overdue.", "DRY-01 ব্যাচের কৃমিনাশক ডোজের সময় পার হয়ে গেছে।", "Alert", "2026-12-26", false),
        AppNotification("n3", "Winter Advisory", "শীতকালীন কৃষি পরামর্শ", "Keep poultry shed curtains lowered after 5 PM to prevent cold stress.", "শীতের চাপ কমাতে বিকাল ৫টার পর পোল্ট্রি শেডের পর্দা নামিয়ে দিন।", "Broadcast", "2026-12-25", true),
        AppNotification("n4", "Receivable Due", "পাওনা আদায় অনুস্মারক", "৳14,500 receivable from Mirpur Sweet House.", "মিরপুর সুইট হাউসের কাছে ৳১৪,৫০০ পাওনা রয়েছে।", "Finance", "2026-12-24", true)
    )

    val demoCmsPosts: List<CmsPost> = listOf(
        CmsPost("c1", "Winter Biosecurity Checklist for Poultry", "শীতকালে পোল্ট্রি খামারের জৈব-নিরাপত্তা", "Keep ammonia levels low while conserving shed warmth using cross-ventilation slits.", "শেডের উষ্ণতা বজায় রেখে অ্যামোনিয়া গ্যাস কমাতে নিয়ন্ত্রিত বায়ুচলাচল নিশ্চিত করুন।", "poultry", true, "2026-12-22"),
        CmsPost("c2", "Making Quality Corn Silage in 21 Days", "২১ দিনে উন্নত মানের ভুট্টা সাইলেজ তৈরি", "Chop whole corn plants finely and compact airtight inside UV-safe silage bags.", "সম্পূর্ণ ভুট্টা গাছ কুচি করে বায়ুরোধী ব্যাগে চাপ দিয়ে সংরক্ষণ করুন।", "fodder", true, "2026-12-18")
    )

    val demoActivityLogs: List<ActivityLog> = listOf(
        ActivityLog("al1", "Md. Ibrahim Parvej", "ibrahimparvej9@gmail.com", "LOGGED_PRODUCTION", "Milk 142L (f1)", "2026-12-26 18:12"),
        ActivityLog("al2", "Md. Ibrahim Parvej", "ibrahimparvej9@gmail.com", "ADDED_LEDGER", "Income ৳48,500", "2026-12-26 15:40"),
        ActivityLog("al3", "Salma Akter", "salma.agro@example.com", "UPDATED_INVENTORY", "Capsicum 850 Plants", "2026-12-25 11:05"),
        ActivityLog("al4", "Kamrul Hasan", "kamrul.fish@example.com", "EXPORTED_REPORT", "CSV UTF-8 (f2)", "2026-12-24 09:20")
    )
}
