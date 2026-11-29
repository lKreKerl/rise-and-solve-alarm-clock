package com.example.alarmnew.alarm

import java.util.Calendar
import java.util.TimeZone

internal fun Alarm.nextOccurrence(afterMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long {
    val date = Calendar.getInstance(timeZone).apply {
        timeInMillis = afterMillis
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    // Evaluate each date separately so a daylight-saving transition does not shift later alarms.
    repeat(8) {
        if (repeatDays.isEmpty() || repeatDays.any { it.calendarDay == date.get(Calendar.DAY_OF_WEEK) }) {
            val candidate = (date.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
            }.timeInMillis
            if (candidate > afterMillis) return candidate
        }
        date.add(Calendar.DAY_OF_MONTH, 1)
    }
    error("No next occurrence within a week")
}
