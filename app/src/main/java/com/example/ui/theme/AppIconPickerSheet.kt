package com.example.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Full 12-icon catalog starting with Icon #1 (Classic Original default).
 * Each aliasSuffix corresponds to an <activity-alias> registered in AndroidManifest.xml under namespace com.example.
 */
enum class FluentLauncherIcon(
    val id: Int,
    val aliasSuffix: String,
    val titleAr: String,
    val titleEn: String,
    @DrawableRes val bgDrawableRes: Int,
    @DrawableRes val fgDrawableRes: Int,
    val shadowGlowColor: Color,
    val isInitialOriginal: Boolean = false
) {
    ORIGINAL_INITIAL(
        id = 1,
        aliasSuffix = ".MainActivityClassic",
        titleAr = "الأيقونة الكلاسيكية الأصلية",
        titleEn = "Classic Original",
        bgDrawableRes = R.drawable.ic_launcher_background,
        fgDrawableRes = R.drawable.ic_fluentpath_icon,
        shadowGlowColor = Color(0xFFD97706),
        isInitialOriginal = true
    ),
    SKY_RIVER(
        id = 2,
        aliasSuffix = ".MainActivitySky",
        titleAr = "السماء والنهر",
        titleEn = "Sky & River",
        bgDrawableRes = R.drawable.ic_bg_sky,
        fgDrawableRes = R.drawable.ic_fg_sky,
        shadowGlowColor = Color(0xFF0EA5E9)
    ),
    ROYAL_EMERALD(
        id = 3,
        aliasSuffix = ".MainActivityEmerald",
        titleAr = "الزمرد الملكي",
        titleEn = "Royal Emerald",
        bgDrawableRes = R.drawable.ic_bg_emerald,
        fgDrawableRes = R.drawable.ic_fg_emerald,
        shadowGlowColor = Color(0xFF10B981)
    ),
    GEO_CRYSTAL(
        id = 4,
        aliasSuffix = ".MainActivityCyan",
        titleAr = "البوصلة والكريستال",
        titleEn = "Geo Crystal",
        bgDrawableRes = R.drawable.ic_bg_cyan,
        fgDrawableRes = R.drawable.ic_fg_cyan,
        shadowGlowColor = Color(0xFF06B6D4)
    ),
    MYSTERY_DETECTIVE(
        id = 5,
        aliasSuffix = ".MainActivityPurple",
        titleAr = "محقق الغموض",
        titleEn = "Mystery Detective",
        bgDrawableRes = R.drawable.ic_bg_purple,
        fgDrawableRes = R.drawable.ic_fg_purple,
        shadowGlowColor = Color(0xFF7C3AED)
    ),
    OBSIDIAN_COPPER(
        id = 6,
        aliasSuffix = ".MainActivityCopper",
        titleAr = "النحاس والأوبسيديان",
        titleEn = "Obsidian & Copper",
        bgDrawableRes = R.drawable.ic_bg_copper,
        fgDrawableRes = R.drawable.ic_fg_copper,
        shadowGlowColor = Color(0xFFF59E0B)
    ),
    FUTURISTIC_HUD(
        id = 7,
        aliasSuffix = ".MainActivityHud",
        titleAr = "التقنية المستقبلية HUD",
        titleEn = "Futuristic HUD",
        bgDrawableRes = R.drawable.ic_bg_hud,
        fgDrawableRes = R.drawable.ic_fg_hud,
        shadowGlowColor = Color(0xFF38BDF8)
    ),
    DESERT_TURQUOISE(
        id = 8,
        aliasSuffix = ".MainActivitySand",
        titleAr = "الحجر الرملي والفيروز",
        titleEn = "Desert Turquoise",
        bgDrawableRes = R.drawable.ic_bg_sand,
        fgDrawableRes = R.drawable.ic_fg_sand,
        shadowGlowColor = Color(0xFF14B8A6)
    ),
    SWISS_MINIMAL(
        id = 9,
        aliasSuffix = ".MainActivityMinimal",
        titleAr = "البساطة السويسرية",
        titleEn = "Swiss Minimalist",
        bgDrawableRes = R.drawable.ic_bg_minimal,
        fgDrawableRes = R.drawable.ic_fg_minimal,
        shadowGlowColor = Color(0xFFDC2626)
    ),
    AURORA_BOREALIS(
        id = 10,
        aliasSuffix = ".MainActivityAurora",
        titleAr = "الشفق القطبي",
        titleEn = "Aurora Borealis",
        bgDrawableRes = R.drawable.ic_bg_aurora,
        fgDrawableRes = R.drawable.ic_fg_aurora,
        shadowGlowColor = Color(0xFF34D399)
    ),
    VINTAGE_FIELDBOOK(
        id = 11,
        aliasSuffix = ".MainActivityFieldbook",
        titleAr = "دفتر الحقل العتيق",
        titleEn = "Vintage Notebook",
        bgDrawableRes = R.drawable.ic_bg_fieldbook,
        fgDrawableRes = R.drawable.ic_fg_fieldbook,
        shadowGlowColor = Color(0xFFB45309)
    ),
    ARCTIC_FROST(
        id = 12,
        aliasSuffix = ".MainActivityFrost",
        titleAr = "الصقيع القطبي",
        titleEn = "Arctic Frost",
        bgDrawableRes = R.drawable.ic_bg_frost,
        fgDrawableRes = R.drawable.ic_fg_frost,
        shadowGlowColor = Color(0xFF7DD3FC)
    );

    companion object {
        fun fromId(id: Int): FluentLauncherIcon = entries.firstOrNull { it.id == id } ?: ORIGINAL_INITIAL
    }
}

