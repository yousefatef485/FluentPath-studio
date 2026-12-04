package com.example.creative

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun CreativeHubFloatingLauncher() {
    val context = LocalContext.current
    var showHub by remember { mutableStateOf(false) }
    var activeTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        CustomThemeStore.load(context)
        HybridAIHub.load(context)
        Cloud10MRepository.loadLocalCacheIfAvailable(context)
        DualAccentAudioEngine.init(context)
    }

    val palette = CustomThemeStore.currentPalette

    Box(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        ExtendedFloatingActionButton(
            onClick = { showHub = true },
            containerColor = palette.primaryColor(),
            contentColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("✨ استوديو الإبداع (10M + AI)", fontWeight = FontWeight.Bold)
        }
    }

    if (showHub) {
        Dialog(
            onDismissRequest = { showHub = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = palette.backgroundColor()
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "🚀 FluentPath Creative Studio",
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = palette.primaryColor()
                        )
                        TextButton(onClick = { showHub = false }) {
                            Text("إغلاق ✖", color = palette.highlightColor(), fontWeight = FontWeight.Bold)
                        }
                    }

                    val tabs = listOf("القواعد والخرائط", "المحلل و 10M", "الألوان والإعدادات")
                    TabRow(
                        selectedTabIndex = activeTab,
                        containerColor = palette.surfaceColor(),
                        contentColor = palette.primaryColor()
                    ) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = activeTab == index,
                                onClick = { activeTab = index },
                                text = { Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        when (activeTab) {
                            0 -> GrammarAndMindMapSection()
                            1 -> HybridAnalyzerAndHubSection()
                            2 -> CustomColorStudioCard()
                        }
                        Spacer(Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}
