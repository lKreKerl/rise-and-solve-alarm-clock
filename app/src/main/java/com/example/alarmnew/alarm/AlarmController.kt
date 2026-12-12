package com.example.alarmnew.alarm

import android.content.Context
import com.example.alarmnew.settings.AlarmSettingsRepository
import java.util.concurrent.TimeUnit

internal class AlarmController(context: Context) {
    val repository = AlarmRepository(context.applicationContext)
    private val missed = MissedAlarms(context.applicationContext)
    private val scheduler = AlarmScheduler(context.applicationContext)
    private val settings = AlarmSettingsRepository(context.applicationContext)

    fun canSchedule() = scheduler.canSchedule()

    fun save(alarm: Alarm): Alarm {
        scheduler.cancel(alarm.id, snoozed = true)
        return scheduleRegular(alarm.copy(snoozedUntilMillis = null), System.currentTimeMillis())
    }

    private fun scheduleRegular(alarm: Alarm, afterMillis: Long): Alarm {
        val next = if (alarm.enabled && canSchedule()) alarm.nextOccurrence(afterMillis) else null
        val updated = alarm.copy(scheduledAtMillis = next)
        repository.save(updated)
        if (next == null) {
            scheduler.cancel(alarm.id)
        } else if (!scheduler.schedule(alarm.id, next)) {
            return updated.copy(scheduledAtMillis = null).also(repository::save)
        }
        return updated
    }

    fun delete(alarm: Alarm) {
        repository.delete(alarm)
        scheduler.cancel(alarm.id)
        scheduler.cancel(alarm.id, snoozed = true)
    }

    fun scheduleEnabled(onlyMissing: Boolean = true) {
        if (!canSchedule()) return
        val now = System.currentTimeMillis()
        repository.load().forEach { alarm ->
            val trigger = alarm.scheduledAtMillis
            val overdue = !onlyMissing && alarm.enabled && trigger != null && trigger <= now
            if (overdue) missed.show(alarm.id, requireNotNull(trigger))
            val updated = when {
                overdue && alarm.repeatDays.isEmpty() -> scheduleRegular(alarm.copy(enabled = false), now)
                alarm.enabled && (!onlyMissing || trigger == null) -> scheduleRegular(alarm, now)
                else -> alarm
            }
            if (!onlyMissing) {
                updated.snoozedUntilMillis?.let { until ->
                    if (until > now) {
                        scheduleSnooze(updated, until)
                    } else {
                        missed.show(updated.id, until)
                        scheduler.cancel(updated.id, snoozed = true)
                        repository.save(updated.copy(snoozedUntilMillis = null))
                    }
                }
            }
        }
    }

    fun snooze(ringing: RingingAlarm): Boolean {
        val alarm = repository.find(ringing.id) ?: return false
        if (!alarm.snoozeEnabled || !canSchedule()) return false
        return scheduleSnooze(alarm, System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(5))
    }

    private fun scheduleSnooze(alarm: Alarm, until: Long): Boolean {
        repository.save(alarm.copy(snoozedUntilMillis = until))
        if (scheduler.schedule(alarm.id, until, snoozed = true)) return true
        repository.save(alarm.copy(snoozedUntilMillis = null))
        return false
    }

    fun consume(id: String, triggerAt: Long, snoozed: Boolean): RingingAlarm? {
        val alarm = repository.find(id) ?: return null
        val now = System.currentTimeMillis()
        if (triggerAt > now) return null

        if (snoozed) {
            if (!alarm.snoozeEnabled || alarm.snoozedUntilMillis != triggerAt) return null
            repository.save(alarm.copy(snoozedUntilMillis = null))
        } else {
            if (!alarm.enabled || alarm.scheduledAtMillis != triggerAt) return null
            scheduleRegular(alarm.copy(enabled = alarm.repeatDays.isNotEmpty()), now)
        }
        return RingingAlarm(
            id = id,
            triggerAt = triggerAt,
            hour = alarm.hour,
            minute = alarm.minute,
            snoozeEnabled = alarm.snoozeEnabled,
            tasks = alarm.tasks.chooseTasks(),
            taskSettings = alarm.tasks,
            ringtoneUri = alarm.ringtoneUri ?: settings.load().ringtoneUri,
        )
    }
}
