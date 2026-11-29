package com.example.alarmnew.alarm

internal data class Alarm(
    val id: String,
    val hour: Int,
    val minute: Int,
    val repeatDays: Set<AlarmDay>,
    val enabled: Boolean = true,
)

internal enum class AlarmDay {
    MONDAY,
    TUESDAY,
    WEDNESDAY,
    THURSDAY,
    FRIDAY,
    SATURDAY,
    SUNDAY,
}
