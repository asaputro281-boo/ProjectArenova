package com.example.arenova

import com.example.arenova.data.model.parseOccupiedHours
import org.junit.Assert.assertEquals
import org.junit.Test

class BookingScheduleUnitTest {

    @Test
    fun parseOccupiedHours_singleHourDotFormat_returnsSingleHour() {
        assertEquals(setOf(15), parseOccupiedHours("15.00–16.00"))
    }

    @Test
    fun parseOccupiedHours_multiHourWibFormat_returnsAllCoveredHours() {
        assertEquals(setOf(14, 15, 16), parseOccupiedHours("14.00–17.00 WIB"))
    }

    @Test
    fun parseOccupiedHours_colonFormat_returnsAllCoveredHours() {
        assertEquals(setOf(9, 10), parseOccupiedHours("09:00 - 11:00 WIB"))
    }

    @Test
    fun parseOccupiedHours_blankOrInvalid_returnsEmptySet() {
        assertEquals(emptySet<Int>(), parseOccupiedHours(""))
    }
}
