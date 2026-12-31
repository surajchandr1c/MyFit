package com.myfitroutine.core.common

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeUtils {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val displayDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)

    fun todayIso(): String = LocalDate.now().format(dateFormatter)

    fun todayDayIndex(): Int = LocalDate.now().dayOfWeek.value // 1=Mon .. 7=Sun

    fun formatDateIso(date: LocalDate): String = date.format(dateFormatter)

    fun parseDateIso(iso: String): LocalDate = LocalDate.parse(iso, dateFormatter)

    fun formatDisplayDate(date: LocalDate): String = date.format(displayDateFormatter)

    fun formatSeconds(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun formatMillis(totalMillis: Long): String {
        val safe = totalMillis.coerceAtLeast(0L)
        val totalSec = ((safe + 999L) / 1000L).toInt()
        return formatSeconds(totalSec)
    }

    fun formatTime12h(hour: Int, minute: Int): String {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val amPm = if (h < 12) "AM" else "PM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    fun dayName(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "Monday"
        2 -> "Tuesday"
        3 -> "Wednesday"
        4 -> "Thursday"
        5 -> "Friday"
        6 -> "Saturday"
        7 -> "Sunday"
        else -> "Monday"
    }

    fun dayShortName(dayOfWeek: Int): String = dayName(dayOfWeek).take(3)

    fun currentLocalTime(): LocalTime = LocalTime.now()

    fun isSameWeek(isoDate: String, reference: LocalDate = LocalDate.now()): Boolean {
        val d = runCatching { LocalDate.parse(isoDate, dateFormatter) }.getOrNull() ?: return false
        val startOfWeek = reference.with(DayOfWeek.MONDAY)
        val endOfWeek = startOfWeek.plusDays(6)
        return !d.isBefore(startOfWeek) && !d.isAfter(endOfWeek)
    }
}
