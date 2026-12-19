package com.ronald.syncclock.shared.alarm

import kotlin.math.ceil

/** Korean display strings for alarms. */
object AlarmFormat {
    private val dayNames = listOf("월", "화", "수", "목", "금", "토", "일")
    private val weekdays = setOf(1, 2, 3, 4, 5)
    private val weekend = setOf(6, 7)

    /** ISO day-of-week (1 = Monday) to a one-letter name. */
    fun dayName(isoDay: Int): String = dayNames[isoDay - 1]

    /** 7:05 → "오전 7:05", 0:00 → "오전 12:00", 13:30 → "오후 1:30". */
    fun time(hour: Int, minute: Int): String {
        val period = if (hour < 12) "오전" else "오후"
        val h = (hour % 12).let { if (it == 0) 12 else it }
        return "$period $h:${minute.toString().padStart(2, '0')}"
    }

    fun repeat(days: Set<Int>): String = when {
        days.isEmpty() -> "한 번"
        days.size == 7 -> "매일"
        days == weekdays -> "평일"
        days == weekend -> "주말"
        else -> days.sorted().joinToString(", ") { dayName(it) }
    }

    /** "8시간 30분 후에 울립니다" */
    fun untilRing(fromMs: Long, toMs: Long): String {
        val totalMinutes = ceil((toMs - fromMs) / 60_000.0).toLong()
        if (totalMinutes < 1) return "1분 이내에 울립니다"
        val days = totalMinutes / (24 * 60)
        val hours = totalMinutes % (24 * 60) / 60
        val minutes = totalMinutes % 60
        val parts = buildList {
            if (days > 0) add("${days}일")
            if (hours > 0) add("${hours}시간")
            if (minutes > 0) add("${minutes}분")
        }
        return "${parts.joinToString(" ")} 후에 울립니다"
    }
}
