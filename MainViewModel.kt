package com.example.schoolwidget.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.schoolwidget.data.BusRepository
import com.example.schoolwidget.data.Lesson
import com.example.schoolwidget.data.Prefs
import com.example.schoolwidget.data.Schedule
import com.example.schoolwidget.widget.WidgetRenderer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime

data class UiState(
    val dayName: String,
    val lessons: List<Lesson>,
    val busUrl: String,
    val busText: String,
    val loading: Boolean = false,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx get() = getApplication<Application>()
    private val _state = MutableStateFlow(initial())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private fun initial(): UiState {
        val s = Schedule.snapshot(LocalDateTime.now())
        return UiState(s.dayName, s.lessons, Prefs.busUrl(ctx), Prefs.busText(ctx) + debug())
    }

    private fun debug() = Prefs.busDebug(ctx).let { if (it.isBlank()) "" else "\n\n$it" }

    fun saveUrl(url: String) {
        Prefs.setBusUrl(ctx, url)
        _state.update { it.copy(busUrl = url.trim()) }
        refreshBus()
    }

    fun refreshBus() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val text = BusRepository.load(ctx).toText()
            Prefs.setBusText(ctx, text)
            WidgetRenderer.updateAll(ctx)
            _state.update { it.copy(busText = text + debug(), loading = false) }
        }
    }
}
