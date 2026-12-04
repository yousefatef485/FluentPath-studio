package com.example.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Multi-Shape Theme Engine: transforms card geometry, border accents, ambient backdrop,
 * and live animated icons across the entire FluentPath app.
 */
enum class AppShapeTheme(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val badgeEmoji: String,
    val accentGlow: Color
) {
    CLASSIC("classic", "كلاسيكي متوازن", "Classic", "✨", Color(0xFF0284C7)),
    STONE("stone", "حجري جيولوجي", "Geo Stone", "🪨", Color(0xFF78716C)),
    RIVER("river", "نهري انسيابي", "River Flow", "🌊", Color(0xFF0EA5E9)),
    CRYSTAL("crystal", "كريستال زجاجي", "Crystal Glass", "💎", Color(0xFF06B6D4)),
    NATURE("nature", "طبيعي دافئ", "Warm Nature", "🌿", Color(0xFF10B981)),
    OBSIDIAN_GOLD("obsidian_gold", "أوبسيديان وذهب", "Obsidian Gold", "👑", Color(0xFFD97706));

    fun resolveShapes(): Shapes = when (this) {
        CLASSIC -> Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(22.dp),
            extraLarge = RoundedCornerShape(28.dp)
        )
        STONE -> Shapes(
            small = CutCornerShape(6.dp),
            medium = CutCornerShape(12.dp),
            large = CutCornerShape(18.dp),
            extraLarge = CutCornerShape(22.dp)
        )
        RIVER -> Shapes(
            small = RoundedCornerShape(topStart = 18.dp, topEnd = 8.dp, bottomEnd = 18.dp, bottomStart = 8.dp),
            medium = RoundedCornerShape(topStart = 26.dp, topEnd = 12.dp, bottomEnd = 26.dp, bottomStart = 12.dp),
            large = RoundedCornerShape(topStart = 32.dp, topEnd = 14.dp, bottomEnd = 32.dp, bottomStart = 14.dp),
            extraLarge = RoundedCornerShape(36.dp)
        )
        CRYSTAL -> Shapes(
            small = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp, topEnd = 4.dp, bottomStart = 4.dp),
            medium = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp, topEnd = 6.dp, bottomStart = 6.dp),
            large = CutCornerShape(topStart = 20.dp, bottomEnd = 20.dp, topEnd = 8.dp, bottomStart = 8.dp),
            extraLarge = CutCornerShape(24.dp)
        )
        NATURE -> Shapes(
            small = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomEnd = 6.dp, bottomStart = 14.dp),
            medium = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomEnd = 8.dp, bottomStart = 22.dp),
            large = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomEnd = 10.dp, bottomStart = 28.dp),
            extraLarge = RoundedCornerShape(32.dp)
        )
        OBSIDIAN_GOLD -> Shapes(
            small = RoundedCornerShape(6.dp),
            medium = RoundedCornerShape(10.dp),
            large = RoundedCornerShape(14.dp),
            extraLarge = RoundedCornerShape(18.dp)
        )
    }

    companion object {
        fun fromId(raw: String?): AppShapeTheme =
            entries.firstOrNull { it.id == raw || it.name == raw } ?: CLASSIC
    }
}

val LocalAppShapeTheme = compositionLocalOf { AppShapeTheme.CLASSIC }

/**
 * 3-layer realistic 3D elevation shadow + soft ambient contact shadow + top specular glass rim.
 */
fun Modifier.deepLayeredShadow(
    elevation: Dp = 14.dp,
    shape: Shape = RoundedCornerShape(22.dp),
    ambientGlowColor: Color = Color(0xFF0284C7),
    isDarkTheme: Boolean = false
): Modifier = composed {
    val spotAlpha = if (isDarkTheme) 0.55f else 0.30f
    val ambientAlpha = if (isDarkTheme) 0.42f else 0.18f
    val topRimAlpha = if (isDarkTheme) 0.24f else 0.65f

    this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = ambientGlowColor.copy(alpha = ambientAlpha),
            spotColor = ambientGlowColor.copy(alpha = spotAlpha)
        )
        .drawBehind {
            val spreadPx = elevation.toPx() * 0.45f
            val offsetYPx = elevation.toPx() * 0.30f
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ambientGlowColor.copy(alpha = if (isDarkTheme) 0.28f else 0.15f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.72f + offsetYPx),
                    radius = (size.maxDimension * 0.72f).coerceAtLeast(1f)
                ),
                topLeft = Offset(-spreadPx * 0.3f, offsetYPx * 0.4f),
                size = Size(size.width + spreadPx * 0.6f, size.height + spreadPx * 0.4f),
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
            )
        }
        .drawWithContent {
            drawContent()
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = topRimAlpha),
                        Color.Transparent,
                        Color.Black.copy(alpha = if (isDarkTheme) 0.35f else 0.08f)
                    )
                ),
                cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
}

