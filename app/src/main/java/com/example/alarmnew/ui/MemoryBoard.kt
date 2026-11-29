package com.example.alarmnew.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.alarmnew.R
import kotlinx.coroutines.delay

internal suspend fun playMemoryPattern(pattern: List<Int>, flashMillis: Long, highlight: (Int?) -> Unit) {
    delay(300L)
    pattern.forEach { tile ->
        highlight(tile)
        delay(flashMillis)
        highlight(null)
        delay(220L)
    }
}

@Composable
internal fun MemoryBoard(
    side: Int,
    highlighted: Int?,
    modifier: Modifier = Modifier,
    exampleOrder: List<Int> = emptyList(),
    inputEnabled: Boolean = false,
    onTile: ((Int) -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(if (side == 4) 9.dp else 13.dp)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(side) { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(side) { column ->
                    val tile = row * side + column
                    val lit = highlighted == tile
                    val exampleNumber = exampleOrder.indexOf(tile) + 1
                    val color by animateColorAsState(
                        when {
                            lit -> colors.primary
                            exampleNumber > 0 -> colors.primaryContainer
                            else -> colors.surfaceContainerHighest
                        },
                        label = "Memory tile color",
                    )
                    val label = stringResource(if (lit) R.string.memory_tile_lit else R.string.memory_tile, tile + 1)
                    Box(
                        modifier = Modifier.weight(1f).aspectRatio(1f).clip(shape)
                            .background(color).border(1.dp, colors.outlineVariant, shape)
                            .then(if (onTile == null) Modifier else Modifier
                                .semantics { contentDescription = label }
                                .clickable(enabled = inputEnabled, role = Role.Button) { onTile(tile) }),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (exampleNumber > 0) {
                            Text(exampleNumber.toString(), color = if (lit) colors.onPrimary else colors.onPrimaryContainer)
                        }
                    }
                }
            }
        }
    }
}
