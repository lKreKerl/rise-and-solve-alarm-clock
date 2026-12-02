package com.example.alarmnew.ui

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.alarmnew.R
import com.example.alarmnew.alarm.Alarm
import com.example.alarmnew.ui.theme.GlassPanelShape
import com.example.alarmnew.ui.theme.alarmScreenColor
import com.example.alarmnew.ui.theme.glassPanel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal fun alarmScheduledMessage(context: Context, triggerAt: Long, now: Long = System.currentTimeMillis()): String {
    val date = Calendar.getInstance().apply { timeInMillis = triggerAt }
    val today = Calendar.getInstance().apply { timeInMillis = now }
    val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
    val clock = context.getString(R.string.alarm_time_format, date.get(Calendar.HOUR_OF_DAY), date.get(Calendar.MINUTE))
    return when {
        date.sameDayAs(today) -> context.getString(R.string.alarm_set_today, clock)
        date.sameDayAs(tomorrow) -> context.getString(R.string.alarm_set_tomorrow, clock)
        else -> {
            val locales = context.resources.configuration.locales
            val locale = locales.getFirstMatch(arrayOf("en", "ru"))
                ?.takeIf { it.language == "en" || it.language == "ru" }
                ?: Locale.ENGLISH
            val pattern = DateFormat.getBestDateTimePattern(locale, "MMMMd")
            val day = SimpleDateFormat(pattern, locale).format(Date(triggerAt))
            context.getString(R.string.alarm_set_date, day, clock)
        }
    }
}

private fun Calendar.sameDayAs(other: Calendar): Boolean =
    get(Calendar.YEAR) == other.get(Calendar.YEAR) && get(Calendar.DAY_OF_YEAR) == other.get(Calendar.DAY_OF_YEAR)

@Composable
internal fun NearestAlarm(alarms: List<Alarm>, modifier: Modifier = Modifier) {
    val occurrences = remember(alarms) {
        alarms.flatMap { alarm ->
            listOfNotNull(alarm.scheduledAtMillis.takeIf { alarm.enabled }, alarm.snoozedUntilMillis)
        }.sorted()
    }
    if (occurrences.isEmpty()) return

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(occurrences) {
        now = System.currentTimeMillis()
        while (occurrences.any { it > now }) {
            delay(1_000)
            now = System.currentTimeMillis()
        }
    }
    val next = occurrences.firstOrNull { it > now } ?: return
    val minutes = (next - now) / 60_000
    val remaining = when {
        minutes == 0L -> stringResource(R.string.alarm_less_than_minute)
        minutes < 60 -> stringResource(R.string.alarm_minutes_left, minutes)
        minutes < 1_440 -> stringResource(R.string.alarm_hours_left, minutes / 60, minutes % 60)
        else -> stringResource(R.string.alarm_days_left, minutes / 1_440, minutes % 1_440 / 60)
    }
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth().glassPanel(),
        shape = GlassPanelShape,
        color = alarmScreenColor(colors.secondaryContainer),
        contentColor = colors.onSurface,
    ) {
        Text(
            text = stringResource(R.string.alarm_nearest, remaining),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
        )
    }
}
