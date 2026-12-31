package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.i18n.AppStrings
import com.example.data.model.AppLanguage
import com.example.data.seed.SeedData
import com.example.ui.components.SimpleDropdownField
import com.example.ui.components.StatusPill
import com.example.ui.components.agroDangerButtonColors
import com.example.ui.components.agroGlassButtonBorder
import com.example.ui.components.agroGlassOutlinedButtonColors
import com.example.ui.components.agroOrangeButtonColors
import com.example.ui.components.agroSolidGreenButtonColors
import com.example.ui.components.agroTextFieldColors
import com.example.ui.motion.*
import com.example.ui.state.AgroUiState
import com.example.ui.state.AuthFeedback
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun ProfileAuthScreen(
    state: AgroUiState,
    strings: AppStrings,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, String, String, String) -> Unit,
    onResetPassword: (String) -> Unit,
    onUpdateProfile: (String, String, String, String, String, String) -> Unit,
    onChangePassword: (String, String) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onTestSync: () -> Unit,
    onLogout: () -> Unit,
    onClearAuthFeedback: () -> Unit = {}
) {
    if (!state.isAuthenticated) {
        AuthView(
            state = state,
            strings = strings,
            onLogin = onLogin,
            onRegister = onRegister,
            onResetPassword = onResetPassword,
            onClearAuthFeedback = onClearAuthFeedback
        )
        return
    }

    val user = state.currentUser
    val reducedMotion = rememberPrefersReducedMotion()
    val tilt by rememberDeviceTilt(enabled = !reducedMotion)
    var showEditDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header Card
        item {
            StaggeredEntrance(index = 0) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = GlassCardBg,
                    contentColor = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .agroTouchTilt3D(
                            deviceTilt = tilt,
                            maxTiltDeg = 6f,
                            baseElevation = 8.dp,
                            activeElevation = 16.dp,
                            shape = RoundedCornerShape(24.dp),
                            reducedMotion = reducedMotion
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(24.dp))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .shadow(8.dp, CircleShape, ambientColor = EmeraldBrightPill.copy(alpha = 0.45f))
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(LeafGreen, PaddyEmerald)))
                                    .border(2.dp, HarvestGold.copy(alpha = 0.70f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = user.name.take(2).uppercase(),
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.name, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(user.email, style = MaterialTheme.typography.bodySmall, color = AgroTextSecondary)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(
                                        label = if (user.role == "admin") "ADMIN" else "FARMER",
                                        color = if (user.role == "admin") HarvestGold else EmeraldGlowMint
                                    )
                                    StatusPill(
                                        label = if (user.status == "active") strings.active else strings.suspended,
                                        color = if (user.status == "active") AgroSuccess else AgroErrorLight
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "${user.upazila}, ${user.district}, ${user.division}",
                            style = MaterialTheme.typography.bodySmall,
                            color = AgroTextMuted
                        )
                        if (user.bio.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(user.bio, style = MaterialTheme.typography.bodyMedium, color = AgroTextSecondary)
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            val editInteraction = remember { MutableInteractionSource() }
                            val passInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                interactionSource = editInteraction,
                                colors = agroGlassOutlinedButtonColors(),
                                border = agroGlassButtonBorder(),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .agro3DPress(editInteraction, tilt, maxTiltDeg = 2.5f, reducedMotion = reducedMotion)
                                    .testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.editProfile, maxLines = 1, color = Color.White)
                            }
                            OutlinedButton(
                                onClick = { showPasswordDialog = true },
                                interactionSource = passInteraction,
                                colors = agroGlassOutlinedButtonColors(),
                                border = agroGlassButtonBorder(),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .agro3DPress(passInteraction, tilt, maxTiltDeg = 2.5f, reducedMotion = reducedMotion)
                                    .testTag("change_password_button")
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.password, maxLines = 1, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Backend Sync Status Card (visible strictly for role == "admin")
        if (user.role == "admin") {
            item {
                StaggeredEntrance(index = 1) {
                    val syncInteraction = remember { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = GlassCardBg,
                        contentColor = Color.White,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, EmeraldBrightPill.copy(alpha = 0.40f), RoundedCornerShape(20.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.CloudDone, contentDescription = null, tint = EmeraldGlowMint)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (state.isLiveConnected) strings.liveBackend else strings.demoMode,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                            OutlinedButton(
                                onClick = onTestSync,
                                interactionSource = syncInteraction,
                                colors = agroGlassOutlinedButtonColors(),
                                border = agroGlassButtonBorder(),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .agro3DPress(syncInteraction, reducedMotion = reducedMotion)
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = strings.testConnection, modifier = Modifier.size(18.dp), tint = Color.White)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.testConnection, maxLines = 1, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Preferences
        item {
            StaggeredEntrance(index = 2) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = GlassCardBg,
                    contentColor = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .agroTouchTilt3D(
                            deviceTilt = tilt,
                            maxTiltDeg = 5f,
                            baseElevation = 5.dp,
                            activeElevation = 12.dp,
                            shape = RoundedCornerShape(22.dp),
                            reducedMotion = reducedMotion
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
                ) {
                    val prefItemColors = ListItemDefaults.colors(
                        containerColor = Color.Transparent,
                        headlineColor = Color.White,
                        supportingColor = AgroTextSecondary,
                        leadingIconColor = AgroTextMuted
                    )
                    Column {
                        ListItem(
                            colors = prefItemColors,
                            headlineContent = { Text(strings.language, color = Color.White) },
                            supportingContent = { Text(if (state.language == AppLanguage.BN) "বাংলা (Bangla)" else "English (EN)", color = AgroTextSecondary) },
                            leadingContent = { Icon(Icons.Outlined.Translate, contentDescription = null, tint = EmeraldGlowMint) },
                            trailingContent = {
                                Switch(checked = state.language == AppLanguage.BN, onCheckedChange = { onToggleLanguage() })
                            }
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                        ListItem(
                            colors = prefItemColors,
                            headlineContent = { Text(strings.darkMode, color = Color.White) },
                            leadingContent = { Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = EmeraldGlowMint) },
                            trailingContent = {
                                Switch(checked = state.darkMode, onCheckedChange = onToggleDarkMode)
                            }
                        )
                    }
                }
            }
        }

        item {
            StaggeredEntrance(index = 3) {
                val logoutInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = onLogout,
                    interactionSource = logoutInteraction,
                    colors = agroDangerButtonColors(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .agro3DPress(logoutInteraction, tilt, maxTiltDeg = 2.5f, reducedMotion = reducedMotion)
                        .testTag("logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.logout, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showEditDialog) {
        val isBn = state.language == AppLanguage.BN
        var name by remember { mutableStateOf(user.name) }
        var phone by remember { mutableStateOf(user.phone) }
        var division by remember { mutableStateOf(user.division) }
        var district by remember { mutableStateOf(user.district) }
        var upazila by remember { mutableStateOf(user.upazila) }
        var bio by remember { mutableStateOf(user.bio) }
        var editError by remember { mutableStateOf<String?>(null) }

        Agro3DModalDialog(onDismissRequest = { showEditDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.editProfile,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; editError = null },
                    label = { Text(strings.fullName) },
                    singleLine = true,
                    colors = agroTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(strings.phone) },
                    singleLine = true,
                    colors = agroTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                val divObj = SeedData.bangladeshDivisions.find { it.nameEn == division }
                SimpleDropdownField(
                    label = if (isBn) "বিভাগ" else "Division",
                    selectedText = division,
                    options = SeedData.bangladeshDivisions.map { it.nameEn to it.nameEn },
                    onSelect = {
                        division = it
                        district = SeedData.bangladeshDivisions.find { d -> d.nameEn == it }?.districts?.firstOrNull()?.nameEn ?: ""
                    }
                )
                SimpleDropdownField(
                    label = if (isBn) "জেলা" else "District",
                    selectedText = district,
                    options = (divObj?.districts ?: emptyList()).map { it.nameEn to it.nameEn },
                    onSelect = { district = it }
                )
                OutlinedTextField(
                    value = upazila,
                    onValueChange = { upazila = it },
                    label = { Text(if (isBn) "উপজেলা" else "Upazila") },
                    singleLine = true,
                    colors = agroTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text(if (isBn) "পরিচিতি / মন্তব্য" else strings.notes) },
                    maxLines = 2,
                    colors = agroTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (editError != null) {
                    Text(editError!!, color = AgroErrorLight, style = MaterialTheme.typography.bodySmall)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                        onClick = { showEditDialog = false },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text(strings.cancel, color = Color.White) }
                    Button(
                        colors = agroSolidGreenButtonColors(),
                        onClick = {
                            if (name.isBlank()) {
                                editError = if (isBn) "নাম লিখুন" else "Name cannot be empty"
                            } else {
                                onUpdateProfile(name, phone, division, district, upazila, bio)
                                showEditDialog = false
                            }
                        },
                        modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("edit_profile_save_button")
                    ) { Text(strings.save, color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    if (showPasswordDialog) {
        val isBn = state.language == AppLanguage.BN
        var oldPass by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        var confirmPass by remember { mutableStateOf("") }
        var showPassText by remember { mutableStateOf(false) }
        var passError by remember { mutableStateOf<String?>(null) }

        Agro3DModalDialog(onDismissRequest = { showPasswordDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.changePassword,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = oldPass,
                    onValueChange = { oldPass = it; passError = null },
                    label = { Text(if (isBn) "বর্তমান পাসওয়ার্ড" else "Current Password") },
                    visualTransformation = if (showPassText) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassText = !showPassText }) {
                            Icon(
                                imageVector = if (showPassText) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "Toggle password visibility",
                                tint = AgroTextSecondary
                            )
                        }
                    },
                    singleLine = true,
                    colors = agroTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("current_password_input")
                )
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it; passError = null },
                    label = { Text(strings.newPassword) },
                    visualTransformation = if (showPassText) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    colors = agroTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("new_password_input")
                )
                OutlinedTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it; passError = null },
                    label = { Text(if (isBn) "নতুন পাসওয়ার্ড নিশ্চিত করুন" else "Confirm New Password") },
                    visualTransformation = if (showPassText) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    colors = agroTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("confirm_password_input")
                )
                if (passError != null) {
                    Text(passError!!, color = AgroErrorLight, style = MaterialTheme.typography.bodySmall)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                        onClick = { showPasswordDialog = false },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text(strings.cancel, color = Color.White) }
                    Button(
                        colors = agroOrangeButtonColors(),
                        onClick = {
                            when {
                                oldPass.isBlank() -> passError = if (isBn) "বর্তমান পাসওয়ার্ড লিখুন" else "Enter current password"
                                newPass.length < 4 -> passError = if (isBn) "নতুন পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে" else "New password must be 4+ characters"
                                newPass != confirmPass -> passError = if (isBn) "নতুন পাসওয়ার্ড মিলছে না" else "Passwords do not match"
                                else -> {
                                    onChangePassword(oldPass, newPass)
                                    showPasswordDialog = false
                                }
                            }
                        },
                        modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("save_password_button")
                    ) { Text(strings.save, color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun AuthView(
    state: AgroUiState,
    strings: AppStrings,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, String, String, String) -> Unit,
    onResetPassword: (String) -> Unit,
    onClearAuthFeedback: () -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val tilt by rememberDeviceTilt(enabled = !reducedMotion)
    val density = LocalDensity.current.density

    var mode by remember { mutableStateOf("login") } // login, register, reset
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var division by remember { mutableStateOf("Dhaka") }
    var district by remember { mutableStateOf("Gazipur") }

    // Shake animation triggered on AuthFeedback.Error
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(state.authFeedback) {
        if (state.authFeedback is AuthFeedback.Error && !reducedMotion) {
            for (dx in listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)) {
                shakeOffset.animateTo(dx * density * 0.6f, animationSpec = tween(42))
            }
        }
        if (state.authFeedback !is AuthFeedback.Idle) {
            delay(5000L)
            onClearAuthFeedback()
        }
    }

    val modes = remember(strings) {
        listOf(
            "login" to strings.signIn,
            "register" to strings.register,
            "reset" to strings.reset
        )
    }
    val selectedModeIndex = modes.indexOfFirst { it.first == mode }.coerceAtLeast(0)

    // Smooth GPU 3D card tilt driven by device gyro/accelerometer
    val cardRotX by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else -tilt.y * 5.2f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "auth_card_rx"
    )
    val cardRotY by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else tilt.x * 5.2f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "auth_card_ry"
    )

    val floatPhase = if (reducedMotion) {
        0f
    } else {
        val t = rememberInfiniteTransition(label = "brand_float")
        val v by t.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "float_y"
        )
        v
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Layered emerald glass backdrop with hills + floating wheat stalks, leaves & pollen
        Animated3DAgroHeroBackdrop(
            tilt = tilt,
            darkTheme = state.darkMode,
            modifier = Modifier.fillMaxSize()
        )
        EmeraldGlassAtmosphereBackdrop(
            tilt = tilt,
            darkTheme = state.darkMode,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.48f }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Floating 3D Brand Emblem featuring the AgroBangla Icon
            item {
                StaggeredEntrance(index = 0) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .graphicsLayer {
                                    translationY = floatPhase * density
                                }
                                .agroTouchTilt3D(
                                    deviceTilt = tilt,
                                    maxTiltDeg = 8f,
                                    baseElevation = 0.dp,
                                    activeElevation = 0.dp,
                                    shape = RoundedCornerShape(28.dp),
                                    reducedMotion = reducedMotion
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            // Subtle ambient sunlit emerald glow halo behind floating squircle
                            Box(
                                modifier = Modifier
                                    .size(116.dp)
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                FreshSprout.copy(alpha = 0.42f),
                                                HarvestGold.copy(alpha = 0.16f),
                                                Color.Transparent
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                            )
                            Image(
                                painter = painterResource(R.drawable.ic_agro_bangla_logo),
                                contentDescription = strings.appName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(102.dp)
                                    .testTag("auth_brand_emblem")
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                    }
                }
            }

            // Glassmorphic 3D Tilt Auth Card
            item {
                StaggeredEntrance(index = 1) {
                    val glassColor = Color(0x9E103B26)
                    val rimBrush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.48f),
                            EmeraldBrightPill.copy(alpha = 0.36f),
                            HarvestGold.copy(alpha = 0.28f)
                        )
                    )

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = glassColor,
                        contentColor = Color.White,
                        shadowElevation = 20.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                            .graphicsLayer {
                                rotationX = cardRotX
                                rotationY = cardRotY
                                translationX = shakeOffset.value
                                cameraDistance = 16f * density
                            }
                            .border(1.5.dp, rimBrush, RoundedCornerShape(28.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Animated sliding tab switcher
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                contentColor = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                ) {
                                    val slotW = maxWidth / modes.size
                                    val indicatorOffset by animateDpAsState(
                                        targetValue = slotW * selectedModeIndex,
                                        animationSpec = if (reducedMotion) snap() else spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        ),
                                        label = "auth_tab_slide"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .offset(x = indicatorOffset)
                                            .width(slotW)
                                            .fillMaxHeight()
                                            .shadow(4.dp, RoundedCornerShape(12.dp), ambientColor = EmeraldBrightPill.copy(alpha = 0.4f))
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.linearGradient(listOf(Color(0xFF15803D), Color(0xFF22C55E)))
                                            )
                                    )
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        modes.forEach { (key, label) ->
                                            val active = mode == key
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null
                                                    ) {
                                                        mode = key
                                                        onClearAuthFeedback()
                                                    }
                                                    .testTag("auth_tab_$key"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (active) Color.White else AgroTextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Animated Success / Error Feedback Banner
                            AnimatedVisibility(
                                visible = state.authFeedback !is AuthFeedback.Idle,
                                enter = expandVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                val isSuccess = state.authFeedback is AuthFeedback.Success
                                val msg = when (val fb = state.authFeedback) {
                                    is AuthFeedback.Success -> fb.message
                                    is AuthFeedback.Error -> fb.message
                                    AuthFeedback.Idle -> ""
                                }
                                val bannerColor = if (isSuccess) AgroSuccess else AgroErrorLight
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSuccess) Color(0x3316A34A) else Color(0x38DC2626),
                                    contentColor = bannerColor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, bannerColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                        .testTag("auth_feedback_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isSuccess) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                            contentDescription = msg,
                                            tint = bannerColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = msg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = bannerColor,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            // AnimatedContent between Sign In / Register / Reset forms
                            AnimatedContent(
                                targetState = mode,
                                transitionSpec = {
                                    if (reducedMotion) {
                                        fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                                    } else {
                                        val forward = modes.indexOfFirst { it.first == targetState } >=
                                            modes.indexOfFirst { it.first == initialState }
                                        (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { w -> if (forward) w / 4 else -w / 4 } +
                                            fadeIn(tween(220)) +
                                            scaleIn(initialScale = 0.96f)) togetherWith
                                            (slideOutHorizontally(tween(180)) { w -> if (forward) -w / 5 else w / 5 } +
                                                fadeOut(tween(160)))
                                    }
                                },
                                label = "auth_mode_content"
                            ) { currentMode ->
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (currentMode == "register") {
                                        GlowAuthTextField(
                                            value = name,
                                            onValueChange = { name = it },
                                            label = strings.fullName,
                                            leadingIcon = Icons.Outlined.Person
                                        )
                                        GlowAuthTextField(
                                            value = phone,
                                            onValueChange = { phone = it },
                                            label = strings.phone,
                                            leadingIcon = Icons.Outlined.Phone
                                        )
                                    }
                                    GlowAuthTextField(
                                        value = email,
                                        onValueChange = { email = it },
                                        label = strings.email,
                                        leadingIcon = Icons.Outlined.Email,
                                        modifier = Modifier.testTag("auth_email_input")
                                    )
                                    if (currentMode != "reset") {
                                        GlowAuthTextField(
                                            value = password,
                                            onValueChange = { password = it },
                                            label = strings.password,
                                            leadingIcon = Icons.Outlined.Lock,
                                            isPassword = true,
                                            modifier = Modifier.testTag("auth_password_input")
                                        )
                                    }
                                    if (currentMode == "register") {
                                        SimpleDropdownField(
                                            label = "Division",
                                            selectedText = division,
                                            options = SeedData.bangladeshDivisions.map { it.nameEn to it.nameEn },
                                            onSelect = {
                                                division = it
                                                district = SeedData.bangladeshDivisions
                                                    .find { d -> d.nameEn == it }
                                                    ?.districts?.firstOrNull()?.nameEn ?: ""
                                            }
                                        )
                                    }
                                }
                            }

                            // Tactile Spring Submit Button
                            val submitInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    when (mode) {
                                        "login" -> onLogin(email, password)
                                        "register" -> onRegister(name, email, phone, password, division, district)
                                        else -> onResetPassword(email)
                                    }
                                },
                                enabled = !state.isSyncing,
                                interactionSource = submitInteraction,
                                colors = agroSolidGreenButtonColors(),
                                shape = RoundedCornerShape(16.dp),
                                elevation = ButtonDefaults.buttonElevation(
                                    defaultElevation = 8.dp,
                                    pressedElevation = 2.dp
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .agro3DPress(
                                        interactionSource = submitInteraction,
                                        tilt = tilt,
                                        maxTiltDeg = 3f,
                                        pressedScale = 0.955f,
                                        reducedMotion = reducedMotion
                                    )
                                    .testTag("auth_submit_button")
                            ) {
                                if (state.isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White,
                                        strokeWidth = 2.4.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = when (mode) {
                                            "login" -> Icons.Filled.Login
                                            "register" -> Icons.Filled.PersonAdd
                                            else -> Icons.Filled.LockReset
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = when (mode) {
                                            "login" -> strings.signIn
                                            "register" -> strings.register
                                            else -> strings.resetPasswordTitle
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun GlowAuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val glowBorder by animateColorAsState(
        targetValue = if (isFocused) FreshSprout else Color.White.copy(alpha = 0.34f),
        animationSpec = tween(220),
        label = "input_focus_glow"
    )
    val shadowElev by animateDpAsState(
        targetValue = if (isFocused) 8.dp else 0.dp,
        animationSpec = tween(220),
        label = "input_focus_elev"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isFocused) EmeraldGlowMint else AgroTextSecondary,
        animationSpec = tween(180),
        label = "input_icon_tint"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = shadowElev,
                shape = RoundedCornerShape(16.dp),
                ambientColor = FreshSprout.copy(alpha = 0.45f),
                spotColor = FreshSprout.copy(alpha = 0.55f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x880B2E1E))
            .border(width = if (isFocused) 2.dp else 1.dp, color = glowBorder, shape = RoundedCornerShape(16.dp))
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            leadingIcon = { Icon(leadingIcon, contentDescription = null, tint = iconTint) },
            singleLine = true,
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = EmeraldBrightPill,
                focusedLabelColor = EmeraldGlowMint,
                unfocusedLabelColor = AgroTextSecondary,
                focusedPlaceholderColor = AgroTextMuted,
                unfocusedPlaceholderColor = AgroTextMuted,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
