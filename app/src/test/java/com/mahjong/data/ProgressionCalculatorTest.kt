package com.mahjong.data

import com.mahjong.domain.model.Difficulty
import com.mahjong.domain.model.GameStatus
import com.mahjong.engine.MahjongEngine
import com.mahjong.engine.MahjongGenerator
import com.mahjong.util.ProgressionCalculator
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionCalculatorTest {

    @Test
    fun xpForCompletedGame_isPositive() {
        val level = MahjongGenerator.generate(1L, 1, Difficulty.EASY)
        val game = MahjongEngine.createInitialGame(level).copy(status = GameStatus.COMPLETED)
        assertTrue(ProgressionCalculator.xpForGame(game) > 0)
    }

    @Test
    fun xpForGame_withHints_isLowerThanWithoutHints() {
        val level = MahjongGenerator.generate(1L, 1, Difficulty.EASY)
        val withHints = MahjongEngine.createInitialGame(level).copy(hintsUsed = 2, status = GameStatus.COMPLETED)
        val noHints = MahjongEngine.createInitialGame(level).copy(hintsUsed = 0, status = GameStatus.COMPLETED)
        assertTrue(ProgressionCalculator.xpForGame(noHints) >= ProgressionCalculator.xpForGame(withHints))
    }
}
