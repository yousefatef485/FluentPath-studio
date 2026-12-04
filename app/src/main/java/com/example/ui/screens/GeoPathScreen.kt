package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BookRepository
import com.example.data.GeoAiAnalysisResult
import com.example.data.GeoAnalyticalKbRow
import com.example.data.GeoCurriculumData
import com.example.data.GeoMineralRow
import com.example.data.GeoRockRow
import com.example.data.GeoTermRow
import com.example.data.SpeechAccent
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.AudioSpeakButton
import com.example.ui.components.EnglishLtrBlock
import com.example.ui.components.EnglishText
import com.example.ui.components.FahhemniChipButton
import com.example.ui.components.GeophysicsSurveyVisualizerCard
import com.example.ui.components.MineralCrystalIcon
import com.example.ui.components.OfflineArabicBanner
import com.example.ui.components.StructuralGeologyDiagramCard
import com.example.ui.theme.PhoneticTextStyle
import com.example.util.ExternalLinksHelper
import kotlinx.coroutines.launch

@Composable
fun GeoPathScreen(
    minerals: List<GeoMineralRow>,
    geoTerms: List<GeoTermRow>,
    rocks: List<GeoRockRow>,
    analyticalKb: List<GeoAnalyticalKbRow>,
    geoAiResult: GeoAiAnalysisResult?,
    geoAiAddedTermsCount: Int,
    geoAiLoading: Boolean,
    geoAiError: String?,
    geoFollowUpAnswer: String?,
    isOnline: Boolean,
    onBack: () -> Unit,
    onFilterMinerals: (String, String?, Double, String?) -> Unit,
    onFilterTerms: (String, String?, Boolean) -> Unit,
    onFilterRocks: (String, String?) -> Unit,
    onSearchKb: (String) -> Unit,
    onAnalyzeGeoscience: (String, String, String, Bitmap?) -> Unit,
    onAskFollowUp: (String) -> Unit,
    onSpeak: (String, SpeechAccent?) -> Unit,
    onOpenFahhemni: (String, String) -> Unit,
    onAwardGeoXp: (Long) -> Unit
) {
    BackHandler { onBack() }
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        R.string.geopath_tab_atlas,
        R.string.geopath_tab_terms,
        R.string.geopath_tab_tracks,
        R.string.geopath_tab_software,
        R.string.geopath_tab_ai,
        R.string.geopath_tab_portals
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // GeoPath Header
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("geopath_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🪨 ${stringResource(R.string.geopath_title)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = stringResource(R.string.geopath_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }

        ScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, resId ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    text = { Text(stringResource(resId)) },
                    modifier = Modifier.testTag("geopath_tab_$idx")
                )
            }
        }

        when (activeTab) {
            0 -> GeoAtlasLabTab(
                minerals = minerals,
                rocks = rocks,
                onFilterMinerals = onFilterMinerals,
                onFilterRocks = onFilterRocks,
                onSpeak = onSpeak,
                onOpenFahhemni = onOpenFahhemni,
                onAwardGeoXp = onAwardGeoXp
            )
            1 -> GeoDictionaryTab(
                terms = geoTerms,
                onFilterTerms = onFilterTerms,
                onSpeak = onSpeak,
                onOpenFahhemni = onOpenFahhemni
            )
            2 -> GeoTracksTab(
                onSpeak = onSpeak,
                onOpenFahhemni = onOpenFahhemni,
                onAwardGeoXp = onAwardGeoXp
            )
            3 -> GeoSoftwareAcademyTab(
                onSpeak = onSpeak,
                onOpenFahhemni = onOpenFahhemni,
                onAwardGeoXp = onAwardGeoXp
            )
            4 -> GeoMultimodalAiTab(
                analyticalKb = analyticalKb,
                result = geoAiResult,
                addedTermsCount = geoAiAddedTermsCount,
                loading = geoAiLoading,
                error = geoAiError,
                followUpAnswer = geoFollowUpAnswer,
                isOnline = isOnline,
                onAnalyze = onAnalyzeGeoscience,
                onAskFollowUp = onAskFollowUp,
                onSearchKb = onSearchKb
            )
            5 -> GeoPortalsTab()
        }
    }
}

