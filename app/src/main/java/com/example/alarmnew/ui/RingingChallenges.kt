package com.example.alarmnew.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.alarmnew.R
import com.example.alarmnew.alarm.AlarmTask
import com.example.alarmnew.alarm.RingingAlarm
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
internal fun RingingChallenges(alarm: RingingAlarm, onComplete: () -> Unit) {
    var taskIndex by rememberSaveable { mutableStateOf(0) }
    val task = alarm.tasks[taskIndex]
    val next: () -> Unit = {
        if (taskIndex == alarm.tasks.lastIndex) {
            onComplete()
        } else {
            taskIndex += 1
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.task_progress, taskIndex + 1, alarm.tasks.size))
        Text(stringResource(task.title), style = MaterialTheme.typography.titleLarge)
        key(task) {
            when (task) {
                AlarmTask.ADDITION -> AdditionChallenge(alarm.taskSettings.additionCount, next)
                AlarmTask.MEMORY -> MemoryChallenge(alarm.taskSettings.memoryLength, next)
                AlarmTask.CHASE -> ChaseChallenge(alarm.taskSettings.chaseTaps, next)
            }
        }
    }
}

@Composable
private fun AdditionChallenge(count: Int, onComplete: () -> Unit) {
    var first by rememberSaveable { mutableStateOf(Random.nextInt(10)) }
    var second by rememberSaveable { mutableStateOf(Random.nextInt(10)) }
    var round by rememberSaveable { mutableStateOf(1) }
    var answer by rememberSaveable { mutableStateOf("") }
    var wrong by rememberSaveable { mutableStateOf(false) }
    if (count > 1) Text(stringResource(R.string.task_progress, round, count))
    Text(stringResource(R.string.addition_prompt, first, second), style = MaterialTheme.typography.headlineMedium)
    NumericAnswer(answer, wrong, { answer = it.filter(Char::isDigit).take(2); wrong = false }) {
        if (answer.toIntOrNull() != first + second) {
            wrong = true
        } else if (round == count) {
            onComplete()
        } else {
            round += 1
            first = Random.nextInt(10)
            second = Random.nextInt(10)
            answer = ""
        }
    }
}

@Composable
private fun MemoryChallenge(length: Int, onComplete: () -> Unit) {
    fun newDigits() = buildString { repeat(length) { append(Random.nextInt(10)) } }
    var digits by rememberSaveable { mutableStateOf(newDigits()) }
    var revealUntil by rememberSaveable { mutableStateOf(SystemClock.elapsedRealtime() + 4_000L) }
    var revealed by rememberSaveable { mutableStateOf(true) }
    var answer by rememberSaveable { mutableStateOf("") }
    var retry by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(revealUntil) {
        delay((revealUntil - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
        revealed = false
    }

    if (revealed) {
        Text(stringResource(if (retry) R.string.memory_retry else R.string.memory_remember))
        Text(digits, style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Monospace)
    } else {
        Text(stringResource(R.string.memory_recall))
        NumericAnswer(answer, false, { answer = it.filter(Char::isDigit).take(length) }) {
            if (answer == digits) {
                onComplete()
            } else {
                retry = true
                answer = ""
                digits = newDigits()
                revealUntil = SystemClock.elapsedRealtime() + 4_000L
                revealed = true
            }
        }
    }
}

private val chasePositions = listOf(
    Alignment.TopStart, Alignment.TopEnd, Alignment.Center, Alignment.BottomStart, Alignment.BottomEnd,
)

@Composable
private fun ChaseChallenge(count: Int, onComplete: () -> Unit) {
    var caught by rememberSaveable { mutableStateOf(0) }
    var position by rememberSaveable { mutableStateOf(Random.nextInt(chasePositions.size)) }
    Text(stringResource(R.string.chase_progress, caught, count))
    Box(modifier = Modifier.fillMaxWidth().height(180.dp)) {
        Button(
            onClick = {
                if (caught + 1 == count) {
                    onComplete()
                } else {
                    caught += 1
                    val offset = Random.nextInt(1, chasePositions.size)
                    position = (position + offset) % chasePositions.size
                }
            },
            modifier = Modifier.align(chasePositions[position]).heightIn(min = 52.dp),
        ) { Text(stringResource(R.string.catch_button)) }
    }
}

@Composable
private fun NumericAnswer(value: String, wrong: Boolean, onChange: (String) -> Unit, onSubmit: () -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(R.string.task_answer)) },
        isError = wrong,
        supportingText = if (wrong) { { Text(stringResource(R.string.wrong_answer)) } } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (value.isNotEmpty()) onSubmit() }),
        modifier = Modifier.fillMaxWidth(),
    )
    Button(onClick = onSubmit, enabled = value.isNotEmpty(), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Text(stringResource(R.string.check_answer))
    }
}
