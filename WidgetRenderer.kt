package com.example.schoolwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.example.schoolwidget.R
import com.example.schoolwidget.data.Prefs
import com.example.schoolwidget.data.Schedule
import com.example.schoolwidget.ui.MainActivity
import java.time.LocalDateTime

object WidgetRenderer {
    const val ACTION_REFRESH = "com.example.schoolwidget.REFRESH"
    private const val VISIBLE_ROWS = 5
    private val GREEN = Color.parseColor("#86D79A")

    fun updateAll(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, SchoolWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            mgr.updateAppWidget(ids, build(ctx))
            ScheduleAlarm.scheduleNext(ctx)
        }
    }

    fun build(ctx: Context): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_main)
        val s = Schedule.snapshot(LocalDateTime.now())
        val f = s.focus

        // ----- левая карточка -----
        when {
            s.weekend -> {
                rv.setTextViewText(R.id.tv_label, "ВЫХОДНОЙ")
                rv.setTextViewText(R.id.tv_title, "🎉 Отдыхаем")
                rv.setTextViewText(R.id.tv_chip, "Дальше: понедельник")
                rv.setTextViewText(R.id.tv_total, "")
            }
            f == null -> {
                rv.setTextViewText(R.id.tv_label, "СЕГОДНЯ • ${s.dayShort}")
                rv.setTextViewText(R.id.tv_title, "✅ Уроки закончились")
                rv.setTextViewText(R.id.tv_chip, "Было уроков: ${s.lessons.size}")
                rv.setTextViewText(R.id.tv_total, "")
            }
            else -> {
                val label = if (s.focusIsCurrent) "СЕЙЧАС" else "СЛЕДУЮЩИЙ"
                rv.setTextViewText(R.id.tv_label, "$label • ${f.num}-Й УРОК")
                rv.setTextViewText(R.id.tv_title, "${f.emoji} ${f.subject}")
                rv.setTextViewText(R.id.tv_chip, "${f.num} ур. • ${f.timeText} • ${f.room}")
                rv.setTextViewText(R.id.tv_total, "Всего уроков: ${s.lessons.size}")
            }
        }
        rv.setTextViewText(R.id.tv_bus, Prefs.busText(ctx))

        // ----- правая панель -----
        rv.setTextViewText(R.id.tv_schedule_title, if (s.weekend) "ПОНЕДЕЛЬНИК" else "РАСПИСАНИЕ • ${s.dayShort}")
        rv.removeAllViews(R.id.rows)
        val idx = s.lessons.indexOf(f).coerceAtLeast(0)
        val from = (idx - 1).coerceIn(0, maxOf(0, s.lessons.size - VISIBLE_ROWS))
        for (lesson in s.lessons.drop(from).take(VISIBLE_ROWS)) {
            val row = RemoteViews(ctx.packageName, R.layout.widget_row)
            row.setTextViewText(R.id.row_title, "${lesson.num}. ${lesson.subject}")
            row.setTextViewText(R.id.row_time, lesson.timeText)
            row.setTextViewText(R.id.row_room, lesson.room)
            if (lesson == f) row.setTextColor(R.id.row_title, GREEN)
            rv.addView(R.id.rows, row)
        }

        // ----- кнопки -----
        rv.setOnClickPendingIntent(R.id.btn_hw, activity(ctx, 1, Intent(Intent.ACTION_VIEW, Uri.parse(Prefs.DIARY_URL))))
        val busUrl = Prefs.firstBusUrl(ctx)
        val busIntent = if (busUrl.isBlank()) Intent(ctx, MainActivity::class.java)
        else Intent(Intent.ACTION_VIEW, Uri.parse(busUrl))
        rv.setOnClickPendingIntent(R.id.btn_bus, activity(ctx, 2, busIntent))
        rv.setOnClickPendingIntent(R.id.btn_app, activity(ctx, 3, Intent(ctx, MainActivity::class.java)))
        val refresh = PendingIntent.getBroadcast(
            ctx, 4,
            Intent(ctx, SchoolWidgetProvider::class.java).setAction(ACTION_REFRESH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        rv.setOnClickPendingIntent(R.id.btn_refresh, refresh)
        rv.setViewVisibility(R.id.tv_total, if (s.weekend || f == null) View.GONE else View.VISIBLE)
        return rv
    }

    private fun activity(ctx: Context, code: Int, i: Intent): PendingIntent {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(ctx, code, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
