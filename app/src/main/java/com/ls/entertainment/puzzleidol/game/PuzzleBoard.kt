package com.ls.entertainment.puzzleidol.game

import kotlin.random.Random

/**
 * Immutable puzzle state. `tiles[position]` is the piece there, positions run row by row,
 * and a piece's number is its home position.
 */
class PuzzleBoard(val columns: Int, val rows: Int, val tiles: List<Int>) {
    val isSolved: Boolean get() = tiles.indices.all { tiles[it] == it }

    /** True when the two pieces touch here the same way they do in the picture. */
    fun joined(a: Int, b: Int): Boolean {
        if (a !in tiles.indices || b !in tiles.indices) return false
        val dx = column(b) - column(a)
        val dy = row(b) - row(a)
        if (kotlin.math.abs(dx) + kotlin.math.abs(dy) != 1) return false
        return column(tiles[b]) - column(tiles[a]) == dx && row(tiles[b]) - row(tiles[a]) == dy
    }

    /** Positions of the cluster containing [position]. */
    fun group(position: Int): Set<Int> {
        val found = mutableSetOf(position)
        val queue = ArrayDeque(listOf(position))
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (next in intArrayOf(current - 1, current + 1, current - columns, current + columns)) {
                if (next !in found && joined(current, next)) {
                    found += next
                    queue += next
                }
            }
        }
        return found
    }

    /** Clusters holding two pieces that were not joined in [previous]. */
    fun newlyJoined(previous: PuzzleBoard): List<Set<Int>> = tiles.indices
        .filter { position ->
            listOf(position + 1, position + columns).any { next ->
                joined(position, next) && !previous.joined(
                    previous.tiles.indexOf(tiles[position]), previous.tiles.indexOf(tiles[next]),
                )
            }
        }
        .map(::group)
        .distinct()

    /** The position [columnStep] right and [rowStep] down, or null when off the board. */
    fun offset(position: Int, columnStep: Int, rowStep: Int): Int? {
        val column = column(position) + columnStep
        val row = row(position) + rowStep
        return if (column in 0 until columns && row in 0 until rows) row * columns + column else null
    }

    /**
     * Drags the cluster at [from] so that its piece lands on [to]. Pieces in the way move into
     * the cells the cluster left. Null when nothing would move or the cluster leaves the board.
     */
    fun move(from: Int, to: Int): PuzzleBoard? {
        if (from !in tiles.indices || to !in tiles.indices || from == to) return null
        val dx = column(to) - column(from)
        val dy = row(to) - row(from)
        val source = group(from)
        val fits = source.all { column(it) + dx in 0 until columns && row(it) + dy in 0 until rows }
        if (!fits) return null
        val delta = dy * columns + dx
        val target = source.mapTo(mutableSetOf()) { it + delta }
        val next = tiles.toMutableList()
        for (position in source) next[position + delta] = tiles[position]
        for (position in target - source) {
            // Walk back along the drag to the vacated cell, which keeps displaced pieces in order.
            var free = position - delta
            while (free - delta in source && free in target) free -= delta
            next[free] = tiles[position]
        }
        return PuzzleBoard(columns, rows, next)
    }

    /** Puts one more piece in its home cell, or null when solved. */
    fun hint(): PuzzleBoard? {
        val position = tiles.indices.firstOrNull { tiles[it] != it } ?: return null
        val holder = tiles.indexOf(position)
        val next = tiles.toMutableList()
        next[position] = position
        next[holder] = tiles[position]
        return PuzzleBoard(columns, rows, next)
    }

    fun save(): String = tiles.joinToString(",")

    private fun column(position: Int) = position % columns
    private fun row(position: Int) = position / columns

    companion object {
        /** A shuffle where no two pieces start already joined. */
        fun shuffled(columns: Int, rows: Int, random: Random = Random.Default): PuzzleBoard {
            val order = MutableList(columns * rows) { it }
            while (true) {
                order.shuffle(random)
                val board = PuzzleBoard(columns, rows, order.toList())
                val anyJoined = order.indices.any { board.group(it).size > 1 }
                if (!anyJoined) return board
            }
        }

        fun restore(columns: Int, rows: Int, saved: String): PuzzleBoard? {
            val tiles = saved.split(",").map { it.toIntOrNull() ?: return null }
            val complete = tiles.size == columns * rows && tiles.sorted() == List(tiles.size) { it }
            return if (complete) PuzzleBoard(columns, rows, tiles) else null
        }
    }
}
