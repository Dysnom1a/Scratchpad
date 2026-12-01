package com.minimal.scratchpad.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import com.minimal.scratchpad.MainActivity
import com.minimal.scratchpad.R
import com.minimal.scratchpad.data.ScratchpadRepository
import com.minimal.scratchpad.ui.ThemePreset

/**
 * Native XML RemoteViews home screen widget.
 * Syncs with the active Base16 theme preset, supports scrolling lines, direct task toggling
 * without opening the app, and tapping empty space or non-task lines to open MainActivity.
 */
class ScratchpadWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE_TASK -> {
                val lineIndex = intent.getIntExtra(EXTRA_LINE_INDEX, -1)
                if (lineIndex >= 0) {
                    val repo = ScratchpadRepository(context)
                    if (repo.toggleTaskAtLine(lineIndex)) {
                        requestUpdate(context)
                    }
                }
            }

            ACTION_WIDGET_ITEM_CLICK -> {
                val isTask = intent.getBooleanExtra(EXTRA_IS_TASK, false)
                val lineIndex = intent.getIntExtra(EXTRA_LINE_INDEX, -1)
                if (isTask && lineIndex >= 0) {
                    val repo = ScratchpadRepository(context)
                    if (repo.toggleTaskAtLine(lineIndex)) {
                        requestUpdate(context)
                    }
                } else {
                    launchMainActivity(context)
                }
            }
        }
    }

    private fun launchMainActivity(context: Context) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        context.startActivity(openIntent)
    }

    companion object {
        const val ACTION_TOGGLE_TASK = "com.minimal.scratchpad.ACTION_TOGGLE_TASK"
        const val ACTION_WIDGET_ITEM_CLICK = "com.minimal.scratchpad.ACTION_WIDGET_ITEM_CLICK"
        const val EXTRA_LINE_INDEX = "extra_line_index"
        const val EXTRA_IS_TASK = "extra_is_task"

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ScratchpadWidgetProvider::class.java)
            val appWidgetIds = manager.getAppWidgetIds(component)
            if (appWidgetIds.isEmpty()) return

            @Suppress("DEPRECATION")
            manager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_list_view)
            for (appWidgetId in appWidgetIds) {
                updateAppWidget(context, manager, appWidgetId)
            }
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val preset = ScratchpadRepository(context).loadThemePreset()
            val views = RemoteViews(context.packageName, R.layout.widget_scratchpad)

            val backgroundRes = when (preset) {
                ThemePreset.EVERFOREST_DARK -> R.drawable.widget_bg_everforest_dark
                ThemePreset.EVERFOREST_LIGHT -> R.drawable.widget_bg_everforest_light
                ThemePreset.GRUVBOX_MATERIAL_DARK -> R.drawable.widget_bg_gruvbox_dark
                ThemePreset.CATPPUCCIN_LIGHT -> R.drawable.widget_bg_catppuccin_light
            }
            views.setInt(R.id.widget_root, "setBackgroundResource", backgroundRes)
            views.setTextColor(R.id.widget_empty_view, preset.theme.base03Int)

            // RemoteViewsService adapter for scrollable lines
            val serviceIntent = Intent(context, ScratchpadWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            @Suppress("DEPRECATION")
            views.setRemoteAdapter(R.id.widget_list_view, serviceIntent)
            views.setEmptyView(R.id.widget_list_view, R.id.widget_empty_view)

            // Clicking empty space or empty hint opens MainActivity
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val launchPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, launchPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_empty_view, launchPendingIntent)

            // PendingIntent template for per-row click (task toggle vs open app)
            val itemClickIntent = Intent(context, ScratchpadWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_ITEM_CLICK
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val templateFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_MUTABLE
                } else {
                    0
                }
            val itemPendingIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId,
                itemClickIntent,
                templateFlags
            )
            views.setPendingIntentTemplate(R.id.widget_list_view, itemPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
