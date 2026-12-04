package com.example.creative

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class GrammarLesson(
    val titleEn: String,
    val titleAr: String,
    val formula: String,
    val explanationAr: String,
    val exampleEn: String,
    val exampleAr: String,
    val keywords: List<String>,
    val quizQuestion: String,
    val quizOptions: List<String>,
    val correctIndex: Int
)

val builtInGrammarLessons = listOf(
    GrammarLesson(
        titleEn = "Present Simple",
        titleAr = "المضارع البسيط",
        formula = "Subject + Verb(s/es) + Object",
        explanationAr = "يُستخدم للتعبير عن الحقائق العلمية، العادات المتكررة، والروتين اليومي. نضيف (s) للفعل مع (He, She, It).",
        exampleEn = "Geologists analyze rock samples every day.",
        exampleAr = "يحلل الجيولوجيون عينات الصخور كل يوم.",
        keywords = listOf("always", "usually", "often", "every day"),
        quizQuestion = "She _____ mineral deposits in the lab.",
        quizOptions = listOf("study", "studies", "studying"),
        correctIndex = 1
    ),
    GrammarLesson(
        titleEn = "Present Continuous",
        titleAr = "المضارع المستمر",
        formula = "Subject + am/is/are + Verb-ing",
        explanationAr = "يُستخدم لوصف حدث يقع الآن في لحظة الكلام أو مشروع مستمر حالياً.",
        exampleEn = "We are exploring a new gold vein right now.",
        exampleAr = "نحن نستكشف عرق ذهب جديد الآن.",
        keywords = listOf("now", "right now", "at the moment", "currently"),
        quizQuestion = "They _____ the satellite data right now.",
        quizOptions = listOf("are analyzing", "analyzes", "analyzed"),
        correctIndex = 0
    ),
    GrammarLesson(
        titleEn = "First Conditional",
        titleAr = "الحالة الشرطية الأولى (If)",
        formula = "If + Present Simple, Subject + will + Infinitive",
        explanationAr = "تُستخدم للتعبير عن نتيجة محتملة الحدوث في المستقبل إذا تحقق الشرط.",
        exampleEn = "If we drill here, we will find pure water.",
        exampleAr = "إذا حفرنا هنا، سنجد مياهاً نقية.",
        keywords = listOf("if", "unless", "will", "as soon as"),
        quizQuestion = "If the test succeeds, the team _____ the report.",
        quizOptions = listOf("published", "will publish", "publishing"),
        correctIndex = 1
    ),
    GrammarLesson(
        titleEn = "Passive Voice",
        titleAr = "المبني للمجهول",
        formula = "Object + be (is/are/was/were) + Past Participle (V3)",
        explanationAr = "يُستخدم عندما يكون الحدث أو النتيجة أهم من الشخص الذي قام بالفعل (شائع جداً في التقارير العلمية).",
        exampleEn = "The samples were examined under high pressure.",
        exampleAr = "تم فحص العينات تحت ضغط عالٍ.",
        keywords = listOf("by", "was", "were", "been"),
        quizQuestion = "Gold _____ in the Eastern Desert.",
        quizOptions = listOf("is found", "finding", "find"),
        correctIndex = 0
    ),
    GrammarLesson(
        titleEn = "Modal Verbs",
        titleAr = "الأفعال الناقصة (Can / Should / Must)",
        formula = "Subject + Modal + Base Verb (Infinitive)",
        explanationAr = "تُستخدم للتعبير عن القدرة (can)، النصيحة (should)، أو الإلزام والضرورة (must) ويأتي بعدها الفعل في المصدر دائماً.",
        exampleEn = "Engineers must follow strict safety protocols.",
        exampleAr = "يجب على المهندسين اتباع بروتوكولات سلامة صارمة.",
        keywords = listOf("can", "could", "should", "must", "might"),
        quizQuestion = "You _____ wear safety gear in the field.",
        quizOptions = listOf("must", "musts", "to must"),
        correctIndex = 0
    )
)

