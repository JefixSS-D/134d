package com.example.schoolwidget.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.schoolwidget.R
import com.example.schoolwidget.data.Prefs
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etUrl = findViewById<EditText>(R.id.et_bus_url)
        val tvBus = findViewById<TextView>(R.id.tv_bus_status)
        val tvToday = findViewById<TextView>(R.id.tv_today)

        findViewById<Button>(R.id.btn_save).setOnClickListener { vm.saveUrl(etUrl.text.toString()) }
        findViewById<Button>(R.id.btn_check).setOnClickListener { vm.refreshBus() }
        findViewById<Button>(R.id.btn_diary).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Prefs.DIARY_URL)))
        }
        findViewById<Button>(R.id.btn_battery).setOnClickListener {
            runCatching { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        }
        findViewById<Button>(R.id.btn_app_settings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }

        var urlFilled = false
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { s ->
                    if (!urlFilled) { etUrl.setText(s.busUrl); urlFilled = true }
                    tvBus.text = if (s.loading) "Обновляю…" else s.busText
                    tvToday.text = buildString {
                        append(s.dayName).append("\n")
                        s.lessons.forEach { append("${it.num}. ${it.subject} — ${it.room}  (${it.timeText})\n") }
                    }.trim()
                }
            }
        }
    }
}
