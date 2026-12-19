package com.ronald.syncclock.shared.timer

import kotlin.math.ceil

object TimerFormat {
    /** 65_000 → "1:05", 3_725_000 → "1:02:05". Rounds up so 0:00 means done. */
    fun clock(ms: Long): String {
        val total = ceil(ms / 1000.0).toLong().coerceAtLeast(0)
        val h = total / 3600
        val m = total % 3600 / 60
        val s = total % 60
        fun two(n: Long) = n.toString().padStart(2, '0')
        return if (h > 0) "$h:${two(m)}:${two(s)}" else "$m:${two(s)}"
    }

    /** 90 min → "1시간 30분", 45 s → "45초". */
    fun duration(ms: Long): String {
        val total = ms / 1000
        val h = total / 3600
        val m = total % 3600 / 60
        val s = total % 60
        val parts = buildList {
            if (h > 0) add("${h}시간")
            if (m > 0) add("${m}분")
            if (s > 0) add("${s}초")
        }
        return parts.joinToString(" ").ifEmpty { "0초" }
    }
}
