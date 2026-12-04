package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MineralCrystalIcon(
    svgIconType: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier.size(44.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.42f
        val fill = accentColor.copy(alpha = 0.22f)
        val stroke = Stroke(width = 2.4f)

        val path = Path()
        when (svgIconType.lowercase()) {
            "hexagonal", "trigonal", "prism" -> {
                for (i in 0 until 6) {
                    val angle = (PI / 3.0 * i - PI / 2.0)
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }
            "cubic", "isometric", "cube" -> {
                path.moveTo(cx - r * 0.72f, cy - r * 0.45f)
                path.lineTo(cx, cy - r * 0.9f)
                path.lineTo(cx + r * 0.72f, cy - r * 0.45f)
                path.lineTo(cx + r * 0.72f, cy + r * 0.45f)
                path.lineTo(cx, cy + r * 0.9f)
                path.lineTo(cx - r * 0.72f, cy + r * 0.45f)
                path.close()
            }
            "sheet", "mica", "tabular" -> {
                path.moveTo(cx - r * 0.85f, cy - r * 0.35f)
                path.lineTo(cx + r * 0.55f, cy - r * 0.65f)
                path.lineTo(cx + r * 0.85f, cy + r * 0.35f)
                path.lineTo(cx - r * 0.55f, cy + r * 0.65f)
                path.close()
            }
            else -> { // diamond / orthorhombic / monoclinic
                path.moveTo(cx, cy - r)
                path.lineTo(cx + r * 0.78f, cy)
                path.lineTo(cx, cy + r)
                path.lineTo(cx - r * 0.78f, cy)
                path.close()
            }
        }
        drawPath(path, color = fill)
        drawPath(path, color = accentColor, style = stroke)
        drawLine(accentColor.copy(alpha = 0.55f), Offset(cx, cy - r * 0.75f), Offset(cx, cy + r * 0.75f), strokeWidth = 1.6f)
    }
}

enum class StructuralDiagramType(val titleEn: String, val titleAr: String, val captionEn: String, val captionAr: String) {
    NORMAL_FAULT(
        "Normal Fault", "فالق عادي",
        "Extensional tectonics: Hanging wall moves DOWN relative to Footwall.",
        "حركة شد (Extensional): الحائط العلوي (Hanging Wall) يتحرك لأسفل بالنسبة للحائط السفلي (Footwall)."
    ),
    REVERSE_FAULT(
        "Reverse Fault", "فالق معكوس",
        "Compressional tectonics: Hanging wall moves UP over Footwall.",
        "حركة ضغط (Compressional): الحائط العلوي يصعد لأعلى فوق الحائط السفلي (شائع في مناطق التصادم)."
    ),
    STRIKE_SLIP(
        "Strike-Slip Fault", "فالق انزلاقي مضربي",
        "Horizontal shear displacement parallel to fault strike (Left/Right lateral).",
        "إزاحة أفقية بمحاذاة مضرب الفالق نتيجة قوى القص الجانبي (مثل فالق خليج العقبة وسان أندرياس)."
    ),
    ANTICLINE(
        "Anticline Fold", "طية محدبة (مصيدة بترول)",
        "Arch-shaped fold with oldest beds in the core — classic hydrocarbon trap!",
        "طية مقوسة لأعلى توجد أقدم الطبقات في مركزها، وتُعد أشهر المصائد التركيبية للنفط والغاز."
    ),
    SYNCLINE(
        "Syncline Fold", "طية مقعرة",
        "Trough-shaped fold with youngest strata preserved in the central trough.",
        "طية مقعرة لأسفل تحفظ أحدث الطبقات في مركزها وتُعد خزاناً مهماً للمياه الجوفية."
    ),
    UNCONFORMITY(
        "Angular Unconformity", "سطح عدم توافق زاوي",
        "Erosional gap where horizontal younger strata overlie tilted older beds.",
        "فجوة زمنية وتعرية تفصل بين طبقات قديمة مائلة وطبقات حديثة أفقية فوقها."
    )
}

@Composable
fun StructuralGeologyDiagramCard(
    modifier: Modifier = Modifier
) {
    var selected by remember { mutableIntStateOf(0) }
    val types = StructuralDiagramType.entries
    val current = types[selected]

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                types.take(3).forEachIndexed { idx, item ->
                    FilterChip(
                        selected = selected == idx,
                        onClick = { selected = idx },
                        label = { Text(item.titleEn.substringBefore(" "), style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                types.drop(3).forEachIndexed { idx, item ->
                    val realIdx = idx + 3
                    FilterChip(
                        selected = selected == realIdx,
                        onClick = { selected = realIdx },
                        label = { Text(item.titleEn.substringBefore(" "), style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            EnglishLtrBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    val w = size.width
                    val h = size.height
                    val bed1 = Color(0xFFD97706).copy(alpha = 0.72f)
                    val bed2 = Color(0xFF0284C7).copy(alpha = 0.72f)
                    val bed3 = Color(0xFF059669).copy(alpha = 0.72f)
                    val faultColor = Color(0xFFDC2626)

                    when (current) {
                        StructuralDiagramType.NORMAL_FAULT -> {
                            // Footwall (left) higher, Hanging wall (right) dropped down
                            val fTopX = w * 0.42f
                            val fBotX = w * 0.62f
                            drawRect(bed1, Offset(0f, h * 0.16f), Size(fTopX + 20f, h * 0.22f))
                            drawRect(bed2, Offset(0f, h * 0.38f), Size(fTopX + 36f, h * 0.22f))
                            drawRect(bed3, Offset(0f, h * 0.60f), Size(fBotX, h * 0.24f))

                            drawRect(bed1, Offset(fTopX + 25f, h * 0.34f), Size(w - fTopX - 25f, h * 0.22f))
                            drawRect(bed2, Offset(fTopX + 38f, h * 0.56f), Size(w - fTopX - 38f, h * 0.22f))
                            drawRect(bed3, Offset(fBotX - 5f, h * 0.78f), Size(w - fBotX + 5f, h * 0.18f))

                            drawLine(faultColor, Offset(fTopX, 0f), Offset(fBotX, h), strokeWidth = 6f)
                            drawLine(Color.White, Offset(fTopX + 34f, h * 0.12f), Offset(fTopX + 56f, h * 0.28f), strokeWidth = 4f)
                        }
                        StructuralDiagramType.REVERSE_FAULT -> {
                            val fTopX = w * 0.58f
                            val fBotX = w * 0.38f
                            // Footwall (right) lower, Hanging wall (left) thrust UP
                            drawRect(bed1, Offset(0f, h * 0.10f), Size(fTopX - 10f, h * 0.22f))
                            drawRect(bed2, Offset(0f, h * 0.32f), Size(fTopX - 24f, h * 0.22f))
                            drawRect(bed3, Offset(0f, h * 0.54f), Size(fBotX + 10f, h * 0.26f))

                            drawRect(bed1, Offset(fTopX - 8f, h * 0.34f), Size(w - fTopX + 8f, h * 0.22f))
                            drawRect(bed2, Offset(fBotX + 20f, h * 0.56f), Size(w - fBotX - 20f, h * 0.22f))
                            drawRect(bed3, Offset(fBotX, h * 0.78f), Size(w - fBotX, h * 0.18f))

                            drawLine(faultColor, Offset(fTopX, 0f), Offset(fBotX, h), strokeWidth = 6f)
                        }
                        StructuralDiagramType.STRIKE_SLIP -> {
                            drawRect(bed2.copy(alpha = 0.45f), Offset(0f, 0f), Size(w, h * 0.47f))
                            drawRect(bed3.copy(alpha = 0.45f), Offset(0f, h * 0.53f), Size(w, h * 0.47f))
                            // Offset river/marker bed across horizontal fault plane
                            drawLine(Color(0xFF0369A1), Offset(w * 0.30f, 0f), Offset(w * 0.30f, h * 0.48f), strokeWidth = 14f)
                            drawLine(Color(0xFF0369A1), Offset(w * 0.68f, h * 0.52f), Offset(w * 0.68f, h), strokeWidth = 14f)
                            drawLine(faultColor, Offset(0f, h * 0.50f), Offset(w, h * 0.50f), strokeWidth = 6f)
                            // Shear arrows
                            drawLine(faultColor, Offset(w * 0.15f, h * 0.36f), Offset(w * 0.45f, h * 0.36f), strokeWidth = 4f)
                            drawLine(faultColor, Offset(w * 0.85f, h * 0.64f), Offset(w * 0.55f, h * 0.64f), strokeWidth = 4f)
                        }
                        StructuralDiagramType.ANTICLINE -> {
                            listOf(bed1 to 0.22f, bed2 to 0.44f, bed3 to 0.66f).forEach { (col, yBase) ->
                                val p = Path().apply {
                                    moveTo(0f, h * (yBase + 0.25f))
                                    quadraticTo(w * 0.5f, h * (yBase - 0.32f), w, h * (yBase + 0.25f))
                                    lineTo(w, h * (yBase + 0.42f))
                                    quadraticTo(w * 0.5f, h * (yBase - 0.15f), 0f, h * (yBase + 0.42f))
                                    close()
                                }
                                drawPath(p, col)
                            }
                            // Gas/Oil cap highlight at anticline crest
                            drawOval(Color(0xFFEF4444).copy(alpha = 0.85f), Offset(w * 0.40f, h * 0.28f), Size(w * 0.20f, h * 0.13f))
                        }
                        StructuralDiagramType.SYNCLINE -> {
                            listOf(bed1 to 0.18f, bed2 to 0.40f, bed3 to 0.62f).forEach { (col, yBase) ->
                                val p = Path().apply {
                                    moveTo(0f, h * yBase)
                                    quadraticTo(w * 0.5f, h * (yBase + 0.42f), w, h * yBase)
                                    lineTo(w, h * (yBase + 0.18f))
                                    quadraticTo(w * 0.5f, h * (yBase + 0.60f), 0f, h * (yBase + 0.18f))
                                    close()
                                }
                                drawPath(p, col)
                            }
                        }
                        StructuralDiagramType.UNCONFORMITY -> {
                            // Tilted lower strata
                            for (i in 0..4) {
                                val x0 = i * w * 0.22f
                                val col = if (i % 2 == 0) bed3 else bed2
                                val p = Path().apply {
                                    moveTo(x0, h * 0.46f)
                                    lineTo(x0 + w * 0.18f, h * 0.46f)
                                    lineTo(x0 + w * 0.04f, h)
                                    lineTo(x0 - w * 0.14f, h)
                                    close()
                                }
                                drawPath(p, col)
                            }
                            // Horizontal upper younger strata
                            drawRect(bed1, Offset(0f, h * 0.10f), Size(w, h * 0.18f))
                            drawRect(Color(0xFFF59E0B).copy(alpha = 0.5f), Offset(0f, h * 0.28f), Size(w, h * 0.17f))
                            // Wavy unconformity erosional surface
                            val wavy = Path().apply {
                                moveTo(0f, h * 0.45f)
                                var x = 0f
                                while (x < w) {
                                    quadraticTo(x + 12f, h * 0.42f, x + 24f, h * 0.45f)
                                    quadraticTo(x + 36f, h * 0.48f, x + 48f, h * 0.45f)
                                    x += 48f
                                }
                            }
                            drawPath(wavy, faultColor, style = Stroke(width = 5f))
                        }
                    }
                }
            }

            EnglishText(
                text = "${current.titleEn} — ${current.captionEn}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            ArabicTextBlock(
                text = "${current.titleAr}: ${current.captionAr}",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun GeophysicsSurveyVisualizerCard(
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableIntStateOf(0) } // 0=Seismic, 1=Gravity Salt Dome, 2=Well-Log 3-Track
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("Seismic Raypaths", "Gravity Anomaly", "Well Log (GR/Res/N-D)").forEachIndexed { idx, lbl ->
                    FilterChip(
                        selected = mode == idx,
                        onClick = { mode = idx },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            EnglishLtrBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(195.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    val w = size.width
                    val h = size.height
                    when (mode) {
                        0 -> {
                            // Seismic Reflection Raypaths
                            drawLine(Color(0xFF0F172A), Offset(0f, h * 0.14f), Offset(w, h * 0.14f), strokeWidth = 3f)
                            drawLine(Color(0xFF0284C7), Offset(0f, h * 0.56f), Offset(w, h * 0.56f), strokeWidth = 5f)
                            drawLine(Color(0xFF059669), Offset(0f, h * 0.84f), Offset(w, h * 0.84f), strokeWidth = 5f)
                            val shot = Offset(w * 0.14f, h * 0.14f)
                            drawCircle(Color(0xFFDC2626), 9f, shot)
                            listOf(0.42f, 0.64f, 0.86f).forEach { rx ->
                                val geo = Offset(w * rx, h * 0.14f)
                                drawCircle(Color(0xFF0284C7), 6f, geo)
                                val midX = (shot.x + geo.x) / 2f
                                drawLine(Color(0xFFD97706), shot, Offset(midX, h * 0.56f), strokeWidth = 2.5f)
                                drawLine(Color(0xFFD97706), Offset(midX, h * 0.56f), geo, strokeWidth = 2.5f)
                                drawLine(
                                    Color(0xFF7C3AED),
                                    shot,
                                    Offset(midX, h * 0.84f),
                                    strokeWidth = 2f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                                )
                                drawLine(
                                    Color(0xFF7C3AED),
                                    Offset(midX, h * 0.84f),
                                    geo,
                                    strokeWidth = 2f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                                )
                            }
                        }
                        1 -> {
                            // Bouguer Gravity Negative Anomaly over Low-Density Salt Dome
                            val curve = Path().apply {
                                moveTo(0f, h * 0.16f)
                                cubicTo(w * 0.30f, h * 0.16f, w * 0.38f, h * 0.44f, w * 0.50f, h * 0.44f)
                                cubicTo(w * 0.62f, h * 0.44f, w * 0.70f, h * 0.16f, w, h * 0.16f)
                            }
                            drawPath(curve, Color(0xFFDC2626), style = Stroke(width = 5f))
                            // Subsurface host rock & rising Salt Dome
                            drawRect(Color(0xFF94A3B8).copy(alpha = 0.35f), Offset(0f, h * 0.52f), Size(w, h * 0.48f))
                            val dome = Path().apply {
                                moveTo(w * 0.34f, h)
                                cubicTo(w * 0.34f, h * 0.56f, w * 0.66f, h * 0.56f, w * 0.66f, h)
                                close()
                            }
                            drawPath(dome, Color(0xFF38BDF8).copy(alpha = 0.75f))
                            drawPath(dome, Color(0xFF0284C7), style = Stroke(width = 3f))
                        }
                        2 -> {
                            // 3-Track Well Log (Track 1: GR, Track 2: Resistivity, Track 3: Neutron-Density Crossover!)
                            val tW = w / 3f
                            drawRect(Color(0xFFFDE68A).copy(alpha = 0.38f), Offset(0f, h * 0.34f), Size(w, h * 0.32f)) // Clean gas sandstone reservoir
                            drawLine(Color.Gray, Offset(tW, 0f), Offset(tW, h), strokeWidth = 2f)
                            drawLine(Color.Gray, Offset(tW * 2f, 0f), Offset(tW * 2f, h), strokeWidth = 2f)

                            // Track 1: Gamma Ray (High in shale top/bottom, LOW in clean sand middle)
                            val gr = Path().apply {
                                moveTo(tW * 0.78f, 0f)
                                lineTo(tW * 0.80f, h * 0.32f)
                                lineTo(tW * 0.20f, h * 0.38f)
                                lineTo(tW * 0.22f, h * 0.63f)
                                lineTo(tW * 0.82f, h * 0.68f)
                                lineTo(tW * 0.76f, h)
                            }
                            drawPath(gr, Color(0xFF059669), style = Stroke(width = 4f))

                            // Track 2: Deep Resistivity (Low in shale, HIGH spike in hydrocarbon sand)
                            val res = Path().apply {
                                moveTo(tW + tW * 0.22f, 0f)
                                lineTo(tW + tW * 0.20f, h * 0.33f)
                                lineTo(tW + tW * 0.88f, h * 0.39f)
                                lineTo(tW + tW * 0.84f, h * 0.62f)
                                lineTo(tW + tW * 0.24f, h * 0.68f)
                                lineTo(tW + tW * 0.22f, h)
                            }
                            drawPath(res, Color(0xFFDC2626), style = Stroke(width = 4f))

                            // Track 3: Neutron (dashed blue) & Density (solid red) Crossover!
                            val rhob = Path().apply {
                                moveTo(tW * 2f + tW * 0.62f, 0f)
                                lineTo(tW * 2f + tW * 0.60f, h * 0.33f)
                                lineTo(tW * 2f + tW * 0.20f, h * 0.42f)
                                lineTo(tW * 2f + tW * 0.24f, h * 0.61f)
                                lineTo(tW * 2f + tW * 0.64f, h * 0.69f)
                                lineTo(tW * 2f + tW * 0.60f, h)
                            }
                            val nphi = Path().apply {
                                moveTo(tW * 2f + tW * 0.44f, 0f)
                                lineTo(tW * 2f + tW * 0.46f, h * 0.33f)
                                lineTo(tW * 2f + tW * 0.78f, h * 0.42f)
                                lineTo(tW * 2f + tW * 0.74f, h * 0.61f)
                                lineTo(tW * 2f + tW * 0.42f, h * 0.69f)
                                lineTo(tW * 2f + tW * 0.45f, h)
                            }
                            drawPath(rhob, Color(0xFFEF4444), style = Stroke(width = 3.8f))
                            drawPath(
                                nphi,
                                Color(0xFF0284C7),
                                style = Stroke(width = 3.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)))
                            )
                        }
                    }
                }
            }

            val (enCaption, arCaption) = when (mode) {
                0 -> "Seismic Reflection: Shot source (red) reflects off subsurface acoustic impedance boundaries to geophones (blue)." to
                    "الانعكاس السيزمي: تنتقل الموجة من المصدر (الأحمر) وتنعكس عن حدود الطبقات نحو الجيوفونات السطحية لحساب الأعماق."
                1 -> "Bouguer Gravity Anomaly: Low-density Salt Dome (2.15 g/cm³) creates a classic negative gravity trough above it." to
                    "شذوذ الجاذبية (بوجير): القبة الملحية منخفضة الكثافة تُحدث هبوطاً سالباً واضحاً في منحنى الجاذبية فوقها."
                else -> "Clean Gas Sandstone Reservoir (yellow zone): Low Gamma Ray (green) + High Resistivity (red) + Neutron-Density Crossover!" to
                    "مكمن حجر رملي غازي نظيف (النطاق الأصفر): انخفاض جاما (أخضر) + ارتفاع المقاومة (أحمر) + تقاطع الكثافة والنيوترون (مؤشر غاز)."
            }
            EnglishText(text = enCaption, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            ArabicTextBlock(text = arCaption, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
