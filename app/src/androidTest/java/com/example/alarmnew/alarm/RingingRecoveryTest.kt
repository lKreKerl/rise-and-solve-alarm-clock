package com.example.alarmnew.alarm

import android.app.NotificationManager
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import com.example.alarmnew.settings.AlarmSettingsRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RingingRecoveryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val store = RingingStore(context)
    private val settings = AlarmSettingsRepository(context)
    private val originalSettings = settings.load()
    private val controller = AlarmController(context)
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val trigger = System.currentTimeMillis() - 60_000L
    private val first = RingingAlarm(
        "test-first", trigger, 7, 15, true, listOf(AlarmTask.MAZE, AlarmTask.ADDITION),
        AlarmTaskSettings(
            selected = setOf(AlarmTask.ADDITION, AlarmTask.COLOR, AlarmTask.MAZE),
            randomCount = 2,
            options = mapOf(AlarmTask.MAZE to TaskOptions(TaskDifficulty.HARD, 2)),
        ),
        "content://test/alarm",
    )
    private val second = first.copy(id = "test-second", ringtoneUri = null)

    @Before fun setUp() {
        check(store.load().isEmpty() && RingingState.alarm.value == null)
    }

    @After fun cleanUp() {
        RingingState.clearMemory()
        store.save(emptyList())
        settings.save(originalSettings)
        for (id in listOf(first.id, second.id)) {
            controller.repository.find(id)?.let(controller::delete)
            manager.cancel("$id/$trigger", 2)
        }
    }

    @Test fun restoreKeepsChosenTasksQueueAndOriginalDeadline() {
        settings.save(originalSettings.copy(timeoutMinutes = 1))
        val before = SystemClock.elapsedRealtime()
        assertTrue(RingingState.enqueue(context, first))
        val active = requireNotNull(RingingState.alarm.value)
        assertTrue(active.deadlineElapsed in (before + 60_000)..(SystemClock.elapsedRealtime() + 60_000))
        assertFalse(RingingState.enqueue(context, second))
        assertFalse(RingingState.enqueue(context, second.copy(tasks = emptyList())))
        RingingState.clearMemory()
        settings.save(originalSettings.copy(timeoutMinutes = 5))
        RingingState.restore(context)
        assertEquals(active, RingingState.alarm.value)
        val next = requireNotNull(RingingState.advance(context))
        assertEquals(second, next.copy(deadlineElapsed = 0))
        assertTrue(next.deadlineElapsed >= before + 300_000)
        assertNull(RingingState.advance(context))
        assertTrue(store.load().isEmpty())
    }

    @Test fun overdueOneShotStopsAndRepeatingAlarmIsRescheduled() {
        val single = Alarm(first.id, 7, 15, emptySet(), scheduledAtMillis = trigger)
        val repeat = single.copy(id = second.id, repeatDays = AlarmDay.entries.toSet())
        controller.repository.save(single)
        controller.repository.save(repeat)
        controller.scheduleEnabled(onlyMissing = false)
        assertFalse(requireNotNull(controller.repository.find(first.id)).enabled)
        assertTrue(requireNotNull(controller.repository.find(second.id)?.scheduledAtMillis) > trigger)
        if (manager.areNotificationsEnabled()) {
            // Android can return from notify() before the notification becomes visible.
            val tag = "${first.id}/$trigger"
            val deadline = SystemClock.elapsedRealtime() + 5_000
            while (manager.activeNotifications.none { it.tag == tag } && SystemClock.elapsedRealtime() < deadline) {
                SystemClock.sleep(50)
            }
            assertTrue("Missing notification $tag", manager.activeNotifications.any { it.tag == tag })
        }
    }

    @Test fun snoozeIsConsumedOnlyOnce() {
        controller.repository.save(Alarm(first.id, 7, 15, emptySet(), enabled = false, snoozedUntilMillis = trigger))
        assertNotNull(controller.consume(first.id, trigger, snoozed = true))
        assertNull(controller.consume(first.id, trigger, snoozed = true))
    }
}
