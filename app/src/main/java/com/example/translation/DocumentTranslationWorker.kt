package com.example.translation

import android.content.Context
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.AppSettingsStore
import java.util.UUID

class DocumentTranslationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uriString = inputData.getString(KEY_SOURCE_URI) ?: return Result.failure()
        val fileName = inputData.getString(KEY_FILE_NAME) ?: "document.txt"
        val sourceLang = TranslationLang.entries.firstOrNull { it.code == inputData.getString(KEY_SOURCE_LANG) }
            ?: TranslationLang.ENGLISH
        val targetLang = TranslationLang.entries.firstOrNull { it.code == inputData.getString(KEY_TARGET_LANG) }
            ?: TranslationLang.ARABIC
        val engineType = TranslationEngineType.fromId(inputData.getString(KEY_ENGINE_TYPE))

        val settings = AppSettingsStore(applicationContext).getSnapshot()
        val engineManager = TranslationEngineManager()
        val docEngine = DocumentTranslatorEngine(applicationContext, engineManager)

        return try {
            setProgress(workDataOf(KEY_PROGRESS to 5, KEY_STATUS to "بدء ترجمة $fileName..."))
            val res = docEngine.translateDocument(
                sourceUri = Uri.parse(uriString),
                originalFileName = fileName,
                sourceLang = sourceLang,
                targetLang = targetLang,
                engineType = engineType,
                settings = settings,
                onProgress = { pct, status ->
                    setProgressAsync(workDataOf(KEY_PROGRESS to pct, KEY_STATUS to status))
                }
            )
            val doc = res.getOrElse { err ->
                return Result.failure(workDataOf(KEY_ERROR to (err.localizedMessage ?: "فشلت ترجمة الملف")))
            }
            Result.success(
                workDataOf(
                    KEY_OUTPUT_PATH to doc.outputFilePath,
                    KEY_OUTPUT_NAME to doc.outputFileName,
                    KEY_OUTPUT_EXT to doc.extension,
                    KEY_PREVIEW_TEXT to doc.translatedPreviewText.take(2500),
                    KEY_SEGMENTS_COUNT to doc.segmentsTranslated
                )
            )
        } finally {
            engineManager.close()
        }
    }

    companion object {
        const val KEY_SOURCE_URI = "source_uri"
        const val KEY_FILE_NAME = "file_name"
        const val KEY_SOURCE_LANG = "source_lang"
        const val KEY_TARGET_LANG = "target_lang"
        const val KEY_ENGINE_TYPE = "engine_type"
        const val KEY_PROGRESS = "progress"
        const val KEY_STATUS = "status"
        const val KEY_OUTPUT_PATH = "output_path"
        const val KEY_OUTPUT_NAME = "output_name"
        const val KEY_OUTPUT_EXT = "output_ext"
        const val KEY_PREVIEW_TEXT = "preview_text"
        const val KEY_SEGMENTS_COUNT = "segments_count"
        const val KEY_ERROR = "error"

        fun enqueue(
            context: Context,
            sourceUri: Uri,
            fileName: String,
            sourceLang: TranslationLang,
            targetLang: TranslationLang,
            engineType: TranslationEngineType
        ): UUID {
            val data: Data = workDataOf(
                KEY_SOURCE_URI to sourceUri.toString(),
                KEY_FILE_NAME to fileName,
                KEY_SOURCE_LANG to sourceLang.code,
                KEY_TARGET_LANG to targetLang.code,
                KEY_ENGINE_TYPE to engineType.id
            )
            val request = OneTimeWorkRequestBuilder<DocumentTranslationWorker>()
                .setInputData(data)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueue(request)
            return request.id
        }
    }
}
