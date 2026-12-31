package com.myfitroutine.core.common

/**
 * Shared pure-Kotlin Chest exercise normalization, alias matching, target-region lookup,
 * and search helpers. Used by both :core:database (idempotent sync & deduplication)
 * and :feature:exercises (UI deduplication & alias/region search).
 *
 * Distinct variations (e.g. incline vs flat vs decline, barbell vs dumbbell,
 * standard vs wide-grip vs incline vs decline push-ups, triceps dips vs chest dips)
 * intentionally map to SEPARATE canonical keys.
 */
object ChestExerciseMatcher {

    private val canonicalAliases: Map<String, String> = mapOf(
        // #1 Incline Barbell Bench Press (covered by existing ex_incline_bench)
        "incline bench press" to "ex_incline_bench",
        "incline barbell bench press" to "ex_incline_bench",
        "incline barbell press" to "ex_incline_bench",
        "incline bb bench press" to "ex_incline_bench",
        "incline bb press" to "ex_incline_bench",
        "barbell incline bench press" to "ex_incline_bench",
        "barbell incline press" to "ex_incline_bench",

        // #2 Incline Dumbbell Press
        "incline dumbbell press" to "ex_incline_db_press",
        "incline dumbbell bench press" to "ex_incline_db_press",
        "dumbbell incline press" to "ex_incline_db_press",
        "dumbbell incline bench press" to "ex_incline_db_press",

        // #3 Incline Dumbbell Fly
        "incline dumbbell fly" to "ex_incline_db_fly",
        "dumbbell incline fly" to "ex_incline_db_fly",
        "incline chest fly" to "ex_incline_db_fly",

        // #4 Low-to-High Cable Fly
        "low to high cable fly" to "ex_cable_fly_low_high",
        "cable fly low to high" to "ex_cable_fly_low_high",
        "low cable fly" to "ex_cable_fly_low_high",
        "low pulley cable fly" to "ex_cable_fly_low_high",
        "low to high cable crossover" to "ex_cable_fly_low_high",

        // #5 Decline Push-ups
        "decline pushup" to "ex_decline_pushups",
        "feet elevated pushup" to "ex_decline_pushups",
        "elevated feet pushup" to "ex_decline_pushups",

        // #6 Flat Barbell Bench Press (covered by existing ex_flat_bench)
        "bench press" to "ex_flat_bench",
        "flat bench press" to "ex_flat_bench",
        "flat barbell bench press" to "ex_flat_bench",
        "flat barbell press" to "ex_flat_bench",
        "barbell bench press" to "ex_flat_bench",
        "barbell flat bench press" to "ex_flat_bench",
        "flat bb bench press" to "ex_flat_bench",

        // #7 Flat Dumbbell Press (covered by existing ex_db_flat_bench)
        "dumbbell bench press" to "ex_db_flat_bench",
        "flat dumbbell press" to "ex_db_flat_bench",
        "flat dumbbell bench press" to "ex_db_flat_bench",
        "dumbbell flat bench press" to "ex_db_flat_bench",
        "dumbbell flat press" to "ex_db_flat_bench",

        // Existing unique variation (preserved outside 18 list)
        "wide grip pushup" to "ex_wide_pushups",
        "wide pushup" to "ex_wide_pushups",
        "wide hand pushup" to "ex_wide_pushups",

        // #8 Flat Dumbbell Fly
        "flat dumbbell fly" to "ex_flat_db_fly",
        "dumbbell flat fly" to "ex_flat_db_fly",
        "dumbbell chest fly" to "ex_flat_db_fly",
        "dumbbell fly" to "ex_flat_db_fly",

        // #9 Pec Deck Machine Fly
        "pec deck machine fly" to "ex_pec_deck_fly",
        "pec deck fly" to "ex_pec_deck_fly",
        "pec deck" to "ex_pec_deck_fly",
        "butterfly machine" to "ex_pec_deck_fly",
        "butterfly fly" to "ex_pec_deck_fly",
        "machine fly" to "ex_pec_deck_fly",
        "chest fly machine" to "ex_pec_deck_fly",

        // #10 Mid-Level Cable Fly (covered by existing ex_cable_fly)
        "cable chest fly" to "ex_cable_fly",
        "mid level cable fly" to "ex_cable_fly",
        "mid cable fly" to "ex_cable_fly",
        "middle cable fly" to "ex_cable_fly",
        "cable fly" to "ex_cable_fly",
        "cable crossover" to "ex_cable_fly",

        // #11 Machine Chest Press
        "machine chest press" to "ex_machine_chest_press",
        "chest press machine" to "ex_machine_chest_press",
        "seated machine chest press" to "ex_machine_chest_press",
        "seated chest press" to "ex_machine_chest_press",

        // #12 Standard Push-ups
        "pushup" to "ex_standard_pushups",
        "standard pushup" to "ex_standard_pushups",
        "regular pushup" to "ex_standard_pushups",
        "classic pushup" to "ex_standard_pushups",
        "floor pushup" to "ex_standard_pushups",

        // #13 Dumbbell Squeeze Press
        "dumbbell squeeze press" to "ex_db_squeeze_press",
        "squeeze press" to "ex_db_squeeze_press",
        "hex press" to "ex_db_squeeze_press",
        "dumbbell hex press" to "ex_db_squeeze_press",
        "crush press" to "ex_db_squeeze_press",

        // #14 Decline Barbell Bench Press
        "decline barbell bench press" to "ex_decline_barbell_bench",
        "decline bench press" to "ex_decline_barbell_bench",
        "decline barbell press" to "ex_decline_barbell_bench",
        "barbell decline bench press" to "ex_decline_barbell_bench",
        "decline bb bench press" to "ex_decline_barbell_bench",

        // #15 Decline Dumbbell Press
        "decline dumbbell press" to "ex_decline_db_press",
        "decline dumbbell bench press" to "ex_decline_db_press",
        "dumbbell decline press" to "ex_decline_db_press",
        "dumbbell decline bench press" to "ex_decline_db_press",

        // #16 Chest Dips (separate from Triceps upright Parallel Bar Dips)
        "chest dip" to "ex_chest_dips",
        "parallel bar chest dip" to "ex_chest_dips",
        "leaning chest dip" to "ex_chest_dips",
        "forward lean dip" to "ex_chest_dips",
        "gironda dip" to "ex_chest_dips",

        // #17 High-to-Low Cable Fly
        "high to low cable fly" to "ex_cable_fly_high_low",
        "cable fly high to low" to "ex_cable_fly_high_low",
        "high cable fly" to "ex_cable_fly_high_low",
        "high pulley cable fly" to "ex_cable_fly_high_low",
        "high to low cable crossover" to "ex_cable_fly_high_low",

        // #18 Incline Push-ups
        "incline pushup" to "ex_incline_pushups",
        "hands elevated pushup" to "ex_incline_pushups",
        "elevated hands pushup" to "ex_incline_pushups"
    )

