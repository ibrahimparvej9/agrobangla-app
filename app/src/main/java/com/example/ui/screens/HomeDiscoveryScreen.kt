package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.i18n.AppStrings
import com.example.data.model.*
import com.example.data.seed.SeedData
import com.example.ui.components.*
import com.example.ui.motion.*
import com.example.ui.state.AgroUiState
import com.example.ui.theme.*
import kotlin.math.sin

@Composable
fun HomeDiscoveryScreen(
    state: AgroUiState,
    strings: AppStrings,
    onSearchChange: (String) -> Unit,
    onDivisionChange: (String) -> Unit,
    onDistrictChange: (String) -> Unit,
    onUpazilaChange: (String) -> Unit,
    onCategoryFilterChange: (String) -> Unit,
    onSubCategoryChange: (String) -> Unit,
    onClearFilters: () -> Unit,
    onOpenCategory: (AgroCategory) -> Unit,
    onCloseCategory: () -> Unit,
    onGoToFarms: () -> Unit,
    onCreateFarmInCategory: (AgroCategory) -> Unit,
    onOpenMarkets: () -> Unit = {}
) {
    val lang = state.language
    val reducedMotion = rememberPrefersReducedMotion()
    val tilt by rememberDeviceTilt(enabled = !reducedMotion)
    val divisions = SeedData.bangladeshDivisions
    val selectedDivObj = divisions.find { it.nameEn == state.selectedDivision }
    val districtOptions = selectedDivObj?.districts ?: emptyList()
    val selectedDistObj = districtOptions.find { it.nameEn == state.selectedDistrict }
    val upazilaOptions = selectedDistObj?.upazilas ?: emptyList()

    val filteredCategories = remember(
        state.categories, state.searchQuery, state.selectedCategoryId, state.selectedSubCategoryId
    ) {
        state.categories.filter { cat ->
            val q = state.searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                cat.nameEn.lowercase().contains(q) ||
                cat.nameBn.contains(q) ||
                cat.descEn.lowercase().contains(q) ||
                cat.descBn.contains(q) ||
                cat.subCategories.any {
                    it.nameEn.lowercase().contains(q) || it.nameBn.contains(q)
                }
            val matchesCat = state.selectedCategoryId == "ALL" || cat.id == state.selectedCategoryId
            val matchesSub = state.selectedSubCategoryId == "ALL" ||
                cat.subCategories.any { it.id == state.selectedSubCategoryId }
            matchesQuery && matchesCat && matchesSub
        }
    }

    val bobPhase = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "diorama_idle_bob")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
            label = "bob_p"
        )
        p
    }

    val activeCategoryObj = state.categories.find { it.id == state.selectedCategoryId }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 74.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. 3D Perspective Sunlit Tractor Hero Card
            item {
                StaggeredEntrance(index = 0) {
                    HeroBannerCard(
                        strings = strings,
                        tilt = tilt,
                        reducedMotion = reducedMotion,
                        onCtaClick = onGoToFarms
                    )
                }
            }

            // 1b. Quick Wholesale Market Rate Ticker Card
            item {
                val previewItems = remember(state.marketPrices) {
                    listOf("rice_miniket", "potato_diamond", "broiler_chicken")
                        .mapNotNull { id -> state.marketPrices.find { it.id == id } }
                        .ifEmpty { state.marketPrices.take(3) }
                }
                if (previewItems.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0x9E12452E),
                        border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldBrightPill.copy(alpha = 0.38f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenMarkets)
                            .testTag("home_market_ticker_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.ShowChart,
                                        contentDescription = strings.marketTitle,
                                        tint = HarvestGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.marketTitle,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = "${strings.marketTickerCta} ▸",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = EmeraldGlowMint
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                previewItems.forEach { m ->
                                    val up = m.changePercent >= 0.0
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0x55082417))
                                            .padding(horizontal = 8.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = m.name(lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AgroTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "৳${m.avgPrice.toInt()}/${if (lang == AppLanguage.BN) m.unitBn else m.unitEn}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (up) EmeraldGlowMint else AgroErrorLight,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Glassmorphic Rounded Search Input
            item {
                StaggeredEntrance(index = 1) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.14f),
                                        Color.White.copy(alpha = 0.08f)
                                    )
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(28.dp))
                    ) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = {
                                Text(
                                    text = strings.searchHint,
                                    color = AgroTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Search,
                                    contentDescription = strings.searchHint,
                                    tint = Color.White.copy(alpha = 0.85f)
                                )
                            },
                            trailingIcon = {
                                if (state.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(
                                            Icons.Filled.Clear,
                                            contentDescription = strings.clearFilters,
                                            tint = Color.White
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = EmeraldBrightPill,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("discovery_search_input")
                        )
                    }
                }
            }

            // 3. Sleek Glass Dropdown Pills for Division, District (+ Upazila when selected)
            item {
                StaggeredEntrance(index = 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item {
                                GlassDropdownPill(
                                    icon = Icons.Outlined.Tune,
                                    label = if (state.selectedDivision == "ALL") {
                                        if (lang == AppLanguage.BN) "বিভাগ" else "Division"
                                    } else {
                                        divisions.find { it.nameEn == state.selectedDivision }
                                            ?.let { if (lang == AppLanguage.BN) it.nameBn else it.nameEn }
                                            ?: state.selectedDivision
                                    },
                                    options = listOf("ALL" to if (lang == AppLanguage.BN) "সকল বিভাগ" else "All Divisions") +
                                        divisions.map { it.nameEn to if (lang == AppLanguage.BN) it.nameBn else it.nameEn },
                                    onSelect = onDivisionChange
                                )
                            }
                            item {
                                GlassDropdownPill(
                                    icon = Icons.Outlined.LocationOn,
                                    label = if (state.selectedDistrict == "ALL") {
                                        if (lang == AppLanguage.BN) "জেলা" else "District"
                                    } else {
                                        districtOptions.find { it.nameEn == state.selectedDistrict }
                                            ?.let { if (lang == AppLanguage.BN) it.nameBn else it.nameEn }
                                            ?: state.selectedDistrict
                                    },
                                    options = listOf("ALL" to if (lang == AppLanguage.BN) "সকল জেলা" else "All Districts") +
                                        districtOptions.map { it.nameEn to if (lang == AppLanguage.BN) it.nameBn else it.nameEn },
                                    onSelect = onDistrictChange
                                )
                            }
                            if (upazilaOptions.isNotEmpty()) {
                                item {
                                    GlassDropdownPill(
                                        icon = Icons.Outlined.Place,
                                        label = if (state.selectedUpazila == "ALL") {
                                            if (lang == AppLanguage.BN) "উপজেলা" else "Upazila"
                                        } else {
                                            upazilaOptions.find { it.nameEn == state.selectedUpazila }
                                                ?.let { if (lang == AppLanguage.BN) it.nameBn else it.nameEn }
                                                ?: state.selectedUpazila
                                        },
                                        options = listOf("ALL" to if (lang == AppLanguage.BN) "সকল উপজেলা" else "All Upazilas") +
                                            upazilaOptions.map { it.nameEn to if (lang == AppLanguage.BN) it.nameBn else it.nameEn },
                                        onSelect = onUpazilaChange
                                    )
                                }
                            }
                            if (state.selectedDivision != "ALL" || state.selectedCategoryId != "ALL" || state.searchQuery.isNotEmpty()) {
                                item {
                                    Surface(
                                        onClick = onClearFilters,
                                        shape = RoundedCornerShape(50.dp),
                                        color = GlossyOrangeBottom.copy(alpha = 0.28f),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .border(1.dp, GlossyOrangeTop.copy(alpha = 0.6f), RoundedCornerShape(50.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = strings.clearFilters, tint = Color.White, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.clearFilters, color = Color.White, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }

                        // Subcategory chips when a sector filter is selected
                        if (activeCategoryObj != null && activeCategoryObj.subCategories.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    val selected = state.selectedSubCategoryId == "ALL"
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSubCategoryChange("ALL") },
                                        colors = agroFilterChipColors(),
                                        border = agroFilterChipBorder(selected),
                                        label = { Text(if (lang == AppLanguage.BN) "সকল উপ-খাত" else "All Sub") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                                items(activeCategoryObj.subCategories) { sub ->
                                    val selected = state.selectedSubCategoryId == sub.id
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSubCategoryChange(sub.id) },
                                        colors = agroFilterChipColors(),
                                        border = agroFilterChipBorder(selected),
                                        label = { Text(if (lang == AppLanguage.BN) sub.nameBn else sub.nameEn) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Tilted / Layered 3D Isometric Sector Cards (all 18 agro sectors)
            if (state.isSyncing && filteredCategories.isEmpty()) {
                items(4) { AgroShimmerCard(height = 116.dp, shape = RoundedCornerShape(22.dp)) }
            } else if (filteredCategories.isEmpty()) {
                item { EmptyStateCard(strings.noMatches, Icons.Outlined.SearchOff) }
            } else {
                itemsIndexed(filteredCategories) { idx, cat ->
                    StaggeredEntrance(index = (idx + 3).coerceAtMost(8)) {
                        IsometricSectorCard(
                            category = cat,
                            index = idx,
                            lang = lang,
                            tilt = tilt,
                            bobPhase = bobPhase,
                            reducedMotion = reducedMotion,
                            onClick = { onOpenCategory(cat) }
                        )
                    }
                }
            }

            // 5. Featured CMS Advisories in matching emerald glass cards
            if (state.cmsPosts.any { it.published }) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (lang == AppLanguage.BN) "সর্বশেষ কৃষি পরামর্শ" else "Featured Advisories",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                itemsIndexed(state.cmsPosts.filter { it.published }) { idx, post ->
                    StaggeredEntrance(index = (idx + 2).coerceAtMost(8)) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = GlassCardBg,
                            contentColor = Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .agroTouchTilt3D(
                                    deviceTilt = tilt,
                                    maxTiltDeg = 5.5f,
                                    baseElevation = 6.dp,
                                    activeElevation = 14.dp,
                                    shape = RoundedCornerShape(20.dp),
                                    reducedMotion = reducedMotion
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = EmeraldBrightPill,
                                        shape = RoundedCornerShape(50.dp)
                                    ) {
                                        Text(
                                            text = state.categories.find { it.id == post.categoryId }?.name(lang) ?: post.categoryId,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF052E16),
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = post.updatedDate,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AgroTextMuted
                                    )
                                }
                                Text(
                                    text = if (lang == AppLanguage.BN) post.titleBn else post.titleEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (lang == AppLanguage.BN) post.bodyBn else post.bodyEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AgroTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Floating Glass Badge ("১৮টি কৃষি খামার" with colored dots) perched above the bottom bar
        Surface(
            shape = RoundedCornerShape(50.dp),
            color = Color(0xCC113B28),
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 10.dp)
                .border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(50.dp))
                .testTag("floating_sectors_badge")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(EmeraldBrightPill))
                Box(Modifier.size(8.dp).clip(CircleShape).background(HarvestGold))
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFF97316)))
                Spacer(Modifier.width(2.dp))
                Text(
                    text = if (lang == AppLanguage.BN) "${toBengaliDigits(state.categories.size)}টি কৃষি খামার"
                    else "${state.categories.size} Agro Sectors",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // Category Detail Dialog (3D Flip/Scale Modal)
    state.detailCategory?.let { cat ->
        CategoryDetailDialog(
            category = cat,
            lang = lang,
            strings = strings,
            onDismiss = onCloseCategory,
            onCreateFarm = {
                onCloseCategory()
                onCreateFarmInCategory(cat)
            }
        )
    }
}

@Composable
private fun HeroBannerCard(
    strings: AppStrings,
    tilt: Offset,
    reducedMotion: Boolean,
    onCtaClick: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_tractor) else null
    val ctaInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(198.dp)
            .agroTouchTilt3D(
                deviceTilt = tilt,
                maxTiltDeg = 6f,
                baseElevation = 14.dp,
                activeElevation = 22.dp,
                shape = RoundedCornerShape(24.dp),
                reducedMotion = reducedMotion
            )
            .clip(RoundedCornerShape(24.dp))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.48f),
                        EmeraldBrightPill.copy(alpha = 0.25f),
                        Color.White.copy(alpha = 0.14f)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        // Sunlit farm/tractor diorama background slightly parallax-shifted
        AsyncImage(
            model = R.drawable.img_hero_tractor,
            contentDescription = strings.heroTitle,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (!reducedMotion) {
                        translationX = tilt.x * 12f
                        translationY = tilt.y * 8f
                        scaleX = 1.07f
                        scaleY = 1.07f
                    }
                }
        )
        // Left emerald glass scrim for ultra-crisp Bengali text legibility while tractor glows on right
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xEC0D3522),
                        0.48f to Color(0xB80F3D28),
                        0.78f to Color(0x280F3D28),
                        1.0f to Color.Transparent
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.heroTitle,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 31.sp
                ),
                color = Color.White,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(0.72f)
            )
            // Elevated glossy orange CTA button matching reference mockup
            Surface(
                onClick = onCtaClick,
                interactionSource = ctaInteraction,
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .agro3DPress(
                        interactionSource = ctaInteraction,
                        tilt = tilt,
                        maxTiltDeg = 3.5f,
                        pressedScale = 0.94f,
                        reducedMotion = reducedMotion
                    )
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(GlossyOrangeTop, GlossyOrangeBottom)
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                    .testTag("hero_cta_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.heroCta,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        ),
                        color = Color.White
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassDropdownPill(
    icon: ImageVector,
    label: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(50.dp),
            color = Color.White.copy(alpha = 0.13f),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(50.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = label, tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(16.dp))
                Text(label, color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = Color(0xFF14422C)
        ) {
            options.forEach { (key, display) ->
                DropdownMenuItem(
                    text = { Text(display, color = Color.White) },
                    onClick = {
                        onSelect(key)
                        expanded = false
                    }
                )
            }
        }
    }
}

private fun sectorIsoDrawable(categoryId: String): Int = when (categoryId) {
    "poultry", "duck", "quail_bird" -> R.drawable.img_iso_poultry
    "dairy", "cattle", "goat_sheep" -> R.drawable.img_iso_dairy
    "fish" -> R.drawable.img_iso_fish
    "compost" -> R.drawable.img_iso_compost
    "smart_agri" -> R.drawable.img_iso_smart_agri
    "apiculture" -> R.drawable.img_iso_apiculture
    "agro_proc" -> R.drawable.img_iso_agro_proc
    "farm_mgmt" -> R.drawable.img_iso_farm_mgmt
    "vegetable", "organic", "crop", "hydroponics", "nursery", "fodder" -> R.drawable.img_iso_veg
    else -> R.drawable.img_iso_veg
}

@Composable
private fun IsometricSectorCard(
    category: AgroCategory,
    index: Int,
    lang: AppLanguage,
    tilt: Offset,
    bobPhase: Float,
    reducedMotion: Boolean,
    onClick: () -> Unit
) {
    val isoDrawable = remember(category.id) { sectorIsoDrawable(category.id) }

    val restAngle = remember(index) {
        when (index % 4) {
            0 -> -2.2f
            1 -> 1.7f
            2 -> -1.4f
            else -> 1.2f
        }
    }

    val cardBrush = remember(category.id) {
        when (category.id) {
            "fish", "duck", "smart_agri" -> Brush.horizontalGradient(
                listOf(Color(0xD9124F68), Color(0xB8186680), Color(0x99124F68))
            )
            "apiculture", "farm_mgmt" -> Brush.horizontalGradient(
                listOf(Color(0xD9423B15), Color(0xB8594C1A), Color(0x992D3E1C))
            )
            "compost", "agro_proc" -> Brush.horizontalGradient(
                listOf(Color(0xD92B4725), Color(0xB83C6131), Color(0x991C4227))
            )
            "vegetable", "organic", "hydroponics", "nursery" -> Brush.horizontalGradient(
                listOf(Color(0xCC1B5C34), Color(0xA6277344), Color(0x881A5231))
            )
            else -> Brush.horizontalGradient(
                listOf(Color(0xCC1C543A), Color(0xB029694A), Color(0x8F184A33))
            )
        }
    }

    // Real bilingual sector pill tag (NEVER literal hex string!)
    val tagPillText = remember(category, lang) {
        val subs = category.subCategories.take(2)
        if (subs.isNotEmpty()) {
            subs.joinToString(" • ") { if (lang == AppLanguage.BN) it.nameBn else it.nameEn }
        } else {
            category.avgRoiLabel
        }
    }

    val density = LocalDensity.current.density
    val idleBobY = if (reducedMotion) 0f else sin(bobPhase + index * 1.1f).toFloat() * 5.5f * density
    val accent = Color(category.accentHex)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .graphicsLayer {
                if (!reducedMotion) {
                    rotationZ = restAngle
                }
            }
            .agroTouchTilt3D(
                deviceTilt = tilt,
                maxTiltDeg = 6.5f,
                baseElevation = 10.dp,
                activeElevation = 20.dp,
                shape = RoundedCornerShape(22.dp),
                reducedMotion = reducedMotion
            )
            .clickable(onClick = onClick)
            .testTag("category_card_${category.id}")
    ) {
        // Frosted glass angled sector card body
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(cardBrush)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.44f),
                            EmeraldBrightPill.copy(alpha = 0.25f),
                            Color.White.copy(alpha = 0.14f)
                        )
                    ),
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            // Subtle inner light gloss streak across top edge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(0.62f)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = category.name(lang),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 23.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Bright #2ECC71 emerald green pill with real Bengali/English sector tags
                Surface(
                    color = EmeraldBrightPill,
                    shape = RoundedCornerShape(50.dp),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = tagPillText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF052E16),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Pop-out floating 3D isometric diorama illustration on right edge with idle bobbing!
        Image(
            painter = painterResource(isoDrawable),
            contentDescription = category.name(lang),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp)
                .size(124.dp)
                .offset(y = (-10).dp)
                .graphicsLayer {
                    translationY = idleBobY
                    rotationY = if (reducedMotion) 0f else tilt.x * 10f
                    rotationX = if (reducedMotion) 0f else -tilt.y * 8f
                    cameraDistance = 14f * density
                }
        )
    }
}

