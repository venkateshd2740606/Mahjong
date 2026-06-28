package com.mahjong.multiplayer

import com.mahjong.domain.model.MahjongGame
import com.mahjong.domain.model.Difficulty
import com.mahjong.domain.model.MultiplayerMode
import com.mahjong.domain.model.MultiplayerSession
import com.mahjong.engine.MahjongEngine
import com.mahjong.engine.MahjongGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PuzzleBotSession @Inject constructor() {
    private val _session = MutableStateFlow<MultiplayerSession?>(null)
    val session: StateFlow<MultiplayerSession?> = _session.asStateFlow()

    private var playerGame: MahjongGame? = null
    private var botGame: MahjongGame? = null
    private var playerName = "You"
    private val botName = "AI Bot"

    fun start(player: String, difficulty: Difficulty, seed: Long = System.currentTimeMillis()) {
        playerName = player
        val level = MahjongGenerator.generate(seed, 1, difficulty)
        val game = MahjongEngine.createInitialGame(level)
        playerGame = game
        botGame = game
        _session.value = MultiplayerSession(
            mode = MultiplayerMode.SAME_DEVICE,
            localPlayerName = playerName,
            remotePlayerName = botName,
            activePlayerName = playerName,
            isActive = true,
            seed = seed,
            difficulty = difficulty
        )
    }

    fun getPlayerGame(): MahjongGame? = playerGame

    fun applyPlayerTileClick(tileId: Int): MahjongGame? {
        val game = playerGame ?: return null
        val updated = MahjongEngine.onTileClick(game, tileId)
        playerGame = updated
        botGame = updated
        return updated
    }

    fun applyBotMove(): MahjongGame? {
        val game = botGame ?: return null
        val hint = MahjongEngine.getHintMove(game) ?: return game
        val updated = MahjongEngine.applyMatch(game, hint.first, hint.second)
        playerGame = updated
        botGame = updated
        val session = _session.value
        if (session != null) {
            _session.value = session.copy(
                remoteScore = session.remoteScore + if (updated.isCompleted) 1 else 0,
                activePlayerName = playerName
            )
        }
        return updated
    }

    fun onPlayerWon() {
        val session = _session.value ?: return
        _session.value = session.copy(
            localScore = session.localScore + 1,
            activePlayerName = playerName
        )
        startNewRound(session)
    }

    fun onBotWon() {
        val session = _session.value ?: return
        _session.value = session.copy(
            remoteScore = session.remoteScore + 1,
            activePlayerName = playerName
        )
        startNewRound(session)
    }

    private fun startNewRound(session: MultiplayerSession) {
        val newSeed = session.seed + session.localScore + session.remoteScore
        val level = MahjongGenerator.generate(newSeed, session.localScore + session.remoteScore + 1, session.difficulty)
        val game = MahjongEngine.createInitialGame(level)
        playerGame = game
        botGame = game
    }

    fun isBotThinking(): Boolean = false

    fun end() {
        _session.value = null
        playerGame = null
        botGame = null
    }
}
