package com.example.ui.motion

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.provider.Settings
import android.view.Display
import android.view.Surface as DisplaySurface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MainTab
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Respects Android system "Remove animations" / Animator Duration Scale setting
 * (equivalent to prefers-reduced-motion).
 */
@Composable
fun rememberPrefersReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Lightweight smoothed accelerometer tilt (clamped to ±1f on X and Y) using DisplayManager
 * axis remapping so 3D cards & parallax hero respond physically at 60fps.
 * Automatically disabled when prefers-reduced-motion is active.
 */
@Composable
fun rememberDeviceTilt(enabled: Boolean = true): State<Offset> {
    val reducedMotion = rememberPrefersReducedMotion()
    val context = LocalContext.current
    val tiltState = remember { mutableStateOf(Offset.Zero) }

    if (enabled && !reducedMotion) {
        DisposableEffect(context) {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val displayManager = context.getSystemService(DisplayManager::class.java)
            val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            if (sensorManager == null || accel == null) {
                return@DisposableEffect onDispose { }
            }

            var smoothX = 0f
            var smoothY = 0f
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val rawX = event.values[0]
                    val rawY = event.values[1]
                    val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: DisplaySurface.ROTATION_0
                    val (rx, ry) = when (rotation) {
                        DisplaySurface.ROTATION_90 -> -rawY to rawX
                        DisplaySurface.ROTATION_180 -> -rawX to -rawY
                        DisplaySurface.ROTATION_270 -> rawY to -rawX
                        else -> rawX to rawY
                    }
                    // Normalize against comfortable handheld tilt
                    val targetX = (rx / 6.5f).coerceIn(-1f, 1f)
                    val targetY = ((ry - 4.5f) / 6.5f).coerceIn(-1f, 1f)
                    smoothX += (targetX - smoothX) * 0.10f
                    smoothY += (targetY - smoothY) * 0.10f
                    tiltState.value = Offset(smoothX, smoothY)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    } else {
        LaunchedEffect(Unit) { tiltState.value = Offset.Zero }
    }
    return tiltState
}

/**
 * Tactile 3D spring press scale + optional subtle gyro tilt on GPU graphicsLayer.
 */
fun Modifier.agro3DPress(
    interactionSource: MutableInteractionSource,
    tilt: Offset = Offset.Zero,
    maxTiltDeg: Float = 4f,
    pressedScale: Float = 0.965f,
    reducedMotion: Boolean = false
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "press_scale"
    )
    val rotX by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else (if (pressed) -3.2f else -tilt.y * maxTiltDeg),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "tilt_x"
    )
    val rotY by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else tilt.x * maxTiltDeg,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "tilt_y"
    )
    val density = LocalDensity.current.density
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        rotationX = rotX
        rotationY = rotY
        cameraDistance = 12f * density
    }
}

/**
 * Interactive pointer/touch 3D tilt modifier (clamped to maxTiltDeg ~6-8° for comfortable reading & typing)
 * with dynamic GPU elevation shadow and spring-back return on release.
 * Combines smoothly with optional device accelerometer tilt and honors prefers-reduced-motion.
 */
