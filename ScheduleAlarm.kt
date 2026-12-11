package com.example.schoolwidget.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

/**
 * Частое обновление без спец-разрешений: неточный будильник (setAndAllowWhileIdle).
 * С 06:00 до 18:00 — каждые 5 минут, ночью спим до 06:00. Каждый тик заново ставит следующий.
 */
object ScheduleAlarm {
    const val ACTION_TICK = "com.example.schoolwidget.TICK"
    private const val STEP_MIN = 5
    private const val FROM_HOUR = 6
    private const val TO_HOUR = 18

    private fun pi(ctx: Context) = PendingIntent.getBroadcast(
        ctx, 10,
        Intent(ctx, SchoolWidgetProvider::class.java).setAction(ACTION_TICK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun scheduleNext(ctx: Context) {
        val cal = Calendar.getInstance()
        val h = cal.get(Calendar.HOUR_OF_DAY)
        if (h >= TO_HOUR || h < FROM_HOUR) {
            if (h >= TO_HOUR) cal.add(Calendar.DAY_OF_YEAR, 1)
            cal.set(Calendar.HOUR_OF_DAY, FROM_HOUR); cal.set(Calendar.MINUTE, 0)
        } else {
            val m = cal.get(Calendar.MINUTE)
            cal.set(Calendar.MINUTE, (m / STEP_MIN + 1) * STEP_MIN) // перенос часа Calendar делает сам
        }
        cal.set(Calendar.SECOND, 5); cal.set(Calendar.MILLISECOND, 0)
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi(ctx))
    }

    fun cancel(ctx: Context) {
        (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi(ctx))
    }
}
