package com.example.alarmnew.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val controller = AlarmController(context)
        // Elapsed time resets at reboot. An interrupted alarm cannot keep its old deadline.
        if (intent.action == Intent.ACTION_LOCKED_BOOT_COMPLETED || intent.action == Intent.ACTION_BOOT_COMPLETED) {
            if (RingingState.alarm.value == null) {
                RingingStore(context).markInterruptedAsMissed()
            }
        }
        when (intent.action) {
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                controller.scheduleEnabled(onlyMissing = false)
            }

            ACTION_RING, ACTION_RING_SNOOZED -> {
                val id = intent.data?.lastPathSegment ?: return
                val triggerAt = intent.getLongExtra(EXTRA_TRIGGER_AT, -1)
                val alarm = controller.consume(id, triggerAt, snoozed = intent.action == ACTION_RING_SNOOZED) ?: return
                try {
                    RingingService.start(context, alarm)
                } catch (exception: IllegalStateException) {
                    Log.e("AlarmReceiver", "Android could not start the alarm", exception)
                }
            }
        }
    }

    internal companion object {
        const val ACTION_RING = "com.example.alarmnew.action.RING"
        const val ACTION_RING_SNOOZED = "com.example.alarmnew.action.RING_SNOOZED"
        const val EXTRA_TRIGGER_AT = "triggerAt"
    }
}
