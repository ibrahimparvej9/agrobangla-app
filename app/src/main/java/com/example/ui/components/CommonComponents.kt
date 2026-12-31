package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.i18n.AppStrings
import com.example.data.model.AppLanguage
import com.example.data.model.LedgerEntry
import com.example.data.model.ProductionLog
import com.example.ui.motion.Agro3DModalDialog
import com.example.ui.motion.agroTouchTilt3D
import com.example.ui.motion.rememberPrefersReducedMotion
import com.example.ui.theme.*
import kotlin.math.max

fun categoryIconFor(key: String): ImageVector = when (key) {
    "poultry" -> Icons.Filled.Egg
    "dairy" -> Icons.Filled.LocalDrink
    "cattle" -> Icons.Filled.Pets
    "goat" -> Icons.Filled.crueltyFreeFallback()
    "fish" -> Icons.Filled.SetMeal
    "duck" -> Icons.Filled.Water
    "bird" -> Icons.Filled.FlutterDash
    "crop" -> Icons.Filled.Grass
    "vegetable" -> Icons.Filled.Eco
    "organic" -> Icons.Filled.Spa
    "compost" -> Icons.Filled.Compost
    "smart" -> Icons.Filled.Sensors
    "hydroponics" -> Icons.Filled.WaterDrop
    "management" -> Icons.Filled.Assessment
    "honey" -> Icons.Filled.Hexagon
    "nursery" -> Icons.Filled.Park
    "processing" -> Icons.Filled.Factory
    "fodder" -> Icons.Filled.Agriculture
    else -> Icons.Filled.Agriculture
}

private fun Icons.Filled.crueltyFreeFallback(): ImageVector = Icons.Filled.CrueltyFree

@Composable
fun AgroTopHeader(
    strings: AppStrings,
    language: AppLanguage,
    isLiveConnected: Boolean,
    isSyncing: Boolean,
    unreadCount: Int,
    onToggleLanguage: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x551F6344),
                        Color(0x28184E35)
                    )
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.ic_agro_bangla_logo),
                contentDescription = strings.appName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(44.dp)
                    .agroTouchTilt3D(
                        maxTiltDeg = 6f,
                        baseElevation = 4.dp,
                        activeElevation = 10.dp,
                        shape = RoundedCornerShape(12.dp),
                        reducedMotion = reducedMotion
                    )
                    .testTag("header_brand_logo")
            )
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (language == AppLanguage.BN) "এগ্রোবাংলা" else "AgroBangla",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (language == AppLanguage.BN) "AgroBangla" else "এগ্রোবাংলা",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgroTextSecondary,
                    maxLines = 1
                )
            }

            // 3 Glassmorphic Square Icon Buttons (48dp touch targets)
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassHeaderSquareButton(
                    icon = Icons.Outlined.Translate,
                    contentDescription = strings.language,
                    onClick = onToggleLanguage,
                    testTag = "language_toggle_button"
                )
                Box {
                    GlassHeaderSquareButton(
                        icon = Icons.Outlined.Notifications,
                        contentDescription = strings.notifications,
                        onClick = onOpenNotifications,
                        testTag = "notifications_button"
                    )
                    if (unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 6.dp)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color(0xFFFDE68A), HarvestGold)
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                        )
                    }
                }
                GlassHeaderSquareButton(
                    icon = Icons.Outlined.Tune,
                    contentDescription = strings.settings,
                    onClick = onOpenSettings,
                    testTag = "settings_button"
                )
            }
        }
        HorizontalDivider(
            color = Color.White.copy(alpha = 0.14f),
            thickness = 1.dp,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun GlassHeaderSquareButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.10f)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
fun agroTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    disabledTextColor = Color.White,
    cursorColor = EmeraldBrightPill,
    focusedBorderColor = EmeraldBrightPill,
    unfocusedBorderColor = Color.White.copy(alpha = 0.36f),
    disabledBorderColor = Color.White.copy(alpha = 0.32f),
    focusedLabelColor = EmeraldGlowMint,
    unfocusedLabelColor = AgroTextSecondary,
    disabledLabelColor = AgroTextSecondary,
    focusedPlaceholderColor = AgroTextMuted,
    unfocusedPlaceholderColor = AgroTextMuted,
    focusedLeadingIconColor = EmeraldGlowMint,
    unfocusedLeadingIconColor = AgroTextSecondary,
    focusedTrailingIconColor = EmeraldGlowMint,
    unfocusedTrailingIconColor = AgroTextSecondary,
    disabledTrailingIconColor = AgroTextSecondary,
    focusedContainerColor = Color(0x550B2E1E),
    unfocusedContainerColor = Color(0x400B2E1E),
    disabledContainerColor = Color(0x400B2E1E)
)

