package com.mahjong.engine

import androidx.compose.ui.graphics.Color
import com.mahjong.domain.model.GameStatus
import com.mahjong.domain.model.MahjongGame
import com.mahjong.domain.model.MahjongLevel
import com.mahjong.domain.model.MahjongTile
import com.mahjong.domain.model.MahjongTileDef

object MahjongPalette {
    val tileColors: List<Color> = listOf(
        Color(0xFFEF5350),
        Color(0xFF42A5F5),
        Color(0xFF66BB6A),
        Color(0xFFFFA726),
        Color(0xFFAB47BC),
        Color(0xFF26A69A),
        Color(0xFF5C6BC0),
        Color(0xFFEC407A),
        Color(0xFF8D6E63),
        Color(0xFF78909C),
        Color(0xFFD4E157),
        Color(0xFF29B6F6),
        Color(0xFFFF7043),
        Color(0xFF7E57C2),
        Color(0xFF26C6DA),
        Color(0xFF9CCC65),
        Color(0xFFFFCA28),
        Color(0xFF5D4037)
    )

    fun colorForIndex(index: Int): Color = tileColors[index % tileColors.size]

    val tileLabels: List<String> = listOf(
        "Bamboo 1", "Bamboo 2", "Bamboo 3", "Bamboo 4", "Bamboo 5",
        "Circle 1", "Circle 2", "Circle 3", "Circle 4", "Circle 5",
        "Character 1", "Character 2", "Character 3", "Character 4", "Character 5",
        "Wind E", "Wind S", "Wind W"
    )

    fun labelForIndex(index: Int): String = tileLabels.getOrElse(index % tileLabels.size) { "Tile $index" }
}

object MahjongEngine {

    fun createInitialGame(level: MahjongLevel): MahjongGame {
        val tiles = level.tiles.map { def ->
            MahjongTile(
                id = def.id,
                symbolIndex = def.symbolIndex,
                layer = def.layer,
                row = def.row,
                col = def.col
            )
        }
        return MahjongGame(level = level, tiles = tiles)
    }

    fun isTileFree(tiles: List<MahjongTile>, tileId: Int): Boolean {
        val tile = tiles.find { it.id == tileId } ?: return false
        if (tile.matched) return false

        val blockedOnTop = tiles.any { other ->
            !other.matched &&
                other.layer > tile.layer &&
                other.row == tile.row &&
                other.col == tile.col
        }
        if (blockedOnTop) return false

        val leftBlocked = tiles.any { other ->
            !other.matched &&
                other.layer == tile.layer &&
                other.row == tile.row &&
                other.col == tile.col - 1
        }
        val rightBlocked = tiles.any { other ->
            !other.matched &&
                other.layer == tile.layer &&
                other.row == tile.row &&
                other.col == tile.col + 1
        }
        return !(leftBlocked && rightBlocked)
    }

    fun canSelectTile(game: MahjongGame, tileId: Int): Boolean {
        val tile = game.tiles.find { it.id == tileId } ?: return false
        return !tile.matched && isTileFree(game.tiles, tileId)
    }

    fun onTileClick(game: MahjongGame, tileId: Int): MahjongGame {
        if (!canSelectTile(game, tileId)) return game

        val selected = game.firstSelectionId
        if (selected == null) {
            return game.copy(
                firstSelectionId = tileId,
                lastPlayedAt = System.currentTimeMillis()
            )
        }
        if (selected == tileId) {
            return game.copy(
                firstSelectionId = null,
                lastPlayedAt = System.currentTimeMillis()
            )
        }

        val first = game.tiles.find { it.id == selected } ?: return game
        val second = game.tiles.find { it.id == tileId } ?: return game
        if (first.symbolIndex != second.symbolIndex) {
            return game.copy(
                firstSelectionId = tileId,
                lastPlayedAt = System.currentTimeMillis()
            )
        }

        return applyMatch(game, selected, tileId)
    }

