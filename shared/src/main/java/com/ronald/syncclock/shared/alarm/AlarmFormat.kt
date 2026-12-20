package com.ronald.syncclock.shared.alarm

import com.ronald.syncclock.shared.core.Lang
import kotlin.math.ceil

/**
 * Display strings for alarms, in Korean or English. Kept in code rather than
 * resources so they're unit-testable and usable without a Context.
 */
object AlarmFormat {
    private val dayNamesKo = listOf("월", "화", "수", "목", "금", "토", "일")
    private val dayNamesEn = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val dayNamesLongKo = listOf("월요일", "화요일", "수요일", "목요일", "금요일", "토요일", "일요일")
    private val dayNamesLongEn = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    private val weekdays = setOf(1, 2, 3, 4, 5)
    private val weekend = setOf(6, 7)

    /** ISO day-of-week (1 = Monday) to a short name: "월" / "Mon". */
    fun dayName(isoDay: Int, ko: Boolean = Lang.isKorean()): String =
        (if (ko) dayNamesKo else dayNamesEn)[isoDay - 1]

    /** ISO day-of-week to a full name: "월요일" / "Monday". */
    fun dayNameLong(isoDay: Int, ko: Boolean = Lang.isKorean()): String =
        (if (ko) dayNamesLongKo else dayNamesLongEn)[isoDay - 1]

    /** 7:05 → "오전 7:05" / "7:05 AM"; 0:00 → "오전 12:00" / "12:00 AM". */
    fun time(hour: Int, minute: Int, ko: Boolean = Lang.isKorean()): String {
        val h = (hour % 12).let { if (it == 0) 12 else it }
        val clock = "$h:${minute.toString().padStart(2, '0')}"
        val am = hour < 12
        return if (ko) "${if (am) "오전" else "오후"} $clock" else "$clock ${if (am) "AM" else "PM"}"
    }

    fun repeat(days: Set<Int>, ko: Boolean = Lang.isKorean()): String = when {
        days.isEmpty() -> if (ko) "한 번" else "Once"
        days.size == 7 -> if (ko) "매일" else "Every day"
        days == weekdays -> if (ko) "평일" else "Weekdays"
        days == weekend -> if (ko) "주말" else "Weekends"
        else -> compressDays(days.sorted(), ko)
    }

    /** Runs of three or more days become a range: {1,3,4,5} → "Mon, Wed–Fri". */
    private fun compressDays(sorted: List<Int>, ko: Boolean): String {
        val parts = mutableListOf<String>()
        var i = 0
        while (i < sorted.size) {
            var j = i
            while (j + 1 < sorted.size && sorted[j + 1] == sorted[j] + 1) j++
            if (j - i >= 2) {
                parts += "${dayName(sorted[i], ko)}–${dayName(sorted[j], ko)}"
            } else {
                (i..j).forEach { parts += dayName(sorted[it], ko) }
            }
            i = j + 1
        }
        return parts.joinToString(", ")
    }

    /** "8시간 30분 후에 울립니다" / "Rings in 8 hr 30 min". */
    fun untilRing(fromMs: Long, toMs: Long, ko: Boolean = Lang.isKorean()): String {
        val totalMinutes = ceil((toMs - fromMs) / 60_000.0).toLong()
        if (totalMinutes < 1) return if (ko) "1분 이내에 울립니다" else "Rings in under a minute"
        val days = totalMinutes / (24 * 60)
        val hours = totalMinutes % (24 * 60) / 60
        val minutes = totalMinutes % 60
        val parts = buildList {
            if (days > 0) add(if (ko) "${days}일" else "$days d")
            if (hours > 0) add(if (ko) "${hours}시간" else "$hours hr")
            if (minutes > 0) add(if (ko) "${minutes}분" else "$minutes min")
        }.joinToString(" ")
        return if (ko) "$parts 후에 울립니다" else "Rings in $parts"
    }
}