@Composable
fun InteractiveMindMapCanvas(
    centerTitle: String,
    branches: List<Pair<String, String>>
) {
    val palette = CustomThemeStore.currentPalette
    val context = LocalContext.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var selectedNode by remember { mutableStateOf<Pair<String, String>?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.backgroundColor())
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.6f, 2.2f)
                        offset += pan
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f + offset.x
                val cy = size.height / 2f + offset.y
                val radiusX = (size.width * 0.34f) * scale
                val radiusY = (size.height * 0.34f) * scale

                branches.forEachIndexed { idx, _ ->
                    val angle = (2.0 * Math.PI * idx / branches.size.coerceAtLeast(1)) - Math.PI / 2
                    val bx = cx + (radiusX * Math.cos(angle)).toFloat()
                    val by = cy + (radiusY * Math.sin(angle)).toFloat()

                    val path = Path().apply {
                        moveTo(cx, cy)
                        quadraticBezierTo((cx + bx) / 2f, cy, bx, by)
                    }
                    drawPath(
                        path = path,
                        color = palette.secondaryColor(),
                        style = Stroke(width = 4f * scale)
                    )
                    drawCircle(
                        color = palette.highlightColor(),
                        radius = 24f * scale,
                        center = Offset(bx, by)
                    )
                }

                drawCircle(
                    color = palette.primaryColor(),
                    radius = 38f * scale,
                    center = Offset(cx, cy)
                )
            }

            // أزرار العقد التفاعلية فوق الخريطة
            Column(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistChip(
                        onClick = { DualAccentAudioEngine.speak(context, centerTitle) },
                        label = { Text("🧠 $centerTitle", fontWeight = FontWeight.Bold) }
                    )
                    TextButton(onClick = { scale = 1f; offset = Offset.Zero }) {
                        Text("إعادة ضبط", color = palette.secondaryColor(), fontSize = 12.sp)
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(branches) { branch ->
                        FilterChip(
                            selected = selectedNode == branch,
                            onClick = {
                                selectedNode = branch
                                DualAccentAudioEngine.speak(context, branch.second)
                            },
                            label = { Text(branch.first, fontSize = 12.sp) }
                        )
                    }
                }
            }
        }

        selectedNode?.let { (label, detail) ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                colors = CardDefaults.cardColors(containerColor = palette.surfaceColor())
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, fontWeight = FontWeight.Bold, color = palette.highlightColor())
                        Text(detail, color = palette.textColor(), fontSize = 14.sp)
                    }
                    TextButton(onClick = { DualAccentAudioEngine.speak(context, detail, "en-US") }) {
                        Text("🇺🇸")
                    }
                    TextButton(onClick = { DualAccentAudioEngine.speak(context, detail, "en-GB") }) {
                        Text("🇬🇧")
                    }
                }
            }
        }
    }
}

@Composable
fun GrammarAndMindMapSection() {
    val palette = CustomThemeStore.currentPalette
    val context = LocalContext.current
    var selectedLesson by remember { mutableStateOf(builtInGrammarLessons.first()) }
    var selectedAnswer by remember(selectedLesson) { mutableIntStateOf(-1) }
    var customWordForMap by remember { mutableStateOf("Exploration") }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(
            "📚 أكاديمية القواعد والخرائط الذهنية التفاعلية",
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = palette.primaryColor()
        )
        Spacer(Modifier.height(8.dp))
        AccentSelectorBar()

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(builtInGrammarLessons) { lesson ->
                FilterChip(
                    selected = selectedLesson == lesson,
                    onClick = { selectedLesson = lesson },
                    label = { Text("${lesson.titleAr} (${lesson.titleEn})") }
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = palette.surfaceColor())
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "${selectedLesson.titleAr} — ${selectedLesson.titleEn}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = palette.highlightColor()
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = palette.backgroundColor(),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "الصيغة: ${selectedLesson.formula}",
                        modifier = Modifier.padding(10.dp),
                        color = palette.secondaryColor(),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(selectedLesson.explanationAr, color = palette.textColor(), fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                Text("مثال تطبيقي:", fontWeight = FontWeight.Bold, color = palette.primaryColor())
                Text(selectedLesson.exampleEn, color = palette.textColor(), fontWeight = FontWeight.Medium)
                Text(selectedLesson.exampleAr, color = palette.textColor().copy(alpha = 0.75f), fontSize = 13.sp)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { DualAccentAudioEngine.speak(context, selectedLesson.exampleEn, "en-US") }) {
                        Text("🔊 استمع US")
                    }
                    TextButton(onClick = { DualAccentAudioEngine.speak(context, selectedLesson.exampleEn, "en-GB") }) {
                        Text("🔊 استمع UK")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("اختبار سريع للقاعدة:", fontWeight = FontWeight.Bold, color = palette.highlightColor())
                Text(selectedLesson.quizQuestion, color = palette.textColor(), modifier = Modifier.padding(vertical = 4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    selectedLesson.quizOptions.forEachIndexed { idx, opt ->
                        val isCorrect = idx == selectedLesson.correctIndex
                        OutlinedButton(onClick = { selectedAnswer = idx }) {
                            Text(
                                opt + if (selectedAnswer == idx) (if (isCorrect) " ✅" else " ❌") else ""
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "🗺️ الخريطة الذهنية التفاعلية للقاعدة والمفردات",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = palette.secondaryColor()
        )
        Spacer(Modifier.height(6.dp))
        InteractiveMindMapCanvas(
            centerTitle = selectedLesson.titleEn,
            branches = listOf(
                "الصيغة" to selectedLesson.formula,
                "الكلمات الدالة" to selectedLesson.keywords.joinToString(", "),
                "مثال حي" to selectedLesson.exampleEn,
                "الترجمة" to selectedLesson.exampleAr
            )
        )

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = customWordForMap,
            onValueChange = { customWordForMap = it },
            label = { Text("اكتب أي كلمة إنجليزية لتوليد خريطتها الذهنية") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(6.dp))
        InteractiveMindMapCanvas(
            centerTitle = customWordForMap.ifBlank { "Word" },
            branches = listOf(
                "النطق US" to "American pronunciation: $customWordForMap",
                "النطق UK" to "British pronunciation: $customWordForMap",
                "سياق علمي" to "Researchers study $customWordForMap in detail.",
                "عائلة الكلمة" to "${customWordForMap.trim()} / ${customWordForMap.trim()}s"
            )
        )
    }
}
