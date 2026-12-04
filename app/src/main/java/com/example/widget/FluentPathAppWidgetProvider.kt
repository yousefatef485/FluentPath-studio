package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppThemeOption
import com.example.data.CurriculumData

class FluentPathAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
        val themeId = prefs.getString(KEY_THEME_ID, AppThemeOption.SKY_BLUE.id)
        val xp = prefs.getLong(KEY_XP, 0L)
        val streak = prefs.getLong(KEY_STREAK, 1L)
        val theme = AppThemeOption.fromId(themeId)
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(context, appWidgetManager, widgetId, theme, xp, streak)
        }
    }

    companion object {
        private const val WIDGET_PREFS = "fluentpath_widget_prefs"
        private const val KEY_THEME_ID = "active_theme_id"
        private const val KEY_XP = "active_xp"
        private const val KEY_STREAK = "active_streak"

        fun syncWidgetAppearance(
            context: Context,
            theme: AppThemeOption,
            xp: Long? = null,
            streak: Long? = null
        ) {
            val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            prefs.edit().apply {
                putString(KEY_THEME_ID, theme.id)
                if (xp != null) putLong(KEY_XP, xp)
                if (streak != null) putLong(KEY_STREAK, streak)
                apply()
            }
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, FluentPathAppWidgetProvider::class.java))
            val currentXp = xp ?: prefs.getLong(KEY_XP, 0L)
            val currentStreak = streak ?: prefs.getLong(KEY_STREAK, 1L)
            ids.forEach { id ->
                updateSingleWidget(context, manager, id, theme, currentXp, currentStreak)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            theme: AppThemeOption,
            xp: Long,
            streak: Long
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_fluentpath)
            val (bgHex, accentHex, titleHex, bodyHex) = when (theme) {
                AppThemeOption.SKY_BLUE -> listOf("#E0F2FE", "#0284C7", "#0C4A6E", "#0369A1")
                AppThemeOption.CLASSIC_LIGHT -> listOf("#EEF2FF", "#4F46E5", "#1E1B4B", "#4338CA")
                AppThemeOption.MIDNIGHT_OLED -> listOf("#000000", "#38BDF8", "#F8FAFC", "#94A3B8")
                AppThemeOption.WARM_SEPIA -> listOf("#F5EFE6", "#9A3412", "#3E2723", "#6D4C41")
                AppThemeOption.ROYAL_INDIGO -> listOf("#0F172A", "#8B5CF6", "#F1F5F9", "#CBD5E1")
                AppThemeOption.EMERALD_ACADEMY -> listOf("#ECFDF5", "#059669", "#064E3B", "#047857")
                AppThemeOption.OCEAN_BREEZE -> listOf("#ECFEFF", "#0891B2", "#164E63", "#0E7490")
                AppThemeOption.SUNSET_AMBER -> listOf("#1C1917", "#F59E0B", "#FEF3C7", "#D6D3D1")
                AppThemeOption.CYBER_NEON -> listOf("#090D16", "#06B6D4", "#F0FDFA", "#F472B6")
            }

            views.setInt(R.id.widget_root, "setBackgroundColor", Color.parseColor(bgHex))
            views.setInt(R.id.widget_badge, "setBackgroundColor", Color.parseColor(accentHex))
            views.setTextColor(R.id.widget_word, Color.parseColor(titleHex))
            views.setTextColor(R.id.widget_stats, Color.parseColor(titleHex))
            views.setTextColor(R.id.widget_meaning, Color.parseColor(bodyHex))

            val words = CurriculumData.miniDictionary.values.toList()
            val dayIndex = ((System.currentTimeMillis() / 86_400_000L) % words.size.coerceAtLeast(1)).toInt()
            val entry = words.getOrNull(dayIndex)
            if (entry != null) {
                views.setTextViewText(R.id.widget_word, "${entry.word}  ${entry.phonetic}")
                views.setTextViewText(R.id.widget_meaning, entry.arabicMeaning)
            }
            views.setTextViewText(R.id.widget_stats, "🔥 ${streak}d · $xp XP")

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                widgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            manager.updateAppWidget(widgetId, views)
        }
    }
}
