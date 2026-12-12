package com.example.alarmnew.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.alarmnew.R
import com.example.alarmnew.alarm.AlarmTask
import com.example.alarmnew.alarm.ArithmeticDifficulty
import com.example.alarmnew.alarm.RingingAlarm
import com.example.alarmnew.alarm.TaskDifficulty
import com.example.alarmnew.alarm.memorySequence
import com.example.alarmnew.alarm.newProblem
import kotlin.random.Random

@Composable
internal fun RingingChallenges(alarm: RingingAlarm, onInput: () -> Unit, onComplete: () -> Unit) {
    var taskIndex by rememberSaveable { mutableStateOf(0) }
    val task = alarm.tasks[taskIndex]
    val next: () -> Unit = {
        if (alarm.tasks[taskIndex] == task) {
            if (taskIndex == alarm.tasks.lastIndex) onComplete() else taskIndex += 1
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (alarm.tasks.size > 1) Text(stringResource(R.string.task_progress, taskIndex + 1, alarm.tasks.size))
        Text(stringResource(task.title), style = MaterialTheme.typography.titleLarge)
        key(task) {
            when (task) {
                AlarmTask.ADDITION -> AdditionChallenge(alarm.taskSettings.arithmeticDifficulty, alarm.taskSettings.additionCount, onInput, next)
                AlarmTask.MEMORY -> MemoryChallenge(
                    alarm.taskSettings.memoryDifficulty, alarm.taskSettings.memoryLength, alarm.taskSettings.memoryRounds, next,
                )
                AlarmTask.CHASE -> ChaseChallenge(alarm.taskSettings.chaseDifficulty, alarm.taskSettings.chaseTaps, next)
                else -> ChallengeRounds(task, alarm.taskSettings.optionsFor(task), onInput, next)
            }
        }
    }
}

@Composable
private fun AdditionChallenge(difficulty: ArithmeticDifficulty, count: Int, onInput: () -> Unit, onComplete: () -> Unit) {
    var problem by rememberSaveable { mutableStateOf(difficulty.newProblem()) }
    var round by rememberSaveable { mutableStateOf(1) }
    var answer by rememberSaveable { mutableStateOf("") }
    var wrong by rememberSaveable { mutableStateOf(false) }
    if (count > 1) Text(stringResource(R.string.task_progress, round, count))
    Text(stringResource(R.string.arithmetic_prompt, problem.expression), style = MaterialTheme.typography.headlineMedium)
    NumericAnswer(answer, wrong, {
        onInput()
        answer = it.filter(Char::isDigit).take(5)
        wrong = false
    }) {
        onInput()
        if (answer.toIntOrNull() != problem.answer) {
            wrong = true
        } else if (round == count) {
            onComplete()
        } else {
            round += 1
            problem = difficulty.newProblem()
            answer = ""
        }
    }
}

@Composable
private fun MemoryChallenge(difficulty: TaskDifficulty, length: Int, rounds: Int, onComplete: () -> Unit) {
    val side = difficulty.boardSize
    fun newPattern() = ArrayList(memorySequence(side * side, length))
    var pattern by rememberSaveable { mutableStateOf(newPattern()) }
    var playback by rememberSaveable { mutableStateOf(0) }
    var showing by rememberSaveable { mutableStateOf(true) }
    var highlighted by rememberSaveable { mutableStateOf<Int?>(null) }
    var progress by rememberSaveable { mutableStateOf(0) }
    var round by rememberSaveable { mutableStateOf(1) }
    var retry by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(playback) {
        if (!showing) return@LaunchedEffect
        highlighted = null
        playMemoryPattern(pattern, difficulty.flashMillis) { highlighted = it }
        showing = false
    }

    if (rounds > 1) Text(stringResource(R.string.task_progress, round, rounds))
    val prompt = when {
        !showing -> R.string.memory_recall
        retry -> R.string.memory_retry
        else -> R.string.memory_remember
    }
    Text(stringResource(prompt))
    if (!showing) Text(stringResource(R.string.memory_input_progress, progress, length))
    MemoryBoard(side, highlighted, Modifier.widthIn(max = 268.dp).fillMaxWidth(), inputEnabled = !showing) { tile ->
        if (showing || progress >= pattern.size) return@MemoryBoard
        if (tile == pattern[progress]) {
            progress += 1
            if (progress == pattern.size && round == rounds) {
                onComplete()
            } else if (progress == pattern.size) {
                round += 1
                retry = false
                pattern = newPattern()
                progress = 0
                showing = true
                playback += 1
            }
        } else {
            retry = true
            progress = 0
            showing = true
            playback += 1
        }
    }
}

private val chasePositions = listOf(
    Alignment.TopStart, Alignment.TopEnd, Alignment.Center, Alignment.BottomStart, Alignment.BottomEnd,
)

@Composable
private fun ChaseChallenge(difficulty: TaskDifficulty, count: Int, onComplete: () -> Unit) {
    val positions = when (difficulty) {
        TaskDifficulty.EASY -> chasePositions.filter { it != Alignment.Center }
        TaskDifficulty.MEDIUM -> chasePositions
        TaskDifficulty.HARD -> chasePositions + listOf(Alignment.TopCenter, Alignment.CenterStart, Alignment.CenterEnd, Alignment.BottomCenter)
    }
    val buttonWidth = when (difficulty) {
        TaskDifficulty.EASY -> 154.dp
        TaskDifficulty.MEDIUM -> 126.dp
        TaskDifficulty.HARD -> 108.dp
    }
    var caught by rememberSaveable { mutableStateOf(0) }
    var position by rememberSaveable { mutableStateOf(Random.nextInt(positions.size)) }
    Text(stringResource(R.string.chase_progress, caught, count))
    Box(modifier = Modifier.fillMaxWidth().height(180.dp)) {
        Button(
            onClick = {
                if (caught + 1 == count) {
                    onComplete()
                } else {
                    caught += 1
                    val offset = Random.nextInt(1, positions.size)
                    position = (position + offset) % positions.size
                }
            },
            modifier = Modifier.align(positions[position]).width(buttonWidth).heightIn(min = 52.dp),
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