fun Modifier.agroTouchTilt3D(
    deviceTilt: Offset = Offset.Zero,
    maxTiltDeg: Float = 6.5f,
    baseElevation: Dp = 3.dp,
    activeElevation: Dp = 12.dp,
    shape: Shape = RoundedCornerShape(18.dp),
    reducedMotion: Boolean = false
): Modifier = composed {
    if (reducedMotion) {
        return@composed this.shadow(baseElevation, shape, clip = false)
    }
    var touchOffset by remember { mutableStateOf(Offset.Zero) }
    var isTouching by remember { mutableStateOf(false) }

    val targetX = if (isTouching) touchOffset.x else deviceTilt.x * 0.45f
    val targetY = if (isTouching) touchOffset.y else deviceTilt.y * 0.45f

    val rotX by animateFloatAsState(
        targetValue = (-targetY * maxTiltDeg).coerceIn(-maxTiltDeg, maxTiltDeg),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "touch_rot_x"
    )
    val rotY by animateFloatAsState(
        targetValue = (targetX * maxTiltDeg).coerceIn(-maxTiltDeg, maxTiltDeg),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "touch_rot_y"
    )
    val scale by animateFloatAsState(
        targetValue = if (isTouching) 0.985f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "touch_scale"
    )
    val elev by animateDpAsState(
        targetValue = if (isTouching) activeElevation else baseElevation,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "touch_elev"
    )
    val density = LocalDensity.current.density

    this
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                isTouching = true
                val w = size.width.coerceAtLeast(1)
                val h = size.height.coerceAtLeast(1)
                fun updateFrom(pos: Offset) {
                    val nx = ((pos.x / w) * 2f - 1f).coerceIn(-1f, 1f)
                    val ny = ((pos.y / h) * 2f - 1f).coerceIn(-1f, 1f)
                    touchOffset = Offset(nx, ny)
                }
                updateFrom(down.position)
                do {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.pressed) {
                        updateFrom(change.position)
                    } else {
                        break
                    }
                } while (true)
                isTouching = false
                touchOffset = Offset.Zero
            }
        }
        .graphicsLayer {
            rotationX = rotX
            rotationY = rotY
            scaleX = scale
            scaleY = scale
            cameraDistance = 14f * density
            shadowElevation = elev.toPx()
            this.shape = shape
            clip = false
        }
}

/**
 * Reusable 3D flip/scale modal wrapper for dialogs & drawers, honoring prefers-reduced-motion.
 */
@Composable
fun Agro3DModalDialog(
    onDismissRequest: () -> Unit,
    shape: Shape = RoundedCornerShape(24.dp),
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    var entered by remember { mutableStateOf(reducedMotion) }
    val density = LocalDensity.current.density

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            entered = true
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.86f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "modal_scale"
    )
    val rotX by animateFloatAsState(
        targetValue = if (entered) 0f else 18f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "modal_rx"
    )
    val alpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "modal_alpha"
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 500.dp)
                .graphicsLayer {
                    this.scaleX = scale
                    this.scaleY = scale
                    this.rotationX = rotX
                    this.alpha = alpha
                    this.cameraDistance = 16f * density
                }
        ) {
            Surface(
                shape = shape,
                color = DialogSurfaceEmerald,
                contentColor = Color.White,
                shadowElevation = 24.dp,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.28f), shape)
            ) {
                content()
            }
        }
    }
}

/**
 * Subtle staggered 3D perspective entrance for cards, list items, KPIs, and badges.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    var visible by remember { mutableStateOf(reducedMotion) }
    val density = LocalDensity.current.density

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            delay((index.coerceAtMost(8) * 42L))
            visible = true
        }
    }

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "stagger_alpha"
    )
    val translationY by animateFloatAsState(
        targetValue = if (visible || reducedMotion) 0f else 28f * density,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "stagger_ty"
    )
    val rotX by animateFloatAsState(
        targetValue = if (visible || reducedMotion) 0f else 11f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "stagger_rx"
    )
    val scale by animateFloatAsState(
        targetValue = if (visible || reducedMotion) 1f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "stagger_scale"
    )

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            this.translationY = translationY
            this.rotationX = rotX
            this.scaleX = scale
            this.scaleY = scale
            this.cameraDistance = 14f * density
        }
    ) {
        content()
    }
}

/**
 * GPU-accelerated sweeping shimmer skeleton placeholder shown during live Google Sheets sync.
 */
