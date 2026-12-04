package com.example.creative

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class CustomPaletteState(
    val primaryHex: String = "#1E88E5",
    val secondaryHex: String = "#00ACC1",
    val backgroundHex: String = "#0F172A",
    val surfaceHex: String = "#1E293B",
    val textHex: String = "#F8FAFC",
    val highlightHex: String = "#F59E0B",
    val gradientStartHex: String = "#1E88E5",
    val gradientEndHex: String = "#8E24AA"
) {
    fun primaryColor(): Color = parseHexColor(primaryHex, Color(0xFF1E88E5))
    fun secondaryColor(): Color = parseHexColor(secondaryHex, Color(0xFF00ACC1))
    fun backgroundColor(): Color = parseHexColor(backgroundHex, Color(0xFF0F172A))
    fun surfaceColor(): Color = parseHexColor(surfaceHex, Color(0xFF1E293B))
    fun textColor(): Color = parseHexColor(textHex, Color(0xFFF8FAFC))
    fun highlightColor(): Color = parseHexColor(highlightHex, Color(0xFFF59E0B))
    fun gradientBrush(): Brush = Brush.horizontalGradient(
        listOf(
            parseHexColor(gradientStartHex, Color(0xFF1E88E5)),
            parseHexColor(gradientEndHex, Color(0xFF8E24AA))
        )
    )
}

fun parseHexColor(hex: String, fallback: Color): Color {
    return runCatching {
        val clean = hex.trim().removePrefix("#")
        val colorInt = android.graphics.Color.parseColor("#$clean")
        Color(colorInt)
    }.getOrDefault(fallback)
}

object CustomThemeStore {
    private const val PREFS = "fluentpath_custom_colors"
    var currentPalette by mutableStateOf(CustomPaletteState())

    fun load(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        currentPalette = CustomPaletteState(
            primaryHex = p.getString("primary", "#1E88E5") ?: "#1E88E5",
            secondaryHex = p.getString("secondary", "#00ACC1") ?: "#00ACC1",
            backgroundHex = p.getString("bg", "#0F172A") ?: "#0F172A",
            surfaceHex = p.getString("surface", "#1E293B") ?: "#1E293B",
            textHex = p.getString("text", "#F8FAFC") ?: "#F8FAFC",
            highlightHex = p.getString("highlight", "#F59E0B") ?: "#F59E0B",
            gradientStartHex = p.getString("g_start", "#1E88E5") ?: "#1E88E5",
            gradientEndHex = p.getString("g_end", "#8E24AA") ?: "#8E24AA"
        )
    }

    fun save(context: Context, state: CustomPaletteState) {
        currentPalette = state
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("primary", state.primaryHex)
            .putString("secondary", state.secondaryHex)
            .putString("bg", state.backgroundHex)
            .putString("surface", state.surfaceHex)
            .putString("text", state.textHex)
            .putString("highlight", state.highlightHex)
            .putString("g_start", state.gradientStartHex)
            .putString("g_end", state.gradientEndHex)
            .apply()
    }
}

@Composable
fun CustomColorStudioCard() {
    val context = LocalContext.current
    LaunchedEffect(Unit) { CustomThemeStore.load(context) }
    val palette = CustomThemeStore.currentPalette

    val swatches = listOf(
        "#1E88E5", "#00ACC1", "#10B981", "#F59E0B", "#EF4444",
        "#8B5CF6", "#EC4899", "#14B8A6", "#F97316", "#6366F1",
        "#0F172A", "#1E293B", "#111827", "#FFFFFF", "#F8FAFC", "#E2E8F0"
    )

    var selectedTarget by remember { mutableStateOf("primary") }
    var customHexInput by remember(selectedTarget, palette) {
        mutableStateOf(
            when (selectedTarget) {
                "primary" -> palette.primaryHex
                "secondary" -> palette.secondaryHex
                "bg" -> palette.backgroundHex
                "surface" -> palette.surfaceHex
                "text" -> palette.textHex
                "highlight" -> palette.highlightHex
                "g_start" -> palette.gradientStartHex
                else -> palette.gradientEndHex
            }
        )
    }

    fun applyColor(hex: String) {
        val updated = when (selectedTarget) {
            "primary" -> palette.copy(primaryHex = hex)
            "secondary" -> palette.copy(secondaryHex = hex)
            "bg" -> palette.copy(backgroundHex = hex)
            "surface" -> palette.copy(surfaceHex = hex)
            "text" -> palette.copy(textHex = hex)
            "highlight" -> palette.copy(highlightHex = hex)
            "g_start" -> palette.copy(gradientStartHex = hex)
            else -> palette.copy(gradientEndHex = hex)
        }
        CustomThemeStore.save(context, updated)
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = palette.surfaceColor())
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "🎨 استوديو الألوان المخصصة (Custom Color Studio)",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = palette.primaryColor()
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "اختر أي عنصر في التطبيق وحدد لونه أو تدرجه بحرية تامة:",
                fontSize = 13.sp,
                color = palette.textColor().copy(alpha = 0.8f)
            )
            Spacer(Modifier.height(10.dp))

            val targets = listOf(
                "primary" to "الأساسي",
                "secondary" to "الثانوي",
                "bg" to "الخلفية",
                "surface" to "البطاقات",
                "text" to "النصوص",
                "highlight" to "التظليل",
                "g_start" to "تدرج 1",
                "g_end" to "تدرج 2"
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(targets) { (key, label) ->
                    FilterChip(
                        selected = selectedTarget == key,
                        onClick = { selectedTarget = key },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(swatches) { hex ->
                    val c = parseHexColor(hex, Color.Gray)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                width = if (customHexInput.equals(hex, true)) 3.dp else 1.dp,
                                color = Color.White,
                                shape = CircleShape
                            )
                            .clickable {
                                customHexInput = hex
                                applyColor(hex)
                            }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = customHexInput,
                    onValueChange = {
                        customHexInput = it
                        if (it.matches(Regex("^#?[0-9A-Fa-f]{6}$"))) {
                            val norm = if (it.startsWith("#")) it else "#$it"
                            applyColor(norm)
                        }
                    },
                    label = { Text("كود اللون Hex (مثال: #FF5722)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.gradientBrush()),
                    contentAlignment = Alignment.Center
                ) {
                    Text("معاينة", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
