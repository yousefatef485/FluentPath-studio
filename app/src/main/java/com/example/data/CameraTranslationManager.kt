package com.example.data
import com.example.data.VaultDatabaseManager

import android.content.Context
import android.net.Uri
import com.example.translation.MlKitOfflineEngine
import com.example.translation.TranslationLang
import com.example.translation.awaitResult
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

sealed interface CameraAiStreamEvent {
    data object Started : CameraAiStreamEvent
    data class ExtractedText(val rawText: String) : CameraAiStreamEvent
    data class Chunk(val text: String) : CameraAiStreamEvent
    data object Completed : CameraAiStreamEvent
    data class Error(val message: String) : CameraAiStreamEvent
}

/**
 * 100% On-device ML Kit OCR (TextRecognition) + offline ML Kit translation
 * to extract text from a selected photo URI and emit Arabic translation cleanly without Firebase.
 */
class CameraTranslationManager {

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
    private val offlineTranslator = MlKitOfflineEngine()

    fun extractAndTranslate(imageUri: Uri, context: Context): Flow<CameraAiStreamEvent> = flow {
        emit(CameraAiStreamEvent.Started)
        try {
            val image = InputImage.fromFilePath(context, imageUri)
            val visionText = textRecognizer.process(image).awaitResult()
            val extracted = visionText.text.trim()

            if (extracted.isBlank()) {
                emit(CameraAiStreamEvent.Error("لم يتم العثور على نص واضح في الصورة."))
                return@flow
            }
            emit(CameraAiStreamEvent.ExtractedText(extracted))

            val translated = offlineTranslator.translateText(
                text = extracted,
                sourceLang = TranslationLang.ENGLISH,
                targetLang = TranslationLang.ARABIC
            ).getOrElse {
                "تم استخراج النص الإنجليزي بنجاح. قم بتحميل حزمة الترجمة الأوفلاين من الإعدادات للترجمة الفورية بدون إنترنت."
            }

            emit(CameraAiStreamEvent.Chunk(translated))
            emit(CameraAiStreamEvent.Completed)
        } catch (e: Exception) {
            emit(
                CameraAiStreamEvent.Error(
                    e.localizedMessage ?: "تعذّر معالجة الصورة محلياً."
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    fun close() {
        runCatching { textRecognizer.close() }
        runCatching { offlineTranslator.close() }
    }

    fun translateFrom10MVault(text: String): String? = VaultDatabaseManager.translateOffline(text)
}