@Composable
fun AgroShimmerCard(
    height: Dp = 84.dp,
    shape: Shape = RoundedCornerShape(18.dp),
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surface

    val brush = if (reducedMotion) {
        Brush.linearGradient(listOf(base, base))
    } else {
        val transition = rememberInfiniteTransition(label = "shimmer")
        val shift by transition.animateFloat(
            initialValue = -300f,
            targetValue = 900f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_shift"
        )
        Brush.linearGradient(
            colors = listOf(base.copy(alpha = 0.65f), highlight.copy(alpha = 0.95f), base.copy(alpha = 0.65f)),
            start = Offset(shift, 0f),
            end = Offset(shift + 320f, 160f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(brush)
    )
}

@Composable
fun AgroSyncShimmerStrip(isSyncing: Boolean) {
    if (!isSyncing) return
    val reducedMotion = rememberPrefersReducedMotion()
    if (reducedMotion) {
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
            color = HarvestGold,
            trackColor = MaterialTheme.colorScheme.primaryContainer
        )
        return
    }
    val transition = rememberInfiniteTransition(label = "sync_strip")
    val x by transition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing)),
        label = "sync_x"
    )
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
    ) {
        drawRect(color = PaddyEmerald.copy(alpha = 0.14f))
        val barW = size.width * 0.36f
        val left = (size.width * x) - barW / 2f
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, FreshSprout, HarvestGold, Color.Transparent),
                startX = left,
                endX = left + barW
            ),
            topLeft = Offset(left, 0f),
            size = Size(barW, size.height)
        )
    }
}

/**
 * Full-viewport 3D animated agricultural hero backdrop for Login/Signup/Reset:
 * - Sunrise-to-emerald atmospheric sky gradient with rotating sun rays
 * - 3 layered rolling parallax hills with gentle rim highlights
 * - Floating 3D isometric barn/greenhouse silhouette + floating sprout/leaf motifs + golden dust
 */
