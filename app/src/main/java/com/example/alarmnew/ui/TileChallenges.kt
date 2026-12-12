package com.example.alarmnew.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarmnew.R
import kotlin.math.roundToInt

private val playingBoard = Modifier.widthIn(max = 300.dp).fillMaxWidth()

@Composable
private fun TileGrid(side: Int, modifier: Modifier, tile: @Composable (Int, Modifier) -> Unit) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(side) { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(side) { column ->
                    tile(row * side + column, Modifier.weight(1f).aspectRatio(1f))
                }
            }
        }
    }
}

@Composable
internal fun SymbolBoard(
    side: Int,
    symbols: List<String>,
    modifier: Modifier,
    completed: Set<Int> = emptySet(),
    onTap: ((Int) -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(if (onTap == null) 5.dp else 12.dp)
    TileGrid(side, modifier) { index, tile ->
        val done = index in completed
        Box(
            modifier = tile.clip(shape).background(if (done) colors.primary else colors.surfaceContainerHighest)
                .then(if (onTap == null) Modifier else Modifier.clickable(enabled = !done, role = Role.Button) { onTap(index) }),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                symbols[index], color = if (done) colors.onPrimary else colors.onSurface,
                fontSize = if (onTap == null) 12.sp else 24.sp, fontWeight = FontWeight.SemiBold,
                lineHeight = if (onTap == null) 14.sp else 28.sp, maxLines = 1,
            )
        }
    }
}

@Composable
internal fun OrderChallenge(side: Int, tiles: List<Int>, onComplete: () -> Unit) {
    var next by rememberSaveable { mutableIntStateOf(0) }
    var wrong by rememberSaveable { mutableStateOf(false) }
    val labels = remember(tiles) { tiles.map { (it + 1).toString() } }
    val completed = tiles.indices.filter { tiles[it] < next }.toSet()
    Text(stringResource(R.string.order_next, next + 1))
    SymbolBoard(side, labels, playingBoard, completed) { index ->
        wrong = tiles[index] != next
        if (!wrong) {
            if (next == tiles.lastIndex) onComplete() else next++
        }
    }
    if (wrong) RetryHint()
}

@Composable
internal fun OddChallenge(side: Int, tiles: List<Char>, onComplete: () -> Unit) {
    var wrong by rememberSaveable { mutableStateOf(false) }
    val labels = remember(tiles) { tiles.map { it.toString() } }
    Text(stringResource(R.string.odd_info, side))
    SymbolBoard(side, labels, playingBoard) { index ->
        if (tiles.count { it == tiles[index] } == 1) onComplete() else wrong = true
    }
    if (wrong) RetryHint()
}

@Composable
internal fun PictureChallenge(side: Int, tiles: List<Int>, onComplete: () -> Unit) {
    var pieces by rememberSaveable { mutableStateOf<List<Int>>(tiles) }
    var first by rememberSaveable { mutableIntStateOf(-1) }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(
            ImageBitmap.imageResource(R.drawable.puzzle_sunrise),
            contentDescription = stringResource(R.string.picture_reference),
            modifier = Modifier.size(86.dp).clip(RoundedCornerShape(10.dp)),
        )
        Text(stringResource(R.string.picture_prompt), Modifier.weight(1f))
    }
    PictureBoard(side, pieces, playingBoard, first) { index ->
        if (first == -1) {
            first = index
        } else {
            val swapped = ArrayList(pieces)
            swapped[first] = pieces[index]
            swapped[index] = pieces[first]
            first = -1
            pieces = swapped
            if (swapped.indices.all { swapped[it] == it }) onComplete()
        }
    }
}

@Composable
internal fun PictureBoard(
    side: Int,
    pieces: List<Int>,
    modifier: Modifier,
    selectedIndex: Int = -1,
    onTap: ((Int) -> Unit)? = null,
) {
    val picture = ImageBitmap.imageResource(R.drawable.puzzle_sunrise)
    val shape = RoundedCornerShape(6.dp)
    TileGrid(side, modifier) { index, tile ->
        val piece = pieces[index]
        val isSelected = selectedIndex == index
        val interaction = if (onTap == null) Modifier else {
            val description = stringResource(R.string.picture_piece, piece + 1, index + 1)
            Modifier.semantics { contentDescription = description; selected = isSelected }
                .clickable(role = Role.Button) { onTap(index) }
        }
        val frame = if (isSelected) Modifier.border(4.dp, MaterialTheme.colorScheme.primary, shape) else Modifier
        Canvas(tile.clip(shape).then(interaction).then(frame)) {
            val column = piece % side
            val row = piece / side
            val left = column * picture.width / side
            val top = row * picture.height / side
            drawImage(
                picture,
                srcOffset = IntOffset(left, top),
                srcSize = IntSize((column + 1) * picture.width / side - left, (row + 1) * picture.height / side - top),
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            )
        }
    }
}