@Composable
fun agroFilterChipColors(): SelectableChipColors = FilterChipDefaults.filterChipColors(
    containerColor = Color.White.copy(alpha = 0.12f),
    labelColor = Color.White,
    iconColor = AgroTextSecondary,
    selectedContainerColor = EmeraldBrightPill,
    selectedLabelColor = Color(0xFF052E16),
    selectedLeadingIconColor = Color(0xFF052E16)
)

@Composable
fun agroFilterChipBorder(selected: Boolean): androidx.compose.foundation.BorderStroke =
    androidx.compose.foundation.BorderStroke(
        width = 1.dp,
        color = if (selected) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.32f)
    )

@Composable
fun agroGlassOutlinedButtonColors(): ButtonColors = ButtonDefaults.outlinedButtonColors(
    containerColor = Color.White.copy(alpha = 0.12f),
    contentColor = Color.White,
    disabledContainerColor = Color.White.copy(alpha = 0.06f),
    disabledContentColor = Color.White.copy(alpha = 0.45f)
)

@Composable
fun agroGlassButtonBorder(): androidx.compose.foundation.BorderStroke =
    androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))

@Composable
fun agroPrimaryButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
    containerColor = EmeraldBrightPill,
    contentColor = Color(0xFF052E16),
    disabledContainerColor = EmeraldBrightPill.copy(alpha = 0.35f),
    disabledContentColor = Color.White.copy(alpha = 0.6f)
)

@Composable
fun agroSolidGreenButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
    containerColor = Color(0xFF15803D),
    contentColor = Color.White,
    disabledContainerColor = Color(0xFF15803D).copy(alpha = 0.4f),
    disabledContentColor = Color.White.copy(alpha = 0.6f)
)

@Composable
fun agroDangerButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
    containerColor = AgroError,
    contentColor = Color.White,
    disabledContainerColor = AgroError.copy(alpha = 0.4f),
    disabledContentColor = Color.White.copy(alpha = 0.6f)
)

@Composable
fun agroOrangeButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
    containerColor = GlossyOrangeBottom,
    contentColor = Color.White,
    disabledContainerColor = GlossyOrangeBottom.copy(alpha = 0.4f),
    disabledContentColor = Color.White.copy(alpha = 0.6f)
)

@Composable
fun agroHighContrastAccent(color: Color): Color = when (color) {
    PaddyEmerald -> EmeraldGlowMint
    LeafGreen -> EmeraldGlowMint
    PondTeal -> PondCyanLight
    AgroError -> AgroErrorLight
    else -> color
}

@Composable
fun KpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val readableAccent = agroHighContrastAccent(accent)
    Surface(
        modifier = modifier
            .agroTouchTilt3D(
                maxTiltDeg = 6f,
                baseElevation = 4.dp,
                activeElevation = 12.dp,
                shape = RoundedCornerShape(18.dp),
                reducedMotion = reducedMotion
            )
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = GlassCardBg,
        contentColor = Color.White,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = AgroTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(readableAccent.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = label, tint = readableAccent, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = readableAccent
                )
            }
        }
    }
}

@Composable
fun StatusPill(label: String, color: Color) {
    val readable = agroHighContrastAccent(color)
    Surface(
        color = readable.copy(alpha = 0.18f),
        contentColor = readable,
        shape = RoundedCornerShape(50.dp),
        modifier = Modifier.border(1.dp, readable.copy(alpha = 0.45f), RoundedCornerShape(50.dp))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = readable,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
fun EmptyStateCard(message: String, icon: ImageVector = Icons.Outlined.Inventory2) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassCardBg,
        contentColor = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = message,
                tint = EmeraldGlowMint,
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = AgroTextSecondary
            )
        }
    }
}

