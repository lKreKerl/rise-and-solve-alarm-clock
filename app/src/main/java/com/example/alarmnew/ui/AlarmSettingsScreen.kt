package com.example.alarmnew.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.alarmnew.R
import com.example.alarmnew.settings.AlarmAccent
import com.example.alarmnew.settings.AlarmSettings
import com.example.alarmnew.settings.AlarmStyle
import com.example.alarmnew.settings.AlarmThemeMode
import com.example.alarmnew.settings.alarmTimeouts
import com.example.alarmnew.ui.theme.alarmScreenColor
import com.example.alarmnew.ui.theme.alarmTopBarColors
import com.example.alarmnew.ui.theme.glassSection
import com.example.alarmnew.ui.theme.swatch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AlarmSettingsScreen(
    settings: AlarmSettings,
    onBack: () -> Unit,
    onChange: (AlarmSettings) -> Unit,
    onOpenChecks: () -> Unit,
) {
    Scaffold(
        containerColor = alarmScreenColor(),
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = { BackButton(onClick = onBack) },
                colors = alarmTopBarColors(),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            OutlinedButton(onClick = onOpenChecks, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.alarm_checks))
            }
            Column(Modifier.fillMaxWidth().glassSection()) {
                Text(stringResource(R.string.alarm_style), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AlarmStyle.entries.forEach { style ->
                        FilterChip(
                            selected = settings.style == style,
                            onClick = { onChange(settings.copy(style = style)) },
                            label = { Text(stringResource(style.title)) },
                        )
                    }
                }
            }
            Column(Modifier.fillMaxWidth().glassSection()) {
                Text(stringResource(R.string.alarm_theme), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AlarmThemeMode.entries.forEach { theme ->
                        FilterChip(
                            selected = settings.theme == theme,
                            onClick = { onChange(settings.copy(theme = theme)) },
                            label = { Text(stringResource(theme.title)) },
                        )
                    }
                }
            }
            Column(Modifier.fillMaxWidth().glassSection()) {
                Text(stringResource(R.string.alarm_accent), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AlarmAccent.entries.forEach { accent ->
                        val swatch = accent.swatch()
                        FilterChip(
                            selected = settings.accent == accent,
                            onClick = { onChange(settings.copy(accent = accent)) },
                            label = { Text(stringResource(accent.title)) },
                            leadingIcon = if (swatch != null) {
                                { Box(Modifier.size(14.dp).background(swatch, CircleShape)) }
                            } else null,
                        )
                    }
                }
            }
            Column(Modifier.fillMaxWidth().glassSection()) {
                Text(stringResource(R.string.stop_after), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.stop_after_info), style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    alarmTimeouts.forEach { minutes ->
                        FilterChip(
                            selected = settings.timeoutMinutes == minutes,
                            onClick = { onChange(settings.copy(timeoutMinutes = minutes)) },
                            label = { Text(stringResource(R.string.alarm_minutes_left, minutes)) },
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth().glassSection()) {
                AlarmTonePreference(settings.ringtoneUri, onChange = { onChange(settings.copy(ringtoneUri = it)) })
            }
        }
    }
}

private val AlarmStyle.title: Int
    get() = when (this) {
        AlarmStyle.MATERIAL -> R.string.alarm_style_material
        AlarmStyle.LIQUID_GLASS -> R.string.alarm_style_liquid_glass
    }

private val AlarmThemeMode.title: Int
    get() = when (this) {
        AlarmThemeMode.SYSTEM -> R.string.alarm_system_option
        AlarmThemeMode.LIGHT -> R.string.alarm_light_theme
        AlarmThemeMode.DARK -> R.string.alarm_dark_theme
    }

private val AlarmAccent.title: Int
    get() = when (this) {
        AlarmAccent.SYSTEM -> R.string.alarm_system_option
        AlarmAccent.PURPLE -> R.string.alarm_accent_purple
        AlarmAccent.BLUE -> R.string.alarm_accent_blue
        AlarmAccent.GREEN -> R.string.alarm_accent_green
        AlarmAccent.ORANGE -> R.string.alarm_accent_orange
    }
