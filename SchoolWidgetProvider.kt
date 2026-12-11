package com.example.schoolwidget.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.example.schoolwidget.data.BusRepository
import com.example.schoolwidget.data.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SchoolWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        UpdateWorker.schedule(context)
        ScheduleAlarm.scheduleNext(context)
    }

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        mgr.updateAppWidget(ids, WidgetRenderer.build(context)) // мгновенно, из кэша
        UpdateWorker.schedule(context)
        UpdateWorker.runNow(context)                             // сеть — в фоне
    }

    override fun onDisabled(context: Context) {
        UpdateWorker.cancel(context)
        ScheduleAlarm.cancel(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetRenderer.ACTION_REFRESH || intent.action == ScheduleAlarm.ACTION_TICK) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    Prefs.setBusText(context, BusRepository.load(context).toText())
                    WidgetRenderer.updateAll(context)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
