package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.i18n.AppStrings
import com.example.data.model.*
import com.example.data.seed.SeedData
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import com.example.data.export.ReportExporter
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.components.SimpleDropdownField
import com.example.ui.components.agroOrangeButtonColors
import com.example.ui.components.agroSolidGreenButtonColors
import com.example.ui.components.agroTextFieldColors
import com.example.ui.motion.Agro3DModalDialog
import com.example.ui.theme.AgroErrorLight
import com.example.ui.theme.AgroSuccess
import com.example.ui.theme.AgroTextSecondary
import com.example.ui.theme.DialogSurfaceEmerald
import com.example.ui.theme.EmeraldBrightPill
import com.example.ui.theme.EmeraldGlowMint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun parseNumber(input: String): Double =
    input.replace(",", "").replace("৳", "").trim().toDoubleOrNull() ?: 0.0

private fun fmtNum(v: Double): String =
    if (v == 0.0) "" else if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()

@Composable
fun AddFarmDialog(
    strings: AppStrings,
    lang: AppLanguage,
    categories: List<AgroCategory>,
    preselectedCategoryId: String = "dairy",
    existing: Farm? = null,
    onDismiss: () -> Unit,
    onCreate: (name: String, categoryId: String, division: String, district: String, upazila: String, area: String, notes: String) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var catId by remember(existing) { mutableStateOf(existing?.categoryId ?: preselectedCategoryId) }
    var division by remember(existing) { mutableStateOf(existing?.division ?: "Dhaka") }
    var district by remember(existing) { mutableStateOf(existing?.district ?: "Gazipur") }
    var upazila by remember(existing) { mutableStateOf(existing?.upazila ?: "Sreepur") }
    var area by remember(existing) { mutableStateOf(existing?.areaLabel ?: "2.0 Acres") }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    val divObj = SeedData.bangladeshDivisions.find { it.nameEn == division }
    val distObj = divObj?.districts?.find { it.nameEn == district }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceEmerald,
        titleContentColor = Color.White,
        textContentColor = AgroTextSecondary,
        title = { Text(if (existing != null) strings.editFarm else strings.addFarm, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.farmName) }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                SimpleDropdownField(
                    label = strings.allCategories,
                    selectedText = categories.find { it.id == catId }?.name(lang) ?: catId,
                    options = categories.map { it.id to it.name(lang) },
                    onSelect = { catId = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdownField(
                        label = if (lang == AppLanguage.BN) "বিভাগ" else "Division",
                        selectedText = division,
                        options = SeedData.bangladeshDivisions.map { it.nameEn to if (lang == AppLanguage.BN) it.nameBn else it.nameEn },
                        onSelect = {
                            division = it
                            val firstDist = SeedData.bangladeshDivisions.find { d -> d.nameEn == it }?.districts?.firstOrNull()
                            district = firstDist?.nameEn ?: ""
                            upazila = firstDist?.upazilas?.firstOrNull()?.nameEn ?: ""
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SimpleDropdownField(
                        label = if (lang == AppLanguage.BN) "জেলা" else "District",
                        selectedText = district,
                        options = (divObj?.districts ?: emptyList()).map { it.nameEn to if (lang == AppLanguage.BN) it.nameBn else it.nameEn },
                        onSelect = {
                            district = it
                            upazila = divObj?.districts?.find { d -> d.nameEn == it }?.upazilas?.firstOrNull()?.nameEn ?: ""
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!distObj?.upazilas.isNullOrEmpty()) {
                    SimpleDropdownField(
                        label = if (lang == AppLanguage.BN) "উপজেলা" else "Upazila",
                        selectedText = upazila,
                        options = distObj.upazilas.map { it.nameEn to if (lang == AppLanguage.BN) it.nameBn else it.nameEn },
                        onSelect = { upazila = it }
                    )
                }
                OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text(strings.areaSize) }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notes) }, maxLines = 2, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                colors = agroOrangeButtonColors(),
                onClick = {
                    if (name.isNotBlank()) {
                        onCreate(name, catId, division, district, upazila, area, notes)
                        onDismiss()
                    }
                }
            ) { Text(strings.save, color = Color.White) }
        },
        dismissButton = {
            TextButton(
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                onClick = onDismiss
            ) { Text(strings.cancel, color = Color.White) }
        }
    )
}

