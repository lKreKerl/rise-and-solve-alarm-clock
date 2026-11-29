package com.example.alarmnew.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.alarmnew.R

@Composable
internal fun AlarmTonePreference(
    ringtoneUri: String?,
    onChange: (String?) -> Unit,
    inheritAppDefault: Boolean = false,
    appDefaultUri: String? = null,
) {
    val context = LocalContext.current
    val title = stringResource(R.string.alarm_tone)
    val systemDefault = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    val effectiveUri = (ringtoneUri ?: appDefaultUri)?.let(Uri::parse) ?: systemDefault
    val fallbackTitle = stringResource(R.string.system_alarm_tone)
    val toneTitle = remember(context, effectiveUri, fallbackTitle) {
        if (effectiveUri == systemDefault) fallbackTitle
        else runCatching { RingtoneManager.getRingtone(context, effectiveUri)?.getTitle(context) }
            .getOrNull() ?: fallbackTitle
    }
    val selection = if (inheritAppDefault && ringtoneUri == null) {
        stringResource(R.string.inherited_alarm_tone, toneTitle)
    } else {
        toneTitle
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val picked = result.data?.pickedRingtone()
            if (picked != null) onChange(picked.takeUnless { !inheritAppDefault && it == systemDefault }?.toString())
        }
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(selection, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, systemDefault)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, effectiveUri)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, title)
                    try {
                        picker.launch(intent)
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, R.string.alarm_tone_picker_unavailable, Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.choose_alarm_tone)) }
            if (inheritAppDefault && ringtoneUri != null) {
                TextButton(onClick = { onChange(null) }) { Text(stringResource(R.string.reset_alarm_tone)) }
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun Intent.pickedRingtone(): Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
} else {
    getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
}
