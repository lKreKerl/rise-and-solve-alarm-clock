package com.example.alarmnew.alarm

import java.util.Calendar

internal data class Alarm(
    val id: String,
    val hour: Int,
    val minute: Int,
    val repeatDays: Set<AlarmDay>,
    val enabled: Boolean = true,
    val scheduledAtMillis: Long? = null,
    val snoozeEnabled: Boolean = true,
    val snoozedUntilMillis: Long? = null,
    val tasks: AlarmTaskSettings = AlarmTaskSettings(),
    val ringtoneUri: String? = null,
)

internal enum class AlarmDay(val calendarDay: Int) {
    MONDAY(Calendar.MONDAY),
    TUESDAY(Calendar.TUESDAY),
    WEDNESDAY(Calendar.WEDNESDAY),
    THURSDAY(Calendar.THURSDAY),
    FRIDAY(Calendar.FRIDAY),
    SATURDAY(Calendar.SATURDAY),
    SUNDAY(Calendar.SUNDAY),
}
