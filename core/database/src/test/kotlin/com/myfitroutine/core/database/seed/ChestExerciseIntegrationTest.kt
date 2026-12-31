package com.myfitroutine.core.database.seed

import com.myfitroutine.core.common.ChestExerciseMatcher
import com.myfitroutine.core.database.entity.ExerciseEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChestExerciseIntegrationTest {

    private val requested18 = listOf(
        // Upper Chest
        "Incline Barbell Bench Press",
        "Incline Dumbbell Press",
        "Incline Dumbbell Fly",
        "Low-to-High Cable Fly",
        "Decline Push-ups",
        // Middle & Overall Chest
        "Flat Barbell Bench Press",
        "Flat Dumbbell Press",
        "Flat Dumbbell Fly",
        "Pec Deck Machine Fly",
        "Mid-Level Cable Fly",
        "Machine Chest Press",
        "Standard Push-ups",
        "Dumbbell Squeeze Press",
        // Lower Chest
        "Decline Barbell Bench Press",
        "Decline Dumbbell Press",
        "Chest Dips",
        "High-to-Low Cable Fly",
        "Incline Push-ups"
    )

    @Test
    fun all18RequestedChestExercises_areRepresentedWithZeroDuplicates() {
        val chest = DefaultSeedData.builtInExercises().filter { it.muscleGroup == "Chest" }
        // 5 existing (incl. unique Wide-Grip Push-ups) + 14 newly added = 19 unique Chest exercises
        assertEquals(19, chest.size)

        // Ensure every single built-in Chest exercise has a unique ID and unique canonical key
        assertEquals(chest.size, chest.map { it.id }.toSet().size)
        assertEquals(chest.size, chest.map { ChestExerciseMatcher.canonicalKey(it.name) }.toSet().size)

        // Verify all 18 requested movements match a canonical Chest record
        val presentKeys = chest.map { ChestExerciseMatcher.canonicalKey(it.name) }.toSet()
        for (req in requested18) {
            val key = ChestExerciseMatcher.canonicalKey(req)
            assertTrue("Missing requested Chest exercise: $req (key=$key)", key in presentKeys)
        }
    }

    @Test
    fun duplicateAliases_resolveToSameCanonicalExercise() {
        val pairs = listOf(
            "Bench Press" to "Flat Barbell Bench Press",
            "Dumbbell Bench Press" to "Flat Dumbbell Press",
            "Incline DB Press" to "Incline Dumbbell Press",
            "Butterfly Machine" to "Pec Deck Machine Fly",
            "Push-up" to "Standard Push-ups",
            "Hex Press" to "Dumbbell Squeeze Press",
            "Parallel Bar Chest Dips" to "Chest Dips",
            "Cable Fly Low to High" to "Low-to-High Cable Fly"
        )
        for ((alias, canonical) in pairs) {
            assertEquals(
                "Expected '$alias' and '$canonical' to match",
                ChestExerciseMatcher.canonicalKey(canonical),
                ChestExerciseMatcher.canonicalKey(alias)
            )
        }
    }

    @Test
    fun distinctVariations_remainStrictlySeparate() {
        assertNotEquals(
            ChestExerciseMatcher.canonicalKey("Incline Dumbbell Press"),
            ChestExerciseMatcher.canonicalKey("Flat Dumbbell Press")
        )
        assertNotEquals(
            ChestExerciseMatcher.canonicalKey("Flat Dumbbell Press"),
            ChestExerciseMatcher.canonicalKey("Decline Dumbbell Press")
        )
        assertNotEquals(
            ChestExerciseMatcher.canonicalKey("Standard Push-ups"),
            ChestExerciseMatcher.canonicalKey("Wide-Grip Push-ups")
        )
        assertNotEquals(
            ChestExerciseMatcher.canonicalKey("Incline Push-ups"),
            ChestExerciseMatcher.canonicalKey("Decline Push-ups")
        )
        assertNotEquals(
            ChestExerciseMatcher.canonicalKey("Low-to-High Cable Fly"),
            ChestExerciseMatcher.canonicalKey("High-to-Low Cable Fly")
        )
        assertNotEquals(
            ChestExerciseMatcher.canonicalKey("Low-to-High Cable Fly"),
            ChestExerciseMatcher.canonicalKey("Mid-Level Cable Fly")
        )
        // Triceps Parallel Bar Dips stays distinct from Chest Dips
        assertNotEquals(
            ChestExerciseMatcher.canonicalKey("Parallel Bar Dips"),
            ChestExerciseMatcher.canonicalKey("Chest Dips")
        )
    }

    @Test
    fun idempotentSync_consolidatesDuplicates_andReRunInsertsZero() {
        val canonicalChest = DefaultSeedData.builtInExercises().filter { it.muscleGroup == "Chest" }
        val legacyExisting = listOf(
            canonicalChest.first { it.id == "ex_incline_bench" },
            canonicalChest.first { it.id == "ex_flat_bench" },
            canonicalChest.first { it.id == "ex_db_flat_bench" },
            canonicalChest.first { it.id == "ex_wide_pushups" },
            canonicalChest.first { it.id == "ex_cable_fly" },
            // Simulated legacy alias duplicate
            ExerciseEntity(
                id = "legacy_dup_hex",
                ownerUserId = null,
                name = "Hex Press",
                muscleGroup = "Chest",
                difficulty = "Intermediate",
                equipment = "Dumbbells",
                instructions = "Old duplicate",
                commonMistakes = "",
                recommendedSetsReps = "3 × 10",
                imageKey = "chest",
                isCustom = false,
                updatedAt = 1L
            ),
            // Duplicate alias for existing ex_flat_bench
            ExerciseEntity(
                id = "legacy_dup_bench",
                ownerUserId = null,
                name = "Bench Press",
                muscleGroup = "Chest",
                difficulty = "Intermediate",
                equipment = "Barbell",
                instructions = "Old duplicate",
                commonMistakes = "",
                recommendedSetsReps = "3 × 10",
                imageKey = "chest",
                isCustom = false,
                updatedAt = 1L
            )
        )

        val plan1 = ChestSyncPlanner.computeChestSyncPlan(legacyExisting, canonicalChest)
        // Should remove legacy_dup_bench mapping it to ex_flat_bench
        assertEquals("ex_flat_bench", plan1.duplicateMappings["legacy_dup_bench"])
        assertTrue("legacy_dup_bench" in plan1.idsToDelete)
        // legacy_dup_hex is kept as survivor for Hex Press so ex_db_squeeze_press is NOT double-inserted
        assertEquals(13, plan1.toInsert.size)

        // Apply plan1 virtually and re-run sync: must insert 0 and delete 0!
        val afterRun1 = legacyExisting.filterNot { it.id in plan1.idsToDelete } + plan1.toInsert
        val plan2 = ChestSyncPlanner.computeChestSyncPlan(afterRun1, canonicalChest)
        assertTrue("Re-run must insert zero records", plan2.toInsert.isEmpty())
        assertTrue("Re-run must delete zero records", plan2.idsToDelete.isEmpty())
        assertEquals(19, afterRun1.size)
    }

    @Test
    fun aliasSearch_findsCanonicalChestExercises() {
        assertTrue(ChestExerciseMatcher.matchesChestQuery("ex_db_squeeze_press", "Dumbbell Squeeze Press", "Dumbbells", "Hex Press"))
        assertTrue(ChestExerciseMatcher.matchesChestQuery("ex_pec_deck_fly", "Pec Deck Machine Fly", "Machine", "Butterfly Machine"))
        assertTrue(ChestExerciseMatcher.matchesChestQuery("ex_incline_db_press", "Incline Dumbbell Press", "Dumbbells", "Incline DB Press"))
        assertTrue(ChestExerciseMatcher.matchesChestQuery("ex_cable_fly_low_high", "Low-to-High Cable Fly", "Cable", "Upper Chest"))
    }
}