@Composable
fun AddInventoryDialog(
    strings: AppStrings,
    existing: InventoryItem? = null,
    onDismiss: () -> Unit,
    lang: AppLanguage = AppLanguage.BN,
    onSave: (name: String, type: String, qty: Double, unit: String, batch: String, status: String) -> Unit
) {
    val isBn = lang == AppLanguage.BN
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var type by remember(existing) { mutableStateOf(existing?.type ?: "Livestock") }
    var qty by remember(existing) { mutableStateOf(existing?.let { fmtNum(it.quantity) }.orEmpty()) }
    var unit by remember(existing) { mutableStateOf(existing?.unit ?: "Heads") }
    var batch by remember(existing) { mutableStateOf(existing?.batchTag ?: "B-01") }
    var status by remember(existing) { mutableStateOf(existing?.status ?: "Healthy") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceEmerald,
        titleContentColor = Color.White,
        textContentColor = AgroTextSecondary,
        title = { Text(if (existing != null) "${strings.edit} • ${strings.modInventory}" else strings.addInventory, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (isBn) "পণ্যের নাম (Item Name)" else "Item Name") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdownField(
                        label = if (isBn) "ধরন" else "Type",
                        selectedText = type,
                        options = listOf("Livestock" to if (isBn) "পশুপালন" else "Livestock", "Crop" to if (isBn) "ফসল" else "Crop", "Aquaculture" to if (isBn) "মাছ চাষ" else "Aquaculture", "Input" to if (isBn) "উপকরণ" else "Input"),
                        onSelect = { type = it },
                        modifier = Modifier.weight(1f)
                    )
                    SimpleDropdownField(
                        label = strings.status,
                        selectedText = status,
                        options = listOf("Healthy" to if (isBn) "সুস্থ" else "Healthy", "Growing" to if (isBn) "বর্ধনশীল" else "Growing", "Ready" to if (isBn) "প্রস্তুত" else "Ready", "Sick" to if (isBn) "অসুস্থ" else "Sick"),
                        onSelect = { status = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text(strings.quantity) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = agroTextFieldColors(), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text(strings.unit) }, colors = agroTextFieldColors(), modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = batch, onValueChange = { batch = it }, label = { Text(strings.batchTag) }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                colors = agroOrangeButtonColors(),
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, type, parseNumber(qty), unit, batch, status)
                        onDismiss()
                    }
                }
            ) { Text(strings.save, color = Color.White) }
        },
        dismissButton = {
            TextButton(
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                onClick = onDismiss
            ) { Text(strings.cancel, color = Color.White) }
        }
    )
}

@Composable
fun AddFeedDialog(
    strings: AppStrings,
    existing: FeedRecord? = null,
    onDismiss: () -> Unit,
    lang: AppLanguage = AppLanguage.BN,
    onSave: (feedName: String, qtyKg: Double, unitCost: Double, batch: String, notes: String, autoPostToLedger: Boolean) -> Unit
) {
    val isBn = lang == AppLanguage.BN
    var feedName by remember(existing) { mutableStateOf(existing?.feedName.orEmpty()) }
    var qty by remember(existing) { mutableStateOf(existing?.let { fmtNum(it.quantityKg) }.orEmpty()) }
    var unitCost by remember(existing) { mutableStateOf(existing?.let { fmtNum(it.unitCost) }.orEmpty()) }
    var batch by remember(existing) { mutableStateOf(existing?.batchTag ?: "DRY-01") }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var autoPost by remember(existing) { mutableStateOf(existing == null) }
    val previewTotal = parseNumber(qty) * parseNumber(unitCost)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceEmerald,
        titleContentColor = Color.White,
        textContentColor = AgroTextSecondary,
        title = { Text(if (existing != null) "${strings.edit} • ${strings.modFeed}" else strings.addFeed, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = feedName, onValueChange = { feedName = it }, label = { Text(if (isBn) "খাদ্যের নাম (Feed Name)" else "Feed Name") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text(if (isBn) "কেজি (Kg)" else "Kg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = agroTextFieldColors(), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = unitCost, onValueChange = { unitCost = it }, label = { Text(strings.unitCost) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = agroTextFieldColors(), modifier = Modifier.weight(1f), singleLine = true)
                }
                Text(
                    text = "${strings.totalCost}: ${strings.currency}${"%,.0f".format(previewTotal)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldGlowMint
                )
                OutlinedTextField(value = batch, onValueChange = { batch = it }, label = { Text(strings.batchTag) }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notes) }, maxLines = 2, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                if (existing == null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, EmeraldBrightPill.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isBn) "স্বয়ংক্রিয়ভাবে খরচের হিসাবে যোগ করুন" else "Auto-post cost to P&L Ledger",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Switch(
                                checked = autoPost,
                                onCheckedChange = { autoPost = it },
                                modifier = Modifier.testTag("feed_autopost_switch")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                colors = agroOrangeButtonColors(),
                onClick = {
                    if (feedName.isNotBlank()) {
                        onSave(feedName, parseNumber(qty), parseNumber(unitCost), batch, notes, autoPost)
                        onDismiss()
                    }
                }
            ) { Text(strings.save, color = Color.White) }
        },
        dismissButton = {
            TextButton(
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                onClick = onDismiss
            ) { Text(strings.cancel, color = Color.White) }
        }
    )
}

