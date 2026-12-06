package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.TtsController
import com.example.data.AppSettings
import com.example.data.AppSettingsStore
import com.example.data.DictionaryEntry
import com.example.data.OfflineDictionaryHelper
import com.example.data.SpeechAccent
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.EnglishLtrBlock
import com.example.ui.components.EnglishText
import com.example.ui.theme.FluentPathTheme
import com.example.ui.theme.PhoneticTextStyle

class ProcessTextLookupActivity : AppCompatActivity() {

    private lateinit var ttsController: TtsController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ttsController = TtsController(applicationContext)
        val offlineDb = OfflineDictionaryHelper(applicationContext)
        val settingsStore = AppSettingsStore(applicationContext)

        val selectedText = intent
            ?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
            ?.toString()
            ?.trim()
            .orEmpty()

        if (selectedText.isBlank()) {
            finish()
            return
        }

        setContent {
            val settings by settingsStore.settingsFlow.collectAsState(initial = AppSettings())
            var entry by remember { mutableStateOf<DictionaryEntry?>(null) }
            var loaded by remember { mutableStateOf(false) }

            LaunchedEffect(selectedText) {
                entry = offlineDb.lookupWord(selectedText)
                loaded = true
            }

            FluentPathTheme(settings = settings) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            EnglishLtrBlock(modifier = Modifier.weight(1f)) {
                                Column {
                                    Text(
                                        text = "FluentPath · 🗄️ 9M",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    EnglishText(
                                        text = entry?.word ?: selectedText.take(60),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val ipa = entry?.phonetic.orEmpty()
                                    if (ipa.isNotBlank()) {
                                        Text(ipa, style = PhoneticTextStyle, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            FilledTonalIconButton(
                                onClick = { ttsController.speak(selectedText, SpeechAccent.US) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_listen_audio)
                                )
                            }
                        }

                        if (loaded) {
                            val resolved = entry
                            if (resolved != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ArabicTextBlock(
                                            text = resolved.arabicMeaning,
                                            isTitle = true,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        if (resolved.example.isNotBlank()) {
                                            EnglishText(text = resolved.example, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            } else {
                                ArabicTextBlock(
                                    text = stringResource(R.string.floating_word_not_found),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { finish() },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(stringResource(R.string.close))
                            }
                            Button(
                                onClick = {
                                    val launchIntent = Intent(this@ProcessTextLookupActivity, MainActivity::class.java).apply {
                                        putExtra(EXTRA_FAHHEMNI_QUERY, selectedText)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                    }
                                    startActivity(launchIntent)
                                    finish()
                                },
                                modifier = Modifier.weight(1.3f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.floating_open_fahhemni), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        ttsController.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_FAHHEMNI_QUERY = "extra_fahhemni_query"
    }
}
