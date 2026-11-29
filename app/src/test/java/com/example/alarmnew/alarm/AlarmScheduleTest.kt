package com.example.alarmnew.alarm

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class AlarmScheduleTest {
    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun oneShotUsesTodayWhileItsTimeIsStillAhead() {
        val alarm = Alarm("once", 7, 15, emptySet())
        assertEquals(date(utc, 10, 7, 15), alarm.nextOccurrence(date(utc, 10, 7, 13), utc))
        assertEquals(date(utc, 11, 7, 15), alarm.nextOccurrence(date(utc, 10, 7, 15), utc))
    }

    @Test
    fun weeklyAlarmNeverRepeatsTheOccurrenceBeingConsumed() {
        val alarm = Alarm("weekly", 7, 15, setOf(AlarmDay.TUESDAY))
        assertEquals(date(utc, 17, 7, 15), alarm.nextOccurrence(date(utc, 10, 7, 15), utc))
    }

    @Test
    fun repeatingAlarmKeepsWallClockTimeAcrossDaylightSavingChange() {
        val newYork = TimeZone.getTimeZone("America/New_York")
        val alarm = Alarm("weekend", 7, 15, setOf(AlarmDay.SUNDAY))
        assertEquals(date(newYork, 8, 7, 15), alarm.nextOccurrence(date(newYork, 7, 7, 15), newYork))
    }

    private fun date(timeZone: TimeZone, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(timeZone).apply {
            clear()
            set(2026, Calendar.MARCH, day, hour, minute)
        }.timeInMillis
}
