package com.myfitroutine.core.database.seed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultSeedDataTest {

    @Test
    fun seedsAllSevenDaysWithSundayRestAndExactPushB() {
        val userId = "user_alpha"
        val days = DefaultSeedData.defaultWorkoutDays(userId)
        assertEquals(7, days.size)
        assertEquals("Push A", days[0].title)
        assertEquals("Pull A", days[1].title)
        assertEquals("Legs A", days[2].title)
        assertEquals("Push B", days[3].title)
        assertEquals("Pull B", days[4].title)
        assertEquals("Legs B", days[5].title)
        assertEquals("Rest Day", days[6].title)
        assertFalse(days[0].isRestDay)
        assertTrue(days[6].isRestDay)

        val routine = DefaultSeedData.defaultRoutineExercises(userId)
        val thursdayPushB = routine.filter { it.workoutDayId == "${userId}_day_4" }
        assertEquals(6, thursdayPushB.size)
        assertEquals("Incline Bench Press", thursdayPushB[0].exerciseName)
        assertEquals(2, thursdayPushB[0].sets)
        assertEquals("10", thursdayPushB[0].reps)
        assertEquals("Dumbbell Flat Bench Press", thursdayPushB[1].exerciseName)
        assertEquals("Wide-Grip Push-ups", thursdayPushB[2].exerciseName)
        assertEquals("8-12", thursdayPushB[2].reps)
        assertEquals("Dumbbell Arnold Press", thursdayPushB[3].exerciseName)
        assertEquals("Dumbbell Front Raises", thursdayPushB[4].exerciseName)
        assertEquals("Close-Grip Push-ups", thursdayPushB[5].exerciseName)
        assertEquals("8", thursdayPushB[5].reps)

        // Ensure multi-user isolation in IDs
        val otherUser = DefaultSeedData.defaultWorkoutDays("user_beta")
        assertTrue(otherUser.none { d -> days.any { it.id == d.id } })
    }

    @Test
    fun builtInLibraryCoversAllTenMuscleGroups() {
        val library = DefaultSeedData.builtInExercises()
        val categories = library.map { it.muscleGroup }.toSet()
        val expected = setOf(
            "Chest", "Back", "Shoulders", "Biceps", "Triceps",
            "Legs", "Glutes", "Calves", "Abs and Core", "Cardio"
        )
        assertTrue("Missing categories: ${expected - categories}", categories.containsAll(expected))
        assertTrue(library.size >= 35)
    }

    @Test
    fun defaultAlarmsConfiguredForAllDays() {
        val alarms = DefaultSeedData.defaultAlarms("u1")
        assertEquals(7, alarms.size)
        assertEquals(6, alarms.first { it.dayOfWeek == 1 }.hour)
        assertTrue(alarms.first { it.dayOfWeek == 1 }.enabled)
        assertTrue(alarms.first { it.dayOfWeek == 7 }.isRestReminder)
        assertFalse(alarms.first { it.dayOfWeek == 7 }.enabled)
    }
}
