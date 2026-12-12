package com.example.alarmnew.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.alarmnew.R
import com.example.alarmnew.alarm.AlarmTask
import com.example.alarmnew.alarm.AlarmTaskSettings
import com.example.alarmnew.alarm.ArithmeticDifficulty
import com.example.alarmnew.alarm.Direction
import com.example.alarmnew.alarm.TaskDifficulty
import com.example.alarmnew.ui.theme.alarmScreenColor
import com.example.alarmnew.ui.theme.glassPanel
import kotlin.math.roundToInt

@Composable
internal fun TaskSettingsEditor(settings: AlarmTaskSettings, onChange: (AlarmTaskSettings) -> Unit) {
    var openTask by rememberSaveable { mutableStateOf<AlarmTask?>(null) }
    var choosingCount by rememberSaveable { mutableStateOf(false) }
    val count = settings.selected.size
    val mode = taskModeText(settings.randomCount, count)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.alarm_tasks), style = MaterialTheme.typography.titleLarge)
                Text(mode, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (count >= 2) {
                MoreButton(stringResource(R.string.task_selection)) { choosingCount = true }
            }
        }
        AlarmTask.entries.forEach { task ->
            TaskCard(
                task = task,
                settings = settings,
                onSettings = { openTask = task },
                onToggle = {
                    val selected = if (task in settings.selected) settings.selected - task else settings.selected + task
                    onChange(settings.copy(selected = selected, randomCount = settings.randomCount?.takeIf { it in 1 until selected.size }))
                },
            )
        }
    }
    if (choosingCount && count >= 2) {
        TaskCountDialog(count, settings.randomCount, onDismiss = { choosingCount = false }) { chosen ->
            onChange(settings.copy(randomCount = chosen))
            choosingCount = false
        }
    }
    openTask?.let { task ->
        TaskDetailsDialog(task, settings, onDismiss = { openTask = null }) {
            onChange(it)
            openTask = null
        }
    }
}

@Composable
private fun taskModeText(chosen: Int?, available: Int): String = when {
    available == 0 -> stringResource(R.string.no_tasks)
    available == 1 -> stringResource(R.string.single_task)
    chosen == null -> stringResource(R.string.all_tasks)
    else -> stringResource(R.string.random_task_count, chosen, available)
}

@Composable
private fun TaskCountDialog(available: Int, randomCount: Int?, onDismiss: () -> Unit, onApply: (Int?) -> Unit) {
    var count by rememberSaveable(available, randomCount) { mutableIntStateOf(randomCount ?: available) }
    val chosen = count.takeIf { it < available }
    val title = stringResource(R.string.task_count)
    val mode = taskModeText(chosen, available)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.task_progress, count, available),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(stringResource(if (chosen == null) R.string.all_tasks else R.string.random_tasks))
                Slider(
                    value = count.toFloat(),
                    onValueChange = { count = it.roundToInt() },
                    valueRange = 1f..available.toFloat(),
                    steps = available - 2,
                    modifier = Modifier.fillMaxWidth().semantics {
                        contentDescription = title
                        stateDescription = mode
                    },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("1")
                    Text(available.toString())
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        confirmButton = { TextButton(onClick = { onApply(chosen) }) { Text(stringResource(R.string.apply)) } },
    )
}

@Composable
private fun TaskCard(task: AlarmTask, settings: AlarmTaskSettings, onSettings: () -> Unit, onToggle: () -> Unit) {
    val title = stringResource(task.title)
    val isSelected = task in settings.selected
    val level = stringResource(
        if (task == AlarmTask.ADDITION) settings.arithmeticDifficulty.title else settings.optionsFor(task).difficulty.title,
    )
    val status = stringResource(if (isSelected) R.string.task_selected else R.string.task_not_selected)
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Card(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth().glassPanel(shape).semantics { selected = isSelected },
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = alarmScreenColor(colors.surfaceContainerLow),
            contentColor = colors.onSurface,
        ),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) colors.primary else colors.outlineVariant),
    ) {
        Column(Modifier.padding(start = 14.dp, top = 8.dp, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.task_status_level, level, status),
                        color = if (isSelected) colors.primary else colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                MoreButton(stringResource(R.string.task_open_settings, title), onSettings)
            }
            TaskPreview(task, settings)
            Text(taskDescription(task, settings), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun MoreButton(label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(R.drawable.ic_more_vert), contentDescription = label)
    }
}

