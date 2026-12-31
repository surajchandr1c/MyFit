package com.myfitroutine.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.myfitroutine.core.database.dao.AlarmDao
import com.myfitroutine.core.database.dao.ExerciseDao
import com.myfitroutine.core.database.dao.ProgressDao
import com.myfitroutine.core.database.dao.UserProfileDao
import com.myfitroutine.core.database.dao.WorkoutDao
import com.myfitroutine.core.database.entity.AlarmConfigEntity
import com.myfitroutine.core.database.entity.BodyWeightEntity
import com.myfitroutine.core.database.entity.ExerciseEntity
import com.myfitroutine.core.database.entity.ExerciseLogEntity
import com.myfitroutine.core.database.entity.RoutineExerciseEntity
import com.myfitroutine.core.database.entity.UserProfileEntity
import com.myfitroutine.core.database.entity.WorkoutDayEntity
import com.myfitroutine.core.database.entity.WorkoutSessionEntity

@Database(
    entities = [
        UserProfileEntity::class,
        ExerciseEntity::class,
        WorkoutDayEntity::class,
        RoutineExerciseEntity::class,
        WorkoutSessionEntity::class,
        ExerciseLogEntity::class,
        BodyWeightEntity::class,
        AlarmConfigEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class MyFitDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun progressDao(): ProgressDao
    abstract fun alarmDao(): AlarmDao
}
