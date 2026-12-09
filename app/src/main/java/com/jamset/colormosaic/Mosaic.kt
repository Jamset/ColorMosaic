package com.jamset.colormosaic

import kotlin.math.abs
import kotlin.random.Random

internal const val HOLE = -1
internal const val OUTSIDE = -2

internal enum class Tool { NONE, MAGNET, HAMMER }

internal data class Mosaic(
    val level: Int,
    val board: List<Int>,
    val tray: List<Int> = emptyList(),
    val box: List<Int> = emptyList(),
    val extraSlots: Int = 0,
    val screws: Int = 0,
    val magnets: Int = 0,
    val sweeps: Int = 1,
    val hammers: Int = 0,
) {
    val size get() = boardSize(level)
    val target get() = picture(level)
    val capacity get() = 12 + extraSlots
    val complete get() = board == target
    val hammerSize get() = when {
        level >= 40 -> 10
        level >= 20 -> 8
        level >= 10 -> 5
        else -> 3
    }

    fun lift(index: Int): Mosaic {
        val color = board[index]
        val expected = target
        if (color < 0 || color == expected[index] || tray.size == capacity) return this
        val tiles = region(index) { board[it] == color && expected[it] != color }
            .take(capacity - tray.size)
        val changed = board.toMutableList()
        tiles.forEach { changed[it] = HOLE }
        return copy(board = changed, tray = tray + List(tiles.size) { color })
    }

    fun place(index: Int, color: Int, fromBox: Boolean): Mosaic {
        val expected = target
        if (board[index] != HOLE || expected[index] != color) return this
        val source = (if (fromBox) box else tray).toMutableList()
        val count = source.count { it == color }
        if (count == 0) return this
        val changed = board.toMutableList()
        region(index) { board[it] == HOLE && expected[it] == color }.take(count).forEach {
            changed[it] = color
            source.remove(color)
        }
        return if (fromBox) copy(board = changed, box = source)
        else copy(board = changed, tray = source)
    }

    fun magnet(index: Int): Mosaic {
        val expected = target
        val wanted = expected[index]
        val displaced = board[index]
        if (magnets == 0 || wanted < 0 || displaced == wanted) return this
        val changed = board.toMutableList()
        val donor = board.indices.firstOrNull { board[it] == wanted && expected[it] != wanted }
        changed[index] = wanted
        if (donor != null) {
            changed[donor] = displaced
            return copy(board = changed, magnets = magnets - 1)
        }
        val sourceIsBox = wanted !in tray
        val source = (if (sourceIsBox) box else tray).toMutableList()
        val sourceIndex = source.indexOf(wanted)
        if (sourceIndex < 0) return this
        if (displaced == HOLE) source.removeAt(sourceIndex) else source[sourceIndex] = displaced
        return if (sourceIsBox) copy(board = changed, box = source, magnets = magnets - 1)
        else copy(board = changed, tray = source, magnets = magnets - 1)
    }

    fun sweep(): Mosaic =
        if (sweeps > 0 && tray.size == capacity) copy(tray = emptyList(), box = box + tray, sweeps = sweeps - 1)
        else this

    fun hammer(index: Int): Mosaic {
        val expected = target
        if (level < 5 || hammers == 0 || board[index] < 0 || board[index] == expected[index]) return this
        val tiles = region(index) { board[it] >= 0 && board[it] != expected[it] }.take(hammerSize)
        val changed = board.toMutableList()
        tiles.forEach { changed[it] = HOLE }
        return copy(board = changed, box = box + tiles.map(board::get), hammers = hammers - 1)
    }

    fun addSlot(): Mosaic =
        if (screws > 0 && extraSlots == 0) copy(extraSlots = 1, screws = screws - 1) else this

    fun next(): Mosaic {
        if (!complete) return this
        val nextLevel = level + 1
        return fresh(nextLevel).copy(
            screws = screws + if (level % 2 == 0) 1 else 0,
            magnets = magnets + if (level % 3 == 0) 1 else 0,
            sweeps = sweeps + if (level >= 5) 1 else 0,
        )
    }

    fun restart(): Mosaic = copy(board = fresh(level).board, tray = emptyList(), box = emptyList())

    private fun region(start: Int, allowed: (Int) -> Boolean): List<Int> {
        val width = size
        val visited = linkedSetOf(start)
        val pending = ArrayDeque<Int>()
        pending.add(start)
        while (pending.isNotEmpty()) {
            val cell = pending.removeFirst()
            val column = cell % width
            val row = cell / width
            val neighbors = listOfNotNull(
                (cell - 1).takeIf { column > 0 },
                (cell + 1).takeIf { column < width - 1 },
                (cell - width).takeIf { row > 0 },
                (cell + width).takeIf { row < width - 1 },
            )
            for (neighbor in neighbors) {
                if (allowed(neighbor) && visited.add(neighbor)) pending.add(neighbor)
            }
        }
        return visited.toList()
    }

    companion object {
        fun fresh(level: Int = 1): Mosaic {
            val target = picture(level)
            val active = target.indices.filter { target[it] >= 0 }
            val shuffled = active.map(target::get).shuffled(Random(level))
            val board = target.toMutableList()
            active.zip(shuffled).forEach { (index, color) -> board[index] = color }
            if (board == target) {
                val first = active.first()
                val other = active.first { target[it] != target[first] }
                board[first] = target[other]
                board[other] = target[first]
            }
            return Mosaic(level, board, hammers = if (level >= 5) 1 else 0)
        }
    }
}

private fun boardSize(level: Int) = 7 + 2 * minOf(level - 1, 12)

private fun picture(level: Int): List<Int> {
    val size = boardSize(level)
    val middle = size / 2
    val paletteSize = minOf(3 + (level - 1) / 2, 8)
    val colors = (0 until 8).shuffled(Random(level + 43)).take(paletteSize)
    return List(size * size) { index ->
        val x = index % size - middle
        val y = index / size
        val widestRow = middle - 1
        val bottom = size - 3
        val radius = if (y <= widestRow) y else bottom - y
        when {
            y <= bottom && abs(x) <= radius -> {
                val segment = when {
                    abs(x) == radius -> 0
                    x <= 0 && y <= widestRow -> 1
                    x >= 0 && y > widestRow -> 2
                    else -> 3 + (abs(x) + y / 2) % maxOf(1, paletteSize - 3)
                }
                colors[segment % paletteSize]
            }
            y > bottom && x == (if (y % 2 == 0) 0 else 1) -> colors[2]
            else -> OUTSIDE
        }
    }
}
