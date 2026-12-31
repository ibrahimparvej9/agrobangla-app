package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.i18n.AppStrings
import com.example.data.model.AgroCategory
import com.example.data.model.CmsPost
import com.example.data.model.SubCategoryItem
import com.example.data.model.UserProfile
import com.example.ui.components.SimpleDropdownField
import com.example.ui.components.agroOrangeButtonColors
import com.example.ui.components.agroTextFieldColors
import com.example.ui.theme.AgroTextSecondary
import com.example.ui.theme.DialogSurfaceEmerald

private val ICON_KEYS = listOf(
    "poultry", "dairy", "cattle", "goat", "fish", "duck", "bird", "crop",
    "vegetable", "organic", "compost", "smart", "hydroponics", "management",
    "honey", "nursery", "processing", "fodder"
)

@Composable
fun CategoryEditDialog(
    strings: AppStrings,
    existing: AgroCategory? = null,
    onDismiss: () -> Unit,
    onSave: (nameEn: String, nameBn: String, slug: String, iconKey: String, descEn: String, descBn: String, isActive: Boolean, subCsv: String) -> Unit
) {
    var nameEn by remember(existing) { mutableStateOf(existing?.nameEn.orEmpty()) }
    var nameBn by remember(existing) { mutableStateOf(existing?.nameBn.orEmpty()) }
    var slug by remember(existing) { mutableStateOf(existing?.slug.orEmpty()) }
    var iconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: "crop") }
    var descEn by remember(existing) { mutableStateOf(existing?.descEn.orEmpty()) }
    var descBn by remember(existing) { mutableStateOf(existing?.descBn.orEmpty()) }
    var subCsv by remember(existing) { mutableStateOf("") }
    var isActive by remember(existing) { mutableStateOf(existing?.isActive ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceEmerald,
        titleContentColor = Color.White,
        textContentColor = AgroTextSecondary,
        title = { Text(if (existing != null) strings.editCategory else strings.addCategory, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Name (EN)") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameBn, onValueChange = { nameBn = it }, label = { Text("Name (BN)") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { Text(strings.slugLabel) }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.weight(1f))
                    SimpleDropdownField(
                        label = strings.iconLabel,
                        selectedText = iconKey,
                        options = ICON_KEYS.map { it to it },
                        onSelect = { iconKey = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = descEn, onValueChange = { descEn = it }, label = { Text("${strings.descriptionLabel} (EN)") }, maxLines = 2, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = descBn, onValueChange = { descBn = it }, label = { Text("${strings.descriptionLabel} (BN)") }, maxLines = 2, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                if (existing == null) {
                    OutlinedTextField(value = subCsv, onValueChange = { subCsv = it }, label = { Text("Subcategories (comma-separated)") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isActive) strings.activeLabel else strings.inactiveLabel, color = Color.White)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        confirmButton = {
            Button(
                colors = agroOrangeButtonColors(),
                onClick = {
                    if (nameEn.isNotBlank()) {
                        onSave(nameEn, nameBn, slug, iconKey, descEn, descBn, isActive, subCsv)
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
fun SubCategoryEditDialog(
    strings: AppStrings,
    parentName: String,
    existing: SubCategoryItem? = null,
    onDismiss: () -> Unit,
    onSave: (nameEn: String, nameBn: String, slug: String, iconKey: String, description: String, isActive: Boolean) -> Unit
) {
    var nameEn by remember(existing) { mutableStateOf(existing?.nameEn.orEmpty()) }
    var nameBn by remember(existing) { mutableStateOf(existing?.nameBn.orEmpty()) }
    var slug by remember(existing) { mutableStateOf(existing?.slug.orEmpty()) }
    var iconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: "crop") }
    var description by remember(existing) { mutableStateOf(existing?.descEn.orEmpty()) }
    var isActive by remember(existing) { mutableStateOf(existing?.isActive ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceEmerald,
        titleContentColor = Color.White,
        textContentColor = AgroTextSecondary,
        title = { Text("${if (existing != null) strings.editSubcategory else strings.addSubcategory} • $parentName", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("name_en") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameBn, onValueChange = { nameBn = it }, label = { Text("name_bn") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { Text(strings.slugLabel) }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.weight(1f))
                    SimpleDropdownField(
                        label = strings.iconLabel,
                        selectedText = iconKey,
                        options = ICON_KEYS.map { it to it },
                        onSelect = { iconKey = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(strings.descriptionLabel) }, maxLines = 2, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isActive) strings.activeLabel else strings.inactiveLabel, color = Color.White)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        confirmButton = {
            Button(
                colors = agroOrangeButtonColors(),
                onClick = {
                    if (nameEn.isNotBlank()) {
                        onSave(nameEn, nameBn, slug, iconKey, description, isActive)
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
fun CmsPostEditDialog(
    strings: AppStrings,
    existing: CmsPost? = null,
    onDismiss: () -> Unit,
    onSave: (titleEn: String, titleBn: String, bodyEn: String, categoryId: String, published: Boolean) -> Unit
) {
    var titleEn by remember(existing) { mutableStateOf(existing?.titleEn.orEmpty()) }
    var titleBn by remember(existing) { mutableStateOf(existing?.titleBn.orEmpty()) }
    var body by remember(existing) { mutableStateOf(existing?.bodyEn.orEmpty()) }
    var categoryId by remember(existing) { mutableStateOf(existing?.categoryId ?: "crop") }
    var published by remember(existing) { mutableStateOf(existing?.published ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceEmerald,
        titleContentColor = Color.White,
        textContentColor = AgroTextSecondary,
        title = { Text(if (existing != null) "${strings.edit} • CMS" else strings.addCmsPost, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Title (EN)") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = titleBn, onValueChange = { titleBn = it }, label = { Text("Title (BN)") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(strings.descriptionLabel) }, minLines = 2, maxLines = 4, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = categoryId, onValueChange = { categoryId = it }, label = { Text("Category ID") }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (published) strings.activeLabel else strings.inactiveLabel, color = Color.White)
                    Switch(checked = published, onCheckedChange = { published = it })
                }
            }
        },
        confirmButton = {
            Button(
                colors = agroOrangeButtonColors(),
                onClick = {
                    if (titleEn.isNotBlank()) {
                        onSave(titleEn, titleBn, body, categoryId.ifBlank { "crop" }, published)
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
fun UserEditDialog(
    strings: AppStrings,
    existing: UserProfile,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, role: String, status: String) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing.name) }
    var phone by remember(existing) { mutableStateOf(existing.phone) }
    var role by remember(existing) { mutableStateOf(existing.role) }
    var status by remember(existing) { mutableStateOf(existing.status) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceEmerald,
        titleContentColor = Color.White,
        textContentColor = AgroTextSecondary,
        title = { Text("${strings.edit} • ${existing.email}", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.fullName) }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phone) }, singleLine = true, colors = agroTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdownField(strings.role, role, listOf("farmer" to "Farmer", "admin" to "Admin"), { role = it }, Modifier.weight(1f))
                    SimpleDropdownField(strings.status, status, listOf("active" to "Active", "suspended" to "Suspended"), { status = it }, Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                colors = agroOrangeButtonColors(),
                onClick = {
                    onSave(name, phone, role, status)
                    onDismiss()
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
