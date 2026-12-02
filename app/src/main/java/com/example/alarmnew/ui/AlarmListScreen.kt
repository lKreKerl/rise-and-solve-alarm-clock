package com.example.alarmnew.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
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
import com.example.alarmnew.ui.theme.GlassPanelShape
import com.example.alarmnew.ui.theme.alarmScreenColor
import com.example.alarmnew.ui.theme.alarmTopBarColors
import com.example.alarmnew.ui.theme.glassPanel
import com.example.alarmnew.ui.theme.liquidGlassEnabled

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AlarmListScreen(
    alarms: List<Alarm>,
    snackbar: SnackbarHostState,
    missingAccess: AlarmAccess?,
    onOpenAccess: (AlarmAccess) -> Unit,
    onAdd: () -> Unit,
    onEdit: (Alarm) -> Unit,
    onEnabledChange: (Alarm, Boolean) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val glass = liquidGlassEnabled()
    val actionShape = if (glass) RoundedCornerShape(22.dp) else FloatingActionButtonDefaults.shape
    val actionContainer = if (glass) Color.Transparent else FloatingActionButtonDefaults.containerColor
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = alarmScreenColor(),
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(stringResource(R.string.alarm_list_title)) },
                    colors = alarmTopBarColors(),
                    actions = {
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings),
                                contentDescription = stringResource(R.string.settings),
                            )
                        }
                    },
                )
                NearestAlarm(alarms, Modifier.padding(horizontal = 16.dp))
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAdd,
                modifier = Modifier.glassPanel(actionShape),
                shape = actionShape,
                containerColor = actionContainer,
                contentColor = if (glass) MaterialTheme.colorScheme.onSurface else contentColorFor(actionContainer),
                elevation = if (glass) FloatingActionButtonDefaults.elevation(defaultElevation = 0.dp)
                else FloatingActionButtonDefaults.elevation(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.add_alarm),
                )
            }
        },
    ) { innerPadding ->
        if (alarms.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.no_alarms),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (missingAccess != null && alarms.any { it.enabled || it.snoozedUntilMillis != null }) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().glassPanel(),
                            shape = if (glass) GlassPanelShape else CardDefaults.shape,
                            colors = alarmCardColors(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Text(stringResource(missingAccess.message))
                                TextButton(onClick = { onOpenAccess(missingAccess) }, modifier = Modifier.align(Alignment.End)) {
                                    Text(stringResource(R.string.allow_alarm_access))
                                }
                            }
                        }
                    }
                }
                items(alarms.sortedWith(compareBy(Alarm::hour, Alarm::minute, Alarm::id)), key = Alarm::id) { alarm ->
                    AlarmCard(
                        alarm = alarm,
                        onClick = { onEdit(alarm) },
                        onEnabledChange = { onEnabledChange(alarm, it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AlarmCard(alarm: Alarm, onClick: () -> Unit, onEnabledChange: (Boolean) -> Unit) {
    val time = stringResource(R.string.alarm_time_format, alarm.hour, alarm.minute)
    val repeat = when (alarm.repeatDays) {
        emptySet<AlarmDay>() -> stringResource(R.string.once)
        AlarmDay.entries.toSet() -> stringResource(R.string.daily)
        setOf(AlarmDay.SATURDAY, AlarmDay.SUNDAY) -> stringResource(R.string.weekends)
        AlarmDay.entries.take(5).toSet() -> stringResource(R.string.weekdays)
        else -> {
            val dayLabels = dayLabels()
            AlarmDay.entries.filter { it in alarm.repeatDays }.joinToString(", ") { dayLabels[it.ordinal] }
        }
    }
    val snoozed = alarm.snoozedUntilMillis != null
    val active = alarm.enabled || snoozed
    val status = if (snoozed) stringResource(R.string.alarm_snoozed_status, repeat) else repeat
    val switchDescription = stringResource(R.string.alarm_switch, time, status)

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().glassPanel(),
        shape = if (liquidGlassEnabled()) GlassPanelShape else CardDefaults.shape,
        colors = alarmCardColors(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(time, style = MaterialTheme.typography.headlineLarge)
                Text(
                    status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .toggleable(value = active, onValueChange = onEnabledChange)
                    .clearAndSetSemantics {
                        contentDescription = switchDescription
                        role = Role.Switch
                        toggleableState = ToggleableState(active)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Switch(checked = active, onCheckedChange = null)
            }
        }
    }
}

@Composable
private fun alarmCardColors() = if (liquidGlassEnabled()) {
    CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface)
} else {
    CardDefaults.cardColors()
}