@Composable
fun Animated3DAgroHeroBackdrop(
    tilt: Offset,
    darkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val phase = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "agro_hero_3d")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 11000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
        p
    }

    val skyTop = if (darkTheme) Color(0xFF06160D) else Color(0xFF0B3B22)
    val skyMid = if (darkTheme) Color(0xFF0F311D) else Color(0xFF14532D)
    val skyHorizon = if (darkTheme) Color(0xFF1F4E2E) else Color(0xFF2D8A4E)
    val sunColor = Color(0xFFFBBF24)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // Smooth gentle camera drift layered with device tilt
        val driftX = sin(phase * 0.65f) * 20f
        val driftY = cos(phase * 0.5f) * 14f
        val px = tilt.x * 30f + driftX
        val py = tilt.y * 20f + driftY

        // Sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(skyTop, skyMid, skyHorizon, Color(0xFF0A2A17)),
                startY = 0f,
                endY = h
            )
        )

        // Soft glowing ambient light orbs for atmospheric 3D depth
        val orb1 = Offset(w * 0.18f + px * 0.35f, h * 0.16f + sin(phase * 0.9f) * 18f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(FreshSprout.copy(alpha = 0.24f), Color.Transparent),
                center = orb1,
                radius = w * 0.34f
            ),
            center = orb1,
            radius = w * 0.34f
        )
        val orb2 = Offset(w * 0.86f - px * 0.4f, h * 0.64f + cos(phase * 0.8f) * 22f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(PondTeal.copy(alpha = 0.20f), Color.Transparent),
                center = orb2,
                radius = w * 0.36f
            ),
            center = orb2,
            radius = w * 0.36f
        )

        // Glowing animated sun halo + rays
        val sunCenter = Offset(w * 0.78f + px * 0.4f, h * 0.19f + py * 0.35f + sin(phase) * 6f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(sunColor.copy(alpha = 0.42f), sunColor.copy(alpha = 0.08f), Color.Transparent),
                center = sunCenter,
                radius = w * 0.45f
            ),
            center = sunCenter,
            radius = w * 0.45f
        )
        rotate(degrees = (phase * 180f / PI.toFloat()) * 0.3f, pivot = sunCenter) {
            for (i in 0 until 8) {
                rotate(degrees = i * 45f, pivot = sunCenter) {
                    drawRoundRect(
                        color = sunColor.copy(alpha = 0.07f),
                        topLeft = Offset(sunCenter.x - 10f, sunCenter.y - w * 0.48f),
                        size = Size(20f, w * 0.96f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
        }
        drawCircle(color = Color(0xFFFDE68A).copy(alpha = 0.85f), radius = w * 0.075f, center = sunCenter)

        // Layer 1 (far misty hill)
        drawParallaxHill(
            baseY = h * 0.62f + py * 0.25f,
            amp = h * 0.045f,
            freq = 1.6f,
            phase = phase * 0.5f,
            shiftX = px * 0.3f,
            color = Color(0xFF1A6338).copy(alpha = 0.65f),
            rimColor = Color(0xFF86EFAC).copy(alpha = 0.18f)
        )

        // Isometric floating greenhouse / farm barn cube perched on mid hill
        drawFloatingIsometricFarm(
            center = Offset(w * 0.22f + px * 0.6f, h * 0.24f + sin(phase) * 10f + py * 0.4f),
            sizePx = (w * 0.13f).coerceIn(38f, 68f)
        )

        // Layer 2 (mid emerald paddy ridge)
        drawParallaxHill(
            baseY = h * 0.72f + py * 0.55f,
            amp = h * 0.055f,
            freq = 2.1f,
            phase = -phase * 0.7f + 1.2f,
            shiftX = px * 0.65f,
            color = Color(0xFF14532D).copy(alpha = 0.9f),
            rimColor = Color(0xFF4ADE80).copy(alpha = 0.25f)
        )

        // Floating 3D golden wheat/sprout icons
        drawFloatingLeaf(
            center = Offset(w * 0.82f + px * 0.9f, h * 0.46f + cos(phase * 1.2f) * 14f + py * 0.5f),
            scale = 1.05f,
            angleDeg = -22f + sin(phase) * 10f,
            color = Color(0xFF4ADE80).copy(alpha = 0.55f)
        )
        drawFloatingLeaf(
            center = Offset(w * 0.14f + px * 1.1f, h * 0.54f + sin(phase * 1.1f) * 12f + py * 0.7f),
            scale = 0.82f,
            angleDeg = 28f + cos(phase) * 12f,
            color = sunColor.copy(alpha = 0.48f)
        )

        // Layer 3 (foreground lush contour)
        drawParallaxHill(
            baseY = h * 0.84f + py * 0.9f,
            amp = h * 0.048f,
            freq = 1.4f,
            phase = phase * 0.8f + 2.4f,
            shiftX = px * 1.05f,
            color = Color(0xFF0A321A),
            rimColor = Color(0xFFFBBF24).copy(alpha = 0.28f)
        )

        // Subtle golden sunlight pollen motes
        for (i in 0 until 14) {
            val fx = ((i * 73) % 100) / 100f * w
            val fyBase = ((i * 41) % 85) / 100f * h
            val dy = sin(phase * (0.8f + (i % 3) * 0.3f) + i) * 16f
            val dx = cos(phase * 0.6f + i * 1.3f) * 10f + px * (0.2f + (i % 4) * 0.2f)
            val alpha = 0.18f + 0.16f * sin(phase * 1.5f + i).toFloat()
            drawCircle(
                color = if (i % 3 == 0) Color(0xFFFDE68A).copy(alpha = alpha) else Color(0xFF86EFAC).copy(alpha = alpha),
                radius = 2.5f + (i % 3) * 1.6f,
                center = Offset(fx + dx, fyBase + dy + py * 0.3f)
            )
        }
    }
}

private fun DrawScope.drawParallaxHill(
    baseY: Float,
    amp: Float,
    freq: Float,
    phase: Float,
    shiftX: Float,
    color: Color,
    rimColor: Color
) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(-40f, h + 40f)
        lineTo(-40f, baseY)
        val steps = 32
        for (i in 0..steps) {
            val x = (w + 80f) * i / steps - 40f
            val y = baseY + sin((i.toFloat() / steps) * freq * PI.toFloat() + phase) * amp +
                cos((i.toFloat() / steps) * 3.0f + phase * 0.5f) * (amp * 0.28f)
            lineTo(x + shiftX * 0.35f, y)
        }
        lineTo(w + 40f, h + 40f)
        close()
    }
    drawPath(path = path, color = color)

    val rim = Path().apply {
        val steps = 32
        for (i in 0..steps) {
            val x = (w + 80f) * i / steps - 40f
            val y = baseY + sin((i.toFloat() / steps) * freq * PI.toFloat() + phase) * amp +
                cos((i.toFloat() / steps) * 3.0f + phase * 0.5f) * (amp * 0.28f)
            if (i == 0) moveTo(x + shiftX * 0.35f, y) else lineTo(x + shiftX * 0.35f, y)
        }
    }
    drawPath(path = rim, color = rimColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f))
}

