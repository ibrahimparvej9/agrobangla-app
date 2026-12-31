package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.i18n.AppStrings
import com.example.data.model.AppLanguage
import com.example.data.model.MarketCommodity
import com.example.data.model.MarketQuote
import com.example.data.seed.MarketPriceSeed
import com.example.ui.components.*
import com.example.ui.motion.Agro3DModalDialog
import com.example.ui.motion.StaggeredEntrance
import com.example.ui.motion.agroTouchTilt3D
import com.example.ui.motion.rememberPrefersReducedMotion
import com.example.ui.state.AgroUiState
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt

private fun formatBdt(amount: Double, multiplier: Double = 1.0): String {
    val v = (amount * multiplier).roundToInt()
    return "৳${"%,d".format(v)}"
}

private fun marketCategoryIcon(cat: String): ImageVector = when (cat) {
    "CROP" -> Icons.Filled.Grass
    "VEG" -> Icons.Filled.Eco
    "LIVESTOCK" -> Icons.Filled.Egg
    "DAIRY" -> Icons.Filled.LocalDrink
    "FISH" -> Icons.Filled.SetMeal
    else -> Icons.Filled.Storefront
}

private fun marketCategoryColor(cat: String): Color = when (cat) {
    "CROP" -> HarvestGold
    "VEG" -> EmeraldGlowMint
    "LIVESTOCK" -> GlossyOrangeTop
    "DAIRY" -> AgroInfo
    "FISH" -> PondCyanLight
    else -> EmeraldBrightPill
}

private fun marketCategoryLabel(cat: String, lang: AppLanguage): String = when (cat) {
    "ALL" -> if (lang == AppLanguage.BN) "সব পণ্য" else "All"
    "CROP" -> if (lang == AppLanguage.BN) "শস্য ও ডাল" else "Crops"
    "VEG" -> if (lang == AppLanguage.BN) "শাকসবজি" else "Vegetables"
    "LIVESTOCK" -> if (lang == AppLanguage.BN) "পোল্ট্রি ও মাংস" else "Livestock"
    "DAIRY" -> if (lang == AppLanguage.BN) "দুধ ও ডিম" else "Dairy & Eggs"
    "FISH" -> if (lang == AppLanguage.BN) "মাছ" else "Fish"
    else -> cat
}

private fun divisionGroupMatches(quote: MarketQuote, group: String): Boolean = when (group) {
    "ALL" -> true
    "DHAKA" -> quote.divisionEn.equals("Dhaka", ignoreCase = true)
    "CHITTAGONG" -> quote.divisionEn.equals("Chittagong", ignoreCase = true)
    "REGIONAL" -> !quote.divisionEn.equals("Dhaka", ignoreCase = true) &&
        !quote.divisionEn.equals("Chittagong", ignoreCase = true)
    else -> true
}

