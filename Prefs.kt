package com.example.schoolwidget.data

import android.content.Context

object Prefs {
    const val DIARY_URL = "https://diary.e-schools.by"
    const val DEFAULT_BUS_URLS =
        "https://zippybus.com/by/baranovichi/bus/8/avtobusnyy-park-ul-50-let-vlksm/shveynaya-fabrika\n" +
        "https://zippybus.com/by/baranovichi/bus/12/avtobusnyy-park-m-n-severnyy/shveynaya-fabrika\n" +
        "https://zippybus.com/by/baranovichi/bus/12/s-p-magistralnyy-ooo-dipriz/shveynaya-fabrika\n" +
        "https://zippybus.com/by/baranovichi/bus/12/ap-severnyy-s-221220-23/67/shveynaya-fabrika\n" +
        "https://zippybus.com/by/baranovichi/bus/20/avtobusnyy-park-ul-krasnoarmeyskaya-avtobusnyy-park/shveynaya-fabrika\n" +
        "https://zippybus.com/by/baranovichi/bus/29/universitet-spetsavtobaza/shveynaya-fabrika\n" +
        "https://zippybus.com/by/baranovichi/bus/29/universitet-spetsavtobaza-s-021020-23/12345/shveynaya-fabrika"

    private fun sp(c: Context) = c.getSharedPreferences("school_widget", Context.MODE_PRIVATE)

    /** Несколько ссылок, по одной на строку (по одной на каждый маршрут: 8, 12, 20, 29). */
    fun busUrl(c: Context): String = sp(c).getString("bus_url", DEFAULT_BUS_URLS) ?: ""
    fun setBusUrl(c: Context, v: String) = sp(c).edit().putString("bus_url", v.trim()).apply()
    fun firstBusUrl(c: Context): String =
        busUrl(c).lines().map { it.trim() }.firstOrNull { it.startsWith("http") } ?: ""

    fun busText(c: Context): String =
        sp(c).getString("bus_text", null) ?: BusResult.Unavailable.toText()
    fun setBusText(c: Context, v: String) = sp(c).edit().putString("bus_text", v).apply()

    fun busDebug(c: Context): String = sp(c).getString("bus_debug", "") ?: ""
    fun setBusDebug(c: Context, v: String) = sp(c).edit().putString("bus_debug", v).apply()
}
