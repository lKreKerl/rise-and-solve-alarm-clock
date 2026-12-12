package com.example.alarmnew.alarm

import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.alarmnew.R
import com.example.alarmnew.settings.AlarmSettingsRepository
import com.example.alarmnew.ui.RingingChallenges
import com.example.alarmnew.ui.theme.AlarmNewTheme
import com.example.alarmnew.ui.theme.alarmScreenColor
import com.example.alarmnew.ui.theme.glassSection

class RingingActivity : ComponentActivity() {
    private val settings by lazy { AlarmSettingsRepository(applicationContext).load() }
    private var lastTouchEventTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        setContent {
            val alarm by RingingState.alarm.collectAsState()
            val current = alarm
            if (current == null) {
                LaunchedEffect(Unit) { finish() }
            } else {
                AlarmNewTheme(mode = settings.theme, accent = settings.accent, style = settings.style) {
                    key(current.id, current.triggerAt) {
                        LaunchedEffect(Unit) {
                            if (current.tasks.isNotEmpty()) RingingService.challengeShown(this@RingingActivity, current)
                        }
                        RingingScreen(
                            current,
                            onDismiss = { RingingService.dismiss(this, current, tasksCompleted = current.tasks.isNotEmpty()) },
                            onSnooze = { RingingService.snooze(this, current) },
                            onChallengeInput = { RingingService.challengeTouched(this, current) },
                        )
                    }
                }
            }
        }
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        val alarm = RingingState.alarm.value
        if (alarm != null && alarm.tasks.isNotEmpty()) {
            val refresh = when (event.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP,
                MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_POINTER_UP -> true
                MotionEvent.ACTION_MOVE -> event.eventTime - lastTouchEventTime >= 250L
                else -> false
            }
            if (refresh) {
                lastTouchEventTime = event.eventTime
                RingingService.challengeTouched(this, alarm)
            }
        }
        return super.dispatchTouchEvent(event)
    }
}

@Composable
private fun RingingScreen(alarm: RingingAlarm, onDismiss: () -> Unit, onSnooze: () -> Unit, onChallengeInput: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = alarmScreenColor(MaterialTheme.colorScheme.surface),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).glassSection(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text(stringResource(R.string.ringing_title), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.alarm_time_format, alarm.hour, alarm.minute),
                    style = MaterialTheme.typography.displayLarge,
                )
                if (alarm.tasks.isEmpty()) {
                    Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                        Text(stringResource(R.string.dismiss_alarm), style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    RingingChallenges(alarm.tasks, alarm.taskSettings, onInput = onChallengeInput, onComplete = onDismiss)
                }
                if (alarm.snoozeEnabled) {
                    OutlinedButton(onClick = onSnooze, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text(stringResource(R.string.snooze_alarm))
                    }
                }
            }
        }
    }
}
