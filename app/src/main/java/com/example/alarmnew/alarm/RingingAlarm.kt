package com.example.alarmnew.alarm

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class RingingAlarm(
    val id: String,
    val triggerAt: Long,
    val hour: Int,
    val minute: Int,
    val snoozeEnabled: Boolean,
    val tasks: List<AlarmTask>,
    val taskSettings: AlarmTaskSettings,
    val ringtoneUri: String?,
)

internal object RingingState {
    private val current = MutableStateFlow<RingingAlarm?>(null)
    private val queued = ArrayDeque<RingingAlarm>()
    val alarm = current.asStateFlow()

    fun enqueue(alarm: RingingAlarm): Boolean {
        val active = current.value
        if (active == null) {
            current.value = alarm
            return true
        }
        if (alarm != active && alarm !in queued) queued.addLast(alarm)
        return false
    }

    fun advance(): RingingAlarm? {
        val next = queued.removeFirstOrNull()
        current.value = next
        return next
    }

    fun clearIfCurrent(alarm: RingingAlarm?) {
        if (current.value != alarm) return
        queued.clear()
        current.value = null
    }
}
