package com.example.alarmnew.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.example.alarmnew.R
import com.example.alarmnew.alarm.Alarm
import com.example.alarmnew.alarm.AlarmDay
import com.example.alarmnew.alarm.AlarmTaskSettings
import com.example.alarmnew.ui.theme.alarmScreenColor
import com.example.alarmnew.ui.theme.alarmTopBarColors
import com.example.alarmnew.ui.theme.glassSection
import com.example.alarmnew.ui.theme.liquidGlassEnabled
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AlarmEditorScreen(
    alarm: Alarm?,
    appDefaultRingtone: String?,
    onBack: () -> Unit,
    onSave: (Alarm) -> Unit,
    onDelete: (Alarm) -> Unit,
) {
    val time = rememberTimePickerState(
        initialHour = alarm?.hour ?: 7,
        initialMinute = alarm?.minute ?: 0,
        is24Hour = true,
    )
    var selectedDays by rememberSaveable { mutableStateOf(ArrayList(alarm?.repeatDays.orEmpty())) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var snoozeEnabled by rememberSaveable { mutableStateOf(alarm?.snoozeEnabled ?: true) }
    var tasks by rememberSaveable { mutableStateOf(alarm?.tasks ?: AlarmTaskSettings()) }
    var ringtoneUri by rememberSaveable { mutableStateOf(alarm?.ringtoneUri) }
    var preview by remember { mutableStateOf(false) }

    if (preview) {
        AlarmPreview(time.hour, time.minute, tasks, ringtoneUri ?: appDefaultRingtone) { preview = false }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = alarmScreenColor(),
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (alarm == null) R.string.add_alarm else R.string.edit_alarm)) },
                navigationIcon = { BackButton(onClick = onBack) },
                actions = {
                    TextButton(onClick = { preview = true }) { Text(stringResource(R.string.test_alarm)) }
                },
                colors = alarmTopBarColors(),
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (alarm != null) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text(stringResource(R.string.delete_alarm), color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            Alarm(
                                id = alarm?.id ?: UUID.randomUUID().toString(),
                                hour = time.hour,
                                minute = time.minute,
                                repeatDays = selectedDays.toSet(),
                                enabled = true,
                                snoozeEnabled = snoozeEnabled,
                                tasks = tasks,
                                ringtoneUri = ringtoneUri,
                            ),
                        )
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.save)) }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth().glassSection(8.dp), contentAlignment = Alignment.Center) {
                TimePicker(state = time)
            }
            Text(stringResource(R.string.repeat_days), style = MaterialTheme.typography.titleMedium)
            RepeatDayRow(selectedDays = selectedDays) { day, selected ->
                selectedDays = ArrayList(if (selected) selectedDays + day else selectedDays - day)
            }
            if (selectedDays.isEmpty()) {
                Text(
                    stringResource(R.string.once),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().glassSection(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.snooze_alarm), modifier = Modifier.weight(1f))
                Switch(checked = snoozeEnabled, onCheckedChange = { snoozeEnabled = it })
            }
            Box(Modifier.fillMaxWidth().glassSection()) {
                AlarmTonePreference(
                    ringtoneUri = ringtoneUri,
                    onChange = { ringtoneUri = it },
                    inheritAppDefault = true,
                    appDefaultUri = appDefaultRingtone,
                )
            }
            TaskSettingsEditor(settings = tasks, onChange = { tasks = it })
        }
    }

    if (confirmDelete && alarm != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.confirm_delete_alarm)) },
            confirmButton = {
                TextButton(onClick = { onDelete(alarm) }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun RepeatDayRow(selectedDays: List<AlarmDay>, onDayChange: (AlarmDay, Boolean) -> Unit) {
    val labels = dayLabels()
    val dayNames = stringArrayResource(R.array.alarm_day_names)
    val colors = MaterialTheme.colorScheme
    val unselected = colors.surfaceContainerHigh.copy(alpha = if (liquidGlassEnabled()) 0.72f else 1f)
    val labelStyle = MaterialTheme.typography.labelLarge
    val spacing = 4.dp
    val minimumDayWidth = with(LocalDensity.current) { labelStyle.fontSize.toDp() * 2 } + 8.dp
    val minimumRowWidth = minimumDayWidth * AlarmDay.entries.size + spacing * (AlarmDay.entries.size - 1)

    BoxWithConstraints(Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .width(maxOf(maxWidth, minimumRowWidth)),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            AlarmDay.entries.forEach { day ->
                val selected = day in selectedDays
                Box(
                    modifier = Modifier.weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) colors.primary else unselected)
                        .toggleable(value = selected, onValueChange = { onDayChange(day, it) })
                        .clearAndSetSemantics {
                            contentDescription = dayNames[day.ordinal]
                            role = Role.Checkbox
                            toggleableState = ToggleableState(selected)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labels[day.ordinal],
                        color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                        style = labelStyle,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
internal fun dayLabels(): Array<String> = stringArrayResource(R.array.alarm_days)
