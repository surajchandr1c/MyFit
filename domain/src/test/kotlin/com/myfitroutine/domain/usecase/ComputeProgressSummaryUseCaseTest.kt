package com.myfitroutine.domain.usecase

import com.myfitroutine.domain.model.ExerciseLog
import com.myfitroutine.domain.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ComputeProgressSummaryUseCaseTest {

    private val useCase = ComputeProgressSummaryUseCase()

    @Test
    fun computesStreaksPreservingSundayRestDay() {
        // 2026-12-28 is Monday; 2026-12-27 is Sunday; 2026-12-26 is Saturday
        val today = LocalDate.of(2026, 12, 28)
        val sessions = listOf(
            session("s1", "2026-12-25", 12, 600.0), // Fri
            session("s2", "2026-12-26", 15, 900.0), // Sat (Sun 27 skipped as rest)
            session("s3", "2026-12-28", 16, 1000.0) // Mon
        )
        val logs = listOf(
            ExerciseLog("l1", "s1", "Incline Bench Press", "Chest", "2026-12-25", 1, 10, 40.0, 1L),
            ExerciseLog("l2", "s3", "Incline Bench Press", "Chest", "2026-12-28", 1, 10, 50.0, 2L)
        )
        val summary = useCase(sessions, logs, today)
        assertEquals(3, summary.totalSessions)
        assertEquals(1, summary.weeklySessions)
        assertEquals(43, summary.totalSets)
        assertEquals(2500.0, summary.totalVolumeKg, 0.01)
        assertEquals(3, summary.currentStreakDays)
        assertEquals(3, summary.longestStreakDays)
        assertEquals(1, summary.personalRecords.size)
        assertEquals(50.0, summary.personalRecords.first().maxWeightKg, 0.01)
    }

    private fun session(id: String, dateIso: String, sets: Int, vol: Double) = WorkoutSession(
        id = id,
        userId = "u1",
        workoutDayId = "d1",
        workoutTitle = "Push A",
        dateIso = dateIso,
        durationSeconds = 2400,
        totalSets = sets,
        completedSets = sets,
        totalVolumeKg = vol,
        notes = "",
        isCompleted = true,
        syncedToCloud = false,
        completedAt = 1000L
    )
}