// Custom Canvas Analytics Charts
@Composable
fun ProductionBarChart(
    title: String,
    logs: List<ProductionLog>,
    currency: String
) {
    val sorted = remember(logs) { logs.sortedBy { it.date }.takeLast(6) }
    val maxVal = remember(sorted) { max(sorted.maxOfOrNull { it.totalValue } ?: 1.0, 1.0) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = GlassCardBg,
        contentColor = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(Modifier.height(14.dp))
            if (sorted.isEmpty()) {
                Text("—", color = AgroTextMuted)
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                ) {
                    val steps = 3
                    for (i in 0..steps) {
                        val y = size.height * i / steps
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                    val count = sorted.size
                    val slotW = size.width / count
                    val barW = slotW * 0.56f
                    sorted.forEachIndexed { i, item ->
                        val ratio = (item.totalValue / maxVal).toFloat().coerceIn(0.05f, 1f)
                        val barH = size.height * 0.88f * ratio
                        val left = i * slotW + (slotW - barW) / 2f
                        val top = size.height - barH
                        drawRoundRect(
                            color = if (i % 2 == 0) primary else secondary,
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    sorted.forEach { item ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$currency${(item.totalValue / 1000).let { if (it >= 1) "${"%.1f".format(it)}k" else item.totalValue.toInt().toString() }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = item.date.takeLast(5),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpenseDonutChart(
    title: String,
    entries: List<LedgerEntry>,
    currency: String
) {
    val grouped = remember(entries) {
        entries.filter { it.entryType == "Expense" || it.entryType == "Due" }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
            .take(5)
    }
    val total = remember(grouped) { max(grouped.sumOf { it.value }, 1.0) }
    val palette = listOf(EmeraldBrightPill, HarvestGold, PondCyanLight, AgroVioletLight, AgroErrorLight)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = GlassCardBg,
        contentColor = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(128.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 20.dp.toPx()
                        var startAngle = -90f
                        if (grouped.isEmpty()) {
                            drawArc(
                                color = Color.LightGray.copy(alpha = 0.35f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Butt),
                                topLeft = Offset(stroke / 2, stroke / 2),
                                size = Size(size.width - stroke, size.height - stroke)
                            )
                        } else {
                            grouped.forEachIndexed { idx, entry ->
                                val sweep = (entry.value / total * 360f).toFloat().coerceAtLeast(4f)
                                drawArc(
                                    color = palette[idx % palette.size],
                                    startAngle = startAngle,
                                    sweepAngle = sweep - 2f,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Butt),
                                    topLeft = Offset(stroke / 2, stroke / 2),
                                    size = Size(size.width - stroke, size.height - stroke)
                                )
                                startAngle += sweep
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$currency${"%,.0f".format(if (grouped.isEmpty()) 0.0 else total)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    grouped.forEachIndexed { idx, entry ->
                        val pct = (entry.value / total * 100).toInt()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(palette[idx % palette.size])
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = entry.key,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (grouped.isEmpty()) {
                        Text("No expense records", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun ProfitComparisonChart(
    title: String,
    income: Double,
    expense: Double,
    dues: Double,
    strings: AppStrings
) {
    val maxVal = max(max(income, expense), max(dues, 1.0))
    val profit = (income - expense).coerceAtLeast(0.0)
    val items = listOf(
        Triple(strings.income, income, AgroSuccess),
        Triple(strings.expense, expense, AgroErrorLight),
        Triple(strings.netProfit, profit, EmeraldGlowMint),
        Triple(strings.creditDues, dues, HarvestGold)
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = GlassCardBg,
        contentColor = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            items.forEach { (label, value, color) ->
                val frac = (value / maxVal).toFloat().coerceIn(0.02f, 1f)
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${strings.currency}${"%,.0f".format(value)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(frac)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(color)
                        )
                    }
                }
            }
        }
    }
}

data class MonthlyPnlBucket(
    val yearMonth: String,
    val shortLabel: String,
    val income: Double,
    val expense: Double
) {
    val net: Double get() = income - expense
}

@Composable
fun MultiMonthPnlChart(
    title: String,
    entries: List<LedgerEntry>,
    lang: AppLanguage,
    currency: String
) {
    val isBn = lang == AppLanguage.BN
    val bnShortMonths = remember {
        listOf("জানু", "ফেব", "মার্চ", "এপ্রি", "মে", "জুন", "জুলা", "আগ", "সেপ", "অক্টো", "নভে", "ডিসে")
    }
    val enShortMonths = remember {
        listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    }
    val buckets = remember(entries, lang) {
        val valid = entries.filter { it.date.length >= 7 && Regex("""^\d{4}-\d{2}""").containsMatchIn(it.date) }
        val grouped = valid.groupBy { it.date.take(7) }
        grouped.entries
            .sortedBy { it.key }
            .takeLast(6)
            .map { (ym, list) ->
                val mIdx = (ym.substringAfter("-").toIntOrNull() ?: 1).coerceIn(1, 12) - 1
                val short = if (isBn) bnShortMonths[mIdx] else enShortMonths[mIdx]
                MonthlyPnlBucket(
                    yearMonth = ym,
                    shortLabel = short,
                    income = list.filter { it.entryType == "Income" }.sumOf { it.amount },
                    expense = list.filter { it.entryType == "Expense" }.sumOf { it.amount }
                )
            }
    }
    val maxVal = remember(buckets) {
        max(buckets.maxOfOrNull { max(it.income, it.expense) } ?: 1.0, 1.0)
    }
    var reveal by remember { mutableStateOf(false) }
    LaunchedEffect(buckets) { reveal = true }
    val growth by animateFloatAsState(
        targetValue = if (reveal) 1f else 0.05f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "pnl_bar_growth"
    )
    val gridColor = Color.White.copy(alpha = 0.12f)
    val incomeBar = EmeraldBrightPill
    val expenseBar = Color(0xFFF87171)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = GlassCardBg,
        contentColor = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .testTag("multi_month_pnl_chart")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(incomeBar))
                        Text(if (isBn) "আয়" else "Inc", style = MaterialTheme.typography.labelSmall, color = AgroTextSecondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(expenseBar))
                        Text(if (isBn) "ব্যয়" else "Exp", style = MaterialTheme.typography.labelSmall, color = AgroTextSecondary)
                    }
                }
            }

            if (buckets.isEmpty()) {
                Text(
                    text = if (isBn) "তুলনা দেখাতে এখনো কোনো লেনদেন নেই" else "No monthly transactions yet to compare",
                    style = MaterialTheme.typography.bodySmall,
                    color = AgroTextMuted
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                ) {
                    val steps = 3
                    for (i in 0..steps) {
                        val y = size.height * i / steps
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                    val count = buckets.size
                    val slotW = size.width / count
                    val barW = (slotW * 0.28f).coerceAtMost(22.dp.toPx())
                    val pairGap = 4.dp.toPx()
                    buckets.forEachIndexed { idx, b ->
                        val centerX = idx * slotW + slotW / 2f
                        val incRatio = ((b.income / maxVal).toFloat() * growth).coerceIn(0.03f, 1f)
                        val expRatio = ((b.expense / maxVal).toFloat() * growth).coerceIn(0.03f, 1f)
                        val incH = if (b.income > 0) size.height * 0.90f * incRatio else 3.dp.toPx()
                        val expH = if (b.expense > 0) size.height * 0.90f * expRatio else 3.dp.toPx()
                        drawRoundRect(
                            color = incomeBar,
                            topLeft = Offset(centerX - barW - pairGap / 2f, size.height - incH),
                            size = Size(barW, incH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        drawRoundRect(
                            color = expenseBar,
                            topLeft = Offset(centerX + pairGap / 2f, size.height - expH),
                            size = Size(barW, expH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }

                // Month labels + net delta badges
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    buckets.forEach { b ->
                        val isGain = b.net >= 0
                        val badgeColor = if (isGain) EmeraldGlowMint else AgroErrorLight
                        val absK = kotlin.math.abs(b.net) / 1000.0
                        val deltaTxt = "${if (isGain) "+" else "-"}$currency${if (absK >= 1.0) "${"%.1f".format(absK)}k" else kotlin.math.abs(b.net).toInt().toString()}"
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = b.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = badgeColor.copy(alpha = 0.16f),
                                modifier = Modifier.border(0.8.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                            ) {
                                Text(
                                    text = deltaTxt,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = badgeColor,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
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
fun SimpleDropdownField(
    label: String,
    selectedText: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = {
                Icon(Icons.Filled.ArrowDropDown, contentDescription = label)
            },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true },
            singleLine = true,
            enabled = false,
            colors = agroTextFieldColors()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { expanded = true }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = DropdownSurfaceEmerald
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

@Composable
fun EditDeleteActions(
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    strings: AppStrings,
    tintOverride: Color? = null,
    testTagPrefix: String = "item"
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onEdit,
            modifier = Modifier.testTag("${testTagPrefix}_edit_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = strings.edit,
                tint = tintOverride ?: EmeraldGlowMint,
                modifier = Modifier.size(19.dp)
            )
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("${testTagPrefix}_delete_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = strings.delete,
                tint = tintOverride ?: AgroErrorLight,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    itemLabel: String,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Agro3DModalDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(AgroError.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteForever,
                    contentDescription = strings.delete,
                    tint = AgroErrorLight
                )
            }
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Text(strings.confirmDeleteMessage, style = MaterialTheme.typography.bodyMedium, color = AgroTextSecondary)
            if (itemLabel.isNotBlank()) {
                StatusPill(itemLabel, AgroErrorLight)
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(strings.cancel, color = Color.White)
                }
                Button(
                    onClick = {
                        onConfirm()
                        onDismiss()
                    },
                    colors = agroDangerButtonColors(),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("confirm_delete_button")
                ) {
                    Text(strings.delete, color = Color.White)
                }
            }
        }
    }
}

// Suppress unused helper note: kept for subtle trend accents if needed
private fun drawSmoothSparkline(path: Path, points: List<Offset>) {
    if (points.isEmpty()) return
    path.moveTo(points.first().x, points.first().y)
    for (i in 1 until points.size) {
        path.lineTo(points[i].x, points[i].y)
    }
}
