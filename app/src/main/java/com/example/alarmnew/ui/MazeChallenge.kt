package com.example.alarmnew.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.alarmnew.R
import com.example.alarmnew.alarm.Direction
import com.example.alarmnew.alarm.Maze
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sin

@Composable
internal fun MazeChallenge(maze: Maze, onInput: () -> Unit, onComplete: () -> Unit) {
    var cell by rememberSaveable { mutableIntStateOf(0) }

    fun move(direction: Direction) {
        if (cell == maze.exit) return
        val next = maze.move(cell, direction)
        if (next == cell) return
        cell = next
        onInput()
        if (cell == maze.exit) onComplete()
    }

    TiltControls(::move)
    Text(stringResource(R.string.maze_prompt))
    val progress = stringResource(R.string.maze_progress, cell / maze.side + 1, cell % maze.side + 1)
    MazeBoard(maze, cell, Modifier.widthIn(max = 260.dp).fillMaxWidth().semantics { contentDescription = progress })
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Direction.cardinal.forEach { direction ->
            OutlinedButton(
                onClick = { move(direction) },
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                contentPadding = PaddingValues(0.dp),
            ) { Text(direction.arrow, fontSize = 22.sp) }
        }
    }
}

@Composable
internal fun MazeBoard(maze: Maze, cell: Int, modifier: Modifier) {
    val wall = MaterialTheme.colorScheme.onSurface
    val background = MaterialTheme.colorScheme.surfaceContainer
    val ball = MaterialTheme.colorScheme.primary
    Canvas(modifier.aspectRatio(1f)) {
        val step = size.width / maze.side
        val stroke = step * 0.055f
        drawRect(background)
        drawRect(wall, style = Stroke(stroke))
        for (index in 0..maze.exit) {
            val x = index % maze.side * step
            val y = index / maze.side * step
            if (index % maze.side > 0 && maze.move(index, Direction.LEFT) == index) {
                drawLine(wall, Offset(x, y), Offset(x, y + step), stroke, StrokeCap.Round)
            }
            if (index >= maze.side && maze.move(index, Direction.UP) == index) {
                drawLine(wall, Offset(x, y), Offset(x + step, y), stroke, StrokeCap.Round)
            }
        }
        fun centerOf(index: Int) = Offset((index % maze.side + 0.5f) * step, (index / maze.side + 0.5f) * step)
        drawCircle(Color(0xFFE6A325), step * 0.31f, centerOf(maze.exit), style = Stroke(step * 0.11f))
        drawCircle(ball, step * 0.28f, centerOf(cell))
    }
}

@Composable
private fun TiltControls(onMove: (Direction) -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val move by rememberUpdatedState(onMove)
    LifecycleResumeEffect(view) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = manager.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            private var lastStep = 0L
            private var neutral: Offset? = null

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val gravity = when (view.display?.rotation) {
                    Surface.ROTATION_90 -> Offset(-y, -x)
                    Surface.ROTATION_180 -> Offset(x, -y)
                    Surface.ROTATION_270 -> Offset(y, x)
                    else -> Offset(-x, y)
                }
                // Pitch still changes when the phone starts upright and gravity.y is at its peak.
                val pitch = atan2(gravity.y, event.values[2])
                val origin = neutral
                if (origin == null) {
                    neutral = Offset(gravity.x, pitch)
                    return
                }
                val tilt = Offset(gravity.x - origin.x, SensorManager.GRAVITY_EARTH * sin(pitch - origin.y))
                if (maxOf(abs(tilt.x), abs(tilt.y)) < 1.5f || event.timestamp - lastStep < 300_000_000L) return
                lastStep = event.timestamp
                move(Direction.fromMotion(tilt.x, tilt.y, diagonals = false))
            }
        }
        if (sensor != null) manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onPauseOrDispose { manager.unregisterListener(listener) }
    }
}
