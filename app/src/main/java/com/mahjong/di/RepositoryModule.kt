package com.mahjong.di

import com.mahjong.data.repository.ChallengeRepositoryImpl
import com.mahjong.data.repository.GameRepositoryImpl
import com.mahjong.data.repository.PreferencesRepositoryImpl
import com.mahjong.data.repository.ProgressionRepositoryImpl
import com.mahjong.domain.repository.ChallengeRepository
import com.mahjong.domain.repository.GameRepository
import com.mahjong.domain.repository.PreferencesRepository
import com.mahjong.domain.repository.ProgressionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindGameRepository(impl: GameRepositoryImpl): GameRepository
    @Binds @Singleton abstract fun bindChallengeRepository(impl: ChallengeRepositoryImpl): ChallengeRepository
    @Binds @Singleton abstract fun bindProgressionRepository(impl: ProgressionRepositoryImpl): ProgressionRepository
    @Binds @Singleton abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository
}
