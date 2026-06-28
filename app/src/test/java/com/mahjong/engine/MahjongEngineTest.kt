package com.mahjong.engine

import com.mahjong.domain.model.Difficulty
import com.mahjong.domain.model.GameStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MahjongEngineTest {

    @Test
    fun tutorialLevel_isValidAndSolvable() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        assertTrue(MahjongEngine.validateLevel(level))
    }

    @Test
    fun firstClick_selectsTile() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        var game = MahjongEngine.createInitialGame(level)
        game = MahjongEngine.onTileClick(game, 0)
        assertEquals(0, game.firstSelectionId)
    }

    @Test
    fun matchingPair_incrementsPairsMatched() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        var game = MahjongEngine.createInitialGame(level)
        game = MahjongEngine.onTileClick(game, 0)
        game = MahjongEngine.onTileClick(game, 1)
        assertEquals(1, game.pairsMatched)
        assertEquals(1, game.moves)
    }

    @Test
    fun applyMatch_removesPair() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        var game = MahjongEngine.createInitialGame(level)
        game = MahjongEngine.applyMatch(game, 0, 1)
        assertTrue(game.tiles[0].matched)
        assertTrue(game.tiles[1].matched)
    }

    @Test
    fun solveTutorial_completesGame() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        var game = MahjongEngine.createInitialGame(level)
        val solution = MahjongEngine.solve(game)!!
        solution.forEach { (a, b) ->
            game = MahjongEngine.applyMatch(game, a, b)
        }
        assertTrue(MahjongEngine.isWon(game))
    }

    @Test
    fun generatedLevel_isValid() {
        val level = MahjongGenerator.generate(12345L, 1, Difficulty.EASY)
        assertTrue(MahjongEngine.validateLevel(level))
    }

    @Test
    fun generator_sameSeed_producesSameLayout() {
        val a = MahjongGenerator.generate(999L, 5, Difficulty.MEDIUM)
        val b = MahjongGenerator.generate(999L, 5, Difficulty.MEDIUM)
        assertEquals(a.tiles, b.tiles)
    }

    @Test
    fun applyHint_matchesPair() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        var game = MahjongEngine.createInitialGame(level)
        assertNotNull(MahjongEngine.getHintMove(game))
        game = MahjongEngine.applyHint(game)
        assertEquals(1, game.pairsMatched)
        assertEquals(1, game.hintsUsed)
    }

    @Test
    fun completeAllPairs_winsGame() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        var game = MahjongEngine.createInitialGame(level)
        repeat(level.pairCount) {
            game = MahjongEngine.applyHint(game)
        }
        assertEquals(GameStatus.COMPLETED, game.status)
        assertTrue(MahjongEngine.isWon(game))
    }

    @Test
    fun blockedTile_isNotFree() {
        val level = TutorialLevels.getTutorialLevel(1)!!
        val game = MahjongEngine.createInitialGame(level)
        val topTile = game.tiles.first { it.layer == 1 }
        val bottomUnder = game.tiles.first { it.layer == 0 && it.row == topTile.row && it.col == topTile.col }
        assertFalse(MahjongEngine.isTileFree(game.tiles, bottomUnder.id))
        assertTrue(MahjongEngine.isTileFree(game.tiles, topTile.id))
    }
}
