package com.myfitroutine.core.database.seed

import com.myfitroutine.core.common.ShoulderExerciseMatcher
import com.myfitroutine.core.database.entity.ExerciseEntity

object ShoulderSyncPlanner {

    data class DedupPlan(
        val toInsert: List<ExerciseEntity>,
        val duplicateMappings: Map<String, String>, // duplicateId -> canonicalId
        val idsToDelete: List<String>
    )

    /**
     * Cross-category idempotent sync planner for Shoulder exercises.
     * Scans the ENTIRE exercises table so exercises already stored under Back
     * (ex_reverse_pec_deck, ex_face_pull, ex_db_shrugs, ex_barbell_shrugs,
     * ex_cable_shrugs, ex_incline_y_raise) are REUSED rather than duplicated.
     */
    fun computeShoulderSyncPlan(
        allExistingExercises: List<ExerciseEntity>,
        canonicalShoulders: List<ExerciseEntity>
    ): DedupPlan {
        val canonicalIds = canonicalShoulders.map { it.id }.toSet() + ShoulderExerciseMatcher.crossCategoryReusedIds
        val existingIds = allExistingExercises.map { it.id }.toSet()
        val seenKeys = mutableMapOf<String, ExerciseEntity>()
        val duplicateMappings = mutableMapOf<String, String>()
        val idsToDelete = mutableListOf<String>()

        val relevant = allExistingExercises
            .filter { ShoulderExerciseMatcher.isAssociatedWithShoulders(it.id, it.muscleGroup) }
            .sortedWith(
                compareByDescending<ExerciseEntity> { it.id in canonicalIds }
                    .thenBy { it.isCustom }
                    .thenBy { it.updatedAt }
            )

        for (item in relevant) {
            val key = if (item.id in canonicalIds) item.id else ShoulderExerciseMatcher.canonicalKey(item.name)
            val survivor = seenKeys[key]
            if (survivor == null) {
                seenKeys[key] = item
            } else if (!item.isCustom && item.muscleGroup.equals("Shoulders", ignoreCase = true)) {
                duplicateMappings[item.id] = survivor.id
                idsToDelete.add(item.id)
            }
        }

        val toInsert = canonicalShoulders.filter { candidate ->
            candidate.id !in existingIds &&
                candidate.id !in seenKeys &&
                candidate.id !in ShoulderExerciseMatcher.crossCategoryReusedIds
        }

        return DedupPlan(
            toInsert = toInsert,
            duplicateMappings = duplicateMappings,
            idsToDelete = idsToDelete
        )
    }
}
