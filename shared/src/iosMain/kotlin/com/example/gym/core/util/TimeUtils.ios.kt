package com.example.gym.core.util

import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.dateWithTimeIntervalSince1970
import kotlinx.cinterop.useContents
import kotlinx.cinterop.ExperimentalForeignApi

actual fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

actual fun toStartOfDayMillis(epochMillis: Long): Long {
    val date = NSDate.dateWithTimeIntervalSince1970(epochMillis / 1000.0)
    val calendar = NSCalendar.currentCalendar
    val components = calendar.components(
        NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay,
        date
    )
    val startOfDay = calendar.dateFromComponents(components)
    return ((startOfDay?.timeIntervalSince1970 ?: (epochMillis / 1000.0)) * 1000).toLong()
}

actual fun getYearAndMonth(epochMillis: Long): Pair<Int, Int> {
    val date = NSDate.dateWithTimeIntervalSince1970(epochMillis / 1000.0)
    val calendar = NSCalendar.currentCalendar
    val components = calendar.components(
        platform.Foundation.NSCalendarUnitYear or platform.Foundation.NSCalendarUnitMonth,
        date
    )
    return Pair(components.year.toInt(), components.month.toInt())
}

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
actual fun getDaysInMonth(year: Int, month: Int): Int {
    val calendar = NSCalendar.currentCalendar
    val components = platform.Foundation.NSDateComponents().apply {
        this.year = year.toLong()
        this.month = month.toLong()
        this.day = 1
    }
    val date = calendar.dateFromComponents(components) ?: return 30
    val range = calendar.rangeOfUnit(
        platform.Foundation.NSCalendarUnitDay,
        inUnit = platform.Foundation.NSCalendarUnitMonth,
        forDate = date
    )
    return range.useContents { length.toInt() }
}

actual fun getDayOfWeek(year: Int, month: Int, day: Int): Int {
    val calendar = NSCalendar.currentCalendar
    val safeMonth = month.coerceIn(1, 12)
    val safeDay = day.coerceIn(1, getDaysInMonth(year, safeMonth))
    val components = platform.Foundation.NSDateComponents().apply {
        this.year = year.toLong()
        this.month = safeMonth.toLong()
        this.day = safeDay.toLong()
    }
    val date = calendar.dateFromComponents(components) ?: return 1
    val dayOfWeek = calendar.component(platform.Foundation.NSCalendarUnitWeekday, fromDate = date).toInt()
    return when (dayOfWeek) {
        2 -> 1 
        3 -> 2 
        4 -> 3 
        5 -> 4 
        6 -> 5 
        7 -> 6 
        1 -> 7 
        else -> 1
    }
}

actual fun getEpochMillisForDay(year: Int, month: Int, day: Int): Long {
    val calendar = NSCalendar.currentCalendar
    val safeMonth = month.coerceIn(1, 12)
    val safeDay = day.coerceIn(1, getDaysInMonth(year, safeMonth))
    val components = platform.Foundation.NSDateComponents().apply {
        this.year = year.toLong()
        this.month = safeMonth.toLong()
        this.day = safeDay.toLong()
        this.hour = 0
        this.minute = 0
        this.second = 0
    }
    val date = calendar.dateFromComponents(components) ?: return 0L
    return (date.timeIntervalSince1970 * 1000).toLong()
}
