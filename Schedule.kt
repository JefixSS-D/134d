package com.example.schoolwidget.data

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

/** Урок начинается в xx:00 и идёт 45 минут; номер урока n -> старт 08:00 + (n-1) часов. */
data class Lesson(val num: Int, val subject: String, val room: String) {
    val start: LocalTime get() = LocalTime.of(8, 0).plusMinutes((num - 1) * 60L)
    val end: LocalTime get() = start.plusMinutes(45)
    val timeText: String get() = "$start–$end"
    val emoji: String get() = Schedule.emojiFor(subject)
}

data class Snapshot(
    val dayName: String,
    val dayShort: String,
    val lessons: List<Lesson>,
    val focus: Lesson?,          // текущий или ближайший урок
    val focusIsCurrent: Boolean,
    val weekend: Boolean,
)

object Schedule {
    private fun l(n: Int, s: String, r: String) = Lesson(n, s, r)

    // 11 «С», 2026/2027, I полугодие (по таблице aSc)
    val week: Map<DayOfWeek, List<Lesson>> = mapOf(
        DayOfWeek.MONDAY to listOf(
            l(1, "Биология", "312"), l(2, "Биология", "405/209"), l(3, "Бел. язык", "305"),
            l(4, "Русск. лит.", "407"), l(5, "География", "306"), l(6, "Астрономия", "412"),
            l(7, "Классный час", "305"),
        ),
        DayOfWeek.TUESDAY to listOf(
            l(2, "Бел. язык", "305"), l(3, "Ин. язык", "302/413"), l(4, "Математика", "101"),
            l(5, "Физика", "412"), l(6, "История", "405"),
        ),
        DayOfWeek.WEDNESDAY to listOf(
            l(2, "Русск. лит.", "407"), l(3, "Математика", "108"), l(4, "Химия", "312"),
            l(5, "Русск. язык", "407"), l(6, "Бел. лит.", "305"),
        ),
        DayOfWeek.THURSDAY to listOf(
            l(1, "Информ. час", "305"), l(2, "Информатика", "410/411"), l(3, "Математика", "102"),
            l(4, "ДМП", "102/301"), l(5, "Биология", "312/209"), l(6, "Ин. язык", "302/413"),
        ),
        DayOfWeek.FRIDAY to listOf(
            l(2, "Математика", "406"), l(3, "Физика", "412"), l(4, "Химия", "312"),
            l(5, "История", "405"), l(6, "Общество", "405"), l(7, "Биология", "312"),
        ),
    )

    private val names = mapOf(
        DayOfWeek.MONDAY to ("Понедельник" to "ПН"), DayOfWeek.TUESDAY to ("Вторник" to "ВТ"),
        DayOfWeek.WEDNESDAY to ("Среда" to "СР"), DayOfWeek.THURSDAY to ("Четверг" to "ЧТ"),
        DayOfWeek.FRIDAY to ("Пятница" to "ПТ"), DayOfWeek.SATURDAY to ("Суббота" to "СБ"),
        DayOfWeek.SUNDAY to ("Воскресенье" to "ВС"),
    )

    fun emojiFor(subject: String): String {
        val s = subject.lowercase()
        return when {
            "биолог" in s -> "🧬"; "бел. я" in s || "русск. я" in s || "язык" in s && "ин." !in s -> "✏️"
            "лит" in s -> "📖"; "геогр" in s -> "🌍"; "астроном" in s -> "🔭"
            "матем" in s -> "📐"; "физик" in s -> "⚛️"; "хим" in s -> "🧪"
            "истор" in s || "общест" in s -> "🏛️"; "ин. я" in s -> "🌐"
            "информ" in s -> "💻"; "дмп" in s -> "🎖️"; "час" in s -> "🕘"
            else -> "📚"
        }
    }

    fun snapshot(now: LocalDateTime): Snapshot {
        val dow = now.dayOfWeek
        val today = week[dow].orEmpty()
        if (today.isEmpty()) {
            // выходной: показываем понедельник
            val (n, sh) = names.getValue(DayOfWeek.MONDAY)
            return Snapshot(n, sh, week.getValue(DayOfWeek.MONDAY), null, false, weekend = true)
        }
        val t = now.toLocalTime()
        val current = today.firstOrNull { t >= it.start && t < it.end }
        val next = today.firstOrNull { it.start > t }
        val (n, sh) = names.getValue(dow)
        return Snapshot(n, sh, today, current ?: next, current != null, weekend = false)
    }
}