private fun DrawScope.drawFloatingIsometricFarm(center: Offset, sizePx: Float) {
    // Ground halo shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.22f),
        topLeft = Offset(center.x - sizePx * 0.9f, center.y + sizePx * 0.8f),
        size = Size(sizePx * 1.8f, sizePx * 0.42f)
    )
    val leftFace = Path().apply {
        moveTo(center.x, center.y + sizePx * 0.1f)
        lineTo(center.x - sizePx * 0.72f, center.y - sizePx * 0.22f)
        lineTo(center.x - sizePx * 0.72f, center.y + sizePx * 0.36f)
        lineTo(center.x, center.y + sizePx * 0.68f)
        close()
    }
    val rightFace = Path().apply {
        moveTo(center.x, center.y + sizePx * 0.1f)
        lineTo(center.x + sizePx * 0.72f, center.y - sizePx * 0.22f)
        lineTo(center.x + sizePx * 0.72f, center.y + sizePx * 0.36f)
        lineTo(center.x, center.y + sizePx * 0.68f)
        close()
    }
    val topRoof = Path().apply {
        moveTo(center.x, center.y - sizePx * 0.56f)
        lineTo(center.x + sizePx * 0.72f, center.y - sizePx * 0.22f)
        lineTo(center.x, center.y + sizePx * 0.1f)
        lineTo(center.x - sizePx * 0.72f, center.y - sizePx * 0.22f)
        close()
    }
    drawPath(leftFace, color = Color(0xFF16A34A).copy(alpha = 0.78f))
    drawPath(rightFace, color = Color(0xFF14532D).copy(alpha = 0.88f))
    drawPath(topRoof, color = Color(0xFFFDE68A).copy(alpha = 0.82f))
    // Tiny greenhouse window glow
    drawCircle(
        color = Color(0xFF86EFAC).copy(alpha = 0.85f),
        radius = sizePx * 0.12f,
        center = Offset(center.x - sizePx * 0.32f, center.y + sizePx * 0.22f)
    )
}

private fun DrawScope.drawFloatingLeaf(center: Offset, scale: Float, angleDeg: Float, color: Color) {
    rotate(degrees = angleDeg, pivot = center) {
        val w = 26f * scale
        val h = 44f * scale
        val p = Path().apply {
            moveTo(center.x, center.y - h / 2f)
            quadraticTo(center.x + w, center.y - h * 0.1f, center.x, center.y + h / 2f)
            quadraticTo(center.x - w, center.y - h * 0.1f, center.x, center.y - h / 2f)
            close()
        }
        drawPath(p, color = color)
        drawLine(
            color = Color.White.copy(alpha = 0.45f),
            start = Offset(center.x, center.y - h * 0.36f),
            end = Offset(center.x, center.y + h * 0.44f),
            strokeWidth = 2f
        )
    }
}

private fun DrawScope.drawGoldenWheatStalk(center: Offset, scale: Float, angleDeg: Float, alpha: Float) {
    rotate(degrees = angleDeg, pivot = center) {
        val len = 54f * scale
        // Main golden stem
        drawLine(
            color = Color(0xFFF59E0B).copy(alpha = alpha * 0.85f),
            start = Offset(center.x, center.y + len * 0.55f),
            end = Offset(center.x, center.y - len * 0.48f),
            strokeWidth = 2.6f * scale,
            cap = StrokeCap.Round
        )
        // Symmetrical golden wheat grains
        for (i in 0 until 5) {
            val gy = center.y - len * 0.38f + i * (len * 0.16f)
            val gw = (7.5f + (if (i in 1..3) 1.5f else 0f)) * scale
            val gh = 13f * scale
            rotate(degrees = -34f, pivot = Offset(center.x - gw * 0.6f, gy)) {
                drawOval(
                    color = Color(0xFFFDE68A).copy(alpha = alpha),
                    topLeft = Offset(center.x - gw * 1.4f, gy - gh / 2f),
                    size = Size(gw, gh)
                )
            }
            rotate(degrees = 34f, pivot = Offset(center.x + gw * 0.6f, gy)) {
                drawOval(
                    color = Color(0xFFF59E0B).copy(alpha = alpha * 0.92f),
                    topLeft = Offset(center.x + gw * 0.4f, gy - gh / 2f),
                    size = Size(gw, gh)
                )
            }
        }
    }
}