    fun applyMatch(game: MahjongGame, tileA: Int, tileB: Int): MahjongGame {
        if (tileA == tileB) return game
        if (!canSelectTile(game, tileA) || !canSelectTile(game, tileB)) return game
        val first = game.tiles.find { it.id == tileA } ?: return game
        val second = game.tiles.find { it.id == tileB } ?: return game
        if (first.symbolIndex != second.symbolIndex) return game

        val updatedTiles = markMatched(game.tiles, tileA, tileB)
        val updated = game.copy(
            tiles = updatedTiles,
            firstSelectionId = null,
            pairsMatched = game.pairsMatched + 1,
            moves = game.moves + 1,
            lastPlayedAt = System.currentTimeMillis()
        )
        return evaluateEnd(updated)
    }

    fun evaluateEnd(game: MahjongGame): MahjongGame {
        if (game.pairsMatched >= game.level.pairCount) {
            return game.copy(status = GameStatus.COMPLETED, completedAt = System.currentTimeMillis())
        }
        val maxMoves = game.level.maxMoves
        if (maxMoves != null && game.moves >= maxMoves) {
            return game.copy(status = GameStatus.FAILED, completedAt = System.currentTimeMillis())
        }
        if (findValidPairs(game).isEmpty() && game.pairsMatched < game.level.pairCount) {
            return game.copy(status = GameStatus.FAILED, completedAt = System.currentTimeMillis())
        }
        return game
    }

    fun findValidPairs(game: MahjongGame): List<Pair<Int, Int>> {
        val free = game.tiles.filter { !it.matched && isTileFree(game.tiles, it.id) }
        val pairs = mutableListOf<Pair<Int, Int>>()
        for (i in free.indices) {
            for (j in i + 1 until free.size) {
                if (free[i].symbolIndex == free[j].symbolIndex) {
                    pairs.add(free[i].id to free[j].id)
                }
            }
        }
        return pairs
    }

    fun getHintMove(game: MahjongGame): Pair<Int, Int>? = findValidPairs(game).firstOrNull()

    fun applyHint(game: MahjongGame): MahjongGame {
        val pair = getHintMove(game) ?: return game
        return applyMatch(game, pair.first, pair.second).copy(hintsUsed = game.hintsUsed + 1)
    }

    fun isWon(game: MahjongGame): Boolean = game.pairsMatched >= game.level.pairCount

    fun validateLevel(level: MahjongLevel): Boolean {
        if (level.tiles.isEmpty() || level.pairCount <= 0) return false
        if (level.tiles.size % 2 != 0) return false
        val counts = level.tiles.groupingBy { it.symbolIndex }.eachCount()
        if (!counts.values.all { it == 2 }) return false
        val game = createInitialGame(level)
        if (isWon(game)) return false
        return solve(game) != null
    }

    fun solve(game: MahjongGame): List<Pair<Int, Int>>? {
        if (isWon(game)) return emptyList()

        data class Node(val state: MahjongGame, val path: List<Pair<Int, Int>>)

        val visited = mutableSetOf(stateKey(game))
        val queue = ArrayDeque<Node>()
        queue.add(Node(game, emptyList()))

        while (queue.isNotEmpty()) {
            val (current, path) = queue.removeFirst()
            if (isWon(current)) return path

            for ((a, b) in findValidPairs(current)) {
                val next = applyMatch(current, a, b)
                val key = stateKey(next)
                if (key in visited) continue
                visited.add(key)
                queue.add(Node(next, path + (a to b)))
            }
            if (visited.size > 12_000) return null
        }
        return null
    }

    fun optimalMoveCount(game: MahjongGame): Int =
        solve(createInitialGame(game.level))?.size ?: game.moves.coerceAtLeast(1)

    private fun markMatched(tiles: List<MahjongTile>, firstId: Int, secondId: Int): List<MahjongTile> =
        tiles.map {
            when (it.id) {
                firstId, secondId -> it.copy(matched = true)
                else -> it
            }
        }

    private fun stateKey(game: MahjongGame): String =
        game.tiles.filter { !it.matched }.sortedBy { it.id }.joinToString("|") { "${it.id}:${it.symbolIndex}" }

    fun defsFromPositions(
        positions: List<Triple<Int, Int, Int>>,
        symbols: List<Int>
    ): List<MahjongTileDef> {
        require(positions.size == symbols.size)
        return positions.mapIndexed { index, (layer, row, col) ->
            MahjongTileDef(
                id = index,
                symbolIndex = symbols[index],
                layer = layer,
                row = row,
                col = col
            )
        }
    }
}
