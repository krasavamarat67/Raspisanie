package com.example.schedulewidget

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class Bell(val number: Int, val start: LocalTime, val end: LocalTime)

data class WidgetState(
    val headline: String,
    val timeRange: String,
    val nextLesson: String?,
    val nextStart: String?
)

object ScheduleData {
    val bells = listOf(
        Bell(1, LocalTime.of(8, 30), LocalTime.of(9, 10)),
        Bell(2, LocalTime.of(9, 20), LocalTime.of(10, 0)),
        Bell(3, LocalTime.of(10, 20), LocalTime.of(11, 0)),
        Bell(4, LocalTime.of(11, 20), LocalTime.of(12, 0)),
        Bell(5, LocalTime.of(12, 10), LocalTime.of(12, 50)),
        Bell(6, LocalTime.of(13, 0), LocalTime.of(13, 40)),
        Bell(7, LocalTime.of(14, 0), LocalTime.of(14, 40)),
        Bell(8, LocalTime.of(14, 50), LocalTime.of(15, 30))
    )

    val lessonsByDay: Map<DayOfWeek, List<String>> = mapOf(
        DayOfWeek.MONDAY to listOf(
            "Разговоры о важном", "Физика", "Алгебра", "Русский",
            "Алгебра", "Литература", "Информатика", "Математика"
        ),
        DayOfWeek.TUESDAY to listOf(
            "ОБЗР", "Обществознание", "Геометрия", "Биология",
            "История", "История", "Физкультура"
        ),
        DayOfWeek.WEDNESDAY to listOf(
            "Алгебра", "Алгебра", "Английский", "Вероятность",
            "География", "Физкультура", "Физика"
        ),
        DayOfWeek.THURSDAY to listOf(
            "Геометрия", "Геометрия", "Английский", "Литература",
            "Русский", "Физика", "Информатика", "Профориентация"
        ),
        DayOfWeek.FRIDAY to listOf(
            "Физика", "Обществознание", "Русский", "Физкультура",
            "Литература", "Английский", "Химия"
        )
    )

    private val hm = DateTimeFormatter.ofPattern("HH:mm")

    fun stateAt(now: LocalDateTime = LocalDateTime.now()): WidgetState {
        val day = now.dayOfWeek
        val time = now.toLocalTime()
        val dayLessons = lessonsByDay[day]

        if (dayLessons == null) {
            val monLessons = lessonsByDay.getValue(DayOfWeek.MONDAY)
            return WidgetState(
                headline = monLessons.first(),
                timeRange = "Пн · ${bells.first().start.format(hm)} – ${bells.first().end.format(hm)}",
                nextLesson = monLessons.getOrNull(1),
                nextStart = bells.getOrNull(1)?.start?.format(hm)
            )
        }

        val activeIndex = bells.indexOfFirst { !time.isBefore(it.start) && time.isBefore(it.end) }
            .takeIf { it in dayLessons.indices }

        if (activeIndex != null) {
            val bell = bells[activeIndex]
            val next = dayLessons.getOrNull(activeIndex + 1)
            return WidgetState(
                headline = dayLessons[activeIndex],
                timeRange = "${bell.start.format(hm)} – ${bell.end.format(hm)}",
                nextLesson = next,
                nextStart = bells.getOrNull(activeIndex + 1)?.start?.format(hm)
            )
        }

        val upcomingIndex = bells.indices.firstOrNull { idx ->
            idx in dayLessons.indices && time.isBefore(bells[idx].start)
        }

        if (upcomingIndex != null) {
            val bell = bells[upcomingIndex]
            val after = dayLessons.getOrNull(upcomingIndex + 1)
            return WidgetState(
                headline = dayLessons[upcomingIndex],
                timeRange = "${bell.start.format(hm)} – ${bell.end.format(hm)}",
                nextLesson = after,
                nextStart = bells.getOrNull(upcomingIndex + 1)?.start?.format(hm)
            )
        }

        val nextDay = nextSchoolDay(now.toLocalDate())
        val nextLessons = lessonsByDay.getValue(nextDay)
        val dayLabel = when (nextDay) {
            DayOfWeek.MONDAY -> "Пн"
            DayOfWeek.TUESDAY -> "Вт"
            DayOfWeek.WEDNESDAY -> "Ср"
            DayOfWeek.THURSDAY -> "Чт"
            DayOfWeek.FRIDAY -> "Пт"
            else -> ""
        }
        return WidgetState(
            headline = nextLessons.first(),
            timeRange = "$dayLabel · ${bells.first().start.format(hm)} – ${bells.first().end.format(hm)}",
            nextLesson = nextLessons.getOrNull(1),
            nextStart = bells.getOrNull(1)?.start?.format(hm)
        )
    }

    fun nextAlarmAt(now: LocalDateTime = LocalDateTime.now()): LocalDateTime {
        val today = now.toLocalDate()
        val candidates = mutableListOf<LocalDateTime>()
        for (offset in 0L..4L) {
            val date = today.plusDays(offset)
            if (lessonsByDay.containsKey(date.dayOfWeek)) {
                for (bell in bells) {
                    candidates.add(LocalDateTime.of(date, bell.start))
                    candidates.add(LocalDateTime.of(date, bell.end))
                }
            }
        }
        return candidates.firstOrNull { it.isAfter(now) } ?: now.plusHours(12)
    }

    private fun nextSchoolDay(date: LocalDate): DayOfWeek {
        var cur = date.plusDays(1)
        while (!lessonsByDay.containsKey(cur.dayOfWeek)) {
            cur = cur.plusDays(1)
        }
        return cur.dayOfWeek
    }

    fun formatFullSchedule(): String {
        val order = listOf(
            DayOfWeek.MONDAY to "Понедельник",
            DayOfWeek.TUESDAY to "Вторник",
            DayOfWeek.WEDNESDAY to "Среда",
            DayOfWeek.THURSDAY to "Четверг",
            DayOfWeek.FRIDAY to "Пятница"
        )
        return buildString {
            for ((day, title) in order) {
                appendLine("■ $title")
                val lessons = lessonsByDay.getValue(day)
                lessons.forEachIndexed { i, lesson ->
                    val bell = bells.getOrNull(i)
                    val timeText = if (bell != null) {
                        "${bell.start.format(hm)}–${bell.end.format(hm)}"
                    } else ""
                    appendLine("  ${i + 1}. $lesson  $timeText")
                }
                appendLine()
            }
        }.trim()
    }
}
