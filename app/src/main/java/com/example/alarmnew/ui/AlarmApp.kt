package com.example.alarmnew.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.alarmnew.R
import com.example.alarmnew.alarm.Alarm
import com.example.alarmnew.alarm.AlarmController

private enum class Screen { Alarms, Editor, Settings }

internal enum class AlarmAccess(val message: Int) {
    Exact(R.string.exact_alarm_access),
    Notifications(R.string.alarm_notification_access),
    Channel(R.string.alarm_channel_access),
    FullScreen(R.string.alarm_full_screen_access),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AlarmApp(controller: AlarmController, missingAccess: AlarmAccess?, onOpenAccess: (AlarmAccess) -> Unit) {
    val repository = controller.repository
    var alarms by remember(repository) { mutableStateOf(repository.load()) }
    var screen by rememberSaveable { mutableStateOf(Screen.Alarms) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }

    fun goBack() {
        screen = Screen.Alarms
        editingId = null
    }

    fun openEditor(alarm: Alarm?) {
        editingId = alarm?.id
        screen = Screen.Editor
    }

    DisposableEffect(repository) {
        val stopObserving = repository.observe { alarms = repository.load() }
        onDispose(stopObserving)
    }

    BackHandler(enabled = screen != Screen.Alarms, onBack = ::goBack)

    when (screen) {
        Screen.Alarms -> AlarmListScreen(
            alarms = alarms,
            missingAccess = missingAccess,
            onOpenAccess = onOpenAccess,
            onAdd = { openEditor(null) },
            onEdit = ::openEditor,
            onEnabledChange = { alarm, enabled -> controller.save(alarm.copy(enabled = enabled)) },
            onOpenSettings = { screen = Screen.Settings },
        )

        Screen.Editor -> AlarmEditorScreen(
            alarm = alarms.firstOrNull { it.id == editingId },
            onBack = ::goBack,
            onSave = { alarm ->
                controller.save(alarm)
                goBack()
            },
            onDelete = { alarm ->
                controller.delete(alarm)
                goBack()
            },
        )

        Screen.Settings -> Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.settings)) },
                    navigationIcon = { BackButton(onClick = ::goBack) },
                )
            },
        ) { }
    }
}

@Composable
internal fun BackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_arrow_back),
            contentDescription = stringResource(R.string.back),
        )
    }
}
