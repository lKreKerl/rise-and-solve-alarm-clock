package com.example.alarmnew.alarm

import android.content.Context
import android.os.SystemClock
import com.example.alarmnew.settings.AlarmSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal const val CHALLENGE_INACTIVITY_MILLIS = 15_000L

internal data class RingingAlarm(
    val id: String,
    val triggerAt: Long,
    val hour: Int,
    val minute: Int,
    val snoozeEnabled: Boolean,
    val tasks: List<AlarmTask>,
    val taskSettings: AlarmTaskSettings,
    val ringtoneUri: String?,
    val deadlineElapsed: Long = 0,
)

internal object RingingState {
    private val current = MutableStateFlow<RingingAlarm?>(null)
    private val queued = ArrayDeque<RingingAlarm>()
    val alarm = current.asStateFlow()

    fun restore(context: Context) {
        if (current.value != null) return
        val saved = RingingStore(context).load()
        if (saved.isEmpty()) return
        current.value = saved.first()
        queued.addAll(saved.drop(1))
    }

    fun enqueue(context: Context, alarm: RingingAlarm): Boolean {
        val startService = current.value == null
        restore(context)
        val active = current.value
        if (active == null) {
            current.value = alarm.withDeadline(context)
        } else if (!active.sameEvent(alarm) && queued.none { it.sameEvent(alarm) }) {
            queued.addLast(alarm)
        }
        persist(context)
        return startService
    }

    fun advance(context: Context): RingingAlarm? {
        current.value = queued.removeFirstOrNull()?.withDeadline(context)
        persist(context)
        return current.value
    }

    private fun persist(context: Context) {
        RingingStore(context).save(listOfNotNull(current.value) + queued)
    }

    private fun RingingAlarm.withDeadline(context: Context): RingingAlarm {
        val minutes = AlarmSettingsRepository(context).load().timeoutMinutes
        return copy(deadlineElapsed = SystemClock.elapsedRealtime() + minutes * 60_000L)
    }

    private fun RingingAlarm.sameEvent(other: RingingAlarm) = id == other.id && triggerAt == other.triggerAt

    fun clearMemory() {
        queued.clear()
        current.value = null
    }
}
