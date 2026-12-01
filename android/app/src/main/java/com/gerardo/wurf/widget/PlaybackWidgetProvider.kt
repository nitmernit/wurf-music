package com.gerardo.wurf.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.gerardo.wurf.MainActivity
import com.gerardo.wurf.R
import com.gerardo.wurf.playback.PlaybackService

/**
 * Widget de reproducción. No mantiene su propio reproductor: lee un estado
 * pequeño guardado por PlaybackService y manda las acciones al mismo servicio.
 */
class PlaybackWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { update(context, appWidgetManager, it) }
    }

    override fun onEnabled(context: Context) {
        refresh(context)
    }

    override fun onDisabled(context: Context) {
        WidgetState.clear(context)
    }

    companion object {
        const val ACTION_TOGGLE = "com.gerardo.wurf.widget.TOGGLE"
        const val ACTION_NEXT = "com.gerardo.wurf.widget.NEXT"
        const val ACTION_PREVIOUS = "com.gerardo.wurf.widget.PREVIOUS"

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, PlaybackWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            ids.forEach { update(context, manager, it) }
        }

        private fun update(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val state = WidgetState.read(context)
            val views = RemoteViews(context.packageName, R.layout.wurf_widget)
            val idle = state.title.isBlank()

            views.setTextViewText(
                R.id.widget_title,
                if (idle) context.getString(R.string.widget_idle_title) else state.title
            )
            views.setTextViewText(
                R.id.widget_artist,
                if (idle) context.getString(R.string.widget_idle_subtitle) else state.artist
            )
            views.setImageViewResource(
                R.id.widget_play,
                if (state.playing) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )
            views.setContentDescription(
                R.id.widget_play,
                context.getString(
                    if (state.playing) R.string.widget_pause else R.string.widget_play
                )
            )
            views.setContentDescription(
                R.id.widget_previous,
                context.getString(R.string.widget_previous)
            )
            views.setContentDescription(
                R.id.widget_next,
                context.getString(R.string.widget_next)
            )

            views.setOnClickPendingIntent(R.id.widget_root, openApp(context))
            views.setOnClickPendingIntent(
                R.id.widget_play,
                service(context, ACTION_TOGGLE, 101)
            )
            views.setOnClickPendingIntent(
                R.id.widget_previous,
                service(context, ACTION_PREVIOUS, 102)
            )
            views.setOnClickPendingIntent(
                R.id.widget_next,
                service(context, ACTION_NEXT, 103)
            )

            manager.updateAppWidget(widgetId, views)
        }

        private fun openApp(context: Context): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                100,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun service(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, PlaybackService::class.java).setAction(action)
            return PendingIntent.getService(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
