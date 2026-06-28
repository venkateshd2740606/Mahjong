package com.mahjong.multiplayer

import com.mahjong.domain.model.MahjongGame
import com.mahjong.domain.model.Difficulty
import com.mahjong.domain.model.MultiplayerMode
import com.mahjong.domain.model.MultiplayerSession
import com.mahjong.domain.model.P2PRole
import com.mahjong.engine.MahjongEngine
import com.mahjong.engine.MahjongGenerator
import com.mahjong.network.P2PMessage
import com.mahjong.network.P2PSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NetworkPuzzleSession @Inject constructor(
    private val p2pSessionManager: P2PSessionManager
) {
    private val _session = MutableStateFlow<MultiplayerSession?>(null)
    val session: StateFlow<MultiplayerSession?> = _session.asStateFlow()

    private var sharedGame: MahjongGame? = null
    private var localName = "Player 1"
    private var remoteName = "Player 2"
    private var isMyTurn = false
    private var pendingFirstTile: Int? = null

    val isLocalTurn: Boolean get() = isMyTurn

    suspend fun startAsHost(localPlayer: String, remotePlayer: String, difficulty: Difficulty) {
        localName = localPlayer
        remoteName = remotePlayer
        val seed = System.currentTimeMillis()
        val level = MahjongGenerator.generate(seed, 1, difficulty)
        val game = MahjongEngine.createInitialGame(level)
        sharedGame = game
        pendingFirstTile = null
        isMyTurn = true
        publishSession(difficulty, seed, isActive = true)
        p2pSessionManager.send(
            P2PMessage.gameStart(
                levelSeed = seed,
                levelNumber = 1,
                hostName = localName,
                difficulty = difficulty.name
            )
        )
    }

    fun getGame(): MahjongGame? = sharedGame

    suspend fun applyLocalTileClick(tileId: Int): MahjongGame? {
        if (!isMyTurn) return null
        val game = sharedGame ?: return null
        val previousMoves = game.moves
        val updated = MahjongEngine.onTileClick(game, tileId)
        if (updated == game) return updated
        sharedGame = updated

        if (updated.moves > previousMoves) {
            val match = findLastMatch(game, updated)
            if (match != null) {
                pendingFirstTile = null
                p2pSessionManager.send(P2PMessage.move("match:${match.first}:${match.second}"))
                isMyTurn = false
                publishSession(updated.level.difficulty, updated.level.seed, isActive = true)
            }
        } else if (updated.firstSelectionId != null && game.firstSelectionId == null) {
            pendingFirstTile = updated.firstSelectionId
        } else if (updated.firstSelectionId == null && pendingFirstTile != null) {
            pendingFirstTile = null
        }

        return updated
    }

    suspend fun onRemoteMessage(message: P2PMessage): MahjongGame? {
        return when (message.type) {
            P2PMessage.TYPE_GAME_START -> {
                val seed = message.levelSeed ?: return null
                val levelNumber = message.levelNumber ?: 1
                val difficulty = message.difficulty?.let {
                    runCatching { Difficulty.valueOf(it) }.getOrNull()
                } ?: Difficulty.MEDIUM
                val level = MahjongGenerator.generate(seed, levelNumber, difficulty)
                val game = MahjongEngine.createInitialGame(level)
                sharedGame = game
                pendingFirstTile = null
                isMyTurn = false
                remoteName = message.playerName ?: remoteName
                publishSession(difficulty, seed, isActive = true)
                game
            }
            P2PMessage.TYPE_MOVE -> {
                if (isMyTurn) return sharedGame
                val payload = message.movePayload ?: return null
                if (!payload.startsWith("match:")) return sharedGame
                val parts = payload.removePrefix("match:").split(":")
                if (parts.size != 2) return sharedGame
                val tileA = parts[0].toIntOrNull() ?: return null
                val tileB = parts[1].toIntOrNull() ?: return null
                val game = sharedGame ?: return null
                val previousMoves = game.moves
                val updated = MahjongEngine.applyMatch(game, tileA, tileB)
                sharedGame = updated
                if (updated.moves > previousMoves) {
                    isMyTurn = true
                    publishSession(updated.level.difficulty, updated.level.seed, isActive = true)
                }
                updated
            }
            P2PMessage.TYPE_RESIGN -> {
                isMyTurn = false
                sharedGame
            }
            else -> sharedGame
        }
    }

    suspend fun resign() {
        p2pSessionManager.send(P2PMessage.resign())
    }

    fun onRoundWon(localWon: Boolean) {
        val session = _session.value ?: return
        val newLocal = session.localScore + if (localWon) 1 else 0
        val newRemote = session.remoteScore + if (localWon) 0 else 1
        val newLevel = MahjongGenerator.generate(
            session.seed + newLocal + newRemote,
            newLocal + newRemote + 1,
            session.difficulty
        )
        val newGame = MahjongEngine.createInitialGame(newLevel)
        sharedGame = newGame
        pendingFirstTile = null
        isMyTurn = if (localWon) {
            p2pSessionManager.role.value != P2PRole.HOST
        } else {
            p2pSessionManager.role.value == P2PRole.HOST
        }
        _session.value = session.copy(
            localScore = newLocal,
            remoteScore = newRemote,
            activePlayerName = if (isMyTurn) localName else remoteName
        )
    }

    fun end() {
        _session.value = null
        sharedGame = null
        pendingFirstTile = null
        isMyTurn = false
    }

    private fun findLastMatch(before: MahjongGame, after: MahjongGame): Pair<Int, Int>? {
        val removed = before.tiles.filter { beforeTile ->
            val afterTile = after.tiles.find { it.id == beforeTile.id }
            afterTile != null && !beforeTile.matched && afterTile.matched
        }
        if (removed.size != 2) return null
        return removed[0].id to removed[1].id
    }

    private fun publishSession(difficulty: Difficulty, seed: Long, isActive: Boolean) {
        _session.value = MultiplayerSession(
            mode = MultiplayerMode.LOCAL_P2P,
            localPlayerName = localName,
            remotePlayerName = remoteName,
            activePlayerName = if (isMyTurn) localName else remoteName,
            localScore = _session.value?.localScore ?: 0,
            remoteScore = _session.value?.remoteScore ?: 0,
            isActive = isActive,
            seed = seed,
            difficulty = difficulty
        )
    }
}
