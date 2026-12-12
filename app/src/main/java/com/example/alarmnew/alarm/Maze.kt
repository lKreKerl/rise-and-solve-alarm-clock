package com.example.alarmnew.alarm

import kotlin.random.Random

internal class Maze(val side: Int, random: Random) {
    val exit = side * side - 1
    private val passages = List(side * side) { mutableSetOf<Direction>() }

    init {
        // Carve a spanning tree so every cell, including the exit, can be reached.
        fun visit(cell: Int) {
            for (direction in Direction.cardinal.shuffled(random)) {
                val x = cell % side + direction.dx
                val y = cell / side + direction.dy
                if (x !in 0 until side || y !in 0 until side) continue
                val next = y * side + x
                if (passages[next].isNotEmpty()) continue
                passages[cell].add(direction)
                passages[next].add(direction.opposite)
                visit(next)
            }
        }
        visit(0)
    }

    fun move(cell: Int, direction: Direction): Int {
        if (direction !in passages[cell]) return cell
        return cell + direction.dx + direction.dy * side
    }
}
