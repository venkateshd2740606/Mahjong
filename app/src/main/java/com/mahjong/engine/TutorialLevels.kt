package com.mahjong.engine

import com.mahjong.domain.model.Difficulty
import com.mahjong.domain.model.MahjongLevel

object TutorialLevels {

    val all: List<MahjongLevel> = listOf(
        level1Basics(),
        level2Layers(),
        level3Blocking(),
        level4Pyramid(),
        level5Challenge()
    )

    fun getTutorialLevel(index: Int): MahjongLevel? = all.getOrNull(index)

    private fun level1Basics(): MahjongLevel {
        val positions = listOf(
            Triple(0, 0, 0), Triple(0, 0, 2),
            Triple(0, 0, 4), Triple(0, 0, 6),
            Triple(0, 0, 8), Triple(0, 0, 10)
        )
        val symbols = listOf(0, 0, 1, 1, 2, 2)
        val defs = MahjongEngine.defsFromPositions(positions, symbols)
        return MahjongGenerator.levelFromDefs(
            seed = 1,
            levelNumber = 1,
            difficulty = Difficulty.BEGINNER,
            defs = defs,
            pairCount = 3,
            layoutRows = 1,
            layoutCols = 11,
            isTutorial = true
        )
    }

    private fun level2Layers(): MahjongLevel {
        val positions = listOf(
            Triple(0, 0, 0), Triple(0, 0, 1), Triple(0, 0, 2), Triple(0, 0, 3),
            Triple(1, 0, 1), Triple(1, 0, 2),
            Triple(0, 0, 4), Triple(0, 0, 5)
        )
        val symbols = listOf(0, 1, 2, 3, 0, 1, 2, 3)
        val defs = MahjongEngine.defsFromPositions(positions, symbols)
        return MahjongGenerator.levelFromDefs(
            seed = 2,
            levelNumber = 2,
            difficulty = Difficulty.BEGINNER,
            defs = defs,
            pairCount = 4,
            layoutRows = 1,
            layoutCols = 6,
            isTutorial = true
        )
    }

    private fun level3Blocking(): MahjongLevel {
        val positions = MahjongGenerator.bridge(12)
        val symbols = listOf(0, 1, 2, 3, 4, 5, 0, 1, 2, 3, 4, 5)
        val defs = MahjongEngine.defsFromPositions(positions, symbols)
        return MahjongGenerator.levelFromDefs(
            seed = 3,
            levelNumber = 3,
            difficulty = Difficulty.EASY,
            defs = defs,
            pairCount = 6,
            layoutRows = 1,
            layoutCols = 13,
            isTutorial = true
        )
    }

    private fun level4Pyramid(): MahjongLevel {
        val positions = MahjongGenerator.miniPyramid(12)
        val symbols = listOf(3, 1, 4, 0, 5, 2, 3, 1, 4, 0, 5, 2)
        val defs = MahjongEngine.defsFromPositions(positions, symbols)
        return MahjongGenerator.levelFromDefs(
            seed = 4,
            levelNumber = 4,
            difficulty = Difficulty.EASY,
            defs = defs,
            pairCount = 6,
            layoutRows = 4,
            layoutCols = 8,
            isTutorial = true
        )
    }

    private fun level5Challenge(): MahjongLevel {
        val positions = MahjongGenerator.castle(16)
        val symbols = listOf(5, 2, 7, 0, 3, 6, 1, 4, 5, 2, 7, 0, 3, 6, 1, 4)
        val defs = MahjongEngine.defsFromPositions(positions, symbols)
        return MahjongGenerator.levelFromDefs(
            seed = 5,
            levelNumber = 5,
            difficulty = Difficulty.MEDIUM,
            defs = defs,
            pairCount = 8,
            layoutRows = 6,
            layoutCols = 10,
            isTutorial = true,
            maxMoves = 24
        )
    }
}