/**
 * Subtle live Canvas ambient backdrop reacting to the active AppShapeTheme.
 */
@Composable
fun LiveThemeBackground(
    shapeTheme: AppShapeTheme,
    modifier: Modifier = Modifier
) {
    if (shapeTheme == AppShapeTheme.CLASSIC) return
    val infinite = rememberInfiniteTransition(label = "live_bg_transition")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_phase"
    )
    val accent = shapeTheme.accentGlow

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        when (shapeTheme) {
            AppShapeTheme.RIVER -> {
                val path = Path().apply {
                    moveTo(0f, h * 0.84f)
                    val step = w / 6f
                    for (i in 0..6) {
                        val x = i * step
                        val y = h * 0.84f + sin(phase + i * 0.9f) * 26f
                        lineTo(x, y)
                    }
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(path = path, color = accent.copy(alpha = 0.06f))
            }
            AppShapeTheme.CRYSTAL -> {
                val cx = w * (0.25f + 0.5f * ((sin(phase) + 1f) / 2f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.09f), Color.Transparent),
                        center = Offset(cx, h * 0.14f),
                        radius = w * 0.45f
                    ),
                    radius = w * 0.45f,
                    center = Offset(cx, h * 0.14f)
                )
            }
            AppShapeTheme.STONE -> {
                val poly = Path().apply {
                    moveTo(0f, h * 0.92f)
                    lineTo(w * 0.35f, h * 0.86f)
                    lineTo(w * 0.72f, h * 0.91f)
                    lineTo(w, h * 0.85f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(path = poly, color = accent.copy(alpha = 0.06f))
            }
            AppShapeTheme.NATURE -> {
                val drift = cos(phase) * 18f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(w * 0.88f + drift, h * 0.12f),
                        radius = w * 0.36f
                    ),
                    radius = w * 0.36f,
                    center = Offset(w * 0.88f + drift, h * 0.12f)
                )
            }
            AppShapeTheme.OBSIDIAN_GOLD -> {
                val sweepY = h * (0.15f + 0.1f * sin(phase))
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, accent.copy(alpha = 0.12f), Color.Transparent)
                    ),
                    start = Offset(0f, sweepY),
                    end = Offset(w, sweepY + 40f),
                    strokeWidth = 3f
                )
            }
            AppShapeTheme.CLASSIC -> Unit
        }
    }
}

/**
 * Live animated Compose icon that subtly breathes, shimmers, or pulses according to AppShapeTheme
 * and reacts with spring physics when tapped.
 */
@Composable
fun LiveThemeIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shapeTheme: AppShapeTheme = LocalAppShapeTheme.current,
    tint: Color = MaterialTheme.colorScheme.primary,
    iconSize: Dp = 24.dp,
    onClick: (() -> Unit)? = null
) {
    val infinite = rememberInfiniteTransition(label = "live_icon_anim")
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "icon_pulse"
    )
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "icon_orbit"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 500f),
        label = "icon_press_scale"
    )

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .scale(pressScale)
            .then(clickableMod)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = (size.minDimension / 2f) * 0.82f
            val center = Offset(size.width / 2f, size.height / 2f)
            when (shapeTheme) {
                AppShapeTheme.RIVER -> {
                    drawCircle(
                        color = shapeTheme.accentGlow.copy(alpha = 0.14f),
                        radius = r * pulse,
                        center = center
                    )
                    drawCircle(
                        color = shapeTheme.accentGlow.copy(alpha = 0.35f),
                        radius = r * 0.88f,
                        center = center,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
                AppShapeTheme.CRYSTAL, AppShapeTheme.OBSIDIAN_GOLD -> {
                    val sparkX = center.x + cos(orbitAngle) * r * 0.86f
                    val sparkY = center.y + sin(orbitAngle) * r * 0.86f
                    drawCircle(
                        color = shapeTheme.accentGlow.copy(alpha = 0.14f),
                        radius = r,
                        center = center
                    )
                    drawCircle(
                        color = shapeTheme.accentGlow.copy(alpha = 0.85f),
                        radius = 3.dp.toPx(),
                        center = Offset(sparkX, sparkY)
                    )
                }
                AppShapeTheme.STONE -> {
                    val path = Path().apply {
                        for (i in 0 until 6) {
                            val angle = (i * 60.0) * PI / 180.0
                            val px = center.x + (cos(angle) * r).toFloat()
                            val py = center.y + (sin(angle) * r).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(path = path, color = shapeTheme.accentGlow.copy(alpha = 0.15f))
                    drawPath(path = path, color = shapeTheme.accentGlow.copy(alpha = 0.45f), style = Stroke(1.5.dp.toPx()))
                }
                AppShapeTheme.NATURE, AppShapeTheme.CLASSIC -> {
                    drawCircle(
                        color = tint.copy(alpha = 0.12f * pulse),
                        radius = r * 0.92f,
                        center = center
                    )
                }
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}
