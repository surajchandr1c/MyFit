package com.myfitroutine.core.database.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.myfitroutine.core.database.MyFitDatabase
import com.myfitroutine.core.database.dao.AlarmDao
import com.myfitroutine.core.database.dao.ExerciseDao
import com.myfitroutine.core.database.dao.ProgressDao
import com.myfitroutine.core.database.dao.UserProfileDao
import com.myfitroutine.core.database.dao.WorkoutDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE user_profiles ADD COLUMN gender TEXT")
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MyFitDatabase =
        Room.databaseBuilder(
            context,
            MyFitDatabase::class.java,
            "myfit_routine.db"
        )
            .addMigrations(MIGRATION_1_2)
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideUserProfileDao(db: MyFitDatabase): UserProfileDao = db.userProfileDao()
    @Provides fun provideExerciseDao(db: MyFitDatabase): ExerciseDao = db.exerciseDao()
    @Provides fun provideWorkoutDao(db: MyFitDatabase): WorkoutDao = db.workoutDao()
    @Provides fun provideProgressDao(db: MyFitDatabase): ProgressDao = db.progressDao()
    @Provides fun provideAlarmDao(db: MyFitDatabase): AlarmDao = db.alarmDao()
}