@Composable
fun AddHealthDialog(
    strings: AppStrings,
    existing: HealthVaccineRecord? = null,
    onDismiss: () -> Unit,
    lang: AppLanguage = AppLanguage.BN,
    onSave: (batch: String, treatment: String, type: String, nextDue: String, cost: Double, vet: String, status: String, autoPostToLedger: Boolean) -> Unit
) {
    val isBn = lang == AppLanguage.BN
    var batch by remember(existing) { mutableStateOf(existing?.targetBatch ?: "DRY-01") }
    var treatment by remember(existing) { mutableStateOf(existing?.treatmentName.orEmpty()) }
    var type by remember(existing) { mutableStateOf(existing?.type ?: "Vaccine") }
    var nextDue by remember(existing) { mutableStateOf(existing?.nextDueDate ?: "2027-01-15") }
    var cost by remember(existing) { mutableStateOf(existing?.let { fmtNum(it.cost) }.orEmpty()) }
    var vet by remember(existing) { mutableStateOf(existing?.vetName.orEmpty()) }
    var status by remember(existing) { mutableStateOf(existing?.status ?: "Scheduled") }
    var autoPost by remember(existing) { mutableStateOf(existing == null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceEmerald,
        titleContentColor = Color.White,
        textContentColor = AgroTextSecondary,
        title = { Text(if (existing != null) "${strings.edit} • ${strings.modHealth}" else strings.addHealth, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = treatment, onValueChange = { treatment = it }, label = { Text(if (isBn) "টিকা / ওষুধের নাম" else "Vaccine / Medicine") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdownField(
                        label = if (isBn) "ধরন" else "Type",
                        selectedText = type,
                        options = listOf("Vaccine" to if (isBn) "টিকা" else "Vaccine", "Medicine" to if (isBn) "ওষুধ" else "Medicine", "Checkup" to if (isBn) "পরীক্ষা" else "Checkup"),
                        onSelect = { type = it },
                        modifier = Modifier.weight(1f)
                    )
                    SimpleDropdownField(
                        label = strings.status,
                        selectedText = status,
                        options = listOf("Scheduled" to if (isBn) "নির্ধারিত" else "Scheduled", "Due Soon" to if (isBn) "শীঘ্রই" else "Due Soon", "Overdue" to if (isBn) "মেয়াদোত্তীর্ণ" else "Overdue", "Completed" to if (isBn) "সম্পন্ন" else "Completed"),
                        onSelect = { status = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = batch, onValueChange = { batch = it }, label = { Text(strings.batchTag) }, colors = agroTextFieldColors(), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text(strings.amount) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = agroTextFieldColors(), modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = nextDue, onValueChange = { nextDue = it }, label = { Text(strings.nextDueDate) }, placeholder = { Text("YYYY-MM-DD") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = vet, onValueChange = { vet = it }, label = { Text(if (isBn) "পশু চিকিৎসক / কর্মকর্তা" else "Vet / Officer") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                if (existing == null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, EmeraldBrightPill.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isBn) "স্বয়ংক্রিয়ভাবে খরচের হিসাবে যোগ করুন" else "Auto-post cost to P&L Ledger",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Switch(
                                checked = autoPost,
                                onCheckedChange = { autoPost = it },
                                modifier = Modifier.testTag("health_autopost_switch")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                colors = agroOrangeButtonColors(),
                onClick = {
                    if (treatment.isNotBlank()) {
                        onSave(batch, treatment, type, nextDue, parseNumber(cost), vet, status, autoPost)
                        onDismiss()
                    }
                }
            ) { Text(strings.save, color = Color.White) }
        },
        dismissButton = {
            TextButton(
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                onClick = onDismiss
            ) { Text(strings.cancel, color = Color.White) }
        }
    )
}

@Composable
fun AddProductionDialog(
    strings: AppStrings,
    existing: ProductionLog? = null,
    onDismiss: () -> Unit,
    lang: AppLanguage = AppLanguage.BN,
    onSave: (type: String, qty: Double, unit: String, unitPrice: Double, notes: String) -> Unit
) {
    val isBn = lang == AppLanguage.BN
    var itemType by remember(existing) { mutableStateOf(existing?.itemType ?: "Milk") }
    var qty by remember(existing) { mutableStateOf(existing?.let { fmtNum(it.quantity) }.orEmpty()) }
    var unit by remember(existing) { mutableStateOf(existing?.unit ?: "Liter") }
    var price by remember(existing) { mutableStateOf(existing?.let { fmtNum(it.unitPrice) } ?: "85") }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceEmerald,
        titleContentColor = Color.White,
        textContentColor = AgroTextSecondary,
        title = { Text(if (existing != null) "${strings.edit} • ${strings.modProduction}" else strings.addProduction, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SimpleDropdownField(
                    label = if (isBn) "উৎপাদনের ধরন" else "Output Type",
                    selectedText = itemType,
                    options = listOf("Milk" to if (isBn) "দুধ" else "Milk", "Eggs" to if (isBn) "ডিম" else "Eggs", "Harvest" to if (isBn) "ফসল" else "Harvest", "Fish" to if (isBn) "মাছ" else "Fish", "Honey" to if (isBn) "মধু" else "Honey", "Meat" to if (isBn) "মাংস" else "Meat"),
                    onSelect = {
                        itemType = it
                        if (existing == null) unit = when (it) { "Milk" -> "Liter"; "Eggs" -> "Pcs"; else -> "Kg" }
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text(strings.quantity) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = agroTextFieldColors(), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text(strings.unit) }, colors = agroTextFieldColors(), modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text(strings.unitCost) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Text(
                    text = "${strings.totalCost}: ${strings.currency}${"%,.0f".format(parseNumber(qty) * parseNumber(price))}",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldGlowMint
                )
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notes) }, maxLines = 2, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                colors = agroOrangeButtonColors(),
                onClick = {
                    val q = parseNumber(qty)
                    if (q > 0) {
                        onSave(itemType, q, unit, parseNumber(price), notes)
                        onDismiss()
                    }
                }
            ) { Text(strings.save, color = Color.White) }
        },
        dismissButton = {
            TextButton(
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                onClick = onDismiss
            ) { Text(strings.cancel, color = Color.White) }
        }
    )
}

@Composable
fun AddLedgerDialog(
    strings: AppStrings,
    existing: LedgerEntry? = null,
    onDismiss: () -> Unit,
    lang: AppLanguage = AppLanguage.BN,
    onSave: (entryType: String, category: String, amount: Double, party: String, notes: String, dueAmount: Double, settled: Boolean) -> Unit
) {
    val isBn = lang == AppLanguage.BN
    var type by remember(existing) { mutableStateOf(existing?.entryType ?: "Income") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "Sales") }
    var amount by remember(existing) { mutableStateOf(existing?.let { fmtNum(it.amount) }.orEmpty()) }
    var dueAmount by remember(existing) { mutableStateOf(existing?.let { fmtNum(it.dueAmount) }.orEmpty()) }
    var party by remember(existing) { mutableStateOf(existing?.counterparty.orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var settled by remember(existing) { mutableStateOf(existing?.settled ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceEmerald,
        titleContentColor = Color.White,
        textContentColor = AgroTextSecondary,
        title = { Text(if (existing != null) "${strings.edit} • ${strings.modLedger}" else strings.addLedger, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SimpleDropdownField(if (isBn) "লেনদেনের ধরন" else "Entry Type", type, listOf("Income" to strings.income, "Expense" to strings.expense, "Credit" to strings.credit, "Due" to strings.due), {
                    type = it
                    if (it == "Credit" || it == "Due") settled = false
                })
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(if (isBn) "খাত (Category)" else "Category") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text(strings.amount) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = agroTextFieldColors(), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = dueAmount, onValueChange = { dueAmount = it }, label = { Text(strings.dueAmountLabel) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = agroTextFieldColors(), modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = party, onValueChange = { party = it }, label = { Text(strings.counterparty) }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notes) }, maxLines = 2, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.completed, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Switch(checked = settled, onCheckedChange = { settled = it })
                }
            }
        },
        confirmButton = {
            Button(
                colors = agroOrangeButtonColors(),
                onClick = {
                    val amt = parseNumber(amount)
                    if (amt >= 0 && category.isNotBlank()) {
                        onSave(type, category, amt, party, notes, parseNumber(dueAmount), settled)
                        onDismiss()
                    }
                }
            ) { Text(strings.save, color = Color.White) }
        },
        dismissButton = {
            TextButton(
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                onClick = onDismiss
            ) { Text(strings.cancel, color = Color.White) }
        }
    )
}

@Composable
fun RoutineFormDialog(
    strings: AppStrings,
    existing: RoutineReminder? = null,
    onDismiss: () -> Unit,
    lang: AppLanguage = AppLanguage.BN,
    onSave: (title: String, schedule: String, timeLabel: String, category: String) -> Unit
) {
    val isBn = lang == AppLanguage.BN
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var schedule by remember(existing) { mutableStateOf(existing?.schedule ?: "Daily") }
    var time by remember(existing) { mutableStateOf(existing?.timeLabel ?: "07:00 AM") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "Farm") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceEmerald,
        titleContentColor = Color.White,
        textContentColor = AgroTextSecondary,
        title = { Text(if (existing != null) "${strings.edit} • ${strings.modRoutines}" else strings.addRoutine, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (isBn) "রুটিনের শিরোনাম" else "Routine Title") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text(if (isBn) "সময়সূচি (Schedule)" else "Schedule") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text(if (isBn) "সময় (যেমন 07:00 AM)" else "Time (e.g. 07:00 AM)") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(if (isBn) "খাত (Category)" else "Category") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                colors = agroOrangeButtonColors(),
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title, schedule.ifBlank { "Daily" }, time.ifBlank { "07:00 AM" }, category.ifBlank { "Farm" })
                        onDismiss()
                    }
                }
            ) { Text(strings.save, color = Color.White) }
        },
        dismissButton = {
            TextButton(
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                onClick = onDismiss
            ) { Text(strings.cancel, color = Color.White) }
        }
    )
}

