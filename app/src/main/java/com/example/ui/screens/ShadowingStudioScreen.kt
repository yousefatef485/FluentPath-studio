package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.DeepShadowingManager
import com.example.data.DictionaryEntry
import com.example.data.SpeechAccent
import com.example.data.room.ShadowingTrackEntity
import com.example.translation.TranslationLang
import com.example.ui.components.AiErrorState
import com.example.ui.components.ArabicTextBlock
import com.example.ui.theme.LocalFluentTypographyConfig
import kotlinx.coroutines.launch

private data class ShadowingWordBubbleState(
    val word: String,
    val arabicMeaning: String,
    val phonetic: String = "",
    val loading: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ShadowingStudioScreen(
    tracks: List<ShadowingTrackEntity>,
    defaultAccent: SpeechAccent,
    isExpanding: Boolean,
    onExpandDatabase: () -> Unit,
    onUpdateMastery: (trackId: String, score: Int) -> Unit,
    onLookupWordOffline: suspend (String) -> DictionaryEntry?,
    onTranslateWordOnline: suspend (String, TranslationLang, TranslationLang) -> Result<String>,
    onSaveWordToSrs: (word: String, arabicMeaning: String, example: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val englishFamily = LocalFluentTypographyConfig.current.englishFontFamily
    val shadowingManager = remember(context) { DeepShadowingManager(context) }
    DisposableEffect(shadowingManager) {
        onDispose { shadowingManager.destroy() }
    }

    val isSpeaking by shadowingManager.isSpeaking.collectAsStateWithLifecycle()
    val activeWordIndex by shadowingManager.activeWordIndex.collectAsStateWithLifecycle()
    val isLooping by shadowingManager.isLooping.collectAsStateWithLifecycle()
    val isListening by shadowingManager.isListening.collectAsStateWithLifecycle()
    val partialText by shadowingManager.partialText.collectAsStateWithLifecycle()
    val speechError by shadowingManager.speechError.collectAsStateWithLifecycle()
    val evaluation by shadowingManager.evaluation.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf("All") }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedSpeed by remember { mutableFloatStateOf(1.0f) }
    var activeAccent by remember(defaultAccent) { mutableStateOf(defaultAccent) }
    var showTranslation by remember { mutableStateOf(true) }
    var showTrackListSheet by remember { mutableStateOf(false) }
    var wordBubble by remember { mutableStateOf<ShadowingWordBubbleState?>(null) }

    val filteredTracks = remember(tracks, selectedCategory) {
        if (selectedCategory == "All") tracks
        else tracks.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    LaunchedEffect(filteredTracks.size, selectedCategory) {
        if (currentIndex >= filteredTracks.size) {
            currentIndex = 0
        }
    }

    val currentTrack = filteredTracks.getOrNull(currentIndex)
    val tokens = remember(currentTrack?.englishText) {
        DeepShadowingManager.tokenizeSentence(currentTrack?.englishText.orEmpty())
    }

    LaunchedEffect(currentTrack?.id) {
        shadowingManager.stopSpeaking()
        shadowingManager.stopListening()
        shadowingManager.clearEvaluation()
        wordBubble = null
    }

    fun startRecordingForCurrentTrack() {
        val track = currentTrack ?: return
        shadowingManager.startListening(
            targetSentence = track.englishText,
            accent = activeAccent,
            onEvaluated = { eval ->
                onUpdateMastery(track.id, eval.accuracyPercent)
            }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecordingForCurrentTrack()
        }
    }

    fun requestMicAndShadow() {
        if (isListening) {
            shadowingManager.stopListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startRecordingForCurrentTrack()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun onTapEnglishWord(rawCleanWord: String) {
        val clean = rawCleanWord.trim()
        if (clean.isBlank()) return
        shadowingManager.speakSingleWord(clean, activeAccent)
        wordBubble = ShadowingWordBubbleState(
            word = clean,
            arabicMeaning = "جاري جلب الترجمة...",
            loading = true
        )
        scope.launch {
            val offline = onLookupWordOffline(clean)
            if (offline != null) {
                wordBubble = ShadowingWordBubbleState(
                    word = offline.word,
                    arabicMeaning = offline.arabicMeaning,
                    phonetic = offline.phonetic,
                    loading = false
                )
            } else {
                val res = onTranslateWordOnline(clean, TranslationLang.ENGLISH, TranslationLang.ARABIC)
                val meaning = res.getOrNull()?.takeIf { it.isNotBlank() }
                    ?: "اضغط للاستماع أو حفظ الكلمة للمراجعة"
                wordBubble = ShadowingWordBubbleState(
                    word = clean,
                    arabicMeaning = meaning,
                    loading = false
                )
            }
        }
    }

    val categories = remember {
        listOf(
            "All" to "الكل",
            "Mystery" to "🔍 غموض",
            "Daily" to "💬 يومي",
            "Geology" to "🪨 جيولوجيا",
            "Academic" to "🎓 أكاديمي"
        )
    }

    val masteredCount = remember(tracks) { tracks.count { it.masteryScore >= 80 } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    shadowingManager.stopSpeaking()
                    shadowingManager.stopListening()
                    onBack()
                },
                modifier = Modifier.testTag("shadowing_back_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "🎙️ استوديو التظليل الصوتي",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Shadowing Studio · ${tracks.size} مقطع (${masteredCount} متقن)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { showTrackListSheet = true },
                modifier = Modifier.testTag("shadowing_track_list_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.List, contentDescription = "قائمة المقاطع")
            }
        }

        // Category Filter Row + Expand Online Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEach { (catKey, label) ->
                FilterChip(
                    selected = selectedCategory == catKey,
                    onClick = {
                        selectedCategory = catKey
                        currentIndex = 0
                    },
                    label = { Text(label) },
                    modifier = Modifier.testTag("shadowing_cat_${catKey.lowercase()}")
                )
            }
        }

        // Online Database Expander Bar (Wikipedia + Gutendex -> Room + Permanent Vault)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🌐 قاعدة بيانات متجددة تلقائياً",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "اجلب مقاطع جديدة من Wikipedia و Gutendex تُحفظ في Room وخزينة الهاتف الدائمة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                }
                FilledTonalButton(
                    onClick = onExpandDatabase,
                    enabled = !isExpanding,
                    modifier = Modifier.testTag("shadowing_expand_online_btn")
                ) {
                    if (isExpanding) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isExpanding) "جاري الجلب..." else "توسيع الآن")
                }
            }
        }

        if (currentTrack == null) {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "لا توجد مقاطع في هذا التصنيف حالياً",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "اضغط «توسيع الآن» لجلب مقاطع جديدة من الإنترنت أو اختر تصنيفاً آخر.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // Track Navigator + Metadata Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Track Navigation Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = currentTrack.level,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = currentTrack.category,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "${currentIndex + 1} / ${filteredTracks.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = {
                                    currentIndex = if (currentIndex > 0) currentIndex - 1 else filteredTracks.lastIndex
                                },
                                modifier = Modifier.testTag("shadowing_prev_track_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "المقطع السابق")
                            }
                            IconButton(
                                onClick = {
                                    currentIndex = if (currentIndex < filteredTracks.lastIndex) currentIndex + 1 else 0
                                },
                                modifier = Modifier.testTag("shadowing_next_track_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "المقطع التالي")
                            }
                        }
                    }

                    Text(
                        text = currentTrack.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Mastery Progress Bar
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "نسبة إتقان الجملة",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${currentTrack.masteryScore}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (currentTrack.masteryScore >= 80) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { currentTrack.masteryScore / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }

                    // Live Word-Highlighted English Sentence (Tap any word for instant meaning & audio!)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            1.dp,
                            if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("shadowing_english_sentence"),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    tokens.forEachIndexed { idx, token ->
                                        val isActiveWord = isSpeaking && activeWordIndex == idx
                                        val isPickedWord = wordBubble?.word?.equals(token.cleanWord, ignoreCase = true) == true
                                        val bgColor by animateColorAsState(
                                            targetValue = when {
                                                isActiveWord -> MaterialTheme.colorScheme.primary
                                                isPickedWord -> MaterialTheme.colorScheme.tertiaryContainer
                                                else -> Color.Transparent
                                            },
                                            label = "word_highlight_bg"
                                        )
                                        val txtColor by animateColorAsState(
                                            targetValue = when {
                                                isActiveWord -> MaterialTheme.colorScheme.onPrimary
                                                isPickedWord -> MaterialTheme.colorScheme.onTertiaryContainer
                                                else -> MaterialTheme.colorScheme.onSurface
                                            },
                                            label = "word_highlight_fg"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(bgColor)
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) {
                                                    if (token.cleanWord.isNotBlank()) {
                                                        onTapEnglishWord(token.cleanWord)
                                                    }
                                                }
                                                .padding(horizontal = 5.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = token.displayText,
                                                fontFamily = englishFamily,
                                                fontSize = 22.sp,
                                                lineHeight = 32.sp,
                                                fontWeight = if (isActiveWord) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                color = txtColor
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "💡 المس أي كلمة إنجليزية بالأعلى لمعرفة معناها العربي وسماع نطقها الفردي",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Instant Word Meaning & Individual Pronunciation Bubble
                    AnimatedVisibility(visible = wordBubble != null) {
                        wordBubble?.let { bubble ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("shadowing_word_bubble")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = bubble.word,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            if (bubble.phonetic.isNotBlank()) {
                                                Text(
                                                    text = bubble.phonetic,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                                )
                                            }
                                        }
                                        IconButton(onClick = { wordBubble = null }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "إغلاق الفقاعة")
                                        }
                                    }
                                    ArabicTextBlock(
                                        text = bubble.arabicMeaning,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilledTonalButton(
                                            onClick = { shadowingManager.speakSingleWord(bubble.word, activeAccent) },
                                            modifier = Modifier.testTag("shadowing_bubble_speak_btn")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("نطق الكلمة")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onSaveWordToSrs(
                                                    bubble.word,
                                                    bubble.arabicMeaning,
                                                    currentTrack.englishText
                                                )
                                            },
                                            modifier = Modifier.testTag("shadowing_bubble_srs_btn")
                                        ) {
                                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("حفظ في SRS")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Full Arabic Translation with Show / Hide Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "الترجمة العربية الكاملة",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        FilledTonalButton(
                            onClick = { showTranslation = !showTranslation },
                            modifier = Modifier.testTag("shadowing_toggle_translation_btn")
                        ) {
                            Icon(
                                imageVector = if (showTranslation) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (showTranslation) "إخفاء الترجمة" else "إظهار الترجمة")
                        }
                    }

                    AnimatedVisibility(visible = showTranslation) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ArabicTextBlock(
                                text = currentTrack.arabicTranslation,
                                modifier = Modifier.padding(14.dp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Connected-Speech & Pronunciation Tip
                    if (currentTrack.pronunciationTip.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "نصيحة النطق والربط الصوتي",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    ArabicTextBlock(
                                        text = currentTrack.pronunciationTip,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // TTS Playback Controls: Play/Stop + Speed (0.75x / 1.0x / 1.15x) + Loop + Accent
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (isSpeaking) {
                                    shadowingManager.stopSpeaking()
                                } else {
                                    shadowingManager.speakSentence(
                                        sentence = currentTrack.englishText,
                                        speed = selectedSpeed,
                                        accent = activeAccent
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("shadowing_play_btn")
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isSpeaking) "إيقاف الاستماع" else "استمع مع التظليل الحي")
                        }

                        FilterChip(
                            selected = isLooping,
                            onClick = { shadowingManager.setLooping(!isLooping) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            label = { Text("Loop") },
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("shadowing_loop_btn")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.75f to "0.75x", 1.0f to "1.0x", 1.15f to "1.15x").forEach { (rate, label) ->
                                FilterChip(
                                    selected = kotlin.math.abs(selectedSpeed - rate) < 0.03f,
                                    onClick = {
                                        selectedSpeed = rate
                                        if (isSpeaking) {
                                            shadowingManager.speakSentence(
                                                sentence = currentTrack.englishText,
                                                speed = rate,
                                                accent = activeAccent
                                            )
                                        }
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("shadowing_speed_$label")
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SpeechAccent.entries.forEach { acc ->
                                FilterChip(
                                    selected = activeAccent == acc,
                                    onClick = { activeAccent = acc },
                                    label = { Text(if (acc == SpeechAccent.US) "🇺🇸 US" else "🇬🇧 UK") }
                                )
                            }
                        }
                    }
                }
            }

            // Shadowing Recording & Green/Orange Word Comparison Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.5.dp,
                    if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
                    val pulseScale by infiniteTransition.animateFloat(
                        initialValue = 1.0f,
                        targetValue = if (isListening) 1.06f else 1.0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(550),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "mic_pulse_scale"
                    )

                    Button(
                        onClick = { requestMicAndShadow() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .scale(pulseScale)
                            .testTag("shadowing_record_btn")
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isListening) "إيقاف التسجيل والتحليل..." else "🎙️ سجّل وقلّد الصوت (Shadow)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isListening && partialText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "🎧 أسمعك تقول: \"$partialText\"",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (!speechError.isNullOrBlank()) {
                        AiErrorState(
                            message = speechError!!,
                            onRetry = { requestMicAndShadow() }
                        )
                    }

                    evaluation?.let { eval ->
                        val passColor = if (eval.accuracyPercent >= 80) Color(0xFF16A34A) else Color(0xFFEA580C)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = passColor.copy(alpha = 0.10f),
                            border = BorderStroke(1.2.dp, passColor.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shadowing_evaluation_card")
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
                                        text = if (eval.accuracyPercent >= 85) "🌟 نطق رائع جداً!" else if (eval.accuracyPercent >= 65) "👍 تقدم ممتاز، أعد المحاولة للكمال" else "💪 استمع مجدداً وقلّد الكلمات البرتقالية",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = passColor
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = passColor
                                    ) {
                                        Text(
                                            text = "${eval.accuracyPercent}%",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                // Word-by-word Green (Matched) vs Orange (Mismatched) feedback
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        eval.wordResults.forEach { wr ->
                                            val wordBg = if (wr.matched) Color(0xFF16A34A).copy(alpha = 0.18f) else Color(0xFFEA580C).copy(alpha = 0.20f)
                                            val wordFg = if (wr.matched) Color(0xFF15803D) else Color(0xFFC2410C)
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = wordBg,
                                                modifier = Modifier.clickable {
                                                    if (wr.cleanWord.isNotBlank()) {
                                                        onTapEnglishWord(wr.cleanWord)
                                                    }
                                                }
                                            ) {
                                                Text(
                                                    text = wr.displayWord,
                                                    fontWeight = FontWeight.Bold,
                                                    color = wordFg,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "الأخضر = متطابقة (${eval.matchedCount}/${eval.totalCount}) · البرتقالي = تحتاج تكرار (المس أي كلمة لسماع نطقها)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "ما تم التقاطه: \"${eval.spokenText}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    // Track Browser Bottom Sheet
    if (showTrackListSheet) {
        ModalBottomSheet(onDismissRequest = { showTrackListSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "📚 مقاطع التظليل الصوتي (${filteredTracks.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(filteredTracks, key = { _, t -> t.id }) { idx, track ->
                        val isSelected = idx == currentIndex
                        Surface(
                            onClick = {
                                currentIndex = idx
                                showTrackListSheet = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${idx + 1}. ${track.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.englishText,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${track.level} · ${track.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${track.masteryScore}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (track.masteryScore >= 80) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
