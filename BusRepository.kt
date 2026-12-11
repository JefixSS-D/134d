package com.example.schoolwidget.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

sealed class BusResult {
    data class Soon(val route: String, val minutes: Int) : BusResult()
    object None : BusResult()
    object Unavailable : BusResult()
    object NoUrl : BusResult()

    fun toText(): String = when (this) {
        is Soon -> if (minutes <= 0) "🚌 №$route • прибывает" else "🚌 №$route • через $minutes мин"
        None -> "Нет автобусов"
        Unavailable -> "Данные об автобусах недоступны"
        NoUrl -> "Укажите ссылку ZippyBus в приложении"
    }
}

/** Результат по одной странице маршрута. minutes == null -> страница открылась, но время не нашли. */
private data class RouteReading(val route: String, val minutes: Int?, val note: String, val failed: Boolean)

object BusRepository {
    private val ROUTES = setOf("8", "12", "20", "29")
    private const val WINDOW_MIN = 10

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val routeInUrl = Regex("""/bus/(\d+)/""")
    private val minRe = Regex("""(\d{1,3})\s*мин""", RegexOption.IGNORE_CASE)
    private val nextRe = Regex("""Следующий\s+рейс\D{0,30}?([01]?\d|2[0-3]):([0-5]\d)""", RegexOption.IGNORE_CASE)
    private val timeRe = Regex("""(?<![\d:])([01]?\d|2[0-3]):([0-5]\d)(?![\d:])""")

    suspend fun load(ctx: Context): BusResult = withContext(Dispatchers.IO) {
        val urls = Prefs.busUrl(ctx).lines().map { it.trim() }.filter { it.startsWith("http") }
        if (urls.isEmpty()) return@withContext BusResult.NoUrl

        val readings = coroutineScope { urls.map { async { readRoute(it) } }.awaitAll() }
        Prefs.setBusDebug(ctx, readings.joinToString("\n") { "№${it.route}: ${it.note}" })

        if (readings.all { it.failed || it.minutes == null }) return@withContext BusResult.Unavailable
        val best = readings.filter { it.minutes != null && it.route in ROUTES }
            .minByOrNull { it.minutes!! }
        if (best != null && best.minutes!! <= WINDOW_MIN) BusResult.Soon(best.route, best.minutes!!)
        else BusResult.None
    }

    private fun readRoute(url: String): RouteReading {
        val route = routeInUrl.find(url)?.groupValues?.get(1) ?: "?"
        return try {
            val req = Request.Builder().url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36")
                .build()
            client.newCall(req).execute().use { r ->
                if (!r.isSuccessful) return RouteReading(route, null, "HTTP ${r.code}", true)
                val html = r.body?.string().orEmpty()
                parse(route, html, LocalTime.now(ZoneId.of("Europe/Minsk")))
            }
        } catch (e: Exception) {
            RouteReading(route, null, "ошибка сети", true)
        }
    }

    /**
     * Regex-парсер без привязки к классам/тегам:
     * 0) поле «Следующий рейс: ЧЧ:ММ»;
     * 1) если на странице есть «N мин» (табло) — берём минимальное;
     * 2) иначе берём ближайшее время HH:MM после текущего (расписание).
     */
    private fun parse(route: String, html: String, now: LocalTime): RouteReading {
        return try {
            val text = Jsoup.parse(html).text()
            // 0) явное поле «Следующий рейс: 11:18»
            nextRe.find(text)?.let {
                var m = Duration.between(now, LocalTime.of(it.groupValues[1].toInt(), it.groupValues[2].toInt())).toMinutes().toInt()
                if (m < 0) m += 24 * 60 // уже прошло — значит завтра
                return RouteReading(route, m, "через $m мин (следующий рейс)", false)
            }
            val counts = minRe.findAll(text).mapNotNull { it.groupValues[1].toIntOrNull() }
                .filter { it <= 180 }.toList()
            if (counts.isNotEmpty()) {
                val m = counts.min()
                return RouteReading(route, m, "через $m мин (табло)", false)
            }
            val diffs = timeRe.findAll(text).map {
                LocalTime.of(it.groupValues[1].toInt(), it.groupValues[2].toInt())
            }.map { Duration.between(now, it).toMinutes().toInt() }
                .filter { it >= 1 }.toList()
            if (diffs.isNotEmpty()) {
                val m = diffs.min()
                RouteReading(route, m, "через $m мин (по расписанию)", false)
            } else if (timeRe.containsMatchIn(text)) {
                RouteReading(route, 999, "сегодня рейсов больше нет", false)
            } else {
                RouteReading(route, null, "время не найдено на странице", false)
            }
        } catch (e: Exception) {
            RouteReading(route, null, "ошибка разбора", true)
        }
    }
}
