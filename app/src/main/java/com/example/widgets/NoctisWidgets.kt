package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.NoctisApplication
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.TorchPatternEngine
import com.example.domain.TorchState
import com.example.localization.LocaleHelper
import com.example.services.TorchActionReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object NoctisWidgetUpdater {

    const val EXTRA_OPEN_ROUTE = "extra_open_route"
    const val ROUTE_SCREEN_LIGHT = "screen_light"

    fun updateAllWidgets(context: Context, torchState: TorchState) {
        CoroutineScope(Dispatchers.Main.immediate).launch {
            val app = context.applicationContext as? NoctisApplication
            val settings = try {
                app?.container?.settingsRepository?.settingsFlow?.first()
            } catch (_: Exception) {
                null
            }
            val language = settings?.language ?: AppLanguage.SYSTEM
            val defaultTimerMinutes = settings?.defaultTimerMinutes ?: 5
            val localized = LocaleHelper.wrapContext(context, language)
            val manager = AppWidgetManager.getInstance(context)

            val compactIds = manager.getAppWidgetIds(
                ComponentName(context, NoctisCompactWidgetProvider::class.java)
            )
            if (compactIds.isNotEmpty()) {
                val views = buildCompactViews(context, localized, torchState)
                manager.updateAppWidget(compactIds, views)
            }

            val wideIds = manager.getAppWidgetIds(
                ComponentName(context, NoctisWideWidgetProvider::class.java)
            )
            if (wideIds.isNotEmpty()) {
                val views = buildWideViews(context, localized, torchState, defaultTimerMinutes)
                manager.updateAppWidget(wideIds, views)
            }
        }
    }

    internal fun buildCompactViews(
        context: Context,
        localized: Context,
        torchState: TorchState
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_noctis_compact)
        val isOn = torchState.isLightEngaged
        val unavailable = !torchState.isFlashAvailable

        views.setInt(
            R.id.widget_root_compact,
            "setBackgroundResource",
            if (isOn) R.drawable.bg_widget_dark_active else R.drawable.bg_widget_dark
        )
        views.setInt(
            R.id.widget_toggle_btn,
            "setBackgroundResource",
            if (isOn) R.drawable.bg_widget_circle_on else R.drawable.bg_widget_circle_off
        )
        views.setInt(
            R.id.widget_toggle_icon,
            "setColorFilter",
            when {
                isOn -> Color.parseColor("#08090B")
                unavailable -> Color.parseColor("#545963")
                else -> Color.parseColor("#E5E7EB")
            }
        )
        views.setInt(
            R.id.widget_status_dot,
            "setBackgroundResource",
            if (isOn) R.drawable.bg_widget_circle_on else R.drawable.bg_widget_circle_off
        )

        val statusText = when {
            unavailable -> localized.getString(R.string.status_no_flash)
            torchState.hasActiveTimer -> TorchPatternEngine.formatRemainingTime(torchState.timerRemainingMillis)
            isOn -> localized.getString(R.string.widget_status_on)
            else -> localized.getString(R.string.widget_status_off)
        }
        views.setTextViewText(R.id.widget_status_text, statusText)
        views.setTextColor(
            R.id.widget_status_text,
            if (isOn) Color.parseColor("#F2F3F5") else Color.parseColor("#858A93")
        )
        views.setContentDescription(
            R.id.widget_toggle_icon,
            localized.getString(if (isOn) R.string.cd_power_button_on else R.string.cd_power_button_off)
        )

        views.setOnClickPendingIntent(R.id.widget_toggle_btn, togglePendingIntent(context))
        views.setOnClickPendingIntent(R.id.widget_brand, openAppPendingIntent(context, null, 2001))
        return views
    }

    internal fun buildWideViews(
        context: Context,
        localized: Context,
        torchState: TorchState,
        defaultTimerMinutes: Int
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_noctis_wide)
        val isOn = torchState.isLightEngaged
        val unavailable = !torchState.isFlashAvailable

        views.setInt(
            R.id.widget_root_wide,
            "setBackgroundResource",
            if (isOn) R.drawable.bg_widget_dark_active else R.drawable.bg_widget_dark
        )
        views.setInt(
            R.id.widget_wide_toggle_btn,
            "setBackgroundResource",
            if (isOn) R.drawable.bg_widget_circle_on else R.drawable.bg_widget_circle_off
        )
        views.setInt(
            R.id.widget_wide_toggle_icon,
            "setColorFilter",
            when {
                isOn -> Color.parseColor("#08090B")
                unavailable -> Color.parseColor("#545963")
                else -> Color.parseColor("#E5E7EB")
            }
        )
        views.setInt(
            R.id.widget_wide_status_dot,
            "setBackgroundResource",
            if (isOn) R.drawable.bg_widget_circle_on else R.drawable.bg_widget_circle_off
        )

        val statusText = when {
            unavailable -> localized.getString(R.string.status_unavailable)
            isOn -> localized.getString(R.string.widget_status_on)
            else -> localized.getString(R.string.widget_status_off)
        }
        views.setTextViewText(R.id.widget_wide_status_text, statusText)
        views.setTextColor(
            R.id.widget_wide_status_text,
            if (isOn) Color.parseColor("#F2F3F5") else Color.parseColor("#858A93")
        )
        views.setTextViewText(
            R.id.widget_wide_screen_label,
            localized.getString(R.string.widget_screen_short)
        )
        val timerLabel = if (torchState.hasActiveTimer) {
            TorchPatternEngine.formatRemainingTime(torchState.timerRemainingMillis)
        } else {
            localized.getString(R.string.timer_minute_short, defaultTimerMinutes)
        }
        views.setTextViewText(R.id.widget_wide_timer_label, timerLabel)
        views.setTextColor(
            R.id.widget_wide_timer_label,
            if (torchState.hasActiveTimer) Color.parseColor("#FFFFFF") else Color.parseColor("#D1D5DB")
        )

        views.setOnClickPendingIntent(R.id.widget_wide_toggle_btn, togglePendingIntent(context))
        views.setOnClickPendingIntent(
            R.id.widget_wide_screen_btn,
            openAppPendingIntent(context, ROUTE_SCREEN_LIGHT, 2002)
        )
        views.setOnClickPendingIntent(
            R.id.widget_wide_timer_btn,
            quickTimerPendingIntent(context, defaultTimerMinutes)
        )
        views.setOnClickPendingIntent(
            R.id.widget_wide_brand,
            openAppPendingIntent(context, null, 2003)
        )
        return views
    }

    private fun togglePendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, TorchActionReceiver::class.java).apply {
            action = TorchActionReceiver.ACTION_TOGGLE_TORCH
        }
        return PendingIntent.getBroadcast(
            context,
            2010,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun quickTimerPendingIntent(context: Context, minutes: Int): PendingIntent {
        val intent = Intent(context, TorchActionReceiver::class.java).apply {
            action = TorchActionReceiver.ACTION_START_QUICK_TIMER
            putExtra(TorchActionReceiver.EXTRA_TIMER_MINUTES, minutes)
        }
        return PendingIntent.getBroadcast(
            context,
            2011,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun openAppPendingIntent(context: Context, route: String?, reqCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (route != null) {
                putExtra(EXTRA_OPEN_ROUTE, route)
            }
        }
        return PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class NoctisCompactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext as? NoctisApplication
        val state = app?.container?.torchController?.state?.value ?: TorchState()
        NoctisWidgetUpdater.updateAllWidgets(context, state)
    }
}

class NoctisWideWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext as? NoctisApplication
        val state = app?.container?.torchController?.state?.value ?: TorchState()
        NoctisWidgetUpdater.updateAllWidgets(context, state)
    }
}