@Composable
private fun TaskDetailsDialog(
    task: AlarmTask,
    settings: AlarmTaskSettings,
    onDismiss: () -> Unit,
    onApply: (AlarmTaskSettings) -> Unit,
) {
    var draft by rememberSaveable(task) { mutableStateOf(settings) }
    var demo by remember { mutableIntStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(task.title)) },
        text = {
            Column(
                Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TaskPreview(task, draft, demo)
                if (task == AlarmTask.MEMORY) {
                    TextButton(onClick = { demo++ }) { Text(stringResource(R.string.task_play_example)) }
                }
                Text(stringResource(R.string.task_difficulty), style = MaterialTheme.typography.titleSmall)
                when (task) {
                    AlarmTask.ADDITION -> {
                        ArithmeticDifficulty.entries.forEach { level ->
                            val option = draft.copy(arithmeticDifficulty = level)
                            DifficultyOption(level.title, taskDescription(task, option), draft.arithmeticDifficulty == level) { draft = option }
                        }
                        CountControl(R.string.addition_count, draft.additionCount, AlarmTaskSettings.ADDITION_RANGE) {
                            draft = draft.copy(additionCount = it)
                        }
                    }
                    else -> {
                        val current = draft.optionsFor(task)
                        TaskDifficulty.entries.forEach { level ->
                            val option = draft.withOptions(task, current.copy(difficulty = level))
                            DifficultyOption(level.title, taskDescription(task, option), current.difficulty == level) { draft = option }
                        }
                        if (task == AlarmTask.MEMORY) {
                            CountControl(R.string.memory_length, draft.memoryLength, AlarmTaskSettings.MEMORY_RANGE) {
                                draft = draft.copy(memoryLength = it)
                            }
                        }
                        val label = when (task) {
                            AlarmTask.MEMORY -> R.string.memory_rounds
                            AlarmTask.CHASE -> R.string.chase_count
                            else -> R.string.task_rounds
                        }
                        val range = if (task == AlarmTask.CHASE) AlarmTaskSettings.CHASE_RANGE else AlarmTaskSettings.ROUNDS_RANGE
                        CountControl(label, current.rounds, range) {
                            draft = draft.withOptions(task, current.copy(rounds = it))
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        confirmButton = { TextButton(onClick = { onApply(draft) }) { Text(stringResource(R.string.save)) } },
    )
}

@Composable
private fun DifficultyOption(title: Int, description: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected, onClick = onClick, role = Role.RadioButton).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Column {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            Text(description, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun TaskPreview(task: AlarmTask, settings: AlarmTaskSettings, demo: Int = 0) {
    val colors = MaterialTheme.colorScheme
    val (tint, onTint) = when (task) {
        AlarmTask.MEMORY, AlarmTask.PICTURE, AlarmTask.COLOR, AlarmTask.TIMING -> colors.tertiaryContainer to colors.onTertiaryContainer
        AlarmTask.CHASE, AlarmTask.ODD_ONE, AlarmTask.OPPOSITE -> colors.secondaryContainer to colors.onSecondaryContainer
        else -> colors.primaryContainer to colors.onPrimaryContainer
    }
    Box(
        Modifier.fillMaxWidth().heightIn(min = 76.dp)
            .background(tint.copy(alpha = 0.62f), RoundedCornerShape(14.dp)).padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (task) {
            AlarmTask.ADDITION -> Text(
                stringResource(R.string.arithmetic_prompt, settings.arithmeticDifficulty.example),
                style = MaterialTheme.typography.headlineSmall, color = onTint,
            )
            AlarmTask.MEMORY -> {
                val side = settings.memoryDifficulty.boardSize
                val pattern = remember(side) { listOf(0, side - 1, side * side - 1) }
                var active by remember { mutableStateOf<Int?>(null) }
                var playing by remember { mutableStateOf(false) }
                LaunchedEffect(side, demo) {
                    if (demo == 0) return@LaunchedEffect
                    playing = true
                    active = null
                    playMemoryPattern(pattern, settings.memoryDifficulty.flashMillis) { active = it }
                    playing = false
                }
                MemoryBoard(side, active, Modifier.width(108.dp), exampleOrder = if (playing) emptyList() else pattern)
            }
            AlarmTask.CHASE -> Text(
                stringResource(R.string.catch_button),
                modifier = Modifier.background(colors.primary, RoundedCornerShape(24.dp)).padding(horizontal = 20.dp, vertical = 8.dp),
                color = colors.onPrimary,
                style = MaterialTheme.typography.labelLarge,
            )
            else -> ChallengePreview(task, settings.optionsFor(task).difficulty, onTint)
        }
    }
}

@Composable
private fun CountControl(label: Int, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    val name = stringResource(label)
    val decrease = stringResource(R.string.task_decrease_value, name)
    val increase = stringResource(R.string.task_increase_value, name)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f))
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

@Composable
private fun taskDescription(task: AlarmTask, settings: AlarmTaskSettings): String {
    val difficulty = settings.optionsFor(task).difficulty
    val side = difficulty.boardSize
    return when (task) {
        AlarmTask.ADDITION -> stringResource(settings.arithmeticDifficulty.description)
        AlarmTask.MEMORY -> stringResource(R.string.memory_difficulty_info, side, stringResource(difficulty.memorySpeed))
        AlarmTask.CHASE -> stringResource(difficulty.chaseDescription)
        AlarmTask.COLOR -> stringResource(R.string.color_info, side + 1)
        AlarmTask.ORDER -> stringResource(R.string.order_info, side * side)
        AlarmTask.ODD_ONE -> stringResource(R.string.odd_info, side + 1)
        AlarmTask.MAZE -> stringResource(R.string.maze_info, side + 1)
        AlarmTask.OPPOSITE -> stringResource(R.string.opposite_info, Direction.choices(difficulty).size)
        AlarmTask.PICTURE -> stringResource(R.string.picture_info, side)
        AlarmTask.TIMING -> stringResource(when (difficulty) {
            TaskDifficulty.EASY -> R.string.timing_easy_info
            TaskDifficulty.MEDIUM -> R.string.timing_medium_info
            TaskDifficulty.HARD -> R.string.timing_hard_info
        })
        AlarmTask.RETYPE -> stringResource(R.string.retype_info, side * 2)
    }
}

internal val AlarmTask.title: Int
    get() = when (this) {
        AlarmTask.ADDITION -> R.string.task_addition
        AlarmTask.MEMORY -> R.string.task_memory
        AlarmTask.CHASE -> R.string.task_chase
        AlarmTask.COLOR -> R.string.task_color
        AlarmTask.ORDER -> R.string.task_order
        AlarmTask.ODD_ONE -> R.string.task_odd_one
        AlarmTask.MAZE -> R.string.task_maze
        AlarmTask.OPPOSITE -> R.string.task_opposite
        AlarmTask.PICTURE -> R.string.task_picture
        AlarmTask.TIMING -> R.string.task_timing
        AlarmTask.RETYPE -> R.string.task_retype
    }

private val ArithmeticDifficulty.title: Int
    get() = when (this) {
        ArithmeticDifficulty.VERY_EASY -> R.string.difficulty_very_easy
        ArithmeticDifficulty.EASY -> R.string.difficulty_easy
        ArithmeticDifficulty.MEDIUM -> R.string.difficulty_medium
        ArithmeticDifficulty.HARD -> R.string.difficulty_hard
        ArithmeticDifficulty.VERY_HARD -> R.string.difficulty_very_hard
    }

private val ArithmeticDifficulty.description: Int
    get() = when (this) {
        ArithmeticDifficulty.VERY_EASY -> R.string.arithmetic_very_easy_info
        ArithmeticDifficulty.EASY -> R.string.arithmetic_easy_info
        ArithmeticDifficulty.MEDIUM -> R.string.arithmetic_medium_info
        ArithmeticDifficulty.HARD -> R.string.arithmetic_hard_info
        ArithmeticDifficulty.VERY_HARD -> R.string.arithmetic_very_hard_info
    }

private val TaskDifficulty.title: Int
    get() = when (this) {
        TaskDifficulty.EASY -> R.string.difficulty_easy
        TaskDifficulty.MEDIUM -> R.string.difficulty_medium
        TaskDifficulty.HARD -> R.string.difficulty_hard
    }

private val TaskDifficulty.memorySpeed: Int
    get() = when (this) {
        TaskDifficulty.EASY -> R.string.memory_speed_slow
        TaskDifficulty.MEDIUM -> R.string.memory_speed_medium
        TaskDifficulty.HARD -> R.string.memory_speed_fast
    }

private val TaskDifficulty.chaseDescription: Int
    get() = when (this) {
        TaskDifficulty.EASY -> R.string.chase_easy_info
        TaskDifficulty.MEDIUM -> R.string.chase_medium_info
        TaskDifficulty.HARD -> R.string.chase_hard_info
    }
