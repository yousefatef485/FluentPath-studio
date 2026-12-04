package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Interactive word-by-word English text component that allows tapping any word
 * for instant offline/Room lookup and pronunciation without distracting ripple flashes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveReadableText(
    text: String,
    modifier: Modifier = Modifier,
    onWordClicked: (String) -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        FlowRow(
            modifier = modifier,
            horizontalArrangement = Arrangement.Start
        ) {
            text.split(" ").forEach { word ->
                val cleanWord = word.trim().replace(Regex("[^a-zA-Z']"), "")
                if (cleanWord.isNotEmpty()) {
                    Text(
                        text = "$word ",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onWordClicked(cleanWord) }
                            .padding(vertical = 2.dp)
                    )
                } else {
                    Text(text = "$word ", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

/**
 * Animated Daily Stats Bar displaying Streak, XP, and Mastered Words.
 */
@Composable
fun DailyStatsBar(
    streak: Int,
    xp: Int,
    wordsMastered: Int,
    modifier: Modifier = Modifier
) {
    val animatedXp by animateFloatAsState(targetValue = xp.toFloat(), label = "daily_stats_xp")

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_stats_bar"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DailyStatItem(
                icon = Icons.Default.LocalFireDepartment,
                value = "$streak",
                tint = Color(0xFFFF5722),
                contentDescription = "Streak days"
            )
            DailyStatItem(
                icon = Icons.Default.Star,
                value = "${animatedXp.toInt()} XP",
                tint = Color(0xFFFFB300),
                contentDescription = "Experience points"
            )
            DailyStatItem(
                icon = Icons.Default.Translate,
                value = "$wordsMastered",
                tint = MaterialTheme.colorScheme.primary,
                contentDescription = "Words mastered"
            )
        }
    }
}

@Composable
private fun DailyStatItem(
    icon: ImageVector,
    value: String,
    tint: Color,
    contentDescription: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

/**
 * Reusable Material 3 AI error state with Retry action.
 */
@Composable
fun AiErrorState(
    message: String = "تعذر الاتصال بالمساعد الذكي. يرجى التحقق من اتصالك بالإنترنت.",
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .testTag("ai_error_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.ErrorOutline,
            contentDescription = "Error",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.testTag("ai_error_retry_btn")
        ) {
            Text("إعادة المحاولة (Retry)")
        }
    }
}