@Composable
fun MarketPricesScreen(
    state: AgroUiState,
    strings: AppStrings,
    onRefresh: () -> Unit,
    onSubmitRate: (commodityId: String, marketId: String, minPrice: Double, maxPrice: Double) -> Unit
) {
    val lang = state.language
    val reducedMotion = rememberPrefersReducedMotion()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var selectedDivision by remember { mutableStateOf("ALL") }
    var useMaund by remember { mutableStateOf(false) }
    var detailCommodityId by remember { mutableStateOf<String?>(null) }
    var submitTargetId by remember { mutableStateOf<String?>(null) }
    var showSubmitDialog by remember { mutableStateOf(false) }

    val commodities = state.marketPrices
    val totalHubs = remember(commodities) {
        commodities.flatMap { it.quotes }.map { it.marketId }.distinct().size
    }
    val risingCount = remember(commodities) { commodities.count { it.changePercent > 0.2 } }
    val fallingCount = remember(commodities) { commodities.count { it.changePercent < -0.2 } }
    val topSpreadItem = remember(commodities) { commodities.maxByOrNull { it.spread } }

    val filtered = remember(commodities, searchQuery, selectedCategory, selectedDivision) {
        val q = searchQuery.trim().lowercase()
        commodities.filter { item ->
            val matchCat = selectedCategory == "ALL" || item.category == selectedCategory
            val matchSearch = q.isEmpty() ||
                item.nameEn.lowercase().contains(q) ||
                item.nameBn.contains(q) ||
                item.quotes.any {
                    it.marketEn.lowercase().contains(q) ||
                        it.marketBn.contains(q) ||
                        it.divisionEn.lowercase().contains(q) ||
                        it.divisionBn.contains(q)
                }
            val matchDiv = selectedDivision == "ALL" || item.quotes.any { divisionGroupMatches(it, selectedDivision) }
            matchCat && matchSearch && matchDiv
        }
    }

    val activeDetail = detailCommodityId?.let { id -> commodities.find { it.id == id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("market_prices_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header Card with honest status chip, Refresh, and Submit Rate CTA
        item {
            StaggeredEntrance(index = 0) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xCC18583B), Color(0xCC0D3321))
                            ),
                            RoundedCornerShape(22.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(EmeraldBrightPill.copy(alpha = 0.22f))
                                    .border(1.dp, EmeraldBrightPill.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Storefront,
                                    contentDescription = strings.marketTitle,
                                    tint = EmeraldGlowMint,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.marketTitle,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.marketSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AgroTextSecondary,
                                    maxLines = 2
                                )
                            }
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("market_refresh_button")
                            ) {
                                if (state.isRefreshingMarkets) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = EmeraldGlowMint
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.Refresh,
                                        contentDescription = "Refresh",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Honest source badge (never fakes live DAM feed)
                            val badgeColor = if (state.marketPricesLive) EmeraldGlowMint else HarvestGold
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = badgeColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.50f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(badgeColor)
                                    )
                                    Text(
                                        text = "${if (state.marketPricesLive) strings.marketLiveBadge else strings.marketRefBadge} • ${state.marketLastUpdated}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            FilledTonalButton(
                                onClick = {
                                    submitTargetId = filtered.firstOrNull()?.id ?: commodities.firstOrNull()?.id
                                    showSubmitDialog = true
                                },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = GlossyOrangeTop,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("market_submit_rate_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.marketSubmitRate,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Summary KPI Strip
        item {
            StaggeredEntrance(index = 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MarketKpiTile(
                        label = strings.marketHubs,
                        value = "$totalHubs",
                        accent = AgroInfo,
                        modifier = Modifier.weight(1f)
                    )
                    MarketKpiTile(
                        label = strings.marketRising,
                        value = "$risingCount",
                        accent = AgroSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    MarketKpiTile(
                        label = strings.marketFalling,
                        value = "$fallingCount",
                        accent = AgroErrorLight,
                        modifier = Modifier.weight(1f)
                    )
                    MarketKpiTile(
                        label = strings.marketSpread,
                        value = topSpreadItem?.let { formatBdt(it.spread) } ?: "৳0",
                        accent = HarvestGold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = strings.marketSearchHint,
                        color = AgroTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = strings.marketSearchHint, tint = EmeraldGlowMint)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = strings.clearFilters, tint = Color.White)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = agroTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("market_search_input")
            )
        }

        // 4. Category Filter Chips
        item {
            val cats = listOf("ALL", "CROP", "VEG", "LIVESTOCK", "DAIRY", "FISH")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cats) { cat ->
                    val selected = selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        label = { Text(marketCategoryLabel(cat, lang), maxLines = 1) },
                        colors = agroFilterChipColors(),
                        border = agroFilterChipBorder(selected),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("market_cat_${cat.lowercase()}")
                    )
                }
            }
        }

        // 5. Division Comparison Filter + Kg / Maund Unit Toggle
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val divOpts = listOf(
                    "ALL" to if (lang == AppLanguage.BN) "সব বিভাগ" else "All Hubs",
                    "DHAKA" to if (lang == AppLanguage.BN) "ঢাকা" else "Dhaka",
                    "CHITTAGONG" to if (lang == AppLanguage.BN) "চট্টগ্রাম" else "Chittagong",
                    "REGIONAL" to if (lang == AppLanguage.BN) "আঞ্চলিক" else "Regional"
                )
                items(divOpts) { (key, label) ->
                    val selected = selectedDivision == key
                    FilterChip(
                        selected = selected,
                        onClick = { selectedDivision = key },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(label, maxLines = 1) },
                        colors = agroFilterChipColors(),
                        border = agroFilterChipBorder(selected),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("market_div_${key.lowercase()}")
                    )
                }
                item {
                    FilterChip(
                        selected = useMaund,
                        onClick = { useMaund = !useMaund },
                        leadingIcon = {
                            Icon(Icons.Filled.Scale, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(
                                text = if (useMaund) strings.marketUnitMaund else strings.marketUnitStandard,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.10f),
                            labelColor = HarvestGold,
                            iconColor = HarvestGold,
                            selectedContainerColor = HarvestGold,
                            selectedLabelColor = Color(0xFF2B1903),
                            selectedLeadingIconColor = Color(0xFF2B1903)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (useMaund) Color.White.copy(alpha = 0.7f) else HarvestGold.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("market_unit_toggle")
                    )
                }
            }
        }

        // 6. Commodity Comparison Cards
        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = GlassCardBg,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.SearchOff, contentDescription = null, tint = AgroTextMuted, modifier = Modifier.size(32.dp))
                        Text(
                            text = if (lang == AppLanguage.BN) "কোনো পণ্যের দর পাওয়া যায়নি।" else "No matching commodities found.",
                            color = AgroTextSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filtered, key = { _, it -> it.id }) { idx, item ->
                StaggeredEntrance(index = (idx + 2).coerceAtMost(8)) {
                    MarketCommodityCard(
                        item = item,
                        lang = lang,
                        useMaund = useMaund,
                        divisionFilter = selectedDivision,
                        reducedMotion = reducedMotion,
                        onClick = { detailCommodityId = item.id }
                    )
                }
            }
        }
    }

    // Detail Comparison Modal (bar chart + 7-day trend + full market table)
    if (activeDetail != null) {
        MarketComparisonDialog(
            item = activeDetail,
            lang = lang,
            strings = strings,
            useMaund = useMaund,
            onToggleMaund = { useMaund = !useMaund },
            onUpdateRate = {
                submitTargetId = activeDetail.id
                showSubmitDialog = true
            },
            onDismiss = { detailCommodityId = null }
        )
    }

    // Submit Local Market Rate Dialog
    if (showSubmitDialog) {
        SubmitMarketPriceDialog(
            commodities = commodities,
            initialCommodityId = submitTargetId ?: commodities.firstOrNull()?.id.orEmpty(),
            lang = lang,
            strings = strings,
            onSave = { cId, mId, minP, maxP ->
                onSubmitRate(cId, mId, minP, maxP)
                showSubmitDialog = false
            },
            onDismiss = { showSubmitDialog = false }
        )
    }
}

