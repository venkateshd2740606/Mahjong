package com.mahjong.engine

import com.mahjong.domain.model.Difficulty
import com.mahjong.domain.model.GenerationProfile
import com.mahjong.domain.model.MahjongLevel
import com.mahjong.domain.model.MahjongTileDef
import kotlin.random.Random

object MahjongGenerator {

    fun generate(
        seed: Long,
        levelNumber: Int,
        difficulty: Difficulty,
        generationProfile: GenerationProfile = GenerationProfile()
    ): MahjongLevel {
        var attemptSeed = seed
        repeat(64) {
            val level = buildLevel(attemptSeed, levelNumber, difficulty, generationProfile)
            if (MahjongEngine.validateLevel(level)) return level
            attemptSeed++
        }
        return TutorialLevels.getTutorialLevel(0)!!.copy(
            seed = seed,
            levelNumber = levelNumber,
            difficulty = difficulty,
            isTutorial = false,
            isEndless = difficulty == Difficulty.ENDLESS
        )
    }

    fun generateForChallenge(seed: Long, levelNumber: Int, difficulty: Difficulty): MahjongLevel =
        generate(seed, levelNumber, difficulty)

    fun seedFromLevelNumber(levelNumber: Int, difficulty: Difficulty): Long {
        val difficultyOffset = difficulty.ordinal * 100_000L
        return levelNumber.toLong() * 9973L + difficultyOffset + 42L
    }

    fun formatShareText(seed: Long, levelNumber: Int, difficulty: Difficulty): String =
        "Mahjong Solitaire Level\nSeed: $seed\nLevel: $levelNumber\nDifficulty: ${difficulty.name}"

    private fun buildLevel(
        seed: Long,
        levelNumber: Int,
        difficulty: Difficulty,
        profile: GenerationProfile
    ): MahjongLevel {
        val random = Random(seed)
        val pairCount = pairCountFor(difficulty, levelNumber, profile.pairCountModifier)
        val positions = layoutFor(pairCount, profile.layoutComplexityModifier, random)
        val symbols = buildSymbolLayout(random, pairCount)
        val (rows, cols) = boundsFor(positions)
        return MahjongLevel(
            seed = seed,
            levelNumber = levelNumber,
            difficulty = difficulty,
            tiles = MahjongEngine.defsFromPositions(positions, symbols),
            pairCount = pairCount,
            layoutRows = rows,
            layoutCols = cols,
            maxMoves = maxMovesFor(difficulty, pairCount),
            isEndless = difficulty == Difficulty.ENDLESS
        )
    }

    private fun pairCountFor(difficulty: Difficulty, levelNumber: Int, modifier: Int): Int {
        val base = when (difficulty) {
            Difficulty.BEGINNER -> 6
            Difficulty.EASY -> 9
            Difficulty.MEDIUM -> 12
            Difficulty.HARD -> 15
            Difficulty.EXPERT -> 18
            Difficulty.MASTER -> 21
            Difficulty.ENDLESS -> 8 + levelNumber.coerceAtMost(10)
        }
        return (base + modifier + levelNumber / 8).coerceIn(3, 36)
    }

    private fun maxMovesFor(difficulty: Difficulty, pairCount: Int): Int? = when (difficulty) {
        Difficulty.HARD -> pairCount * 3
        Difficulty.EXPERT -> pairCount * 2 + 4
        Difficulty.MASTER -> pairCount * 2
        else -> null
    }

    private fun buildSymbolLayout(random: Random, pairCount: Int): List<Int> {
        val symbols = (0 until pairCount).flatMap { listOf(it, it) }
        return symbols.shuffled(random)
    }

    private fun boundsFor(positions: List<Triple<Int, Int, Int>>): Pair<Int, Int> {
        val maxRow = positions.maxOf { it.second } + 1
        val maxCol = positions.maxOf { it.third } + 1
        return maxRow to maxCol
    }

    private fun layoutFor(
        pairCount: Int,
        complexityModifier: Int,
        random: Random
    ): List<Triple<Int, Int, Int>> {
        val tileCount = pairCount * 2
        val templates = layoutTemplates(tileCount, complexityModifier)
        val template = templates[random.nextInt(templates.size)]
        return template
    }

    private fun layoutTemplates(tileCount: Int, complexityModifier: Int): List<List<Triple<Int, Int, Int>>> {
        val base = when {
            tileCount <= 6 -> listOf(flatRow(6), miniPyramid(6))
            tileCount <= 12 -> listOf(flatRow(12), miniPyramid(12), bridge(12))
            tileCount <= 18 -> listOf(miniPyramid(18), castle(18), bridge(18))
            tileCount <= 24 -> listOf(castle(24), turtleLite(24), miniPyramid(24))
            tileCount <= 30 -> listOf(turtleLite(30), castle(30), fortress(30))
            tileCount <= 36 -> listOf(fortress(36), turtleLite(36), castle(36))
            tileCount <= 42 -> listOf(fortress(42), turtleFull(42))
            else -> listOf(turtleFull(tileCount.coerceAtMost(72)))
        }
        return if (complexityModifier > 0) base.reversed() else base
    }

