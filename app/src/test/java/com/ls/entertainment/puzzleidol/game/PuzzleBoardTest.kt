package com.ls.entertainment.puzzleidol.game

import com.ls.entertainment.puzzleidol.data.model.Difficulty
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleBoardTest {
    // 3 columns x 4 rows; position = row * 3 + column; a piece's number is its home position.
    private fun board(vararg tiles: Int) = PuzzleBoard(3, 4, tiles.toList())

    private fun PuzzleBoard.joinedPairs() =
        tiles.indices.sumOf { group(it).size - 1 }

    @Test
    fun shuffled_hasEveryPieceOnceAndNothingJoined() {
        for (difficulty in Difficulty.entries) {
            repeat(200) { seed ->
                val board = PuzzleBoard.shuffled(difficulty.columns, difficulty.rows, Random(seed))
                assertEquals((0 until difficulty.columns * difficulty.rows).toList(), board.tiles.sorted())
                assertEquals(0, board.joinedPairs())
                assertFalse(board.isSolved)
            }
        }
    }

    @Test
    fun group_joinsOnlyCorrectNeighbours() {
        // pieces 0,1 side by side and 4 under 1, all shifted one row down
        val board = board(9, 10, 11, 0, 1, 8, 7, 4, 6, 3, 2, 5)
        assertEquals(setOf(3, 4, 7), board.group(3))
        assertEquals(setOf(3, 4, 7), board.group(7))
    }

    @Test
    fun group_doesNotWrapAroundRows() {
        // pieces 2 and 3 are consecutive numbers but not neighbours in the picture
        val board = board(2, 3, 11, 10, 9, 8, 7, 6, 5, 4, 1, 0)
        assertEquals(setOf(0), board.group(0))
    }

    @Test
    fun move_singlePiece_swaps() {
        val board = board(11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0)
        assertEquals(listOf(9, 10, 11, 8, 7, 6, 5, 4, 3, 2, 1, 0), board.move(0, 2)!!.tiles)
    }

    @Test
    fun move_cluster_movesTogetherAndDisplacedPiecesFillTheGap() {
        val board = board(0, 1, 9, 8, 7, 6, 5, 4, 3, 2, 11, 10)
        // cluster at positions 0,1 moves down two rows onto 6,7
        val moved = board.move(1, 7)!!
        assertEquals(listOf(5, 4, 9, 8, 7, 6, 0, 1, 3, 2, 11, 10), moved.tiles)
    }

    @Test
    fun move_clusterOverlappingItsTarget_keepsDisplacedOrder() {
        val board = board(0, 1, 9, 8, 7, 6, 5, 4, 3, 2, 11, 10)
        // one column to the right: target overlaps position 1
        assertEquals(listOf(9, 0, 1, 8, 7, 6, 5, 4, 3, 2, 11, 10), board.move(0, 1)!!.tiles)
    }

    @Test
    fun move_outsideTheBoardOrNowhere_isRejected() {
        val board = board(0, 1, 9, 8, 7, 6, 5, 4, 3, 2, 11, 10)
        assertNull(board.move(0, 2)) // cluster would stick out on the right
        assertNull(board.move(0, 0))
        assertNull(board.move(0, 12))
        assertNull(board.move(-1, 3))
    }

    @Test
    fun newlyJoined_isTheClusterThatGrew() {
        // 0 and 1 are joined already; 2 lands next to them
        val before = board(0, 1, 9, 8, 7, 6, 5, 4, 3, 2, 11, 10)
        val after = before.move(9, 2)!!
        assertEquals(listOf(setOf(0, 1, 2)), after.newlyJoined(before))
    }

    @Test
    fun newlyJoined_ignoresClustersThatOnlyMoved() {
        val before = board(0, 1, 9, 8, 7, 6, 5, 4, 3, 2, 11, 10)
        assertEquals(emptyList<Set<Int>>(), before.move(0, 1)!!.newlyJoined(before))
    }

    @Test
    fun offset_stopsAtTheEdges() {
        val board = board(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)
        assertEquals(7, board.offset(3, 1, 1))
        assertNull(board.offset(2, 1, 0)) // no wrapping onto the next row
        assertNull(board.offset(0, 0, -1))
        assertNull(board.offset(9, 0, 1))
    }

    @Test
    fun hint_putsOnePieceHome_untilSolved() {
        var board = PuzzleBoard.shuffled(4, 5, Random(3))
        var steps = 0
        while (!board.isSolved) {
            val next = board.hint()!!
            val home = next.tiles.indices.count { next.tiles[it] == it }
            assertTrue(home > board.tiles.indices.count { board.tiles[it] == it })
            board = next
            steps++
        }
        assertTrue(steps <= 19)
        assertNull(board.hint())
    }

    @Test
    fun savedText_roundTrips_andGarbageIsRejected() {
        val board = PuzzleBoard.shuffled(3, 4, Random(1))
        assertEquals(board.tiles, PuzzleBoard.restore(3, 4, board.save())!!.tiles)
        assertNull(PuzzleBoard.restore(4, 5, board.save()))
        assertNull(PuzzleBoard.restore(3, 4, "1,1,2,3,4,5,6,7,8,9,10,11"))
        assertNull(PuzzleBoard.restore(3, 4, "abc"))
    }
}
