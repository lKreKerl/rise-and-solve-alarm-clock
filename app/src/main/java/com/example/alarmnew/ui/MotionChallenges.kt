package com.example.alarmnew.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarmnew.R
import com.example.alarmnew.alarm.Direction
import com.example.alarmnew.alarm.TimingTarget
import kotlin.math.abs

@Composable
internal fun OppositeChallenge(arrow: Direction, diagonals: Boolean, onComplete: () -> Unit) {
    var wrong by rememberSaveable { mutableStateOf(false) }
    Text(stringResource(R.string.opposite_prompt))
    Box(
        modifier = Modifier.fillMaxWidth().height(200.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(24.dp))
            .pointerInput(arrow, onComplete) {
                val minimum = 24.dp.toPx()
                var movement = Offset.Zero
                detectDragGestures(
                    onDragStart = { movement = Offset.Zero },
                    onDrag = { change, amount ->
                        change.consume()
                        movement += amount
                    },
                    onDragEnd = {
                        if (movement.getDistance() >= minimum) {
                            val swipe = Direction.fromMotion(movement.x, movement.y, diagonals)
                            if (swipe == arrow.opposite) onComplete() else wrong = true
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(arrow.arrow, fontSize = 84.sp, lineHeight = 96.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
    if (wrong) Text(stringResource(R.string.opposite_retry), color = MaterialTheme.colorScheme.error)
}

@Composable
internal fun TimingChallenge(target: TimingTarget, onComplete: () -> Unit) {
    var missedAt by rememberSaveable { mutableStateOf<Float?>(null) }
    Text(stringResource(R.string.timing_prompt))
    val button = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    val stopped = missedAt
    if (stopped == null) {
        var position by remember { mutableFloatStateOf(0f) }
        // Gameplay still needs a moving target when system animations are disabled.
        LaunchedEffect(target) {
            val start = withFrameNanos { it }
            val travel = target.travelMillis * 1_000_000L
            while (true) {
                withFrameNanos { now ->
                    val phase = (now - start) % (2 * travel)
                    position = 1f - abs(phase - travel).toFloat() / travel
                }
            }
        }
        TimingBar(target) { position }
        Button(onClick = {
            val hit = position
            if (target.contains(hit)) onComplete() else missedAt = hit
        }, modifier = button) { Text(stringResource(R.string.timing_stop)) }
    } else {
        TimingBar(target) { stopped }
        Button(onClick = { missedAt = null }, modifier = button) { Text(stringResource(R.string.timing_retry)) }
    }
}

@Composable
internal fun TimingBar(target: TimingTarget, position: () -> Float) {
    val track = MaterialTheme.colorScheme.outlineVariant
    val marker = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.fillMaxWidth().height(52.dp)) {
        val inset = 5.dp.toPx()
        val length = size.width - inset * 2
        val top = size.height * 0.25f
        val height = size.height / 2
        val radius = CornerRadius(6.dp.toPx())
        drawRoundRect(track, Offset(inset, top), Size(length, height), radius)
        drawRoundRect(
            Color(0xFF219861),
            Offset(inset + length * target.start, top),
            Size(length * (target.end - target.start), height),
            radius,
        )
        val x = inset + length * position()
        drawLine(marker, Offset(x, inset), Offset(x, size.height - inset), 5.dp.toPx(), StrokeCap.Round)
    }
}