/**
 * Full-screen deep forest emerald glassmorphic atmosphere backdrop (#0F3D28 -> #184E35)
 * with softly glowing light orbs, floating 3D green leaves, golden wheat stalks, and pollen dots.
 */
@Composable
fun EmeraldGlassAtmosphereBackdrop(
    tilt: Offset = Offset.Zero,
    darkTheme: Boolean = false,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val phase = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "emerald_atmosphere")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "atmo_phase"
        )
        p
    }

    val topCol = if (darkTheme) EmeraldMidnightTop else EmeraldDeepBg
    val midCol = if (darkTheme) EmeraldMidnightBot else EmeraldMidBg
    val botCol = if (darkTheme) Color(0xFF05170F) else Color(0xFF0B2F1F)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val px = tilt.x * 20f
        val py = tilt.y * 14f

        // Deep forest emerald vertical gradient (#0F3D28 -> #184E35 -> deep base)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(topCol, midCol, topCol, botCol),
                startY = 0f,
                endY = h
            )
        )

        // Subtle warm top-right & fresh emerald mid-left ambient light glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(EmeraldBrightPill.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(w * 0.85f + px * 0.4f, h * 0.20f + py * 0.3f),
                radius = w * 0.56f
            ),
            center = Offset(w * 0.85f + px * 0.4f, h * 0.20f + py * 0.3f),
            radius = w * 0.56f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF27AE60).copy(alpha = 0.16f), Color.Transparent),
                center = Offset(w * 0.12f - px * 0.3f, h * 0.68f + sin(phase) * 18f),
                radius = w * 0.52f
            ),
            center = Offset(w * 0.12f - px * 0.3f, h * 0.68f + sin(phase) * 18f),
            radius = w * 0.52f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(HarvestGold.copy(alpha = 0.11f), Color.Transparent),
                center = Offset(w * 0.88f, h * 0.58f + cos(phase) * 14f),
                radius = w * 0.38f
            ),
            center = Offset(w * 0.88f, h * 0.58f + cos(phase) * 14f),
            radius = w * 0.38f
        )

        // Floating drifting 3D green leaves
        drawFloatingLeaf(
            center = Offset(w * 0.90f + px * 0.9f, h * 0.44f + sin(phase * 1.1f) * 14f + py * 0.5f),
            scale = 0.92f,
            angleDeg = -28f + sin(phase) * 10f,
            color = EmeraldBrightPill.copy(alpha = 0.62f)
        )
        drawFloatingLeaf(
            center = Offset(w * 0.08f + px * 1.0f, h * 0.72f + cos(phase * 0.9f) * 16f + py * 0.6f),
            scale = 1.05f,
            angleDeg = 32f + cos(phase) * 12f,
            color = Color(0xFF4ADE80).copy(alpha = 0.56f)
        )
        drawFloatingLeaf(
            center = Offset(w * 0.14f + px * 0.6f, h * 0.48f + sin(phase * 0.8f + 1f) * 10f),
            scale = 0.58f,
            angleDeg = -45f + sin(phase) * 8f,
            color = EmeraldGlowMint.copy(alpha = 0.34f)
        )

        // Floating golden wheat stalks (matches reference mockup)
        drawGoldenWheatStalk(
            center = Offset(w * 0.92f + px * 0.7f, h * 0.62f + cos(phase * 0.85f) * 10f),
            scale = 1.15f,
            angleDeg = 28f + sin(phase * 0.8f) * 6f,
            alpha = 0.76f
        )
        drawGoldenWheatStalk(
            center = Offset(w * 0.06f - px * 0.4f, h * 0.36f + sin(phase * 0.7f) * 8f),
            scale = 0.72f,
            angleDeg = -24f + cos(phase * 0.7f) * 5f,
            alpha = 0.40f
        )

        // Soft glowing golden & emerald pollen dots
        for (i in 0 until 16) {
            val fx = ((i * 67 + 11) % 94 + 3) / 100f * w
            val fy = ((i * 43 + 9) % 88 + 6) / 100f * h
            val dy = sin(phase * (0.7f + (i % 3) * 0.25f) + i * 1.1f) * 12f
            val dx = cos(phase * 0.55f + i * 0.9f) * 8f + px * (0.15f + (i % 4) * 0.15f)
            val a = 0.22f + 0.22f * ((sin(phase * 1.4f + i) + 1f) / 2f)
            val col = when (i % 3) {
                0 -> Color(0xFFFDE68A).copy(alpha = a)
                1 -> EmeraldBrightPill.copy(alpha = a)
                else -> Color(0xFFF59E0B).copy(alpha = a * 0.85f)
            }
            drawCircle(color = col, radius = 2.8f + (i % 3) * 1.8f, center = Offset(fx + dx, fy + dy))
        }
    }
}

