package com.example.util

import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

object DateUtils {

    val arabicMonths = listOf(
        "يناير",
        "فبراير",
        "مارس",
        "أبريل",
        "مايو",
        "يونيو",
        "يوليو",
        "أغسطس",
        "سبتمبر",
        "أكتوبر",
        "نوفمبر",
        "ديسمبر"
    )

    val arabicMonthsShort = listOf(
        "ينا",
        "فبر",
        "مار",
        "أبر",
        "ماي",
        "يون",
        "يول",
        "أغس",
        "سبت",
        "أكت",
        "نوف",
        "ديس"
    )

    fun todayKey(): Int {
        val cal = Calendar.getInstance()
        return makeDateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun currentYearMonth(): Int {
        val cal = Calendar.getInstance()
        return makeYearMonth(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun makeDateKey(year: Int, month1Based: Int, day: Int): Int {
        return year * 10000 + month1Based * 100 + day
    }

    fun makeYearMonth(year: Int, month1Based: Int): Int {
        return year * 100 + month1Based
    }

    fun yearOfDate(dateKey: Int): Int = dateKey / 10000
    fun monthOfDate(dateKey: Int): Int = (dateKey / 100) % 100
    fun dayOfDate(dateKey: Int): Int = dateKey % 100
    fun yearMonthOfDate(dateKey: Int): Int = dateKey / 100

    fun yearOfYm(yearMonth: Int): Int = yearMonth / 100
    fun monthOfYm(yearMonth: Int): Int = yearMonth % 100

    fun shiftYearMonth(yearMonth: Int, deltaMonths: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(yearOfYm(yearMonth), monthOfYm(yearMonth) - 1, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return makeYearMonth(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun clampDayInMonth(year: Int, month1Based: Int, day: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month1Based - 1, 1)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return day.coerceIn(1, maxDay)
    }

    fun addDays(dateKey: Int, days: Int): Int {
        val cal = toCalendar(dateKey)
        cal.add(Calendar.DAY_OF_MONTH, days)
        return makeDateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun addMonths(dateKey: Int, months: Int): Int {
        val startDay = dayOfDate(dateKey)
        val cal = Calendar.getInstance().apply {
            clear()
            set(yearOfDate(dateKey), monthOfDate(dateKey) - 1, 1)
            add(Calendar.MONTH, months)
        }
        val targetYear = cal.get(Calendar.YEAR)
        val targetMonth = cal.get(Calendar.MONTH) + 1
        val clampedDay = clampDayInMonth(targetYear, targetMonth, startDay)
        return makeDateKey(targetYear, targetMonth, clampedDay)
    }

    fun daysBetween(fromDateKey: Int, toDateKey: Int): Int {
        val fromMs = toUtcMidnightMillis(fromDateKey)
        val toMs = toUtcMidnightMillis(toDateKey)
        return ((toMs - fromMs).toDouble() / 86_400_000.0).roundToLong().toInt()
    }

    fun toCalendar(dateKey: Int): Calendar {
        return Calendar.getInstance().apply {
            clear()
            set(yearOfDate(dateKey), monthOfDate(dateKey) - 1, dayOfDate(dateKey))
        }
    }

    fun toUtcMidnightMillis(dateKey: Int): Long {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(yearOfDate(dateKey), monthOfDate(dateKey) - 1, dayOfDate(dateKey))
        }
        return cal.timeInMillis
    }

    fun fromUtcMillis(millis: Long): Int {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = millis
        }
        return makeDateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun dateKeyFromLocalMillis(millis: Long): Int {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
        }
        return makeDateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatMonthYear(yearMonth: Int): String {
        val m = (monthOfYm(yearMonth) - 1).coerceIn(0, 11)
        return "${arabicMonths[m]} ${yearOfYm(yearMonth)}"
    }

    fun formatMonthShort(yearMonth: Int): String {
        val m = (monthOfYm(yearMonth) - 1).coerceIn(0, 11)
        return arabicMonthsShort[m]
    }

    fun formatDateArabic(dateKey: Int): String {
        val d = dayOfDate(dateKey)
        val m = (monthOfDate(dateKey) - 1).coerceIn(0, 11)
        val y = yearOfDate(dateKey)
        return "$d ${arabicMonths[m]} $y"
    }

    fun formatDateIso(dateKey: Int): String {
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            yearOfDate(dateKey),
            monthOfDate(dateKey),
            dayOfDate(dateKey)
        )
    }

    fun relativeDueLabel(dueDateKey: Int, today: Int = todayKey()): String {
        val diff = daysBetween(today, dueDateKey)
        return when {
            diff < -1 -> "متأخر ${-diff} يوم"
            diff == -1 -> "متأخر يوم واحد"
            diff == 0 -> "مستحق اليوم"
            diff == 1 -> "مستحق غدًا"
            diff <= 7 -> "بعد $diff أيام"
            else -> formatDateArabic(dueDateKey)
        }
    }
}