@Composable
fun LogbookFormDialog(
    strings: AppStrings,
    existing: LogbookEntry? = null,
    onDismiss: () -> Unit,
    lang: AppLanguage = AppLanguage.BN,
    onSave: (title: String, weather: String, details: String) -> Unit
) {
    val isBn = lang == AppLanguage.BN
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var weather by remember(existing) { mutableStateOf(existing?.weather ?: "Sunny • 24°C") }
    var details by remember(existing) { mutableStateOf(existing?.details.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceEmerald,
        titleContentColor = Color.White,
        textContentColor = AgroTextSecondary,
        title = { Text(if (existing != null) "${strings.edit} • ${strings.modLogbook}" else strings.addLog, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (isBn) "শিরোনাম (Title)" else "Title") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = weather, onValueChange = { weather = it }, label = { Text(if (isBn) "আবহাওয়া (Weather)" else "Weather") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text(if (isBn) "বিস্তারিত (Details)" else "Details") }, minLines = 2, maxLines = 4, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                colors = agroOrangeButtonColors(),
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title, weather, details)
                        onDismiss()
                    }
                }
            ) { Text(strings.save, color = Color.White) }
        },
        dismissButton = {
            TextButton(
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                onClick = onDismiss
            ) { Text(strings.cancel, color = Color.White) }
        }
    )
}

