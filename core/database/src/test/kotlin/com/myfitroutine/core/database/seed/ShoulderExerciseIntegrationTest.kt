package com.myfitroutine.core.database.seed

import com.myfitroutine.core.common.ShoulderExerciseMatcher
import com.myfitroutine.core.database.entity.ExerciseEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoulderExerciseIntegrationTest {

    private val requested50 = listOf(
        // A. Front Deltoids
        "Standing Barbell Overhead Press", "Seated Barbell Shoulder Press", "Standing Dumbbell Shoulder Press",
        "Seated Dumbbell Shoulder Press", "Arnold Press", "Machine Shoulder Press", "Dumbbell Front Raise",
        "Barbell Front Raise", "Cable Front Raise", "Plate Front Raise", "Single-Arm Landmine Press",
        "Pike Push-ups", "Handstand Push-ups",
        // B. Side Deltoids
        "Standing Dumbbell Lateral Raise", "Seated Dumbbell Lateral Raise", "Single-Arm Cable Lateral Raise",
        "Behind-the-Body Cable Lateral Raise", "Leaning Dumbbell Lateral Raise", "Machine Lateral Raise",
        "Side-Lying Dumbbell Lateral Raise", "Resistance Band Lateral Raise", "Barbell Upright Row",
        "Dumbbell Upright Row", "Cable Upright Row",
        // C. Rear Deltoids
        "Bent-Over Dumbbell Reverse Fly", "Seated Dumbbell Reverse Fly", "Chest-Supported Reverse Fly",
        "Reverse Pec Deck Fly", "Cable Reverse Fly", "Single-Arm Cable Reverse Fly", "Cable Face Pull",
        "Resistance Band Face Pull", "Dumbbell Rear Delt Row", "Barbell Rear Delt Row", "Resistance Band Pull-Apart",
        // D. Trapezius
        "Dumbbell Shrugs", "Barbell Shrugs", "Cable Shrugs", "Machine Shrugs", "Trap Bar Shrugs",
        "Farmer's Walk", "Incline Y-Raise",
        // E. Rotator Cuff & Stability
        "Cable External Rotation", "Cable Internal Rotation", "Side-Lying Dumbbell External Rotation",
        "Resistance Band External Rotation", "Resistance Band Internal Rotation", "Scapular Push-ups",
        "Shoulder Wall Slides", "Prone Y-T-W Raises"
    )

    @Test
    fun all50RequestedShoulderExercises_representedWithCrossCategoryReuseAndZeroDuplicates() {
        val all = DefaultSeedData.builtInExercises()
        val shoulderTab = all.filter { ShoulderExerciseMatcher.isAssociatedWithShoulders(it.id, it.muscleGroup) }

        // 5 existing Shoulders + 39 newly added Shoulders + 6 reused from Back = 50 unique Shoulder tab exercises
        assertEquals(50, shoulderTab.size)
        assertEquals(44, all.count { it.muscleGroup == "Shoulders" })
        assertTrue(all.size >= 121)

        // Unique IDs and canonical keys
        assertEquals(shoulderTab.size, shoulderTab.map { it.id }.toSet().size)
        assertEquals(shoulderTab.size, shoulderTab.map { ShoulderExerciseMatcher.canonicalKey(it.name) }.toSet().size)

        // Verify reused Back exercises keep primary category = Back
        for (backId in ShoulderExerciseMatcher.crossCategoryReusedIds) {
            assertEquals("Back", all.first { it.id == backId }.muscleGroup)
        }

        // Verify every single one of the 50 requested movements exists in Shoulders tab
        val presentKeys = shoulderTab.map { ShoulderExerciseMatcher.canonicalKey(it.name) }.toSet()
        for (req in requested50) {
            val key = ShoulderExerciseMatcher.canonicalKey(req)
            assertTrue("Missing requested Shoulder exercise: $req (key=$key)", key in presentKeys)
        }
    }

    @Test
    fun all20DuplicateAliases_resolveToSameCanonicalRecord() {
        val pairs = listOf(
            "Military Press" to "Standing Barbell Overhead Press",
            "Standing OHP" to "Standing Barbell Overhead Press",
            "Seated DB Shoulder Press" to "Seated Dumbbell Shoulder Press",
            "Arnold Dumbbell Press" to "Arnold Press",
            "Shoulder Press Machine" to "Machine Shoulder Press",
            "DB Front Raise" to "Dumbbell Front Raise",
            "Side Dumbbell Raise" to "Standing Dumbbell Lateral Raise",
            "Cable Side Raise" to "Single-Arm Cable Lateral Raise",
            "Lateral Raise Machine" to "Machine Lateral Raise",
            "Bent-Over Rear Delt Fly" to "Bent-Over Dumbbell Reverse Fly",
            "Reverse Butterfly" to "Reverse Pec Deck Fly",
            "Rear Delt Machine Fly" to "Reverse Pec Deck Fly",
            "Rope Face Pull" to "Cable Face Pull",
            "Band Pull Apart" to "Resistance Band Pull-Apart",
            "DB Shrugs" to "Dumbbell Shrugs",
            "BB Shrugs" to "Barbell Shrugs",
            "Hex Bar Shrugs" to "Trap Bar Shrugs",
            "Farmer's Carry" to "Farmer's Walk",
            "Scapula Push-up" to "Scapular Push-ups",
            "Wall Slide" to "Shoulder Wall Slides"
        )
        for ((alias, canonical) in pairs) {
            assertEquals(
                "Expected '$alias' and '$canonical' to match",
                ShoulderExerciseMatcher.canonicalKey(canonical),
                ShoulderExerciseMatcher.canonicalKey(alias)
            )
        }
    }

    @Test
    fun genuineShoulderVariations_remainStrictlySeparate() {
        assertNotEquals(ShoulderExerciseMatcher.canonicalKey("Standing Barbell Overhead Press"), ShoulderExerciseMatcher.canonicalKey("Seated Barbell Shoulder Press"))
        assertNotEquals(ShoulderExerciseMatcher.canonicalKey("Seated Barbell Shoulder Press"), ShoulderExerciseMatcher.canonicalKey("Seated Dumbbell Shoulder Press"))
        assertNotEquals(ShoulderExerciseMatcher.canonicalKey("Arnold Press"), ShoulderExerciseMatcher.canonicalKey("Seated Dumbbell Shoulder Press"))
        assertNotEquals(ShoulderExerciseMatcher.canonicalKey("Dumbbell Front Raise"), ShoulderExerciseMatcher.canonicalKey("Standing Dumbbell Lateral Raise"))
        assertNotEquals(ShoulderExerciseMatcher.canonicalKey("Standing Dumbbell Lateral Raise"), ShoulderExerciseMatcher.canonicalKey("Seated Dumbbell Lateral Raise"))
        assertNotEquals(ShoulderExerciseMatcher.canonicalKey("Standing Dumbbell Lateral Raise"), ShoulderExerciseMatcher.canonicalKey("Single-Arm Cable Lateral Raise"))
        assertNotEquals(ShoulderExerciseMatcher.canonicalKey("Single-Arm Cable Lateral Raise"), ShoulderExerciseMatcher.canonicalKey("Behind-the-Body Cable Lateral Raise"))
        assertNotEquals(ShoulderExerciseMatcher.canonicalKey("Bent-Over Dumbbell Reverse Fly"), ShoulderExerciseMatcher.canonicalKey("Dumbbell Rear Delt Row"))
        assertNotEquals(ShoulderExerciseMatcher.canonicalKey("Cable Face Pull"), ShoulderExerciseMatcher.canonicalKey("Resistance Band Face Pull"))
        assertNotEquals(ShoulderExerciseMatcher.canonicalKey("Cable Reverse Fly"), ShoulderExerciseMatcher.canonicalKey("Single-Arm Cable Reverse Fly"))
        assertNotEquals(ShoulderExerciseMatcher.canonicalKey("Dumbbell Shrugs"), ShoulderExerciseMatcher.canonicalKey("Machine Shrugs"))
        assertNotEquals(ShoulderExerciseMatcher.canonicalKey("Pike Push-ups"), ShoulderExerciseMatcher.canonicalKey("Handstand Push-ups"))
        assertNotEquals(ShoulderExerciseMatcher.canonicalKey("Cable External Rotation"), ShoulderExerciseMatcher.canonicalKey("Cable Internal Rotation"))
    }

    @Test
    fun idempotentCrossCategorySync_reusesBackAndConsolidatesDuplicates() {
        val allBuiltIn = DefaultSeedData.builtInExercises()
        val canonicalShoulders = allBuiltIn.filter { it.muscleGroup == "Shoulders" }

        val legacyDb = listOf(
            allBuiltIn.first { it.id == "ex_ohp" },
            allBuiltIn.first { it.id == "ex_arnold_press" },
            allBuiltIn.first { it.id == "ex_lateral_raise" },
            allBuiltIn.first { it.id == "ex_front_raise" },
            allBuiltIn.first { it.id == "ex_rear_delt_fly" },
            // Reused Back exercises
            allBuiltIn.first { it.id == "ex_reverse_pec_deck" },
            allBuiltIn.first { it.id == "ex_face_pull" },
            allBuiltIn.first { it.id == "ex_db_shrugs" },
            allBuiltIn.first { it.id == "ex_barbell_shrugs" },
            allBuiltIn.first { it.id == "ex_cable_shrugs" },
            allBuiltIn.first { it.id == "ex_incline_y_raise" },
            // Simulated legacy alias duplicate
            ExerciseEntity(
                id = "legacy_dup_military",
                ownerUserId = null,
                name = "Military Press",
                muscleGroup = "Shoulders",
                difficulty = "Intermediate",
                equipment = "Barbell",
                instructions = "Old duplicate",
                commonMistakes = "",
                recommendedSetsReps = "3 × 8",
                imageKey = "shoulders",
                isCustom = false,
                updatedAt = 1L
            )
        )

        val plan1 = ShoulderSyncPlanner.computeShoulderSyncPlan(legacyDb, canonicalShoulders)
        assertEquals("ex_ohp", plan1.duplicateMappings["legacy_dup_military"])
        assertTrue("legacy_dup_military" in plan1.idsToDelete)
        assertEquals(39, plan1.toInsert.size)

        // Apply and re-run: must insert 0 and delete 0
        val afterRun1 = legacyDb.filterNot { it.id in plan1.idsToDelete } + plan1.toInsert
        val plan2 = ShoulderSyncPlanner.computeShoulderSyncPlan(afterRun1, canonicalShoulders)
        assertTrue(plan2.toInsert.isEmpty())
        assertTrue(plan2.idsToDelete.isEmpty())
        assertEquals(50, afterRun1.count { ShoulderExerciseMatcher.isAssociatedWithShoulders(it.id, it.muscleGroup) })
    }

    @Test
    fun aliasAndRegionSearch_findsCanonicalShoulderExercises() {
        assertTrue(ShoulderExerciseMatcher.matchesShoulderQuery("ex_ohp", "Overhead Barbell Press", "Barbell", "Military Press"))
        assertTrue(ShoulderExerciseMatcher.matchesShoulderQuery("ex_trap_bar_shrugs", "Trap Bar Shrugs", "Hex Bar", "Hex Bar Shrugs"))
        assertTrue(ShoulderExerciseMatcher.matchesShoulderQuery("ex_farmers_walk", "Farmer's Walk", "Dumbbells", "Farmer's Carry"))
        assertTrue(ShoulderExerciseMatcher.matchesShoulderQuery("ex_cable_ext_rotation", "Cable External Rotation", "Cable", "Rotator Cuff"))
    }
}
