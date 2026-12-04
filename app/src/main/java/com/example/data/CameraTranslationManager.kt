package com.example.data

import android.content.Context
import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.tasks.await

sealed interface CameraAiStreamEvent {
    data object Started : CameraAiStreamEvent
    data class ExtractedText(val rawText: String) : CameraAiStreamEvent
    data class Chunk(val text: String) : CameraAiStreamEvent
    data object Completed : CameraAiStreamEvent
    data class Error(val message: String) : CameraAiStreamEvent
}

/**
 * Combines on-device ML Kit OCR (TextRecognition) with Firebase AI Logic (Gemini)
 * to extract text from a selected photo URI and stream a rich Arabic translation + hard-word breakdown.
 */
class CameraTranslationManager {

    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    fun extractAndTranslate(imageUri: Uri, context: Context): Flow<CameraAiStreamEvent> = flow {
        emit(CameraAiStreamEvent.Started)
        try {
            val image = InputImage.fromFilePath(context, imageUri)
            val visionText = textRecognizer.process(image).await()
            val extracted = visionText.text.trim()

            if (extracted.isBlank()) {
                emit(CameraAiStreamEvent.Error("لم يتم العثور على نص واضح في الصورة."))
                return@flow
            }
            emit(CameraAiStreamEvent.ExtractedText(extracted))

            val model = Firebase.ai.generativeModel("gemini-3.8-flash")
            val prompt = """
                قم بترجمة النص الإنجليزي التالي إلى العربية الفصحى الواضحة، ثم اشرح أهم 4 كلمات صعبة فيه مع نطقها التقريبي واستخدامها:

                $extracted
            """.trimIndent()

            model.generateContentStream(prompt).collect { response ->
                val chunk = response.text
                if (!chunk.isNullOrEmpty()) {
                    emit(CameraAiStreamEvent.Chunk(chunk))
                }
            }
            emit(CameraAiStreamEvent.Completed)
        } catch (e: Exception) {
            emit(
                CameraAiStreamEvent.Error(
                    e.localizedMessage ?: "تعذّر معالجة الصورة أو الاتصال بالمساعد الذكي."
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    fun close() {
        runCatching { textRecognizer.close() }
    }
}
