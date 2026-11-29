package com.example.alarmnew.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.alarmnew.R
import com.example.alarmnew.alarm.AlarmTask
import com.example.alarmnew.alarm.AlarmTaskSettings

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskSettingsEditor(settings: AlarmTaskSettings, onChange: (AlarmTaskSettings) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.alarm_tasks), style = MaterialTheme.typography.titleMedium)
        AlarmTask.entries.forEach { task ->
            val title = stringResource(task.title)
            val checked = task in settings.selected
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { enabled ->
                        val selected = if (enabled) settings.selected + task else settings.selected - task
                        val count = settings.randomCount?.takeIf { it in 1 until selected.size }
                        onChange(settings.copy(selected = selected, randomCount = count))
                    },
                    modifier = Modifier.semantics { contentDescription = title },
                )
                Text(title)
            }
            if (checked) {
                when (task) {
                    AlarmTask.ADDITION -> CountControl(
                        R.string.addition_count, settings.additionCount, AlarmTaskSettings.ADDITION_RANGE,
                    ) { onChange(settings.copy(additionCount = it)) }
                    AlarmTask.MEMORY -> CountControl(
                        R.string.memory_length, settings.memoryLength, AlarmTaskSettings.MEMORY_RANGE,
                    ) { onChange(settings.copy(memoryLength = it)) }
                    AlarmTask.CHASE -> CountControl(
                        R.string.chase_count, settings.chaseTaps, AlarmTaskSettings.CHASE_RANGE,
                    ) { onChange(settings.copy(chaseTaps = it)) }
                }
            }
        }
        if (settings.selected.size > 1) {
            Text(stringResource(R.string.task_selection), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.randomCount == null,
                    onClick = { onChange(settings.copy(randomCount = null)) },
                    label = { Text(stringResource(R.string.all_tasks)) },
                )
                for (count in 1 until settings.selected.size) {
                    FilterChip(
                        selected = settings.randomCount == count,
                        onClick = { onChange(settings.copy(randomCount = count)) },
                        label = { Text(stringResource(R.string.random_task_count, count, settings.selected.size)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CountControl(label: Int, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    val decrease = stringResource(R.string.decrease_count)
    val increase = stringResource(R.string.increase_count)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), modifier = Modifier.weight(1f))
        TextButton(
            onClick = { onChange(value - 1) }, enabled = value > range.first,
            modifier = Modifier.semantics { contentDescription = decrease },
        ) { Text("−") }
        Text(value.toString())
        TextButton(
            onClick = { onChange(value + 1) }, enabled = value < range.last,
            modifier = Modifier.semantics { contentDescription = increase },
        ) { Text("+") }
    }
}

internal val AlarmTask.title: Int
    get() = when (this) {
        AlarmTask.ADDITION -> R.string.task_addition
        AlarmTask.MEMORY -> R.string.task_memory
        AlarmTask.CHASE -> R.string.task_chase
    }
