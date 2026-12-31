package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Local calendar date helpers using [Calendar] so CampusFit works on API 24+
 * with zero extra desugaring libraries or permissions.
 */
object CampusDate {
    private const val ISO_YEAR_MONTH_DAY = "%04d-%02d-%02d"
    private const val MIDNIGHT_BUFFER_MS = 250L

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return formatKey(cal)
    }

    fun formatKey(calendar: Calendar): String {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, ISO_YEAR_MONTH_DAY, year, month, day)
    }

    fun parseKey(dateKey: String): Calendar {
        val parts = dateKey.split("-")
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 12) // Noon avoids DST boundary shifts when stepping days
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (parts.size == 3) {
            val year = parts[0].toIntOrNull()
            val month = parts[1].toIntOrNull()
            val day = parts[2].toIntOrNull()
            if (year != null && month != null && day != null) {
                cal.set(Calendar.YEAR, year)
                cal.set(Calendar.MONTH, month - 1)
                cal.set(Calendar.DAY_OF_MONTH, day)
            }
        }
        return cal
    }

    fun shiftDays(dateKey: String, deltaDays: Int): String {
        val cal = parseKey(dateKey)
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return formatKey(cal)
    }

    /**
     * Returns 7 local calendar date keys ending with [todayKey] (oldest first).
     */
    fun lastSevenDayKeys(todayKey: String): List<String> =
        (6 downTo 0).map { daysAgo -> shiftDays(todayKey, -daysAgo) }

    fun formatHeaderDate(dateKey: String, locale: Locale = Locale.getDefault()): String {
        val cal = parseKey(dateKey)
        return SimpleDateFormat("EEE, MMM d", locale).format(cal.time)
    }

    private val malayalamWeekdays = mapOf(
        Calendar.SUNDAY to "ഞാ",
        Calendar.MONDAY to "തി",
        Calendar.TUESDAY to "ചൊ",
        Calendar.WEDNESDAY to "ബു",
        Calendar.THURSDAY to "വ്യാ",
        Calendar.FRIDAY to "വെ",
        Calendar.SATURDAY to "ശ",
    )

    fun formatShortWeekday(dateKey: String, locale: Locale = Locale.getDefault()): String {
        val cal = parseKey(dateKey)
        return if (locale.language == "ml") {
            malayalamWeekdays[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
        } else {
            SimpleDateFormat("EEE", locale).format(cal.time).replace(".", "")
        }
    }

    fun formatDayNumber(dateKey: String): String {
        val cal = parseKey(dateKey)
        return cal.get(Calendar.DAY_OF_MONTH).toString()
    }

    fun formatFullDate(dateKey: String, locale: Locale = Locale.getDefault()): String {
        val cal = parseKey(dateKey)
        return SimpleDateFormat("EEEE, MMM d", locale).format(cal.time)
    }

    fun formatShortTime(millis: Long, locale: Locale = Locale.getDefault()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return SimpleDateFormat("h:mm a", locale).format(cal.time)
    }

    /**
     * Returns milliseconds until just after the next local midnight.
     */
    fun millisUntilNextMidnight(nowMillis: Long = System.currentTimeMillis()): Long {
        val next = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diff = next.timeInMillis - nowMillis + MIDNIGHT_BUFFER_MS
        return diff.coerceAtLeast(1_000L)
    }
}
