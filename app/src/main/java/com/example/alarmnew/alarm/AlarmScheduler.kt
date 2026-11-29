package com.example.alarmnew.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.alarmnew.MainActivity

internal class AlarmScheduler(private val context: Context) {
    private val manager = context.getSystemService(AlarmManager::class.java)

    fun canSchedule() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()

    fun schedule(id: String, triggerAt: Long, snoozed: Boolean = false): Boolean {
        val showAlarm = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val operation = PendingIntent.getBroadcast(
            context,
            0,
            triggerIntent(id, snoozed).putExtra(AlarmReceiver.EXTRA_TRIGGER_AT, triggerAt),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return try {
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showAlarm), operation)
            true
        } catch (exception: SecurityException) {
            operation.cancel()
            Log.w("AlarmScheduler", "Android rejected an exact alarm", exception)
            false
        }
    }

    fun cancel(id: String, snoozed: Boolean = false) {
        val operation = PendingIntent.getBroadcast(
            context, 0, triggerIntent(id, snoozed), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        manager.cancel(operation)
        operation.cancel()
    }

    private fun triggerIntent(id: String, snoozed: Boolean) = Intent(context, AlarmReceiver::class.java).apply {
        action = if (snoozed) AlarmReceiver.ACTION_RING_SNOOZED else AlarmReceiver.ACTION_RING
        data = Uri.Builder().scheme("alarmnew").authority("schedule").appendPath(id).build()
    }
}
