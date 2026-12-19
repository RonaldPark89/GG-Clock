package com.ronald.syncclock.shared.timer

import com.ronald.syncclock.shared.core.Lang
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

    /** 90 min → "1시간 30분" / "1 hr 30 min"; 45 s → "45초" / "45 sec". */
    fun duration(ms: Long, ko: Boolean = Lang.isKorean()): String {
        val total = ms / 1000
        val h = total / 3600
        val m = total % 3600 / 60
        val s = total % 60
        val parts = buildList {
            if (h > 0) add(if (ko) "${h}시간" else "$h hr")
            if (m > 0) add(if (ko) "${m}분" else "$m min")
            if (s > 0) add(if (ko) "${s}초" else "$s sec")
        }
        return parts.joinToString(" ").ifEmpty { if (ko) "0초" else "0 sec" }
    }
}