    /** Single row — good for beginners. */
    fun flatRow(count: Int): List<Triple<Int, Int, Int>> =
        (0 until count).map { Triple(0, 0, it) }

    /** 4 bottom + 2 top centered (6 tiles). Scales with extra side pairs. */
    fun miniPyramid(count: Int): List<Triple<Int, Int, Int>> {
        val positions = mutableListOf<Triple<Int, Int, Int>>()
        var remaining = count
        var layer = 0
        var width = count.coerceAtMost(8)
        var row = 0
        while (remaining > 0 && width >= 2) {
            val layerWidth = minOf(width, remaining)
            val startCol = (count - layerWidth) / 2
            repeat(layerWidth) { col ->
                positions.add(Triple(layer, row + layer, startCol + col))
            }
            remaining -= layerWidth
            width -= 2
            layer++
        }
        if (remaining > 0) {
            repeat(remaining) { col ->
                positions.add(Triple(layer, row + layer, col))
            }
        }
        return positions.take(count)
    }

    /** Two stacks with a gap — teaches side blocking. */
    fun bridge(count: Int): List<Triple<Int, Int, Int>> {
        val half = count / 2
        val left = (0 until half).map { Triple(0, 0, it) }
        val right = (0 until count - half).map { Triple(0, 0, half + 1 + it) }
        return left + right
    }

    /** Layered castle — multiple layers. */
    fun castle(count: Int): List<Triple<Int, Int, Int>> {
        val positions = mutableListOf<Triple<Int, Int, Int>>()
        var id = 0
        var layer = 0
        while (id < count) {
            val width = (count / 3 - layer * 2).coerceAtLeast(2)
            val row = layer * 2
            val offset = layer
            repeat(width.coerceAtMost(count - id)) { col ->
                positions.add(Triple(layer, row, offset + col))
                id++
            }
            layer++
            if (layer > 4) break
        }
        while (id < count) {
            positions.add(Triple(0, 0, id))
            id++
        }
        return positions.take(count)
    }

    fun turtleLite(count: Int): List<Triple<Int, Int, Int>> {
        val positions = mutableListOf<Triple<Int, Int, Int>>()
        val rows = listOf(
            listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12),
            listOf(2, 3, 4, 5, 6, 7, 8, 9, 10, 11),
            listOf(3, 4, 5, 6, 7, 8, 9, 10),
            listOf(4, 5, 6, 7, 8, 9)
        )
        var id = 0
        rows.forEachIndexed { layer, cols ->
            cols.forEach { col ->
                if (id < count) {
                    positions.add(Triple(layer, layer, col))
                    id++
                }
            }
        }
        while (id < count) {
            positions.add(Triple(0, 0, id))
            id++
        }
        return positions.take(count)
    }

    fun fortress(count: Int): List<Triple<Int, Int, Int>> {
        val positions = mutableListOf<Triple<Int, Int, Int>>()
        var id = 0
        val layers = listOf(
            14 to 0,
            12 to 1,
            10 to 2,
            6 to 3
        )
        layers.forEach { (width, layer) ->
            repeat(width.coerceAtMost(count - id)) { col ->
                positions.add(Triple(layer, layer, col + layer))
                id++
            }
        }
        while (id < count) {
            positions.add(Triple(0, 0, id))
            id++
        }
        return positions.take(count)
    }

    fun turtleFull(count: Int): List<Triple<Int, Int, Int>> {
        val positions = mutableListOf<Triple<Int, Int, Int>>()
        var id = 0
        val layers = listOf(
            12, 10, 8, 6, 4, 2
        )
        layers.forEachIndexed { layer, width ->
            repeat(width.coerceAtMost(count - id)) { col ->
                positions.add(Triple(layer, layer, col + layer))
                id++
            }
        }
        while (id < count) {
            positions.add(Triple(0, 0, id))
            id++
        }
        return positions.take(count)
    }

    fun levelFromDefs(
        seed: Long,
        levelNumber: Int,
        difficulty: Difficulty,
        defs: List<MahjongTileDef>,
        pairCount: Int,
        layoutRows: Int,
        layoutCols: Int,
        isTutorial: Boolean = false,
        maxMoves: Int? = null
    ): MahjongLevel = MahjongLevel(
        seed = seed,
        levelNumber = levelNumber,
        difficulty = difficulty,
        tiles = defs,
        pairCount = pairCount,
        layoutRows = layoutRows,
        layoutCols = layoutCols,
        maxMoves = maxMoves,
        isTutorial = isTutorial
    )
}
