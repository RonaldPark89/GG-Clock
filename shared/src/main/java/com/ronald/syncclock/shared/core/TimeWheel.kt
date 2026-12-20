package com.ronald.syncclock.shared.core

/**
 * Model for the time wheel used to set both timers and alarms, on the phone
 * and the watch. A wheel is a few numeric columns; the UI draws them and
 * calls [step] as the crown turns or a column is swiped.
 */
data class WheelSlot(val value: Int, val range: IntRange, val label: String)

object WheelMath {
    /** Moves [value] by [delta] within [range], wrapping around at the ends. */
    fun step(value: Int, delta: Int, range: IntRange): Int {
        val size = range.last - range.first + 1
        return range.first + Math.floorMod(value - range.first + delta, size)
    }

    /** 24-hour hour → (1..12, isPm). */
    fun to12h(hour24: Int): Pair<Int, Boolean> = ((hour24 + 11) % 12 + 1) to (hour24 >= 12)

    /** (1..12, isPm) → 24-hour hour. */
    fun to24h(hour12: Int, pm: Boolean): Int = hour12 % 12 + if (pm) 12 else 0

    /** Splits a duration into (hours, minutes, seconds), capped at 23:59:59. */
    fun hms(totalSeconds: Long): Triple<Int, Int, Int> {
        val t = totalSeconds.coerceIn(0, 23 * 3600 + 59 * 60 + 59L)
        return Triple((t / 3600).toInt(), (t % 3600 / 60).toInt(), (t % 60).toInt())
    }

    fun seconds(h: Int, m: Int, s: Int): Long = h * 3600L + m * 60L + s
}
