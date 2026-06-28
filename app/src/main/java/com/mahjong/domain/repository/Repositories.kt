package com.mahjong.domain.repository

import com.mahjong.domain.model.Achievement
import com.mahjong.domain.model.ChallengeRecord
import com.mahjong.domain.model.ChallengeType
import com.mahjong.domain.model.MahjongGame
import com.mahjong.domain.model.MahjongLevel
import com.mahjong.domain.model.Difficulty
import com.mahjong.domain.model.EconomyState
import com.mahjong.domain.model.PuzzleProfile
import com.mahjong.domain.model.UserStats
import kotlinx.coroutines.flow.Flow

interface GameRepository {
    suspend fun createNewGame(difficulty: Difficulty, levelNumber: Int): MahjongGame
    suspend fun createGameFromSeed(seed: Long, levelNumber: Int, difficulty: Difficulty): MahjongGame
    suspend fun createTutorialGame(tutorialIndex: Int): MahjongGame?
    suspend fun createEndlessGame(wave: Int): MahjongGame
    suspend fun saveGame(game: MahjongGame): Long
    suspend fun getGame(gameId: Long): MahjongGame?
    suspend fun getInProgressGame(): MahjongGame?
    fun observeInProgressGame(): Flow<MahjongGame?>
    suspend fun completeGame(game: MahjongGame): MahjongGame
    suspend fun abandonGame(gameId: Long)
    suspend fun getLevel(seed: Long, levelNumber: Int, difficulty: Difficulty): MahjongLevel
}

interface ChallengeRepository {
    suspend fun getChallenge(type: ChallengeType, key: String): ChallengeRecord?
    suspend fun createChallenge(type: ChallengeType, key: String, difficulty: Difficulty): ChallengeRecord
    suspend fun resolveActiveChallenge(type: ChallengeType): ChallengeRecord
    fun observeActiveChallenge(type: ChallengeType): Flow<ChallengeRecord?>
    suspend fun completeChallenge(record: ChallengeRecord, timeSeconds: Long, moves: Int): ChallengeRecord
    fun observeChallengeHistory(type: ChallengeType): Flow<List<ChallengeRecord>>
    suspend fun getCurrentStreak(type: ChallengeType): Int
    suspend fun getChallengeGame(record: ChallengeRecord): MahjongGame
}

interface ProgressionRepository {
    fun observeStats(): Flow<UserStats>
    suspend fun getStats(): UserStats
    suspend fun updateStatsAfterGame(game: MahjongGame)
    suspend fun grantChallengeRewards(rewardCoins: Int, rewardXp: Int)
    fun observePuzzleProfile(): Flow<PuzzleProfile>
    suspend fun getPuzzleProfile(): PuzzleProfile
    fun observeAchievements(): Flow<List<Achievement>>
    suspend fun checkAndUnlockAchievements(
        game: MahjongGame,
        sameDevicePlayed: Boolean = false
    ): List<Achievement>
    fun observeEconomy(): Flow<EconomyState>
    suspend fun getEconomy(): EconomyState
    suspend fun spendCoins(amount: Int): Boolean
    suspend fun earnCoins(amount: Int)
    suspend fun unlockTheme(themeId: String): Boolean
}

interface PreferencesRepository {
    fun getUserPreferences(): Flow<com.mahjong.domain.model.UserPreferences>
    suspend fun updatePreferences(transform: (com.mahjong.domain.model.UserPreferences) -> com.mahjong.domain.model.UserPreferences)
    suspend fun getCampaignLevel(difficulty: Difficulty): Int
    suspend fun advanceCampaignLevel(difficulty: Difficulty): Int
}
