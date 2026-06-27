package com.example.gym.core.util

expect fun currentTimeMillis(): Long

fun formatDuration(totalSeconds: Int): String {
    val secondsTotal = totalSeconds.coerceAtLeast(0)
    val minutes = secondsTotal / 60
    val seconds = secondsTotal % 60
    val minStr = if (minutes < 10) "0$minutes" else "$minutes"
    val secStr = if (seconds < 10) "0$seconds" else "$seconds"
    return "$minStr:$secStr"
}

expect fun toStartOfDayMillis(epochMillis: Long): Long

expect fun getYearAndMonth(epochMillis: Long): Pair<Int, Int>
expect fun getDaysInMonth(year: Int, month: Int): Int
expect fun getDayOfWeek(year: Int, month: Int, day: Int): Int
expect fun getEpochMillisForDay(year: Int, month: Int, day: Int): Long