@Composable
fun EmployeeFormDialog(
    strings: AppStrings,
    existing: Employee? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, role: String, phone: String, salary: Double, status: String) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var role by remember(existing) { mutableStateOf(existing?.role ?: "Farm Worker") }
    var phone by remember(existing) { mutableStateOf(existing?.phone.orEmpty()) }
    var salary by remember(existing) { mutableStateOf(existing?.let { fmtNum(it.monthlySalary) } ?: "10000") }
    var status by remember(existing) { mutableStateOf(existing?.status ?: "Active") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceEmerald,
        titleContentColor = Color.White,
        textContentColor = AgroTextSecondary,
        title = { Text(if (existing != null) "${strings.edit} • ${strings.employees}" else strings.addEmployee, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.fullName) }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text(strings.role) }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phone) }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = salary, onValueChange = { salary = it }, label = { Text(strings.salary) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                SimpleDropdownField(strings.status, status, listOf("Active" to "Active", "Inactive" to "Inactive"), { status = it })
            }
        },
        confirmButton = {
            Button(
                colors = agroOrangeButtonColors(),
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, role, phone, parseNumber(salary), status)
                        onDismiss()
                    }
                }
            ) { Text(strings.save, color = Color.White) }
        },
        dismissButton = {
            TextButton(
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                onClick = onDismiss
            ) { Text(strings.cancel, color = Color.White) }
        }
    )
}

