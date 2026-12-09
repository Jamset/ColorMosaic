package com.jamset.colormosaic

import org.junit.Assert.*
import org.junit.Test

class MosaicTest {
    @Test
    fun scrambledLevelsKeepTheColorInventoryAndIncreaseInSize() {
        val levels = (1..45).map(Mosaic::fresh)
        levels.forEach { game ->
            assertFalse(game.complete)
            assertEquals(game.target.sorted(), game.board.sorted())
        }
        assertTrue(levels[9].size > levels.first().size)
        assertEquals(3, levels.first().target.filter { it >= 0 }.toSet().size)
    }

    @Test
    fun liftStopsAtCapacityAndPlacementLocksCorrectTiles() {
        val game = Mosaic.fresh()
        val wrong = game.board.indices.first { game.board[it] >= 0 && game.board[it] != game.target[it] }
        val lifted = game.copy(tray = List(11) { 0 }).lift(wrong)
        assertEquals(12, lifted.tray.size)
        assertEquals(HOLE, lifted.board[wrong])
        val expected = game.target[wrong]
        val placed = lifted.copy(tray = listOf(expected)).place(wrong, expected, false)
        assertEquals(expected, placed.board[wrong])
        assertEquals(placed, placed.lift(wrong))
    }

    @Test
    fun magnetFindsMatchingPigmentAndConservesTiles() {
        val game = Mosaic.fresh().copy(magnets = 1)
        val wrong = game.board.indices.first { game.board[it] >= 0 && game.board[it] != game.target[it] }
        val swapped = game.magnet(wrong)
        assertEquals(game.target[wrong], swapped.board[wrong])
        assertEquals(game.board.sorted(), swapped.board.sorted())
        assertEquals(0, swapped.magnets)
        val lifted = game.lift(wrong)
        assertEquals(game.target[wrong], lifted.magnet(wrong).board[wrong])
    }

    @Test
    fun sweepAndHammerKeepPigmentsAvailableInTheBox() {
        val game = Mosaic.fresh(20)
        val full = game.copy(tray = List(12) { 0 })
        val swept = full.sweep()
        assertTrue(swept.tray.isEmpty())
        assertEquals(full.tray, swept.box)
        val wrong = game.board.indices.first { game.board[it] >= 0 && game.board[it] != game.target[it] }
        val hammered = game.hammer(wrong)
        assertTrue(hammered.box.size in 1..8)
        assertEquals(HOLE, hammered.board[wrong])
        assertEquals(0, hammered.hammers)
        assertEquals(game.board.filter { it >= 0 }.sorted(), (hammered.board.filter { it >= 0 } + hammered.box).sorted())
        assertEquals(listOf(3, 5, 8, 10), listOf(5, 10, 20, 40).map { Mosaic.fresh(it).hammerSize })
    }

    @Test
    fun winsAwardToolsAtTheirIntervalsAndScrewAddsOneHole() {
        var game = Mosaic.fresh().copy(sweeps = 0)
        repeat(6) {
            game = game.copy(board = game.target).next()
        }
        assertEquals(7, game.level)
        assertEquals(3, game.screws)
        assertEquals(2, game.magnets)
        assertEquals(2, game.sweeps)
        assertEquals(13, game.addSlot().capacity)
        assertEquals(2, game.addSlot().addSlot().screws)
        assertEquals(1, game.hammers)
    }
}