@Composable
private fun MarketKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GlassCardBg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = AgroTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MarketCommodityCard(
    item: MarketCommodity,
    lang: AppLanguage,
    useMaund: Boolean,
    divisionFilter: String,
    reducedMotion: Boolean,
    onClick: () -> Unit
) {
    val multiplier = if (useMaund && item.supportsMaund) 40.0 else 1.0
    val catColor = marketCategoryColor(item.category)
    val delta = item.changePercent
    val deltaColor = when {
        delta > 0.2 -> AgroSuccess
        delta < -0.2 -> AgroErrorLight
        else -> AgroTextMuted
    }
    val deltaIcon = when {
        delta > 0.2 -> Icons.AutoMirrored.Filled.TrendingUp
        delta < -0.2 -> Icons.AutoMirrored.Filled.TrendingDown
        else -> Icons.AutoMirrored.Filled.TrendingFlat
    }

    val visibleQuotes = remember(item.quotes, divisionFilter) {
        val f = item.quotes.filter { divisionGroupMatches(it, divisionFilter) }
        if (f.isNotEmpty()) f else item.quotes
    }
    val dhakaAvg = item.quotes.filter { it.divisionEn.equals("Dhaka", true) }
        .takeIf { it.isNotEmpty() }?.map { it.avgPrice }?.average()
    val ctgAvg = item.quotes.filter { it.divisionEn.equals("Chittagong", true) }
        .takeIf { it.isNotEmpty() }?.map { it.avgPrice }?.average()
    val regionalAvg = item.quotes.filter {
        !it.divisionEn.equals("Dhaka", true) && !it.divisionEn.equals("Chittagong", true)
    }.takeIf { it.isNotEmpty() }?.map { it.avgPrice }?.average()

    val bestQuote = visibleQuotes.maxByOrNull { it.avgPrice }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = GlassCardBg,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .agroTouchTilt3D(
                maxTiltDeg = 4f,
                baseElevation = 4.dp,
                activeElevation = 10.dp,
                shape = RoundedCornerShape(20.dp),
                reducedMotion = reducedMotion
            )
            .clickable(onClick = onClick)
            .testTag("market_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(catColor.copy(alpha = 0.18f))
                        .border(1.dp, catColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        marketCategoryIcon(item.category),
                        contentDescription = null,
                        tint = catColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name(lang),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${marketCategoryLabel(item.category, lang)} • ${item.unit(lang, useMaund)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AgroTextSecondary,
                        maxLines = 1
                    )
                }

                // 7-day Sparkline + Delta Pill
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = deltaColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, deltaColor.copy(alpha = 0.50f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(deltaIcon, contentDescription = null, tint = deltaColor, modifier = Modifier.size(13.dp))
                            Text(
                                text = "${if (delta > 0) "+" else ""}${((delta * 10).roundToInt() / 10.0)}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = deltaColor
                            )
                        }
                    }
                    MiniSparkline(
                        values = item.history7d,
                        lineColor = deltaColor,
                        modifier = Modifier
                            .width(66.dp)
                            .height(22.dp)
                    )
                }
            }

            // Dhaka vs Chittagong vs Regional quick comparison pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HubPriceChip(
                    hub = if (lang == AppLanguage.BN) "ঢাকা" else "Dhaka",
                    price = dhakaAvg?.let { formatBdt(it, multiplier) } ?: "—",
                    accent = EmeraldGlowMint,
                    modifier = Modifier.weight(1f)
                )
                HubPriceChip(
                    hub = if (lang == AppLanguage.BN) "চট্টগ্রাম" else "Ctg",
                    price = ctgAvg?.let { formatBdt(it, multiplier) } ?: "—",
                    accent = AgroInfo,
                    modifier = Modifier.weight(1f)
                )
                HubPriceChip(
                    hub = if (lang == AppLanguage.BN) "আঞ্চলিক" else "Local",
                    price = regionalAvg?.let { formatBdt(it, multiplier) } ?: "—",
                    accent = HarvestGold,
                    modifier = Modifier.weight(1f)
                )
            }

            if (bestQuote != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (lang == AppLanguage.BN)
                            "সর্বোচ্চ: ${bestQuote.marketBn} (${formatBdt(bestQuote.avgPrice, multiplier)})"
                        else
                            "Top: ${bestQuote.marketEn} (${formatBdt(bestQuote.avgPrice, multiplier)})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldGlowMint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (lang == AppLanguage.BN) "${item.quotes.size} বাজার ▸" else "${item.quotes.size} markets ▸",
                        style = MaterialTheme.typography.labelSmall,
                        color = AgroTextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun HubPriceChip(
    hub: String,
    price: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0x550A2B1C),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = hub,
                style = MaterialTheme.typography.labelSmall,
                color = AgroTextSecondary,
                maxLines = 1
            )
            Text(
                text = price,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniSparkline(
    values: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val min = values.minOrNull() ?: 0.0
        val max = values.maxOrNull() ?: 1.0
        val range = (max - min).takeIf { it > 0.001 } ?: 1.0
        val w = size.width
        val h = size.height
        val stepX = w / (values.size - 1).toFloat()

        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * stepX
            val y = h - (((v - min) / range).toFloat() * (h * 0.8f) + h * 0.1f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val lastX = (values.size - 1) * stepX
        val lastY = h - (((values.last() - min) / range).toFloat() * (h * 0.8f) + h * 0.1f)
        drawCircle(color = lineColor, radius = 3.5f, center = Offset(lastX, lastY))
    }
}

@Composable
private fun MarketComparisonDialog(
    item: MarketCommodity,
    lang: AppLanguage,
    strings: AppStrings,
    useMaund: Boolean,
    onToggleMaund: () -> Unit,
    onUpdateRate: () -> Unit,
    onDismiss: () -> Unit
) {
    val multiplier = if (useMaund && item.supportsMaund) 40.0 else 1.0
    val sortedQuotes = remember(item.quotes) { item.quotes.sortedByDescending { it.avgPrice } }
    val highest = sortedQuotes.firstOrNull()
    val lowest = sortedQuotes.lastOrNull()
    val maxChartVal = remember(sortedQuotes) {
        (sortedQuotes.maxOfOrNull { it.maxPrice } ?: 1.0).coerceAtLeast(1.0)
    }

    Agro3DModalDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Title Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(marketCategoryColor(item.category).copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        marketCategoryIcon(item.category),
                        contentDescription = null,
                        tint = marketCategoryColor(item.category),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name(lang),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "${strings.marketCompareMarkets} • ${item.unit(lang, useMaund)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AgroTextSecondary
                    )
                }
                if (item.supportsMaund) {
                    TextButton(
                        onClick = onToggleMaund,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (useMaund) (if (lang == AppLanguage.BN) "কেজি" else "Kg")
                            else (if (lang == AppLanguage.BN) "মণ" else "40kg"),
                            color = HarvestGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Best Sell vs Lowest Hub Callout
            if (highest != null && lowest != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x332ECC71),
                        border = BorderStroke(1.dp, EmeraldBrightPill.copy(alpha = 0.55f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(strings.marketBestSell, style = MaterialTheme.typography.labelSmall, color = EmeraldGlowMint)
                            Text(formatBdt(highest.avgPrice, multiplier), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                            Text(highest.marketName(lang), style = MaterialTheme.typography.labelSmall, color = AgroTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x33FBBF24),
                        border = BorderStroke(1.dp, HarvestGold.copy(alpha = 0.55f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(strings.marketLowestSource, style = MaterialTheme.typography.labelSmall, color = HarvestGold)
                            Text(formatBdt(lowest.avgPrice, multiplier), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                            Text(lowest.marketName(lang), style = MaterialTheme.typography.labelSmall, color = AgroTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Text(
                    text = "${strings.marketSpread}: ${formatBdt(item.spread, multiplier)} / ${item.unit(lang, useMaund)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = HarvestGold
                )
            }

            // 7-Day Trend Line Chart
            if (item.history7d.size >= 2) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0x55082417),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val minH = item.history7d.minOrNull() ?: 0.0
                        val maxH = item.history7d.maxOrNull() ?: 0.0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.marketTrend7d, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                            Text(
                                "${formatBdt(minH, multiplier)} – ${formatBdt(maxH, multiplier)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldGlowMint
                            )
                        }
                        TrendLineChart(
                            values = item.history7d,
                            accentColor = if (item.changePercent >= 0) EmeraldBrightPill else AgroErrorLight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                        )
                    }
                }
            }

            // Horizontal Bar Comparison Across Markets
            Text(
                text = strings.marketCompareMarkets,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sortedQuotes.forEachIndexed { idx, q ->
                    val ratio by animateFloatAsState(
                        targetValue = (q.avgPrice / maxChartVal).toFloat().coerceIn(0.08f, 1f),
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "market_bar_$idx"
                    )
                    val barColor = when (q.marketId) {
                        highest?.marketId -> EmeraldBrightPill
                        lowest?.marketId -> HarvestGold
                        else -> AgroInfo
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x44082417),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = q.marketName(lang),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${q.divisionName(lang)} • ${if (q.source == "Sheets") strings.marketLiveBadge else strings.marketRefBadge}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AgroTextMuted
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatBdt(q.avgPrice, multiplier),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = barColor
                                    )
                                    Text(
                                        text = "${formatBdt(q.minPrice, multiplier)}–${formatBdt(q.maxPrice, multiplier)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AgroTextSecondary
                                    )
                                }
                            }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            ) {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.12f),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                                drawRoundRect(
                                    color = barColor,
                                    size = Size(size.width * ratio, size.height),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    colors = agroGlassOutlinedButtonColors(),
                    border = agroGlassButtonBorder(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(strings.close, color = Color.White)
                }
                Button(
                    onClick = onUpdateRate,
                    colors = agroOrangeButtonColors(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("modal_update_market_rate_button")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.marketSubmitRate, color = Color.White, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun TrendLineChart(
    values: List<Double>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val min = values.minOrNull() ?: 0.0
        val max = values.maxOrNull() ?: 1.0
        val range = (max - min).takeIf { abs(it) > 0.001 } ?: 1.0
        val padTop = 12f
        val padBot = 14f
        val usableH = (size.height - padTop - padBot).coerceAtLeast(10f)
        val stepX = size.width / (values.size - 1).toFloat()

        // Horizontal guide lines
        for (i in 0..2) {
            val gy = padTop + usableH * (i / 2f)
            drawLine(
                color = Color.White.copy(alpha = 0.12f),
                start = Offset(0f, gy),
                end = Offset(size.width, gy),
                strokeWidth = 1f
            )
        }

        val linePath = Path()
        val fillPath = Path()
        val pts = values.mapIndexed { i, v ->
            val x = i * stepX
            val y = padTop + usableH * (1f - ((v - min) / range).toFloat())
            Offset(x, y)
        }
        pts.forEachIndexed { i, pt ->
            if (i == 0) {
                linePath.moveTo(pt.x, pt.y)
                fillPath.moveTo(pt.x, size.height - padBot)
                fillPath.lineTo(pt.x, pt.y)
            } else {
                linePath.lineTo(pt.x, pt.y)
                fillPath.lineTo(pt.x, pt.y)
            }
        }
        fillPath.lineTo(pts.last().x, size.height - padBot)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(accentColor.copy(alpha = 0.36f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = accentColor,
            style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        pts.forEachIndexed { idx, pt ->
            drawCircle(
                color = if (idx == pts.lastIndex) Color.White else accentColor,
                radius = if (idx == pts.lastIndex) 6f else 4f,
                center = pt
            )
            if (idx == pts.lastIndex) {
                drawCircle(color = accentColor, radius = 3.5f, center = pt)
            }
        }
    }
}

@Composable
private fun SubmitMarketPriceDialog(
    commodities: List<MarketCommodity>,
    initialCommodityId: String,
    lang: AppLanguage,
    strings: AppStrings,
    onSave: (commodityId: String, marketId: String, minPrice: Double, maxPrice: Double) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCommodityId by remember { mutableStateOf(initialCommodityId.ifBlank { commodities.firstOrNull()?.id.orEmpty() }) }
    var selectedMarketId by remember { mutableStateOf(MarketPriceSeed.hubs.first().id) }
    val activeQuote = remember(selectedCommodityId, selectedMarketId, commodities) {
        commodities.find { it.id == selectedCommodityId }?.quotes?.find { it.marketId == selectedMarketId }
    }
    var minText by remember(activeQuote) { mutableStateOf(activeQuote?.minPrice?.roundToInt()?.toString() ?: "") }
    var maxText by remember(activeQuote) { mutableStateOf(activeQuote?.maxPrice?.roundToInt()?.toString() ?: "") }
    var errorMsg by remember { mutableStateOf("") }

    Agro3DModalDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (lang == AppLanguage.BN) "স্থানীয় পাইকারি দর হালনাগাদ" else "Submit Local Wholesale Rate",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Text(
                text = if (lang == AppLanguage.BN)
                    "আপনার বাজারের আজকের দর দিলে তা ফোনে সেভ হবে এবং গুগল শিটে সিঙ্ক হবে।"
                else
                    "Updates save locally and sync to the Market_Prices Google Sheet.",
                style = MaterialTheme.typography.bodySmall,
                color = AgroTextSecondary
            )

            SimpleDropdownField(
                label = if (lang == AppLanguage.BN) "পণ্য নির্বাচন করুন" else "Commodity",
                selectedText = commodities.find { it.id == selectedCommodityId }?.name(lang).orEmpty(),
                options = commodities.map { it.id to it.name(lang) },
                onSelect = { selectedCommodityId = it },
                modifier = Modifier.fillMaxWidth()
            )

            SimpleDropdownField(
                label = if (lang == AppLanguage.BN) "বাজার ও বিভাগ" else "Market Hub",
                selectedText = MarketPriceSeed.hubs.find { it.id == selectedMarketId }?.let {
                    if (lang == AppLanguage.BN) "${it.nameBn} (${it.divisionBn})" else "${it.nameEn} (${it.divisionEn})"
                }.orEmpty(),
                options = MarketPriceSeed.hubs.map {
                    it.id to if (lang == AppLanguage.BN) "${it.nameBn} (${it.divisionBn})" else "${it.nameEn} (${it.divisionEn})"
                },
                onSelect = { selectedMarketId = it },
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minText,
                    onValueChange = { minText = it; errorMsg = "" },
                    label = { Text(strings.marketMinPrice) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = agroTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("market_min_price_input")
                )
                OutlinedTextField(
                    value = maxText,
                    onValueChange = { maxText = it; errorMsg = "" },
                    label = { Text(strings.marketMaxPrice) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = agroTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("market_max_price_input")
                )
            }

            if (errorMsg.isNotBlank()) {
                Text(errorMsg, style = MaterialTheme.typography.labelMedium, color = AgroErrorLight)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    colors = agroGlassOutlinedButtonColors(),
                    border = agroGlassButtonBorder(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(strings.cancel, color = Color.White)
                }
                Button(
                    onClick = {
                        val lo = minText.trim().toDoubleOrNull()
                        val hi = maxText.trim().toDoubleOrNull() ?: lo
                        if (lo == null || lo <= 0.0 || hi == null || hi < lo) {
                            errorMsg = if (lang == AppLanguage.BN)
                                "সঠিক সর্বনিম্ন ও সর্বোচ্চ দর লিখুন।"
                            else
                                "Enter valid min and max BDT prices."
                        } else {
                            onSave(selectedCommodityId, selectedMarketId, lo, hi)
                        }
                    },
                    colors = agroSolidGreenButtonColors(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("save_market_rate_button")
                ) {
                    Text(strings.save, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