@Composable
fun TaskFormDialog(
    strings: AppStrings,
    defaultAssignee: String,
    existing: FarmTask? = null,
    onDismiss: () -> Unit,
    lang: AppLanguage = AppLanguage.BN,
    onSave: (title: String, assignee: String, dueDate: String, priority: String, status: String) -> Unit
) {
    val isBn = lang == AppLanguage.BN
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var assignee by remember(existing) { mutableStateOf(existing?.assigneeName ?: defaultAssignee) }
    var dueDate by remember(existing) { mutableStateOf(existing?.dueDate ?: "2026-12-30") }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: "Medium") }
    var status by remember(existing) { mutableStateOf(existing?.status ?: "Pending") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceEmerald,
        titleContentColor = Color.White,
        textContentColor = AgroTextSecondary,
        title = { Text(if (existing != null) "${strings.edit} • ${strings.tasks}" else strings.addTask, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (isBn) "কাজের শিরোনাম" else "Task Title") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = assignee, onValueChange = { assignee = it }, label = { Text(strings.assignee) }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text(strings.nextDueDate) }, placeholder = { Text("YYYY-MM-DD") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdownField(
                        label = strings.priority,
                        selectedText = priority,
                        options = listOf("Low" to if (isBn) "কম" else "Low", "Medium" to if (isBn) "মাঝারি" else "Medium", "High" to if (isBn) "জরুরি" else "High"),
                        onSelect = { priority = it },
                        modifier = Modifier.weight(1f)
                    )
                    SimpleDropdownField(
                        label = strings.status,
                        selectedText = status,
                        options = listOf("Pending" to if (isBn) "অপেক্ষমাণ" else "Pending", "In Progress" to if (isBn) "চলমান" else "In Progress", "Done" to if (isBn) "সম্পন্ন" else "Done"),
                        onSelect = { status = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                colors = agroOrangeButtonColors(),
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title, assignee, dueDate, priority, status)
                        onDismiss()
                    }
                }
            ) { Text(strings.save, color = Color.White) }
        },
        dismissButton = {
            TextButton(
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                onClick = onDismiss
            ) { Text(strings.cancel, color = Color.White) }
        }
    )
}

