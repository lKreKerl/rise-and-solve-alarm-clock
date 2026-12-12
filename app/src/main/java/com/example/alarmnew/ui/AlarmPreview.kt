package com.example.alarmnew.ui

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import com.example.alarmnew.R
import com.example.alarmnew.alarm.AlarmSignal
import com.example.alarmnew.alarm.AlarmTaskSettings
import com.example.alarmnew.alarm.CHALLENGE_INACTIVITY_MILLIS
import com.example.alarmnew.alarm.RingingState

@Composable
internal fun AlarmPreview(
    hour: Int,
    minute: Int,
    settings: AlarmTaskSettings,
    ringtoneUri: String?,
    onClose: () -> Unit,
) {
    val realAlarm by RingingState.alarm.collectAsState()
    if (realAlarm != null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val context = LocalContext.current
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    val tasks = remember(settings) { settings.selected.toList() }
    val signal = remember { AlarmSignal(context) }
    val handler = remember { Handler(Looper.getMainLooper()) }
    val play = remember { Runnable { signal.start(ringtoneUri) } }

    fun stop() {
        handler.removeCallbacks(play)
        signal.stop()
    }

    fun onInput() {
        if (tasks.isEmpty()) return
        stop()
        handler.postDelayed(play, CHALLENGE_INACTIVITY_MILLIS)
    }

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                stop()
                onClose()
            }
        }
        lifecycle?.addObserver(observer)
        if (tasks.isEmpty()) play.run() else onInput()
        onDispose {
            lifecycle?.removeObserver(observer)
            stop()
        }
    }

    // Keep the exit button in view, even while a challenge is using the keyboard.
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(20.dp)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.changes.any { it.pressed || it.previousPressed }) onInput()
                            }
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.preview_alarm), style = MaterialTheme.typography.titleLarge)
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                ) {
                    Text(
                        stringResource(R.string.alarm_time_format, hour, minute),
                        style = MaterialTheme.typography.displayLarge,
                    )
                    Text(
                        stringResource(if (tasks.isEmpty()) R.string.preview_no_tasks else R.string.preview_all_tasks),
                        textAlign = TextAlign.Center,
                    )
                    if (tasks.isNotEmpty()) RingingChallenges(tasks, settings, ::onInput, onClose)
                }
                Button(
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.stop_preview)) }
            }
        }
    }
}
