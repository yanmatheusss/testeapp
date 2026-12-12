package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class SimpleDateKey(
    val year: Int,
    val month: Int, // 0-based (0 = Jan, 11 = Dec)
    val dayOfMonth: Int
) {
    fun toEpochDayStartMillis(): Long {
        return Calendar.getInstance().apply {
            set(year, month, dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    companion object {
        fun today(): SimpleDateKey {
            val cal = Calendar.getInstance()
            return SimpleDateKey(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH),
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromMillis(millis: Long): SimpleDateKey {
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            return SimpleDateKey(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH),
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}

object DateTimeUtils {
    private val ptBr = Locale("pt", "BR")

    fun formatPeriodPtBr(hour24: Int): String = when (hour24.coerceIn(0, 23)) {
        in 0..4 -> "da madrugada"
        in 5..11 -> "da manhã"
        in 12..17 -> "da tarde"
        else -> "da noite"
    }

    fun formatHourMinute(hour24: Int, minute: Int, use24HourFormat: Boolean = true): String {
        val h24 = hour24.coerceIn(0, 23)
        val min = minute.coerceIn(0, 59)
        val displayHour = if (use24HourFormat) {
            h24
        } else {
            val mod = h24 % 12
            if (mod == 0) 12 else mod
        }
        return String.format(Locale.US, "%02d:%02d", displayHour, min)
    }

    fun formatClockHm(
        millis: Long = System.currentTimeMillis(),
        use24HourFormat: Boolean = true
    ): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return formatHourMinute(
            hour24 = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            use24HourFormat = use24HourFormat
        )
    }

    fun formatClockWithPeriod(
        millis: Long = System.currentTimeMillis(),
        use24HourFormat: Boolean = true,
        showSeconds: Boolean = false
    ): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        val sec = cal.get(Calendar.SECOND)
        val base = formatHourMinute(h24, min, use24HourFormat)
        val timePart = if (showSeconds) {
            "$base:${sec.toString().padStart(2, '0')}"
        } else {
            base
        }
        return if (use24HourFormat) timePart else "$timePart ${formatPeriodPtBr(h24)}"
    }

    fun formatHmString(
        hm24: String,
        use24HourFormat: Boolean = true,
        includePeriod: Boolean = true
    ): String {
        val trimmed = hm24.trim()
        val parts = trimmed.split(":")
        if (parts.size < 2) return trimmed
        val h24 = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: return trimmed
        val min = parts[1].take(2).toIntOrNull()?.coerceIn(0, 59) ?: return trimmed
        val formatted = formatHourMinute(h24, min, use24HourFormat)
        return if (use24HourFormat || !includePeriod) {
            formatted
        } else {
            "$formatted ${formatPeriodPtBr(h24)}"
        }
    }

    fun formatClockSeconds(millis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("ss", ptBr)
        return sdf.format(Date(millis))
    }

    fun formatFullDate(millis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("EEEE, d 'de' MMMM 'de' yyyy", ptBr)
        val raw = sdf.format(Date(millis))
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(ptBr) else it.toString() }
    }

    fun formatMonthYear(year: Int, month: Int): String {
        val cal = Calendar.getInstance().apply { set(year, month, 1) }
        val sdf = SimpleDateFormat("MMMM yyyy", ptBr)
        val raw = sdf.format(cal.time)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(ptBr) else it.toString() }
    }

    fun formatShortDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", ptBr)
        return sdf.format(Date(millis))
    }

    fun formatDayOfWeekShort(isoDate: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(isoDate) ?: return isoDate
            val todayStr = parser.format(Date())
            if (isoDate == todayStr) return "Hoje"
            val out = SimpleDateFormat("EEE", ptBr)
            out.format(date).replace(".", "").replaceFirstChar { it.titlecase(ptBr) }
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatHourLabel(isoDateTime: String): String {
        // Expects "yyyy-MM-dd'T'HH:mm"
        return if (isoDateTime.length >= 16) isoDateTime.substring(11, 16) else isoDateTime
    }

    fun formatSunTime(isoDateTime: String): String {
        return if (isoDateTime.length >= 16) isoDateTime.substring(11, 16) else "--:--"
    }

    fun buildMonthGrid(year: Int, month: Int): List<SimpleDateKey?> {
        val cal = Calendar.getInstance().apply {
            set(year, month, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1 // Sunday = 0
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = mutableListOf<SimpleDateKey?>()
        repeat(firstDayOfWeek) { cells.add(null) }
        for (day in 1..daysInMonth) {
            cells.add(SimpleDateKey(year, month, day))
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        return cells
    }

    fun buildWeekDays(anchor: SimpleDateKey): List<SimpleDateKey> {
        val cal = Calendar.getInstance().apply {
            set(anchor.year, anchor.month, anchor.dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
        }
        val result = mutableListOf<SimpleDateKey>()
        repeat(7) {
            result.add(
                SimpleDateKey(
                    year = cal.get(Calendar.YEAR),
                    month = cal.get(Calendar.MONTH),
                    dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
                )
            )
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return result
    }

    fun isHourInNightRange(currentHour: Int, startHour: Int, endHour: Int): Boolean {
        return if (startHour == endHour) {
            false
        } else if (startHour < endHour) {
            currentHour in startHour until endHour
        } else {
            currentHour >= startHour || currentHour < endHour
        }
    }

    fun parseTimeToMillisOnDate(dateMillis: Long, timeHHmm: String): Long {
        val parts = timeHHmm.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 9
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return Calendar.getInstance().apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
