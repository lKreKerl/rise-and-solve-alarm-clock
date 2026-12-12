package com.example.alarmnew.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarmnew.R
import com.example.alarmnew.alarm.AlarmTask
import com.example.alarmnew.alarm.ColorQuestion
import com.example.alarmnew.alarm.Direction
import com.example.alarmnew.alarm.Maze
import com.example.alarmnew.alarm.TaskDifficulty
import com.example.alarmnew.alarm.TaskOptions
import com.example.alarmnew.alarm.colorQuestion
import com.example.alarmnew.alarm.newCode
import com.example.alarmnew.alarm.oddSymbols
import com.example.alarmnew.alarm.shuffledTiles
import com.example.alarmnew.alarm.timingTarget
import kotlin.random.Random

@Composable
internal fun ChallengeRounds(task: AlarmTask, options: TaskOptions, onInput: () -> Unit, onComplete: () -> Unit) {
    var round by rememberSaveable { mutableIntStateOf(1) }
    if (options.rounds > 1) Text(stringResource(R.string.round_progress, round, options.rounds))
    key(round) {
        val current = round
        val seed = rememberSaveable { Random.nextInt() }
        ChallengeRound(task, options.difficulty, seed, onInput) {
            if (current == round) {
                if (round == options.rounds) onComplete() else round++
            }
        }
    }
}

@Composable
internal fun ChallengeRound(
    task: AlarmTask,
    level: TaskDifficulty,
    seed: Int,
    onInput: () -> Unit,
    onComplete: () -> Unit,
) {
    val side = level.boardSize
    when (task) {
        AlarmTask.COLOR -> ColorChallenge(remember(seed) { colorQuestion(level, Random(seed)) }, onComplete)
        AlarmTask.ORDER -> OrderChallenge(side, remember(seed) { shuffledTiles(side, Random(seed)) }, onComplete)
        AlarmTask.ODD_ONE -> OddChallenge(side + 1, remember(seed) { oddSymbols(level, Random(seed)) }, onComplete)
        AlarmTask.MAZE -> MazeChallenge(remember(seed) { Maze(side + 1, Random(seed)) }, onInput, onComplete)
        AlarmTask.OPPOSITE -> {
            val arrow = remember(seed) { Direction.choices(level).random(Random(seed)) }
            OppositeChallenge(arrow, level == TaskDifficulty.HARD, onComplete)
        }
        AlarmTask.PICTURE -> PictureChallenge(side, remember(seed) { shuffledTiles(side, Random(seed)) }, onComplete)
        AlarmTask.TIMING -> TimingChallenge(remember(seed) { timingTarget(level, Random(seed)) }, onComplete)
        AlarmTask.RETYPE -> RetypeChallenge(remember(seed) { newCode(level, Random(seed)) }, onInput, onComplete)
        else -> error("This task manages its own rounds: $task")
    }
}

@Composable
internal fun ChallengePreview(task: AlarmTask, level: TaskDifficulty, onTint: Color) {
    val side = level.boardSize
    val board = Modifier.width(112.dp)
    when (task) {
        AlarmTask.COLOR -> ColorWord(word = 0, ink = 2)
        AlarmTask.ORDER -> {
            val tiles = remember(side) { shuffledTiles(side, Random(7)) }
            SymbolBoard(side, tiles.map { (it + 1).toString() }, board)
        }
        AlarmTask.ODD_ONE -> {
            val tiles = remember(side) { oddSymbols(level, Random(5)) }
            SymbolBoard(side + 1, tiles.map { it.toString() }, board)
        }
        AlarmTask.MAZE -> MazeBoard(remember(side) { Maze(side + 1, Random(4)) }, 0, board)
        AlarmTask.OPPOSITE -> {
            val example = Direction.choices(level).last()
            Text("${example.arrow}   ·   ${example.opposite.arrow}", color = onTint, fontSize = 32.sp)
        }
        AlarmTask.PICTURE -> {
            val tiles = remember(side) { shuffledTiles(side, Random(11)) }
            PictureBoard(side, tiles, board)
        }
        AlarmTask.TIMING -> {
            val target = remember(level) { timingTarget(level, Random(17)) }
            TimingBar(target) { (target.start + target.end) / 2 }
        }
        AlarmTask.RETYPE -> CodeLabel(remember(level) { newCode(level, Random(16)) }, onTint)
        else -> error("This task has a custom preview: $task")
    }
}

private val inkColors = listOf(
    Color(0xFFC42131), Color(0xFF114FB4), Color(0xFF00773A), Color(0xFFC04B00), Color(0xFF8428B5),
)
private val inkNames = listOf(
    R.string.ink_red, R.string.ink_blue, R.string.ink_green, R.string.ink_orange, R.string.ink_purple,
)

@Composable
private fun ColorWord(word: Int, ink: Int) {
    Text(
        stringResource(inkNames[word]),
        modifier = Modifier.background(Color.White, RoundedCornerShape(14.dp)).padding(horizontal = 18.dp, vertical = 8.dp),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = inkColors[ink],
    )
}

@Composable
private fun ColorChallenge(question: ColorQuestion, onComplete: () -> Unit) {
    var wrong by rememberSaveable { mutableStateOf(false) }
    Text(stringResource(R.string.color_prompt))
    ColorWord(question.word, question.ink)
    question.choices.forEach { answer ->
        OutlinedButton(
            onClick = { if (answer == question.ink) onComplete() else wrong = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(18.dp).background(inkColors[answer], CircleShape))
                Text(stringResource(inkNames[answer]))
            }
        }
    }
    if (wrong) RetryHint()
}

@Composable
internal fun RetryHint() {
    Text(stringResource(R.string.wrong_answer), color = MaterialTheme.colorScheme.error)
}

@Composable
private fun CodeLabel(code: String, color: Color) {
    Text(code, color = color, fontSize = 24.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
}

@Composable
private fun RetypeChallenge(code: String, onInput: () -> Unit, onComplete: () -> Unit) {
    var answer by rememberSaveable { mutableStateOf("") }
    var wrong by rememberSaveable { mutableStateOf(false) }
    fun checkAnswer() {
        onInput()
        if (answer.equals(code, ignoreCase = true)) onComplete() else wrong = true
    }
    Text(stringResource(R.string.retype_prompt))
    CodeLabel(code, MaterialTheme.colorScheme.primary)
    OutlinedTextField(
        value = answer,
        onValueChange = {
            onInput()
            answer = it.filter(Char::isLetterOrDigit).take(code.length)
            wrong = false
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.retype_code)) },
        isError = wrong,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Ascii,
            capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { checkAnswer() }),
    )
    if (wrong) RetryHint()
    Button(onClick = ::checkAnswer, enabled = answer.isNotEmpty(), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Text(stringResource(R.string.check_answer))
    }
}