private fun toBengaliDigits(value: Int): String {
    val digits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    return value.toString().map { ch ->
        if (ch in '0'..'9') digits[ch - '0'] else ch
    }.joinToString("")
}

@Composable
private fun CategoryDetailDialog(
    category: AgroCategory,
    lang: AppLanguage,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onCreateFarm: () -> Unit
) {
    val accent = Color(category.accentHex)
    val isoDrawable = remember(category.id) { sectorIsoDrawable(category.id) }
    Agro3DModalDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(
                    painter = painterResource(isoDrawable),
                    contentDescription = category.name(lang),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(72.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = category.name(lang),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${strings.avgRoi}: ${category.avgRoiLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = HarvestGold,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text(category.desc(lang), style = MaterialTheme.typography.bodyMedium, color = AgroTextSecondary)
            HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
            Text(strings.subcategories, style = MaterialTheme.typography.titleSmall, color = EmeraldGlowMint, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(category.subCategories) { sub ->
                    Surface(color = EmeraldBrightPill, shape = RoundedCornerShape(50.dp)) {
                        Text(
                            if (lang == AppLanguage.BN) sub.nameBn else sub.nameEn,
                            color = Color(0xFF052E16),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Text(strings.bestPractices, style = MaterialTheme.typography.titleSmall, color = EmeraldGlowMint, fontWeight = FontWeight.Bold)
            Surface(color = Color.White.copy(alpha = 0.08f), contentColor = Color.White, shape = RoundedCornerShape(12.dp)) {
                Text(
                    text = category.guide(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.padding(12.dp)
                )
            }
            Surface(
                color = Color(0x33F59E0B),
                contentColor = Color.White,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, HarvestGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(strings.seasonTip, style = MaterialTheme.typography.labelMedium, color = HarvestGold, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(category.seasonTip(lang), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.92f))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    modifier = Modifier.weight(0.75f).heightIn(min = 48.dp)
                ) { Text(strings.close, color = Color.White) }
                Button(
                    onClick = onCreateFarm,
                    colors = agroOrangeButtonColors(),
                    modifier = Modifier.weight(1.6f).heightIn(min = 48.dp).testTag("start_farm_sector_cta")
                ) {
                    Text(
                        text = if (lang == AppLanguage.BN) "এই খাতে খামার শুরু করুন" else strings.startFarmWithCategory,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
