package com.example.alarmnew.alarm

import android.content.Context

internal class AlarmController(context: Context) {
    val repository = AlarmRepository(context.applicationContext)
    private val scheduler = AlarmScheduler(context.applicationContext)

    fun canSchedule() = scheduler.canSchedule()

    fun save(alarm: Alarm, afterMillis: Long = System.currentTimeMillis()) {
        val next = if (alarm.enabled && canSchedule()) alarm.nextOccurrence(afterMillis) else null
        repository.save(alarm.copy(scheduledAtMillis = next))
        if (next == null) {
            scheduler.cancel(alarm.id)
        } else if (!scheduler.schedule(alarm.id, next)) {
            repository.save(alarm.copy(scheduledAtMillis = null))
        }
    }

    fun delete(alarm: Alarm) {
        repository.delete(alarm)
        scheduler.cancel(alarm.id)
    }

    fun scheduleEnabled(onlyMissing: Boolean = true) {
        if (!canSchedule()) return
        repository.load()
            .filter { it.enabled && (!onlyMissing || it.scheduledAtMillis == null) }
            .forEach { save(it) }
    }

    fun consume(id: String, triggerAt: Long): RingingAlarm? {
        val alarm = repository.find(id) ?: return null
        val now = System.currentTimeMillis()
        if (!alarm.enabled || alarm.scheduledAtMillis != triggerAt || triggerAt > now) return null

        if (alarm.repeatDays.isEmpty()) {
            save(alarm.copy(enabled = false), afterMillis = now)
        } else {
            save(alarm, afterMillis = now)
        }
        return RingingAlarm(id, triggerAt, alarm.hour, alarm.minute)
    }
}
