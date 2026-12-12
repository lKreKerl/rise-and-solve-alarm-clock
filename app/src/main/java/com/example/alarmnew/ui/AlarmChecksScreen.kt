package com.example.alarmnew.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.alarmnew.R
import com.example.alarmnew.ui.theme.alarmScreenColor
import com.example.alarmnew.ui.theme.alarmTopBarColors
import com.example.alarmnew.ui.theme.glassSection

internal enum class AlarmAccess(val title: Int, val message: Int) {
    Volume(R.string.check_volume, R.string.volume_warning),
    Exact(R.string.check_exact, R.string.exact_alarm_access),
    Notifications(R.string.check_notifications, R.string.alarm_notification_access),
    Channel(R.string.alarm_channel, R.string.alarm_channel_access),
    FullScreen(R.string.check_full_screen, R.string.alarm_full_screen_access),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AlarmChecksScreen(
    checks: Map<AlarmAccess, Boolean>,
    onOpenAccess: (AlarmAccess) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        containerColor = alarmScreenColor(),
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.alarm_checks)) },
                navigationIcon = { BackButton(onBack) },
                colors = alarmTopBarColors(),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            checks.forEach { (access, ready) ->
                Column(Modifier.fillMaxWidth().glassSection()) {
                    Text(stringResource(access.title), style = MaterialTheme.typography.titleMedium)
                    if (ready) {
                        Text(stringResource(R.string.check_ready), color = MaterialTheme.colorScheme.primary)
                    } else {
                        Text(stringResource(access.message), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { onOpenAccess(access) }) {
                            Text(stringResource(R.string.open_android_settings))
                        }
                    }
                }
            }
        }
    }
}
