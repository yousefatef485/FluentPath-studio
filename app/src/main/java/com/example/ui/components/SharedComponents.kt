package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CefrLevel
import com.example.data.DictionaryEntry
import com.example.data.SpeechAccent
import com.example.data.VoicePersona
import com.example.ui.theme.LocalFluentTypographyConfig
import com.example.ui.theme.PhoneticTextStyle

@Composable
fun CefrBadge(
    level: CefrLevel,
    modifier: Modifier = Modifier
) {
    val containerColor = when (level) {
        CefrLevel.A1, CefrLevel.A2 -> MaterialTheme.colorScheme.primaryContainer
        CefrLevel.B1, CefrLevel.B2 -> MaterialTheme.colorScheme.secondaryContainer
        CefrLevel.C1, CefrLevel.C2 -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val contentColor = when (level) {
        CefrLevel.A1, CefrLevel.A2 -> MaterialTheme.colorScheme.onPrimaryContainer
        CefrLevel.B1, CefrLevel.B2 -> MaterialTheme.colorScheme.onSecondaryContainer
        CefrLevel.C1, CefrLevel.C2 -> MaterialTheme.colorScheme.onTertiaryContainer
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Text(
            text = level.code,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Strictly enforces LTR layout direction and the user's selected English font family
 * so English sentences, vocabulary, formulas, and IPA never flip in Arabic RTL mode.
 */
@Composable
fun EnglishLtrBlock(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = modifier) {
            content()
        }
    }
}

@Composable
fun EnglishText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontWeight: FontWeight? = null,
    isReaderText: Boolean = false
) {
    val typo = LocalFluentTypographyConfig.current
    val resolvedSize = if (isReaderText) typo.readerFontSizeSp.sp else style.fontSize
    val resolvedLineHeight = if (isReaderText) (typo.readerFontSizeSp * typo.lineHeightMultiplier).sp else style.lineHeight
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = text,
            style = style.copy(
                fontFamily = typo.englishFontFamily,
                fontSize = resolvedSize,
                lineHeight = resolvedLineHeight,
                fontWeight = fontWeight ?: style.fontWeight,
                color = color
            ),
            textAlign = TextAlign.Start,
            modifier = modifier
        )
    }
}

@Composable
fun ArabicTextBlock(
    text: String,
    modifier: Modifier = Modifier,
    isTitle: Boolean = false,
    color: Color = MaterialTheme.colorScheme.onSurface,
    respectChallengeMode: Boolean = false,
    isReaderText: Boolean = false
) {
    val typo = LocalFluentTypographyConfig.current
    var revealed by remember(text, typo.challengeMode) { mutableStateOf(!respectChallengeMode || !typo.challengeMode) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (!revealed) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = modifier
                    .fillMaxWidth()
                    .clickable { revealed = true }
                    .testTag("challenge_reveal_arabic")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.show_arabic_toggle),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = typo.arabicFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            val baseSize = when {
                isReaderText -> typo.readerFontSizeSp.toFloat()
                isTitle -> 17f * typo.fontScale
                else -> 15f * typo.fontScale
            }
            Text(
                text = text,
                style = TextStyle(
                    fontFamily = typo.arabicFontFamily,
                    fontWeight = if (isTitle) FontWeight.Bold else FontWeight.Normal,
                    fontSize = baseSize.sp,
                    lineHeight = (baseSize * typo.lineHeightMultiplier).sp,
                    color = color
                ),
                textAlign = TextAlign.Start,
                modifier = modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun AudioSpeakButton(
    speaking: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentLabel: String? = null
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (speaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
            contentColor = if (speaking) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Icon(
            imageVector = if (speaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = accentLabel ?: stringResource(R.string.cd_listen_audio)
        )
    }
}

@Composable
fun AccentToggleChip(
    accent: SpeechAccent,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onToggle,
        modifier = modifier.testTag("accent_toggle_chip"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Text(
                text = accent.code,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun LanguagePillButton(
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onToggleLanguage,
        modifier = modifier.testTag("language_pill_button"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Rounded.Translate,
                contentDescription = stringResource(R.string.cd_language_switch),
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = stringResource(R.string.language_pill_toggle),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun FahhemniChipButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.testTag("fahhemni_chip_button"),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Lightbulb,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = "💡 ${stringResource(R.string.fahhemni_button)}")
    }
}

@Composable
fun OfflineArabicBanner(
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    if (isOnline) return
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("offline_status_banner"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.offline_banner_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = stringResource(R.string.offline_banner_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
fun VoicePersonaBar(
    selectedPersona: VoicePersona,
    onSelectPersona: (VoicePersona) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = LocalFluentTypographyConfig.current.isArabicUi
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        VoicePersona.entries.forEach { persona ->
            FilterChip(
                selected = persona == selectedPersona,
                onClick = { onSelectPersona(persona) },
                label = { Text(if (isAr) persona.labelAr else persona.labelEn, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }
}

@Composable
fun PersonalNotesCard(
    noteKey: String,
    initialNote: String,
    onSaveNote: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember(noteKey, initialNote) { mutableStateOf(initialNote) }
    var justSaved by remember(noteKey) { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("personal_notes_card_$noteKey"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.my_study_notes),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            OutlinedTextField(
                value = draft,
                onValueChange = {
                    draft = it
                    justSaved = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("personal_notes_input"),
                placeholder = { Text(stringResource(R.string.my_study_notes_placeholder)) },
                minLines = 2,
                maxLines = 5
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (justSaved) "✅ ${stringResource(R.string.notes_saved_status)}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                FilledTonalButton(
                    onClick = {
                        onSaveNote(noteKey, draft)
                        justSaved = true
                    },
                    modifier = Modifier.testTag("save_personal_note_button")
                ) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictionaryEntrySheet(
    entry: DictionaryEntry,
    bookmarked: Boolean,
    accent: SpeechAccent,
    onDismiss: () -> Unit,
    onSpeak: (String) -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenFahhemni: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val showIpa = LocalFluentTypographyConfig.current.showIpa

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EnglishLtrBlock(modifier = Modifier.weight(1f)) {
                    Column {
                        EnglishText(
                            text = entry.word,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (showIpa && entry.phonetic.isNotBlank()) {
                            Text(
                                text = entry.phonetic,
                                style = PhoneticTextStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                AudioSpeakButton(
                    speaking = false,
                    onClick = { onSpeak(entry.word) },
                    modifier = Modifier.testTag("sheet_speak_word_button")
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    ArabicTextBlock(
                        text = entry.arabicMeaning,
                        isTitle = true,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            if (entry.example.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EnglishLtrBlock(modifier = Modifier.weight(1f)) {
                            Column {
                                Text(
                                    text = "EXAMPLE (${accent.code})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                EnglishText(
                                    text = entry.example,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        AudioSpeakButton(
                            speaking = false,
                            onClick = { onSpeak(entry.example) },
                            modifier = Modifier.testTag("sheet_speak_example_button")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (bookmarked) {
                    OutlinedButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sheet_toggle_bookmark_button")
                    ) {
                        Icon(Icons.Rounded.Bookmark, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.saved))
                    }
                } else {
                    Button(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sheet_toggle_bookmark_button")
                    ) {
                        Icon(Icons.Outlined.BookmarkBorder, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.save))
                    }
                }
                if (onOpenFahhemni != null) {
                    FahhemniChipButton(
                        onClick = {
                            onDismiss()
                            onOpenFahhemni()
                        },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }
    }
}
