package com.example.arenova

import com.example.arenova.data.model.parseOccupiedHours
import com.example.arenova.data.repository.BookingRepository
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

    @Test
    fun buildSlotDocumentId_normalizesFieldsConsistently() {
        assertEquals(
            "badminton_lapangan_1_01_jan_2026_15",
            BookingRepository.buildSlotDocumentId(
                sportType = "Badminton",
                courtName = "Lapangan 1",
                date = "01 Jan 2026",
                hour = 15
            )
        )
        assertEquals(
            "mini_soccer_lapangan_2_05_des_2026_09",
            BookingRepository.buildSlotDocumentId(
                sportType = " Mini Soccer ",
                courtName = "Lapangan 2",
                date = "05 Des 2026",
                hour = 9
            )
        )
    }
}
