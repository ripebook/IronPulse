package com.example.gym.core.util

import kotlin.test.Test
import kotlin.test.assertEquals

class TimeUtilsTest {
    @Test
    fun reportsShortAndLeapMonthsCorrectly() {
        assertEquals(28, getDaysInMonth(2023, 2))
        assertEquals(29, getDaysInMonth(2024, 2))
        assertEquals(30, getDaysInMonth(2024, 4))
        assertEquals(31, getDaysInMonth(2024, 1))
    }

    @Test
    fun clampsAnInvalidDayInsideTheRequestedMonth() {
        val epoch = getEpochMillisForDay(2024, 2, 31)

        assertEquals(2024 to 2, getYearAndMonth(epoch))
    }
}
