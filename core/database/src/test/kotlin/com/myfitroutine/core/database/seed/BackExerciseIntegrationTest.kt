package com.myfitroutine.core.database.seed

import com.myfitroutine.core.common.BackExerciseMatcher
import com.myfitroutine.core.database.entity.ExerciseEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackExerciseIntegrationTest {

    private val requested37 = listOf(
        // A. Lats
        "Wide-Grip Lat Pulldown",
        "Close-Grip Lat Pulldown",
        "Reverse-Grip Lat Pulldown",
        "Pull-ups",
        "Chin-ups",
        "Assisted Pull-ups",
        "Straight-Arm Cable Pulldown",
        "Single-Arm Lat Pulldown",
        "Dumbbell Pullover",
        // B. Middle Back
        "Bent-Over Barbell Row",
        "Reverse-Grip Barbell Row",
        "Single-Arm Dumbbell Row",
        "Bent-Over Dumbbell Row",
        "Close-Grip Seated Cable Row",
        "Wide-Grip Seated Cable Row",
        "T-Bar Row",
        "Chest-Supported Dumbbell Row",
        "Seated Machine Row",
        "Pendlay Row",
        "Meadows Row",
        "Inverted Row",
        // C. Upper Back & Traps
        "Cable Face Pull",
        "Reverse Pec Deck Fly",
        "Bent-Over Dumbbell Reverse Fly",
        "Dumbbell Shrugs",
        "Barbell Shrugs",
        "Cable Shrugs",
        "Incline Y-Raise",
        "Scapular Pull-ups",
        // D. Lower Back & Posterior Chain
        "Conventional Deadlift",
        "Romanian Deadlift",
        "Rack Pull",
        "Back Extension",
        "Reverse Hyperextension",
        "Barbell Good Morning",
        "Superman Exercise",
        "Bird Dog"
    )

    @Test
    fun all37RequestedBackExercises_areRepresentedWithCrossCategoryReuseAndZeroDuplicates() {
        val all = DefaultSeedData.builtInExercises()
        val backTab = all.filter { BackExerciseMatcher.isAssociatedWithBack(it.id, it.muscleGroup) }

        // 6 existing Back + 29 newly added Back + 2 reused cross-category (ex_rdl, ex_rear_delt_fly) = 37
        assertEquals(37, backTab.size)
        assertEquals(35, all.count { it.muscleGroup == "Back" })
        assertTrue(all.size >= 82)

        // Verify unique IDs and unique canonical keys across Back tab
        assertEquals(backTab.size, backTab.map { it.id }.toSet().size)
        assertEquals(backTab.size, backTab.map { BackExerciseMatcher.canonicalKey(it.name) }.toSet().size)

        // Verify original primary muscle groups of reused rows were NOT altered
        assertEquals("Legs", all.first { it.id == "ex_rdl" }.muscleGroup)
        assertEquals("Shoulders", all.first { it.id == "ex_rear_delt_fly" }.muscleGroup)

        // Verify every single requested exercise maps into the Back tab
        val presentKeys = backTab.map { BackExerciseMatcher.canonicalKey(it.name) }.toSet()
        for (req in requested37) {
            val key = BackExerciseMatcher.canonicalKey(req)
            assertTrue("Missing requested Back exercise: $req (key=$key)", key in presentKeys)
        }
    }

    @Test
    fun all14DuplicateAliases_resolveToSameCanonicalRecord() {
        val pairs = listOf(
            "Lat Pulldown (Wide Grip)" to "Wide-Grip Lat Pulldown",
            "V-Bar Lat Pulldown" to "Close-Grip Lat Pulldown",
            "Underhand Lat Pulldown" to "Reverse-Grip Lat Pulldown",
            "Pull Up" to "Pull-ups",
            "Chin Up" to "Chin-ups",
            "Barbell Bent Over Row" to "Bent-Over Barbell Row",
            "One Arm DB Row" to "Single-Arm Dumbbell Row",
            "Australian Pull-up" to "Inverted Row",
            "Rope Face Pull" to "Cable Face Pull",
            "Reverse Butterfly" to "Reverse Pec Deck Fly",
            "DB Shrugs" to "Dumbbell Shrugs",
            "RDL" to "Romanian Deadlift",
            "Hyperextension" to "Back Extension",
            "Quadruped Opposite Arm and Leg Raise" to "Bird Dog"
        )
        for ((alias, canonical) in pairs) {
            assertEquals(
                "Expected '$alias' and '$canonical' to resolve identically",
                BackExerciseMatcher.canonicalKey(canonical),
                BackExerciseMatcher.canonicalKey(alias)
            )
        }
    }

    @Test
    fun genuineBackVariations_remainStrictlySeparate() {
        assertNotEquals(BackExerciseMatcher.canonicalKey("Wide-Grip Lat Pulldown"), BackExerciseMatcher.canonicalKey("Close-Grip Lat Pulldown"))
        assertNotEquals(BackExerciseMatcher.canonicalKey("Pull-ups"), BackExerciseMatcher.canonicalKey("Chin-ups"))
        assertNotEquals(BackExerciseMatcher.canonicalKey("Pull-ups"), BackExerciseMatcher.canonicalKey("Assisted Pull-ups"))
        assertNotEquals(BackExerciseMatcher.canonicalKey("Conventional Deadlift"), BackExerciseMatcher.canonicalKey("Romanian Deadlift"))
        assertNotEquals(BackExerciseMatcher.canonicalKey("Bent-Over Barbell Row"), BackExerciseMatcher.canonicalKey("Bent-Over Dumbbell Row"))
        assertNotEquals(BackExerciseMatcher.canonicalKey("Barbell Shrugs"), BackExerciseMatcher.canonicalKey("Dumbbell Shrugs"))
        assertNotEquals(BackExerciseMatcher.canonicalKey("Dumbbell Shrugs"), BackExerciseMatcher.canonicalKey("Cable Shrugs"))
        assertNotEquals(BackExerciseMatcher.canonicalKey("Back Extension"), BackExerciseMatcher.canonicalKey("Reverse Hyperextension"))
        assertNotEquals(BackExerciseMatcher.canonicalKey("Bent-Over Dumbbell Row"), BackExerciseMatcher.canonicalKey("Chest-Supported Dumbbell Row"))
    }

    @Test
    fun idempotentCrossCategorySync_reusesExistingAndConsolidatesDuplicates() {
        val allBuiltIn = DefaultSeedData.builtInExercises()
        val canonicalBack = allBuiltIn.filter { it.muscleGroup == "Back" }

        val legacyDb = listOf(
            allBuiltIn.first { it.id == "ex_pullups" },
            allBuiltIn.first { it.id == "ex_lat_pulldown" },
            allBuiltIn.first { it.id == "ex_barbell_row" },
            allBuiltIn.first { it.id == "ex_seated_row" },
            allBuiltIn.first { it.id == "ex_db_row" },
            allBuiltIn.first { it.id == "ex_face_pull" },
            allBuiltIn.first { it.id == "ex_rdl" },           // Legs
            allBuiltIn.first { it.id == "ex_rear_delt_fly" }, // Shoulders
            // Simulated legacy alias duplicate
            ExerciseEntity(
                id = "legacy_dup_pulldown",
                ownerUserId = null,
                name = "Lat Pulldown (Wide Grip)",
                muscleGroup = "Back",
                difficulty = "Beginner",
                equipment = "Cable",
                instructions = "Old duplicate",
                commonMistakes = "",
                recommendedSetsReps = "3 × 10",
                imageKey = "back",
                isCustom = false,
                updatedAt = 1L
            )
        )

        val plan1 = BackSyncPlanner.computeBackSyncPlan(legacyDb, canonicalBack)
        assertEquals("ex_lat_pulldown", plan1.duplicateMappings["legacy_dup_pulldown"])
        assertTrue("legacy_dup_pulldown" in plan1.idsToDelete)
        assertEquals(29, plan1.toInsert.size)

        // Apply plan1 virtually and re-run: MUST insert 0 and delete 0!
        val afterRun1 = legacyDb.filterNot { it.id in plan1.idsToDelete } + plan1.toInsert
        val plan2 = BackSyncPlanner.computeBackSyncPlan(afterRun1, canonicalBack)
        assertTrue(plan2.toInsert.isEmpty())
        assertTrue(plan2.idsToDelete.isEmpty())
        assertEquals(37, afterRun1.count { BackExerciseMatcher.isAssociatedWithBack(it.id, it.muscleGroup) })
    }

    @Test
    fun aliasAndRegionSearch_findsCanonicalBackExercises() {
        assertTrue(BackExerciseMatcher.matchesBackQuery("ex_inverted_row", "Inverted Row", "Barbell", "Australian Pull-up"))
        assertTrue(BackExerciseMatcher.matchesBackQuery("ex_reverse_pec_deck", "Reverse Pec Deck Fly", "Machine", "Reverse Butterfly"))
        assertTrue(BackExerciseMatcher.matchesBackQuery("ex_bird_dog", "Bird Dog", "Bodyweight", "Opposite Arm and Leg"))
        assertTrue(BackExerciseMatcher.matchesBackQuery("ex_t_bar_row", "T-Bar Row", "Landmine", "Middle Back"))
    }
}
