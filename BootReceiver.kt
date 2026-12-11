package com.example.schoolwidget.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        UpdateWorker.schedule(context)
        WidgetRenderer.updateAll(context)
        UpdateWorker.runNow(context)
    }
}
