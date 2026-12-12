package com.example.alarmnew.ui

import androidx.activity.compose.BackHandler
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.alarmnew.R
import com.example.alarmnew.alarm.Alarm
import com.example.alarmnew.alarm.AlarmController
import com.example.alarmnew.settings.AlarmSettings
import kotlinx.coroutines.launch

private enum class Screen { Alarms, Editor, Settings, Checks }

@Composable
internal fun AlarmApp(
    controller: AlarmController,
    checks: Map<AlarmAccess, Boolean>,
    onOpenAccess: (AlarmAccess) -> Unit,
    settings: AlarmSettings,
    onSettingsChange: (AlarmSettings) -> Unit,
) {
    val repository = controller.repository
    var alarms by remember(repository) { mutableStateOf(repository.load()) }
    var screen by rememberSaveable { mutableStateOf(Screen.Alarms) }
    var checksFromSettings by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun goBack() {
        screen = if (screen == Screen.Checks && checksFromSettings) Screen.Settings else Screen.Alarms
        editingId = null
    }

    fun openEditor(alarm: Alarm?) {
        editingId = alarm?.id
        screen = Screen.Editor
    }

    fun saveAndAnnounce(alarm: Alarm) {
        val saved = controller.save(alarm)
        val triggerAt = saved.scheduledAtMillis ?: return
        val message = alarmScheduledMessage(context, triggerAt)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }

    DisposableEffect(repository) {
        val stopObserving = repository.observe { alarms = repository.load() }
        onDispose(stopObserving)
    }

    BackHandler(enabled = screen != Screen.Alarms, onBack = ::goBack)

    when (screen) {
        Screen.Alarms -> AlarmListScreen(
            alarms = alarms,
            snackbar = snackbar,
            missingAccess = checks.entries.firstOrNull { !it.value }?.key,
            onOpenChecks = {
                checksFromSettings = false
                screen = Screen.Checks
            },
            onAdd = { openEditor(null) },
            onEdit = ::openEditor,
            onEnabledChange = { alarm, enabled -> saveAndAnnounce(alarm.copy(enabled = enabled)) },
            onOpenSettings = { screen = Screen.Settings },
        )

        Screen.Editor -> AlarmEditorScreen(
            alarm = alarms.firstOrNull { it.id == editingId },
            appDefaultRingtone = settings.ringtoneUri,
            onBack = ::goBack,
            onSave = { alarm ->
                goBack()
                saveAndAnnounce(alarm)
            },
            onDelete = { alarm ->
                controller.delete(alarm)
                goBack()
            },
        )

        Screen.Settings -> AlarmSettingsScreen(
            settings, onBack = ::goBack, onChange = onSettingsChange,
            onOpenChecks = {
                checksFromSettings = true
                screen = Screen.Checks
            },
        )
        Screen.Checks -> AlarmChecksScreen(checks, onOpenAccess, ::goBack)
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
