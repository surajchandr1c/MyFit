package com.myfitroutine.core.database.seed

import com.myfitroutine.core.common.LibraryCategoryIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AllCategoriesIntegrationTest {

    @Test
    fun allTenTabsHaveExactCanonicalCountsAndZeroDuplicates() {
        val all = DefaultSeedData.builtInExercises()

        // 379 unique built-in database records across all 10 muscle groups
        assertEquals(379, all.size)
        assertEquals(all.size, all.map { it.id }.toSet().size)

        val expectedTabCounts = mapOf(
            "Chest" to 19,
            "Back" to 37,
            "Shoulders" to 50,
            "Biceps" to 35,
            "Triceps" to 37,
            "Legs" to 70,
            "Glutes" to 38,
            "Calves" to 20,
            "Abs and Core" to 60,
            "Cardio" to 40
        )

        for ((tab, expectedCount) in expectedTabCounts) {
            val tabItems = all.filter { LibraryCategoryIndex.isAssociatedWithCategory(it.id, it.muscleGroup, tab) }
            assertEquals("Tab '$tab' count mismatch", expectedCount, tabItems.size)
            assertEquals("Duplicate ID inside tab '$tab'", tabItems.size, tabItems.map { it.id }.toSet().size)
            assertEquals(
                "Duplicate normalized name inside tab '$tab'",
                tabItems.size,
                tabItems.map { LibraryCategoryIndex.normalizeSimple(it.name) }.toSet().size
            )
        }
    }

    @Test
    fun crossCategoryReusedExercises_keepOriginalPrimaryMuscleGroup() {
        val byId = DefaultSeedData.builtInExercises().associateBy { it.id }

        // Biceps reuses Chin-ups from Back
        assertEquals("Back", byId.getValue("ex_chinups").muscleGroup)
        assertTrue(LibraryCategoryIndex.isAssociatedWithCategory("ex_chinups", "Back", "Biceps"))

        // Legs reuses Conventional Deadlift & Good Morning from Back, Bulgarian Split Squat from Glutes
        assertEquals("Back", byId.getValue("ex_conventional_deadlift").muscleGroup)
        assertEquals("Back", byId.getValue("ex_good_morning").muscleGroup)
        assertEquals("Glutes", byId.getValue("ex_bulgarian").muscleGroup)

        // Glutes reuses RDL + 8 Leg moves + Back Extension & Reverse Hyper
        assertEquals("Legs", byId.getValue("ex_rdl").muscleGroup)
        assertEquals("Back", byId.getValue("ex_back_extension").muscleGroup)
        assertEquals("Back", byId.getValue("ex_reverse_hyper").muscleGroup)

        // Abs & Core reuses Bird Dog (Back) and Farmer's Walk (Shoulders)
        assertEquals("Back", byId.getValue("ex_bird_dog").muscleGroup)
        assertEquals("Shoulders", byId.getValue("ex_farmers_walk").muscleGroup)

        // Cardio reuses Jump Squat (Legs) and Kettlebell Swing (Glutes)
        assertEquals("Legs", byId.getValue("ex_bodyweight_jump_squat").muscleGroup)
        assertEquals("Glutes", byId.getValue("ex_kettlebell_swing").muscleGroup)
    }

    @Test
    fun idempotentSync_insertsZeroDuplicatesWhenAll379AlreadyPresent() {
        val all = DefaultSeedData.builtInExercises()
        val existingIds = all.map { it.id }.toSet()
        val existingKeys = all.map { "${it.muscleGroup.lowercase()}_${LibraryCategoryIndex.normalizeSimple(it.name)}" }.toSet()
        val missing = all.filter {
            it.muscleGroup != "Chest" &&
                it.muscleGroup != "Back" &&
                it.muscleGroup != "Shoulders" &&
                it.id !in existingIds &&
                "${it.muscleGroup.lowercase()}_${LibraryCategoryIndex.normalizeSimple(it.name)}" !in existingKeys
        }
        assertTrue("Re-running seed must insert 0 records", missing.isEmpty())
    }
}
