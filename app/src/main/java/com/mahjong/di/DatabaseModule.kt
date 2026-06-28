package com.mahjong.di

import android.content.Context
import androidx.room.Room
import com.mahjong.data.local.database.MahjongDatabase
import com.mahjong.data.local.database.dao.AchievementDao
import com.mahjong.data.local.database.dao.ChallengeDao
import com.mahjong.data.local.database.dao.EconomyDao
import com.mahjong.data.local.database.dao.GameDao
import com.mahjong.data.local.database.dao.ProfileDao
import com.mahjong.data.local.database.dao.StatsDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MahjongDatabase =
        Room.databaseBuilder(context, MahjongDatabase::class.java, "mahjong.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideGameDao(db: MahjongDatabase): GameDao = db.gameDao()
    @Provides fun provideStatsDao(db: MahjongDatabase): StatsDao = db.statsDao()
    @Provides fun provideAchievementDao(db: MahjongDatabase): AchievementDao = db.achievementDao()
    @Provides fun provideChallengeDao(db: MahjongDatabase): ChallengeDao = db.challengeDao()
    @Provides fun provideEconomyDao(db: MahjongDatabase): EconomyDao = db.economyDao()
    @Provides fun provideProfileDao(db: MahjongDatabase): ProfileDao = db.profileDao()
}
