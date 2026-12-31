package com.myfitroutine.core.database.seed

import com.myfitroutine.core.common.ChestExerciseMatcher
import com.myfitroutine.core.database.entity.ExerciseEntity

object ChestSyncPlanner {

    data class DedupPlan(
        val toInsert: List<ExerciseEntity>,
        val duplicateMappings: Map<String, String>, // duplicateId -> canonicalId
        val idsToDelete: List<String>
    )

    /**
     * Computes an idempotent, duplicate-safe sync plan for built-in Chest exercises.
     * - Existing unique exercises (including custom exercises) are preserved untouched.
     * - Duplicate non-custom Chest records mapping to the same canonical ID are mapped
     *   so dependent routine_exercises references update before removal.
     * - Only genuinely missing canonical exercises are scheduled for insertion.
     */
    fun computeChestSyncPlan(
        existingChest: List<ExerciseEntity>,
        canonicalChest: List<ExerciseEntity>
    ): DedupPlan {
        val canonicalIds = canonicalChest.map { it.id }.toSet()
        val existingIds = existingChest.map { it.id }.toSet()
        val seenKeys = mutableMapOf<String, ExerciseEntity>()
        val duplicateMappings = mutableMapOf<String, String>()
        val idsToDelete = mutableListOf<String>()

        val sortedExisting = existingChest.sortedWith(
            compareByDescending<ExerciseEntity> { it.id in canonicalIds }
                .thenBy { it.isCustom }
                .thenBy { it.updatedAt }
        )

        for (item in sortedExisting) {
            val key = if (item.id in canonicalIds) item.id else ChestExerciseMatcher.canonicalKey(item.name)
            val survivor = seenKeys[key]
            if (survivor == null) {
                seenKeys[key] = item
            } else if (!item.isCustom) {
                duplicateMappings[item.id] = survivor.id
                idsToDelete.add(item.id)
            }
        }

        val toInsert = canonicalChest.filter { candidate ->
            candidate.id !in existingIds && candidate.id !in seenKeys
        }

        return DedupPlan(
            toInsert = toInsert,
            duplicateMappings = duplicateMappings,
            idsToDelete = idsToDelete
        )
    }
}
