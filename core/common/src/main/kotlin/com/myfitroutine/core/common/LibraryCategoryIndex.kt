package com.myfitroutine.core.common

/**
 * Unified cross-category reuse map for Biceps, Triceps, Legs, Glutes, Calves,
 * Abs & Core, and Cardio so shared exercises maintain ONE canonical database record
 * while appearing cleanly once inside every applicable tab.
 *
 * Chest, Back, and Shoulders reuse their dedicated matchers directly.
 */
object LibraryCategoryIndex {

    val crossCategoryIdsByTab: Map<String, Set<String>> = mapOf(
        "Biceps" to setOf(
            "ex_chinups" // primary: Back
        ),
        "Triceps" to emptySet(),
        "Legs" to setOf(
            "ex_conventional_deadlift", // primary: Back
            "ex_good_morning",          // primary: Back
            "ex_bulgarian"              // primary: Glutes (Dumbbell Bulgarian Split Squat)
        ),
        "Glutes" to setOf(
            "ex_rdl",                   // primary: Legs
            "ex_db_reverse_lunge",      // primary: Legs
            "ex_curtsy_lunge",          // primary: Legs
            "ex_db_step_up",            // primary: Legs
            "ex_barbell_sumo_squat",    // primary: Legs
            "ex_single_leg_db_rdl",     // primary: Legs
            "ex_hip_abduction_machine", // primary: Legs
            "ex_cable_hip_abduction",   // primary: Legs
            "ex_band_lateral_walk",     // primary: Legs
            "ex_back_extension",        // primary: Back
            "ex_reverse_hyper"          // primary: Back
        ),
        "Calves" to emptySet(),
        "Abs and Core" to setOf(
            "ex_bird_dog",              // primary: Back
            "ex_farmers_walk"           // primary: Shoulders
        ),
        "Cardio" to setOf(
            "ex_bodyweight_jump_squat", // primary: Legs
            "ex_kettlebell_swing"       // primary: Glutes
        )
    )

    fun isAssociatedWithCategory(exerciseId: String, primaryMuscleGroup: String, targetCategory: String): Boolean {
        if (targetCategory == "All") return true
        return when {
            targetCategory.equals("Back", ignoreCase = true) ->
                BackExerciseMatcher.isAssociatedWithBack(exerciseId, primaryMuscleGroup)
            targetCategory.equals("Shoulders", ignoreCase = true) ->
                ShoulderExerciseMatcher.isAssociatedWithShoulders(exerciseId, primaryMuscleGroup)
            else ->
                primaryMuscleGroup.equals(targetCategory, ignoreCase = true) ||
                    (crossCategoryIdsByTab[targetCategory]?.contains(exerciseId) == true)
        }
    }

    fun normalizeSimple(raw: String): String =
        raw.lowercase()
            .replace("push-ups", "pushup")
            .replace("push-up", "pushup")
            .replace("pull-ups", "pullup")
            .replace("pull-up", "pullup")
            .replace("chin-ups", "chinup")
            .replace("chin-up", "chinup")
            .replace("sit-ups", "situp")
            .replace("sit-up", "situp")
            .replace("v-ups", "vup")
            .replace("tuck-ups", "tuckup")
            .replace("step-ups", "stepup")
            .replace("step-up", "stepup")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { t ->
                when (t) {
                    "db" -> "dumbbell"
                    "bb" -> "barbell"
                    "curls" -> "curl"
                    "squats" -> "squat"
                    "lunges" -> "lunge"
                    "extensions" -> "extension"
                    "raises" -> "raise"
                    "crunches" -> "crunch"
                    "kicks" -> "kick"
                    "jumps" -> "jump"
                    "dips" -> "dip"
                    "shrugs" -> "shrug"
                    "presses" -> "press"
                    "kickbacks" -> "kickback"
                    "deadlifts" -> "deadlift"
                    "tucks" -> "tuck"
                    "twists" -> "twist"
                    "walks" -> "walk"
                    "taps" -> "tap"
                    else -> t
                }
            }
}