@Composable
fun QuickAccountEntryDialog(
    initialType: String = "Income", // "Income" or "Expense"
    strings: AppStrings,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (entryType: String, category: String, amount: Double, date: String, party: String, notes: String) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var entryType by remember(initialType) { mutableStateOf(if (initialType == "Expense") "Expense" else "Income") }
    val incomeCats = remember(lang) {
        if (lang == AppLanguage.BN) listOf(
            "বিক্রয়" to "পণ্য বিক্রয় (Sales)",
            "দুধ বিক্রয়" to "দুধ বিক্রয়",
            "ডিম বিক্রয়" to "ডিম বিক্রয়",
            "ফসল বিক্রয়" to "ফসল বিক্রয়",
            "মাছ বিক্রয়" to "মাছ বিক্রয়",
            "অন্যান্য আয়" to "অন্যান্য আয়"
        ) else listOf(
            "Sales" to "Product Sales",
            "Milk Sales" to "Milk Sales",
            "Egg Sales" to "Egg Sales",
            "Harvest Sales" to "Harvest Sales",
            "Fish Sales" to "Fish Sales",
            "Other Income" to "Other Income"
        )
    }
    val expenseCats = remember(lang) {
        if (lang == AppLanguage.BN) listOf(
            "খাদ্য" to "খাদ্য (Feed)",
            "টিকা ও ওষুধ" to "টিকা ও ওষুধ",
            "শ্রমিক" to "শ্রমিক মজুরি",
            "বিদ্যুৎ ও পানি" to "বিদ্যুৎ ও পানি",
            "পরিবহন" to "পরিবহন",
            "অন্যান্য খরচ" to "অন্যান্য খরচ"
        ) else listOf(
            "Feed" to "Feed",
            "Medicine" to "Vaccine & Medicine",
            "Labor" to "Labor & Wages",
            "Utilities" to "Electricity & Water",
            "Transport" to "Transport",
            "Other Expense" to "Other Expense"
        )
    }
    val catOptions = if (entryType == "Income") incomeCats else expenseCats
    var category by remember(entryType) { mutableStateOf(catOptions.first().first) }
    var date by remember { mutableStateOf(today) }
    var amountText by remember { mutableStateOf("") }
    var party by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val isIncome = entryType == "Income"
    Agro3DModalDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (lang == AppLanguage.BN) {
                    if (isIncome) "নতুন আয় / বিক্রয় লিখুন" else "নতুন খরচ লিখুন"
                } else {
                    if (isIncome) "Log Income / Sales" else "Log Farm Expense"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            // Type Toggle Pills
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = { entryType = "Income"; errorMsg = null },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isIncome) Color(0xFF16A34A) else Color.White.copy(alpha = 0.10f),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .border(1.dp, if (isIncome) EmeraldBrightPill else Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .testTag("pnl_type_income")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (lang == AppLanguage.BN) "আয়/বিক্রয়" else "Income",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    onClick = { entryType = "Expense"; errorMsg = null },
                    shape = RoundedCornerShape(14.dp),
                    color = if (!isIncome) Color(0xFFEA580C) else Color.White.copy(alpha = 0.10f),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .border(1.dp, if (!isIncome) Color(0xFFFDBA74) else Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .testTag("pnl_type_expense")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.TrendingDown, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (lang == AppLanguage.BN) "খরচ" else "Expense",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            SimpleDropdownField(
                label = if (lang == AppLanguage.BN) "খাত / ধরন" else "Category",
                selectedText = catOptions.find { it.first == category }?.second ?: category,
                options = catOptions,
                onSelect = { category = it }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMsg = null },
                    label = { Text(if (lang == AppLanguage.BN) "পরিমাণ (৳)" else "Amount (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = agroTextFieldColors(),
                    modifier = Modifier.weight(1f).testTag("pnl_amount_input")
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text(strings.date) },
                    placeholder = { Text("YYYY-MM-DD") },
                    singleLine = true,
                    colors = agroTextFieldColors(),
                    modifier = Modifier.weight(1f).testTag("pnl_date_input")
                )
            }

            OutlinedTextField(
                value = party,
                onValueChange = { party = it },
                label = { Text(strings.counterparty) },
                singleLine = true,
                colors = agroTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.notes) },
                minLines = 2,
                maxLines = 3,
                colors = agroTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("pnl_note_input")
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = AgroErrorLight, style = MaterialTheme.typography.bodySmall)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text(strings.cancel, color = Color.White) }
                Button(
                    onClick = {
                        val amt = parseNumber(amountText)
                        if (amt <= 0.0) {
                            errorMsg = if (lang == AppLanguage.BN) "সঠিক টাকার পরিমাণ লিখুন" else "Enter a valid amount"
                        } else {
                            onSave(entryType, category, amt, date.ifBlank { today }, party, notes)
                            onDismiss()
                        }
                    },
                    colors = if (isIncome) agroSolidGreenButtonColors() else agroOrangeButtonColors(),
                    modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("pnl_save_button")
                ) { Text(strings.save, color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun MonthlyReportExportDialog(
    farm: Farm?,
    ledger: List<LedgerEntry>,
    production: List<ProductionLog>,
    feeds: List<FeedRecord>,
    strings: AppStrings,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onExportPdf: (ReportExporter.MonthlyReportSummary) -> Unit,
    onExportCsv: (ReportExporter.MonthlyReportSummary) -> Unit
) {
    val isBn = lang == AppLanguage.BN
    val monthKeys = remember(ledger, production, feeds) {
        ReportExporter.availableMonths(ledger, production, feeds) + "ALL"
    }
    var selectedMonth by remember(monthKeys) {
        mutableStateOf(monthKeys.firstOrNull() ?: ReportExporter.currentYearMonth())
    }
    val summary = remember(selectedMonth, lang, ledger, production, feeds) {
        ReportExporter.computeMonthlySummary(selectedMonth, lang, ledger, production, feeds)
    }
    val isProfit = summary.netProfit >= 0.0
    val netColor = if (isProfit) EmeraldGlowMint else AgroErrorLight
    val totalFlow = (summary.totalIncome + summary.totalExpense).coerceAtLeast(1.0)
    val incomeFraction = (summary.totalIncome / totalFlow).toFloat().coerceIn(0f, 1f)

    Agro3DModalDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isBn) "মাসিক লাভ-ক্ষতি ও লেনদেন রিপোর্ট" else "Monthly P&L & Transaction Report",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            if (farm != null) {
                Text(
                    text = "${farm.name} • ${farm.district}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AgroTextSecondary
                )
            }

            SimpleDropdownField(
                label = if (isBn) "মাস নির্বাচন করুন" else "Select Month",
                selectedText = ReportExporter.formatMonthLabel(selectedMonth, lang),
                options = monthKeys.map { key -> key to ReportExporter.formatMonthLabel(key, lang) },
                onSelect = { selectedMonth = it }
            )

            // Live Summary Preview Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.08f),
                contentColor = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, EmeraldBrightPill.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .testTag("monthly_report_preview_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = summary.monthLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isBn) "${summary.transactions.size}টি লেনদেন" else "${summary.transactions.size} entries",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldGlowMint
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.totalIncome, style = MaterialTheme.typography.labelSmall, color = AgroTextSecondary)
                            Text(
                                "${strings.currency}${"%,.0f".format(summary.totalIncome)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = AgroSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.totalExpense, style = MaterialTheme.typography.labelSmall, color = AgroTextSecondary)
                            Text(
                                "${strings.currency}${"%,.0f".format(summary.totalExpense)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = AgroErrorLight,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isBn) (if (isProfit) "নিট লাভ" else "নিট ক্ষতি") else (if (isProfit) "Net Profit" else "Net Loss"),
                                style = MaterialTheme.typography.labelSmall,
                                color = AgroTextSecondary
                            )
                            Text(
                                "${if (!isProfit) "-" else ""}${strings.currency}${"%,.0f".format(kotlin.math.abs(summary.netProfit))}",
                                style = MaterialTheme.typography.titleSmall,
                                color = netColor,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Visual Income vs Expense bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(AgroErrorLight.copy(alpha = 0.45f))
                    ) {
                        if (summary.totalIncome > 0.0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(incomeFraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(EmeraldBrightPill)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${strings.creditDues}: ${strings.currency}${"%,.0f".format(summary.totalDues)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AgroTextSecondary
                        )
                        Text(
                            text = "${strings.feedCost}: ${strings.currency}${"%,.0f".format(summary.feedCost)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AgroTextSecondary
                        )
                    }

                    val topCats = (summary.incomeByCategory.take(2).map { "+ ${it.first}" to it.second } +
                        summary.expenseByCategory.take(2).map { "- ${it.first}" to it.second })
                    if (topCats.isNotEmpty()) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        topCats.forEach { (label, amt) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                                Text(
                                    "${strings.currency}${"%,.0f".format(amt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (label.startsWith("+")) AgroSuccess else AgroErrorLight,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Export buttons
            Button(
                onClick = { onExportPdf(summary) },
                colors = agroOrangeButtonColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("export_monthly_pdf_button")
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isBn) "PDF রিপোর্ট ডাউনলোড / শেয়ার" else "Export Formatted PDF Report",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            Button(
                onClick = { onExportCsv(summary) },
                colors = agroSolidGreenButtonColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("export_monthly_csv_button")
            ) {
                Icon(Icons.Filled.TableView, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isBn) "CSV রিপোর্ট ডাউনলোড / শেয়ার" else "Export Monthly CSV (Excel)",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)
            ) { Text(strings.close, color = Color.White) }
        }
    }
}
