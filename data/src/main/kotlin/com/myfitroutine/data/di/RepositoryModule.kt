package com.myfitroutine.data.di

import com.myfitroutine.data.repository.AlarmRepositoryImpl
import com.myfitroutine.data.repository.AuthRepositoryImpl
import com.myfitroutine.data.repository.ExerciseRepositoryImpl
import com.myfitroutine.data.repository.ProgressRepositoryImpl
import com.myfitroutine.data.repository.SettingsRepositoryImpl
import com.myfitroutine.data.repository.WorkoutRepositoryImpl
import com.myfitroutine.data.update.AppUpdateManager
import com.myfitroutine.domain.repository.AlarmRepository
import com.myfitroutine.domain.repository.AuthRepository
import com.myfitroutine.domain.repository.ExerciseRepository
import com.myfitroutine.domain.repository.ProgressRepository
import com.myfitroutine.domain.repository.SettingsRepository
import com.myfitroutine.domain.repository.UpdateRepository
import com.myfitroutine.domain.repository.WorkoutRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository
    @Binds @Singleton abstract fun bindWorkoutRepository(impl: WorkoutRepositoryImpl): WorkoutRepository
    @Binds @Singleton abstract fun bindExerciseRepository(impl: ExerciseRepositoryImpl): ExerciseRepository
    @Binds @Singleton abstract fun bindProgressRepository(impl: ProgressRepositoryImpl): ProgressRepository
    @Binds @Singleton abstract fun bindAlarmRepository(impl: AlarmRepositoryImpl): AlarmRepository
    @Binds @Singleton abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
    @Binds @Singleton abstract fun bindUpdateRepository(impl: AppUpdateManager): UpdateRepository
}