/**
 * Switches the home screen launcher icon safely via PackageManager.
 * Uses manifest namespace "com.example" paired with context.packageName (applicationId).
 */
object AppIconSwitcher {
    private const val MANIFEST_NAMESPACE = "com.example"

    fun getCurrentIcon(context: Context): FluentLauncherIcon {
        val pm = context.packageManager
        val pkg = context.packageName
        FluentLauncherIcon.entries.forEach { icon ->
            val component = ComponentName(pkg, "$MANIFEST_NAMESPACE${icon.aliasSuffix}")
            val state = runCatching { pm.getComponentEnabledSetting(component) }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return icon
            }
        }
        return FluentLauncherIcon.ORIGINAL_INITIAL
    }

    fun switchTo(context: Context, target: FluentLauncherIcon) {
        val pm = context.packageManager
        val pkg = context.packageName
        val targetComponent = ComponentName(pkg, "$MANIFEST_NAMESPACE${target.aliasSuffix}")

        // Enable target first so launcher always sees an active icon
        runCatching {
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }
        FluentLauncherIcon.entries.forEach { icon ->
            if (icon != target) {
                val comp = ComponentName(pkg, "$MANIFEST_NAMESPACE${icon.aliasSuffix}")
                runCatching {
                    pm.setComponentEnabledSetting(
                        comp,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        }
        Toast.makeText(
            context,
            "تم تفعيل «${target.titleAr}» بنجاح ✨ ستتحدث الأيقونة على الشاشة الرئيسية خلال لحظات",
            Toast.LENGTH_SHORT
        ).show()
    }
}

@Composable
fun LauncherIconPreviewBox(
    icon: FluentLauncherIcon,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (icon.isInitialOriginal) Color(0xFF112B42) else Color.Transparent)
    ) {
        if (icon.isInitialOriginal) {
            Image(
                painter = painterResource(id = icon.fgDrawableRes),
                contentDescription = icon.titleAr,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().padding(6.dp).clip(RoundedCornerShape(12.dp))
            )
        } else {
            Image(
                painter = painterResource(id = icon.bgDrawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Image(
                painter = painterResource(id = icon.fgDrawableRes),
                contentDescription = icon.titleAr,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppIconPickerSheet(
    selectedIconId: Int,
    onIconSelected: (FluentLauncherIcon) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        AppIconPickerContent(
            selectedIconId = selectedIconId,
            onIconSelected = { icon ->
                onIconSelected(icon)
                onDismiss()
            }
        )
    }
}

@Composable
fun AppIconPickerContent(
    selectedIconId: Int,
    onIconSelected: (FluentLauncherIcon) -> Unit,
    isDarkTheme: Boolean = false
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var activeIcon by remember(selectedIconId) {
        mutableStateOf(
            if (selectedIconId in 1..12) FluentLauncherIcon.fromId(selectedIconId)
            else AppIconSwitcher.getCurrentIcon(context)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = "🎨 اختر أيقونة تطبيق FluentPath (12 أيقونة)",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "الأيقونة #1 هي الأيقونة الكلاسيكية الأصلية للتطبيق، مع 11 أيقونة تكيفية جديدة بظلال ثلاثية الأبعاد.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .testTag("app_icon_picker_grid")
        ) {
            items(FluentLauncherIcon.entries, key = { it.id }) { icon ->
                val isSelected = icon == activeIcon
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val scale by animateFloatAsState(
                    targetValue = if (isPressed) 0.90f else if (isSelected) 1.04f else 1.0f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 450f),
                    label = "iconScale"
                )
                val elevation by animateDpAsState(
                    targetValue = if (isPressed) 4.dp else if (isSelected) 18.dp else 10.dp,
                    label = "iconElevation"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .scale(scale)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            activeIcon = icon
                            AppIconSwitcher.switchTo(context, icon)
                            onIconSelected(icon)
                        }
                        .testTag("launcher_icon_item_${icon.id}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(78.dp)
                            .deepLayeredShadow(
                                elevation = elevation,
                                shape = RoundedCornerShape(20.dp),
                                ambientGlowColor = icon.shadowGlowColor,
                                isDarkTheme = isDarkTheme
                            )
                            .clip(RoundedCornerShape(20.dp))
                            .border(
                                width = if (isSelected) 2.5.dp else 0.8.dp,
                                color = if (isSelected) icon.shadowGlowColor else Color.White.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(20.dp)
                            )
                    ) {
                        LauncherIconPreviewBox(icon = icon, modifier = Modifier.fillMaxSize())

                        if (icon.isInitialOriginal) {
                            Surface(
                                color = Color(0xFFD97706),
                                shape = RoundedCornerShape(bottomEnd = 10.dp),
                                modifier = Modifier.align(Alignment.TopStart)
                            ) {
                                Text(
                                    text = "الأصلية",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${icon.id}. ${icon.titleAr}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) icon.shadowGlowColor else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppShapeThemeSelector(
    activeShape: AppShapeTheme,
    onSelectShape: (AppShapeTheme) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "🔷 هندسة الواجهة والظلال ثلاثية الأبعاد (Multi-Shape Theme)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppShapeTheme.entries.forEach { shape ->
                val selected = activeShape == shape
                FilterChip(
                    selected = selected,
                    onClick = { onSelectShape(shape) },
                    label = { Text("${shape.badgeEmoji} ${shape.titleAr}") },
                    border = if (selected) BorderStroke(1.5.dp, shape.accentGlow) else null,
                    modifier = Modifier.testTag("shape_theme_${shape.id}")
                )
            }
        }
    }
}
