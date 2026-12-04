package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.translation.TranslationEngineType
import com.example.translation.TranslationLang
import com.example.ui.components.ArabicTextBlock
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.launch
import com.example.translation.awaitResult
import java.util.concurrent.Executors

data class ArTextOverlayBlock(
    val normalizedRect: RectF, // coordinates in 0f..1f relative to image width/height
    val originalText: String,
    val translatedText: String
)

@OptIn(ExperimentalGetImage::class)
@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun CameraTranslatorScreen(
    defaultEngine: TranslationEngineType,
    onTranslateBatch: suspend (List<String>, TranslationLang, TranslationLang, TranslationEngineType) -> Result<List<String>>,
    onTranslateWord: suspend (String, TranslationLang, TranslationLang, TranslationEngineType) -> Result<String>,
    onSaveWordToSrs: (word: String, arabicMeaning: String, example: String) -> Unit,
    onSpeak: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    var sourceLang by remember { mutableStateOf(TranslationLang.ENGLISH) }
    var targetLang by remember { mutableStateOf(TranslationLang.ARABIC) }
    var engineType by remember { mutableStateOf(defaultEngine) }
    var isFrozen by remember { mutableStateOf(false) }
    var galleryBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var arBlocks by remember { mutableStateOf<List<ArTextOverlayBlock>>(emptyList()) }
    var statusBanner by remember { mutableStateOf("وجّه الكاميرا نحو أي نص إنجليزي للترجمة الفورية بالواقع المعزز") }
    var lastAnalyzedMs by remember { mutableLongStateOf(0L) }
    var isTranslatingFrame by remember { mutableStateOf(false) }

    // Interactive word save modal
    var pickedWord by remember { mutableStateOf<String?>(null) }
    var pickedWordTranslation by remember { mutableStateOf("") }
    var pickedWordLoading by remember { mutableStateOf(false) }

    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recognizer.close() }
            runCatching { cameraExecutor.shutdown() }
        }
    }

    fun analyzeBitmap(bmp: Bitmap) {
        scope.launch {
            isTranslatingFrame = true
            statusBanner = "جاري تحليل النص وترجمته..."
            try {
                val vision = recognizer.process(InputImage.fromBitmap(bmp, 0)).awaitResult()
                val rawBlocks = vision.textBlocks.filter { it.text.isNotBlank() && it.boundingBox != null }
                if (rawBlocks.isEmpty()) {
                    arBlocks = emptyList()
                    statusBanner = "لم يتم العثور على نص واضح في الصورة"
                } else {
                    val texts = rawBlocks.map { it.text.replace("\n", " ").trim() }
                    val translated = onTranslateBatch(texts, sourceLang, targetLang, engineType).getOrDefault(texts)
                    val w = bmp.width.coerceAtLeast(1).toFloat()
                    val h = bmp.height.coerceAtLeast(1).toFloat()
                    arBlocks = rawBlocks.mapIndexed { idx, b ->
                        val box = b.boundingBox!!
                        ArTextOverlayBlock(
                            normalizedRect = RectF(
                                (box.left / w).coerceIn(0f, 1f),
                                (box.top / h).coerceIn(0f, 1f),
                                (box.right / w).coerceIn(0f, 1f),
                                (box.bottom / h).coerceIn(0f, 1f)
                            ),
                            originalText = texts[idx],
                            translatedText = translated.getOrElse(idx) { texts[idx] }
                        )
                    }
                    statusBanner = "✅ تم اكتشاف وترجمة ${arBlocks.size} فقرة نصية — اضغط على أي كلمة بالأسفل لحفظها"
                }
            } catch (e: Exception) {
                statusBanner = "تعذّر تحليل الصورة: ${e.localizedMessage}"
            } finally {
                isTranslatingFrame = false
            }
        }
    }

    // Play-Policy Compliant Zero-Permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                galleryBitmap = bmp
                isFrozen = true
                analyzeBitmap(bmp)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("cam_trans_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("📷 مترجم الكاميرا الفوري (AR)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${sourceLang.labelAr} → ${targetLang.labelAr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            IconButton(
                onClick = {
                    val tmp = sourceLang
                    sourceLang = targetLang
                    targetLang = tmp
                },
                modifier = Modifier.testTag("cam_trans_swap_lang_btn")
            ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = "تبديل اللغات")
            }
            IconButton(
                onClick = {
                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.testTag("cam_trans_gallery_btn")
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = "استيراد صورة من المعرض")
            }
        }

        // Engine Toggle Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(TranslationEngineType.MLKIT_OFFLINE, TranslationEngineType.GEMINI).forEach { eng ->
                FilterChip(
                    selected = engineType == eng,
                    onClick = { engineType = eng },
                    label = { Text(eng.labelAr) }
                )
            }
            FilledTonalButton(
                onClick = {
                    if (galleryBitmap != null) {
                        galleryBitmap = null
                        isFrozen = false
                        arBlocks = emptyList()
                    } else {
                        isFrozen = !isFrozen
                    }
                },
                modifier = Modifier.testTag("cam_trans_freeze_btn")
            ) {
                Icon(
                    imageVector = if (isFrozen) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (galleryBitmap != null) "العودة للكاميرا" else if (isFrozen) "استئناف البث" else "تثبيت (Freeze)")
            }
        }

        // Camera Preview / Frozen Gallery Image + AR Canvas Overlay
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black)
        ) {
            val bmp = galleryBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "الصورة المختارة للترجمة",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (hasCameraPermission) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                        }
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            val provider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                            analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                val now = System.currentTimeMillis()
                                val mediaImage = imageProxy.image
                                if (mediaImage == null || isFrozen || isTranslatingFrame || now - lastAnalyzedMs < 1800L) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }
                                lastAnalyzedMs = now
                                val rotation = imageProxy.imageInfo.rotationDegrees
                                val imgW = if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width
                                val imgH = if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height
                                val input = InputImage.fromMediaImage(mediaImage, rotation)
                                recognizer.process(input)
                                    .addOnSuccessListener { vision ->
                                        val blocks = vision.textBlocks.filter { it.text.isNotBlank() && it.boundingBox != null }.take(12)
                                        if (blocks.isNotEmpty()) {
                                            isTranslatingFrame = true
                                            val texts = blocks.map { it.text.replace("\n", " ").trim() }
                                            scope.launch {
                                                val tr = onTranslateBatch(texts, sourceLang, targetLang, engineType).getOrDefault(texts)
                                                val fw = imgW.coerceAtLeast(1).toFloat()
                                                val fh = imgH.coerceAtLeast(1).toFloat()
                                                arBlocks = blocks.mapIndexed { idx, b ->
                                                    val r = b.boundingBox!!
                                                    ArTextOverlayBlock(
                                                        normalizedRect = RectF(
                                                            (r.left / fw).coerceIn(0f, 1f),
                                                            (r.top / fh).coerceIn(0f, 1f),
                                                            (r.right / fw).coerceIn(0f, 1f),
                                                            (r.bottom / fh).coerceIn(0f, 1f)
                                                        ),
                                                        originalText = texts[idx],
                                                        translatedText = tr.getOrElse(idx) { texts[idx] }
                                                    )
                                                }
                                                statusBanner = "✅ AR مباشر: ${arBlocks.size} نص مترجم"
                                                isTranslatingFrame = false
                                            }
                                        }
                                    }
                                    .addOnCompleteListener { imageProxy.close() }
                            }
                            runCatching {
                                provider.unbindAll()
                                provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "يلزم منح إذن الكاميرا للترجمة الفورية بالواقع المعزز، أو يمكنك استيراد صورة من المعرض.",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text("منح إذن الكاميرا")
                    }
                }
            }

            // Compose Canvas AR Overlay directly over OCR bounding boxes
            Canvas(modifier = Modifier.fillMaxSize()) {
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                }
                arBlocks.forEach { block ->
                    val left = block.normalizedRect.left * size.width
                    val top = block.normalizedRect.top * size.height
                    val right = block.normalizedRect.right * size.width
                    val bottom = block.normalizedRect.bottom * size.height
                    val boxW = (right - left).coerceAtLeast(110f)
                    val boxH = (bottom - top).coerceAtLeast(44f)

                    drawRoundRect(
                        color = Color(0xD90C4A6E),
                        topLeft = Offset(left, top),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    textPaint.textSize = (boxH * 0.48f).coerceIn(22f, 44f)
                    val label = block.translatedText.take(42)
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        left + boxW / 2f,
                        top + boxH * 0.68f,
                        textPaint
                    )
                }
            }

            if (isTranslatingFrame) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                        Text("جاري الترجمة...", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Bottom Interactive Detected Words Strip (Tap any word to translate & save to SRS)
        Card(
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(statusBanner, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                val detectedWords = remember(arBlocks) {
                    arBlocks.flatMap { it.originalText.split(Regex("\\s+")) }
                        .map { it.trim(',', '.', ':', ';', '!', '?', '(', ')', '"') }
                        .filter { it.length >= 3 && it.any { c -> c.isLetter() } }
                        .distinctBy { it.lowercase() }
                        .take(14)
                }
                if (detectedWords.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        detectedWords.forEach { w ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.clickable {
                                    pickedWord = w
                                    pickedWordTranslation = ""
                                    pickedWordLoading = true
                                    scope.launch {
                                        val res = onTranslateWord(w, sourceLang, targetLang, engineType)
                                        pickedWordTranslation = res.getOrDefault("تعذّرت ترجمة الكلمة")
                                        pickedWordLoading = false
                                    }
                                }
                            ) {
                                Text(w, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    pickedWord?.let { word ->
        AlertDialog(
            onDismissRequest = { pickedWord = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(word, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onSpeak(word) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "نطق الكلمة")
                    }
                }
            },
            text = {
                if (pickedWordLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("جاري الترجمة...")
                    }
                } else {
                    ArabicTextBlock(text = pickedWordTranslation)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveWordToSrs(word, pickedWordTranslation.ifBlank { "كلمة من الكاميرا" }, arBlocks.firstOrNull()?.originalText.orEmpty())
                    pickedWord = null
                }) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حفظ في SRS")
                }
            },
            dismissButton = {
                TextButton(onClick = { pickedWord = null }) { Text("إغلاق") }
            }
        )
    }
}