/**
 * Floating frosted-glass pill bottom navigation bar matching the AgroBangla 3D reference mockup:
 * - Translucent glass capsule with crisp white 1px border & deep ambient shadow
 * - Raised glowing 3D emerald active pill indicator with bounce/tilt icon micro-interactions
 * - Explicitly honors WindowInsets.navigationBars
 */
@Composable
fun Agro3DBottomBar(
    navItems: List<Triple<MainTab, String, Pair<ImageVector, ImageVector>>>,
    selectedTab: MainTab,
    onSelect: (MainTab) -> Unit
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val selectedIndex = navItems.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)
    val density = LocalDensity.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Surface(
            color = Color(0xBD103B26),
            contentColor = Color.White,
            shadowElevation = 20.dp,
            tonalElevation = 6.dp,
            shape = RoundedCornerShape(36.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.40f),
                            EmeraldBrightPill.copy(alpha = 0.25f),
                            Color.White.copy(alpha = 0.16f)
                        )
                    ),
                    shape = RoundedCornerShape(36.dp)
                )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .height(60.dp)
            ) {
                val count = navItems.size.coerceAtLeast(1)
                val slotWidth = maxWidth / count
                val pillWidth = (slotWidth - 4.dp).coerceAtLeast(52.dp)
                val targetOffset = slotWidth * selectedIndex + (slotWidth - pillWidth) / 2f

                val animatedOffset by animateDpAsState(
                    targetValue = targetOffset,
                    animationSpec = if (reducedMotion) snap() else spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "nav_pill_offset"
                )

                // Raised 3D Glowing Frosted Active Capsule Pill
                Box(
                    modifier = Modifier
                        .offset(x = animatedOffset)
                        .width(pillWidth)
                        .fillMaxHeight()
                        .shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(30.dp),
                            ambientColor = EmeraldBrightPill.copy(alpha = 0.55f),
                            spotColor = EmeraldBrightPill.copy(alpha = 0.65f)
                        )
                        .clip(RoundedCornerShape(30.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.30f),
                                    EmeraldBrightPill.copy(alpha = 0.24f),
                                    Color(0x66164E35)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.58f),
                                    EmeraldBrightPill.copy(alpha = 0.40f)
                                )
                            ),
                            shape = RoundedCornerShape(30.dp)
                        )
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    navItems.forEach { (tab, label, icons) ->
                        val selected = tab == selectedTab
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected && !reducedMotion) 1.18f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "nav_icon_scale"
                        )
                        val iconLift by animateFloatAsState(
                            targetValue = if (selected && !reducedMotion) -2.5f * density.density else 0f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "nav_icon_lift"
                        )
                        val iconTilt by animateFloatAsState(
                            targetValue = if (selected && !reducedMotion) -5f else 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "nav_icon_tilt"
                        )
                        val tint by animateColorAsState(
                            targetValue = if (selected) Color.White else AgroTextSecondary,
                            animationSpec = tween(180),
                            label = "nav_tint"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(30.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onSelect(tab) }
                                .testTag("nav_${tab.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) icons.first else icons.second,
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                        translationY = iconLift
                                        rotationZ = iconTilt
                                    }
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = if (selected) 10.5.sp else 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

