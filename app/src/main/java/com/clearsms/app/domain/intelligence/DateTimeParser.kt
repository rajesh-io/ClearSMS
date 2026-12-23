package com.clearsms.app.domain.intelligence

import java.util.Calendar
import java.util.Locale

/**
 * Deterministic local date/time parser supporting common Indian SMS formats:
 * - 25-Dec-2026 / 25 Dec 2026 / 25-12-2026 / 25/12/26
 * - Relative: today, tomorrow
 * - Optional time: at 10:30 AM, 14:45 hrs
 */
object DateTimeParser {

    private val monthNames = mapOf(
        "jan" to 0, "january" to 0,
        "feb" to 1, "february" to 1,
        "mar" to 2, "march" to 2,
        "apr" to 3, "april" to 3,
        "may" to 4,
        "jun" to 5, "june" to 5,
        "jul" to 6, "july" to 6,
        "aug" to 7, "august" to 7,
        "sep" to 8, "sept" to 8, "september" to 8,
        "oct" to 9, "october" to 9,
        "nov" to 10, "november" to 10,
        "dec" to 11, "december" to 11
    )

    private val dmyTextRegex = Regex(
        """\b(\d{1,2})[\s\-/]+(jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*[\s\-/,]*(\d{2,4})?\b""",
        RegexOption.IGNORE_CASE
    )

    private val dmyNumericRegex = Regex(
        """\b(\d{1,2})[\-/](\d{1,2})[\-/](\d{2,4})\b"""
    )

    private val timeRegex = Regex(
        """\b(\d{1,2}):(\d{2})\s*(am|pm|hrs)?\b""",
        RegexOption.IGNORE_CASE
    )

    fun extractTimestamp(text: String, referenceTimeMillis: Long = System.currentTimeMillis()): Long? {
        val baseCal = Calendar.getInstance().apply { timeInMillis = referenceTimeMillis }
        var day: Int? = null
        var month: Int? = null
        var year: Int? = null

        val lower = text.lowercase(Locale.ROOT)
        when {
            lower.contains("tomorrow") -> {
                baseCal.add(Calendar.DAY_OF_YEAR, 1)
                day = baseCal.get(Calendar.DAY_OF_MONTH)
                month = baseCal.get(Calendar.MONTH)
                year = baseCal.get(Calendar.YEAR)
            }
            lower.contains("today") -> {
                day = baseCal.get(Calendar.DAY_OF_MONTH)
                month = baseCal.get(Calendar.MONTH)
                year = baseCal.get(Calendar.YEAR)
            }
        }

        if (day == null) {
            dmyTextRegex.find(text)?.let { m ->
                val d = m.groupValues[1].toIntOrNull() ?: return@let
                val monStr = m.groupValues[2].lowercase(Locale.ROOT)
                val mon = monthNames[monStr] ?: return@let
                val rawYear = m.groupValues[3].toIntOrNull()
                val y = normalizeYear(rawYear, baseCal.get(Calendar.YEAR))
                if (isValidDate(d, mon, y)) {
                    day = d; month = mon; year = y
                }
            }
        }

        if (day == null) {
            dmyNumericRegex.find(text)?.let { m ->
                val d = m.groupValues[1].toIntOrNull() ?: return@let
                val mon = (m.groupValues[2].toIntOrNull() ?: return@let) - 1
                val rawYear = m.groupValues[3].toIntOrNull()
                val y = normalizeYear(rawYear, baseCal.get(Calendar.YEAR))
                if (isValidDate(d, mon, y)) {
                    day = d; month = mon; year = y
                }
            }
        }

        if (day == null || month == null || year == null) return null

        val result = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year!!)
            set(Calendar.MONTH, month!!)
            set(Calendar.DAY_OF_MONTH, day!!)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        timeRegex.find(text)?.let { tm ->
            var hour = tm.groupValues[1].toIntOrNull() ?: return@let
            val minute = tm.groupValues[2].toIntOrNull() ?: return@let
            val amPm = tm.groupValues[3].lowercase(Locale.ROOT)
            if (amPm == "pm" && hour in 1..11) hour += 12
            if (amPm == "am" && hour == 12) hour = 0
            if (hour in 0..23 && minute in 0..59) {
                result.set(Calendar.HOUR_OF_DAY, hour)
                result.set(Calendar.MINUTE, minute)
            }
        }

        return result.timeInMillis
    }

    private fun normalizeYear(raw: Int?, currentYear: Int): Int {
        return when {
            raw == null -> currentYear
            raw < 100 -> 2000 + raw
            raw in 2000..2100 -> raw
            else -> currentYear
        }
    }

    private fun isValidDate(day: Int, monthZeroBased: Int, year: Int): Boolean {
        if (monthZeroBased !in 0..11 || day !in 1..31 || year !in 2000..2100) return false
        val cal = Calendar.getInstance().apply {
            isLenient = false
            clear()
            set(year, monthZeroBased, day)
        }
        return runCatching { cal.timeInMillis }.isSuccess
    }
}
