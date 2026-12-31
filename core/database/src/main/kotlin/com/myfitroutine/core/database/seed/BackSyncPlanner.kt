package com.myfitroutine.core.database.seed

import com.myfitroutine.core.common.BackExerciseMatcher
import com.myfitroutine.core.database.entity.ExerciseEntity

object BackSyncPlanner {

    data class DedupPlan(
        val toInsert: List<ExerciseEntity>,
        val duplicateMappings: Map<String, String>, // duplicateId -> canonicalId
        val idsToDelete: List<String>
    )

    /**
     * Cross-category idempotent sync planner for Back exercises.
     * Scans the ENTIRE exercises table so exercises already stored under other categories
     * (e.g. ex_rdl in Legs, ex_rear_delt_fly in Shoulders) are REUSED rather than duplicated.
     */
    fun computeBackSyncPlan(
        allExistingExercises: List<ExerciseEntity>,
        canonicalBack: List<ExerciseEntity>
    ): DedupPlan {
        val canonicalIds = canonicalBack.map { it.id }.toSet() + BackExerciseMatcher.crossCategoryReusedIds
        val existingIds = allExistingExercises.map { it.id }.toSet()
        val seenBackKeys = mutableMapOf<String, ExerciseEntity>()
        val duplicateMappings = mutableMapOf<String, String>()
        val idsToDelete = mutableListOf<String>()

        // Consider all Back exercises + cross-category reused records
        val relevant = allExistingExercises
            .filter { BackExerciseMatcher.isAssociatedWithBack(it.id, it.muscleGroup) }
            .sortedWith(
                compareByDescending<ExerciseEntity> { it.id in canonicalIds }
                    .thenBy { it.isCustom }
                    .thenBy { it.updatedAt }
            )

        for (item in relevant) {
            val key = if (item.id in canonicalIds) item.id else BackExerciseMatcher.canonicalKey(item.name)
            val survivor = seenBackKeys[key]
            if (survivor == null) {
                seenBackKeys[key] = item
            } else if (!item.isCustom && item.muscleGroup.equals("Back", ignoreCase = true)) {
                // Only consolidate duplicate non-custom Back records; never delete custom or cross-category rows
                duplicateMappings[item.id] = survivor.id
                idsToDelete.add(item.id)
            }
        }

        val toInsert = canonicalBack.filter { candidate ->
            candidate.id !in existingIds &&
                candidate.id !in seenBackKeys &&
                candidate.id !in BackExerciseMatcher.crossCategoryReusedIds
        }

        return DedupPlan(
            toInsert = toInsert,
            duplicateMappings = duplicateMappings,
            idsToDelete = idsToDelete
        )
    }
}