@Composable
private fun GeoAtlasLabTab(
    minerals: List<GeoMineralRow>,
    rocks: List<GeoRockRow>,
    onFilterMinerals: (String, String?, Double, String?) -> Unit,
    onFilterRocks: (String, String?) -> Unit,
    onSpeak: (String, SpeechAccent?) -> Unit,
    onOpenFahhemni: (String, String) -> Unit,
    onAwardGeoXp: (Long) -> Unit
) {
    var subMode by remember { mutableIntStateOf(0) } // 0=Minerals, 1=Rocks, 2=Diagrams, 3=Visual Quiz
    var query by remember { mutableStateOf("") }
    var maxHardness by remember { mutableDoubleStateOf(10.0) }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedRockType by remember { mutableStateOf("All") }

    // Visual Quiz state
    var quizIndex by remember { mutableIntStateOf(0) }
    var quizAnswered by remember { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                stringResource(R.string.geo_minerals_title) + " (${minerals.size})",
                stringResource(R.string.geo_rocks_title) + " (${rocks.size})",
                stringResource(R.string.geo_structures_title),
                stringResource(R.string.geo_visual_quiz_title)
            ).forEachIndexed { idx, lbl ->
                FilterChip(selected = subMode == idx, onClick = { subMode = idx }, label = { Text(lbl) })
            }
        }

        when (subMode) {
            0 -> {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onFilterMinerals(it, selectedCategory, maxHardness, null)
                    },
                    placeholder = { Text("Search Quartz, Pyrite, SiO2, كوارتز…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("All", "Silicate", "Sulfide", "Oxide", "Carbonate", "Halide", "Sulfate", "Native").forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = cat
                                onFilterMinerals(query, cat, maxHardness, null)
                            },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("Max Mohs Hardness: ${"%.1f".format(maxHardness)}", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = maxHardness.toFloat(),
                    onValueChange = {
                        maxHardness = it.toDouble()
                        onFilterMinerals(query, selectedCategory, maxHardness, null)
                    },
                    valueRange = 1f..10f,
                    steps = 8
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    items(minerals, key = { it.id }) { m ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    MineralCrystalIcon(svgIconType = m.svgIconType)
                                    EnglishLtrBlock(modifier = Modifier.weight(1f)) {
                                        Column {
                                            EnglishText(
                                                text = "${m.nameEn} (${m.formula})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Mohs ${m.mohsHardness} · ${m.crystalSystem} · ${m.luster} · ${m.category}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    AudioSpeakButton(speaking = false, onClick = { onSpeak(m.nameEn, null) })
                                }
                                ArabicTextBlock(text = "${m.nameAr} — ${m.diagnosticAr}")
                                EnglishText(text = "Streak: ${m.streak} | Cleavage: ${m.cleavage}", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FahhemniChipButton(onClick = { onOpenFahhemni(m.nameEn, "${m.formula} - ${m.diagnosticEn}") })
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Igneous", "Sedimentary", "Metamorphic").forEach { rt ->
                        FilterChip(
                            selected = selectedRockType == rt,
                            onClick = {
                                selectedRockType = rt
                                onFilterRocks("", rt)
                            },
                            label = { Text(rt) }
                        )
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    items(rocks, key = { it.id }) { rock ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EnglishLtrBlock(modifier = Modifier.weight(1f)) {
                                        Column {
                                            EnglishText(text = rock.nameEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text("${rock.rockType} · ${rock.texture}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    AudioSpeakButton(speaking = false, onClick = { onSpeak(rock.nameEn, null) })
                                }
                                ArabicTextBlock(text = "${rock.nameAr} — ${rock.environmentAr}")
                                EnglishText(text = "Minerals: ${rock.mineralComposition}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            2 -> {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(stringResource(R.string.geo_structures_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    StructuralGeologyDiagramCard()
                    Text(stringResource(R.string.geo_geophysics_viz_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    GeophysicsSurveyVisualizerCard()
                }
            }
            3 -> {
                val pool = remember(minerals) { minerals.shuffled().take(10) }
                val currentMineral = pool.getOrNull(quizIndex % pool.size.coerceAtLeast(1))
                if (currentMineral != null) {
                    val distractors = remember(currentMineral.id) {
                        (minerals.filter { it.id != currentMineral.id }.shuffled().take(2) + currentMineral).shuffled()
                    }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MineralCrystalIcon(svgIconType = currentMineral.svgIconType, modifier = Modifier.size(64.dp))
                                Column {
                                    Text("Identify This Mineral (+15 Geo-XP)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    EnglishText("Formula: ${currentMineral.formula} · Mohs ${currentMineral.mohsHardness}", style = MaterialTheme.typography.bodyMedium)
                                    EnglishText("Luster: ${currentMineral.luster} · Streak: ${currentMineral.streak}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            ArabicTextBlock(text = currentMineral.diagnosticAr)
                            distractors.forEachIndexed { idx, opt ->
                                val isCorrect = opt.id == currentMineral.id
                                OutlinedButton(
                                    onClick = {
                                        if (quizAnswered == null) {
                                            quizAnswered = idx
                                            if (isCorrect) onAwardGeoXp(15L)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    val prefix = when {
                                        quizAnswered == null -> ""
                                        isCorrect -> "✅ "
                                        quizAnswered == idx -> "❌ "
                                        else -> ""
                                    }
                                    Text("$prefix${opt.nameEn} (${opt.nameAr})")
                                }
                            }
                            if (quizAnswered != null) {
                                Button(
                                    onClick = {
                                        quizIndex++
                                        quizAnswered = null
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text(stringResource(R.string.next))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeoDictionaryTab(
    terms: List<GeoTermRow>,
    onFilterTerms: (String, String?, Boolean) -> Unit,
    onSpeak: (String, SpeechAccent?) -> Unit,
    onOpenFahhemni: (String, String) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var domain by remember { mutableStateOf("All") }
    var onlyAutoLearned by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                onFilterTerms(it, domain, onlyAutoLearned)
            },
            placeholder = { Text("Search Seismic, Archie, Bouguer, مسامية…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = onlyAutoLearned,
                onClick = {
                    onlyAutoLearned = !onlyAutoLearned
                    onFilterTerms(query, domain, onlyAutoLearned)
                },
                label = { Text("✨ ${stringResource(R.string.geo_auto_learned_badge)}") }
            )
            listOf(
                "All",
                "Exploration Geophysics",
                "Petrophysics & Well Logging",
                "Structural & Petroleum",
                "Mining & Economic Geology",
                "Remote Sensing & GIS"
            ).forEach { d ->
                FilterChip(
                    selected = domain == d,
                    onClick = {
                        domain = d
                        onFilterTerms(query, d, onlyAutoLearned)
                    },
                    label = { Text(d, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            items(terms, key = { it.id }) { term ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            EnglishLtrBlock(modifier = Modifier.weight(1f)) {
                                Column {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        EnglishText(term.termEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        if (term.isAutoLearned) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                                Text("✨", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                    if (term.phonetic.isNotBlank()) {
                                        Text(term.phonetic, style = PhoneticTextStyle, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text(term.domain, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                            AudioSpeakButton(speaking = false, onClick = { onSpeak(term.termEn, null) })
                        }
                        ArabicTextBlock(text = "${term.termAr} — ${term.explanationAr}")
                        EnglishText(text = term.definitionEn, style = MaterialTheme.typography.bodySmall)
                        if (term.formulaOrKey.isNotBlank()) {
                            EnglishText(text = "Formula/Key: ${term.formulaOrKey}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FahhemniChipButton(onClick = { onOpenFahhemni(term.termEn, term.definitionEn) })
                            OutlinedButton(onClick = { ExternalLinksHelper.openUrl(context, ExternalLinksHelper.segWikiSearchUrl(term.termEn)) }) {
                                Text("SEG Wiki", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(onClick = { ExternalLinksHelper.openUrl(context, ExternalLinksHelper.mindatSearchUrl(term.termEn)) }) {
                                Text("Mindat", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(onClick = { ExternalLinksHelper.openUrl(context, ExternalLinksHelper.aapgWikiSearchUrl(term.termEn)) }) {
                                Text("AAPG", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeoTracksTab(
    onSpeak: (String, SpeechAccent?) -> Unit,
    onOpenFahhemni: (String, String) -> Unit,
    onAwardGeoXp: (Long) -> Unit
) {
    var selectedTrackIdx by remember { mutableIntStateOf(0) }
    val track = GeoCurriculumData.tracks[selectedTrackIdx]
    var answeredMap by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GeoCurriculumData.tracks.forEachIndexed { idx, t ->
                FilterChip(
                    selected = selectedTrackIdx == idx,
                    onClick = { selectedTrackIdx = idx },
                    label = { Text("${t.badge} · ${t.titleAr}") }
                )
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
            items(track.lessons, key = { it.id }) { lesson ->
                val chosen = answeredMap[lesson.id]
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            EnglishLtrBlock(modifier = Modifier.weight(1f)) {
                                EnglishText(lesson.titleEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            AudioSpeakButton(speaking = false, onClick = { onSpeak(lesson.explanationEn, null) })
                        }
                        ArabicTextBlock(text = lesson.titleAr, isTitle = true, color = MaterialTheme.colorScheme.primary)
                        EnglishText(text = lesson.explanationEn, style = MaterialTheme.typography.bodyMedium)
                        ArabicTextBlock(text = lesson.explanationAr, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        lesson.keyTerms.forEach { (en, ar) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    EnglishText(en, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                    Text(ar, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        EnglishText("Quiz: ${lesson.quizQuestion}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        lesson.quizOptions.forEachIndexed { idx, opt ->
                            val prefix = when {
                                chosen == null -> ""
                                idx == lesson.answerIndex -> "✅ "
                                chosen == idx -> "❌ "
                                else -> ""
                            }
                            OutlinedButton(
                                onClick = {
                                    if (chosen == null) {
                                        answeredMap = answeredMap + (lesson.id to idx)
                                        if (idx == lesson.answerIndex) onAwardGeoXp(20L)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("$prefix$opt")
                            }
                        }
                        if (chosen != null) {
                            ArabicTextBlock(text = "💡 ${lesson.quizTipAr}", color = MaterialTheme.colorScheme.primary)
                        }
                        FahhemniChipButton(onClick = { onOpenFahhemni(lesson.titleEn, lesson.explanationEn) })
                    }
                }
            }
        }
    }
}

@Composable
private fun GeoSoftwareAcademyTab(
    onSpeak: (String, SpeechAccent?) -> Unit,
    onOpenFahhemni: (String, String) -> Unit,
    onAwardGeoXp: (Long) -> Unit
) {
    val categories = remember { listOf("All") + GeoCurriculumData.softwareGuides.map { it.categoryEn }.distinct() }
    var selectedCat by remember { mutableStateOf("All") }
    var expandedId by remember { mutableStateOf<String?>(GeoCurriculumData.softwareGuides.firstOrNull()?.id) }
    var quizAnswers by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    val filtered = remember(selectedCat) {
        if (selectedCat == "All") GeoCurriculumData.softwareGuides
        else GeoCurriculumData.softwareGuides.filter { it.categoryEn == selectedCat }
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("💻 ${stringResource(R.string.geo_software_title)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCat == cat,
                    onClick = { selectedCat = cat },
                    label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            items(filtered, key = { it.id }) { guide ->
                val isOpen = expandedId == guide.id
                val chosen = quizAnswers[guide.id]
                Card(
                    onClick = { expandedId = if (isOpen) null else guide.id },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(if (isOpen) 1.5.dp else 1.dp, if (isOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            EnglishLtrBlock(modifier = Modifier.weight(1f)) {
                                Column {
                                    EnglishText(guide.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${guide.categoryEn} · ${guide.categoryAr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            AudioSpeakButton(speaking = false, onClick = { onSpeak("${guide.name}. ${guide.overviewEn}", null) })
                        }
                        ArabicTextBlock(text = guide.overviewAr, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        if (isOpen) {
                            EnglishText(text = guide.overviewEn, style = MaterialTheme.typography.bodySmall)
                            Text("⚙️ Industry Workflow:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            guide.workflowSteps.forEach { (en, ar) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        EnglishText(en, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        ArabicTextBlock(ar, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }

                            Text("🧭 Key English Menus & Tools:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            guide.menuTerminology.forEach { (tool, ar) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    EnglishText(tool, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                                    Text(ar, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }

                            Text("🎯 Practical Scenario Quiz:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            EnglishText(guide.scenarioQuestion, style = MaterialTheme.typography.bodyMedium)
                            guide.scenarioOptions.forEachIndexed { idx, opt ->
                                val prefix = when {
                                    chosen == null -> ""
                                    idx == guide.answerIndex -> "✅ "
                                    chosen == idx -> "❌ "
                                    else -> ""
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (chosen == null) {
                                            quizAnswers = quizAnswers + (guide.id to idx)
                                            if (idx == guide.answerIndex) onAwardGeoXp(20L)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("$prefix$opt")
                                }
                            }
                            if (chosen != null) {
                                ArabicTextBlock("💡 ${guide.scenarioTipAr}", color = MaterialTheme.colorScheme.primary)
                            }
                            FahhemniChipButton(onClick = { onOpenFahhemni(guide.name, guide.overviewEn) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeoMultimodalAiTab(
    analyticalKb: List<GeoAnalyticalKbRow>,
    result: GeoAiAnalysisResult?,
    addedTermsCount: Int,
    loading: Boolean,
    error: String?,
    followUpAnswer: String?,
    isOnline: Boolean,
    onAnalyze: (String, String, String, Bitmap?) -> Unit,
    onAskFollowUp: (String) -> Unit,
    onSearchKb: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceTitle by remember { mutableStateOf("Geoscience Problem / Lab") }
    var sourceType by remember { mutableStateOf("Problem") }
    var problemInput by remember { mutableStateOf("") }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var followUpInput by remember { mutableStateOf("") }
    var kbSearch by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val parsed = BookRepository.parseUriDocument(context, uri, maxPdfRenderPages = 1)
                sourceTitle = parsed.title
                sourceType = parsed.fileType
                problemInput = parsed.chapters.joinToString("\n\n") { "${it.first}:\n${it.second}" }.take(5500)
                if (parsed.previewBitmaps.isNotEmpty()) {
                    selectedBitmap = parsed.previewBitmaps.first()
                }
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    selectedBitmap = BitmapFactory.decodeStream(stream)
                    sourceType = "Image"
                    sourceTitle = "Geological / Geophysical Image"
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OfflineArabicBanner(isOnline = isOnline)
        Text("🤖 ${stringResource(R.string.geo_ai_analyzer_title)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = { filePicker.launch(arrayOf("application/pdf", "text/*", "application/octet-stream")) },
                modifier = Modifier.weight(1f).testTag("geo_ai_pick_file_btn")
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.geo_ai_pick_file), maxLines = 1)
            }
            FilledTonalButton(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f).testTag("geo_ai_pick_image_btn")
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.geo_ai_pick_image), maxLines = 1)
            }
        }

        selectedBitmap?.let { bmp ->
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Selected geoscience image",
                    modifier = Modifier.fillMaxWidth().height(180.dp)
                )
            }
        }

        OutlinedTextField(
            value = problemInput,
            onValueChange = { problemInput = it },
            label = { Text("Paste Archie / Bouguer / Seismic problem, LAS header, or question…") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth().testTag("geo_ai_input")
        )

        Button(
            onClick = { onAnalyze(sourceTitle, sourceType, problemInput, selectedBitmap) },
            enabled = !loading && (problemInput.isNotBlank() || selectedBitmap != null) && isOnline,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("geo_ai_analyze_btn")
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.geo_ai_analyze_btn))
            }
        }

        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        if (result != null) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (addedTermsCount > 0) {
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primary) {
                            Text(
                                text = "✅ تمت إضافة $addedTermsCount مصطلح جديد تلقائياً إلى قاموس Geo-Dict!",
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    ArabicTextBlock(result.summaryAr, isTitle = true)
                    EnglishText(result.summaryEn, style = MaterialTheme.typography.bodyMedium)
                    if (result.keyFormulas.isNotBlank()) {
                        EnglishText("Formulas:\n${result.keyFormulas}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    ArabicTextBlock(result.fullAnalysis)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = followUpInput,
                            onValueChange = { followUpInput = it },
                            placeholder = { Text("Ask follow-up question about this analysis…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                onAskFollowUp(followUpInput)
                                followUpInput = ""
                            },
                            enabled = !loading && followUpInput.isNotBlank()
                        ) {
                            Text("Ask")
                        }
                    }
                    if (!followUpAnswer.isNullOrBlank()) {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                ArabicTextBlock(followUpAnswer)
                            }
                        }
                    }
                }
            }
        }

        // Offline Analytical Knowledge Base
        Spacer(modifier = Modifier.height(6.dp))
        Text("🗂️ ${stringResource(R.string.geo_kb_title)} (${analyticalKb.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = kbSearch,
            onValueChange = {
                kbSearch = it
                onSearchKb(it)
            },
            placeholder = { Text("Search saved analyses & formulas offline…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        analyticalKb.forEach { item ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${item.sourceTitle} (${item.sourceType})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    ArabicTextBlock(item.summaryAr, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (item.keyFormulas.isNotBlank()) {
                        EnglishText(item.keyFormulas, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun GeoPortalsTab() {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("🌐 ${stringResource(R.string.geo_portals_title)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(ExternalLinksHelper.geosciencePortals, key = { it.url }) { portal ->
            Card(
                onClick = { ExternalLinksHelper.openUrl(context, portal.url) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        EnglishText(portal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        ArabicTextBlock(portal.subtitleAr, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(portal.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