    private val aliasesById: Map<String, List<String>> = canonicalAliases.entries
        .groupBy({ it.value }, { it.key })

    private val regionById: Map<String, String> = mapOf(
        // Upper Chest
        "ex_incline_bench" to "Upper Chest",
        "ex_incline_db_press" to "Upper Chest",
        "ex_incline_db_fly" to "Upper Chest",
        "ex_cable_fly_low_high" to "Upper Chest",
        "ex_decline_pushups" to "Upper Chest",
        // Middle & Overall Chest
        "ex_flat_bench" to "Middle & Overall Chest",
        "ex_db_flat_bench" to "Middle & Overall Chest",
        "ex_flat_db_fly" to "Middle & Overall Chest",
        "ex_pec_deck_fly" to "Middle & Overall Chest",
        "ex_cable_fly" to "Middle & Overall Chest",
        "ex_machine_chest_press" to "Middle & Overall Chest",
        "ex_standard_pushups" to "Middle & Overall Chest",
        "ex_wide_pushups" to "Middle & Overall Chest",
        "ex_db_squeeze_press" to "Middle & Overall Chest",
        // Lower Chest
        "ex_decline_barbell_bench" to "Lower Chest",
        "ex_decline_db_press" to "Lower Chest",
        "ex_chest_dips" to "Lower Chest",
        "ex_cable_fly_high_low" to "Lower Chest",
        "ex_incline_pushups" to "Lower Chest"
    )

    fun normalizeName(raw: String): String {
        var s = raw.lowercase()
            .replace("push-ups", "pushup")
            .replace("push-up", "pushup")
            .replace("push ups", "pushup")
            .replace("push up", "pushup")
            .replace("pushups", "pushup")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        s = s.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { token ->
                when (token) {
                    "db" -> "dumbbell"
                    "bb" -> "barbell"
                    "flies", "flys", "flyes" -> "fly"
                    "dips" -> "dip"
                    "presses" -> "press"
                    else -> token
                }
            }
        return s
    }

    fun canonicalKey(name: String): String {
        val norm = normalizeName(name)
        return canonicalAliases[norm] ?: norm
    }

    fun targetRegionFor(exerciseId: String, name: String): String? {
        regionById[exerciseId]?.let { return it }
        return regionById[canonicalKey(name)]
    }

    fun matchesChestQuery(exerciseId: String, name: String, equipment: String, query: String): Boolean {
        if (query.isBlank()) return true
        val normQuery = normalizeName(query)
        if (name.contains(query, ignoreCase = true) || equipment.contains(query, ignoreCase = true)) {
            return true
        }
        val region = targetRegionFor(exerciseId, name)
        if (region != null && region.contains(query, ignoreCase = true)) return true
        val aliases = aliasesById[exerciseId] ?: aliasesById[canonicalKey(name)] ?: emptyList()
        return aliases.any { it.contains(normQuery) }
    }
}
