package com.hlc.kmpapp.auth.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class DeletionDateTest {
    private val hour = 3_600_000L

    /** 2026-12-22 00:00 UTC。 */
    private val dec22 = 1_797_897_600_000L

    @Test
    fun fifteenDaysAfterTheSubmissionDay() {
        assertEquals("06 Jan 2027", DeletionDate.format(dec22 + 10 * hour, utcOffsetMillis = 0))
        assertEquals("06 Jan 2027", DeletionDate.format(dec22, utcOffsetMillis = 0))
        assertEquals("06 Jan 2027", DeletionDate.format(dec22 + 24 * hour - 1, utcOffsetMillis = 0))
    }

    @Test
    fun theDayIsTheOneOnTheDevicesCalendar() {
        val lateEvening = dec22 + 20 * hour
        assertEquals("07 Jan 2027", DeletionDate.format(lateEvening, utcOffsetMillis = 8 * hour), "东八区已经是 23 日")
        assertEquals("05 Jan 2027", DeletionDate.format(dec22 + 2 * hour, utcOffsetMillis = -5 * hour), "西五区还是 21 日")
    }

    @Test
    fun monthEndsAndLeapYears() {
        val day = 24 * hour
        assertEquals("16 Jan 1970", DeletionDate.format(0, 0))
        assertEquals("29 Feb 2028", DeletionDate.format(dec22 + 419 * day, 0), "2028-02-14 提交")
        assertEquals("01 Mar 2027", DeletionDate.format(dec22 + 54 * day, 0), "2027-02-14 提交")
    }
}
