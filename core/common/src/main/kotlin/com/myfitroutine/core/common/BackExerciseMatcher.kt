package com.myfitroutine.core.common

/**
 * Shared pure-Kotlin Back exercise normalization, alias matching, cross-category reuse,
 * target-region lookup, and search helpers. Used by both :core:database and :feature:exercises.
 *
 * Distinct variations (e.g. wide vs close lat pulldown, pull-ups vs chin-ups vs assisted,
 * conventional vs Romanian deadlift, barbell vs dumbbell vs cable shrugs,
 * back extension vs reverse hyperextension, bent-over vs chest-supported row)
 * intentionally remain SEPARATE canonical keys.
 */
object BackExerciseMatcher {

    /**
     * Canonical records that live in another primary muscleGroup tab in the database
     * and are REUSED in the Back tab without duplicating the DB row.
     */
    val crossCategoryReusedIds: Set<String> = setOf(
        "ex_rdl",           // Romanian Deadlift (primary: Legs)
        "ex_rear_delt_fly"  // Rear Delt Dumbbell Fly / Bent-Over DB Reverse Fly (primary: Shoulders)
    )

    private val canonicalAliases: Map<String, String> = mapOf(
        // A. Lats — Back Width
        // #1 Wide-Grip Lat Pulldown (covered by existing ex_lat_pulldown)
        "lat pulldown" to "ex_lat_pulldown",
        "wide grip lat pulldown" to "ex_lat_pulldown",
        "lat pulldown wide grip" to "ex_lat_pulldown",
        "wide lat pulldown" to "ex_lat_pulldown",

        // #2 Close-Grip Lat Pulldown
        "close grip lat pulldown" to "ex_close_grip_lat_pulldown",
        "v bar lat pulldown" to "ex_close_grip_lat_pulldown",
        "narrow grip lat pulldown" to "ex_close_grip_lat_pulldown",
        "neutral grip lat pulldown" to "ex_close_grip_lat_pulldown",

        // #3 Reverse-Grip Lat Pulldown
        "reverse grip lat pulldown" to "ex_reverse_grip_lat_pulldown",
        "underhand lat pulldown" to "ex_reverse_grip_lat_pulldown",
        "supinated lat pulldown" to "ex_reverse_grip_lat_pulldown",

        // #4 Pull-ups (covered by existing ex_pullups)
        "pullup" to "ex_pullups",
        "regular pullup" to "ex_pullups",
        "overhand pullup" to "ex_pullups",

        // #5 Chin-ups
        "chinup" to "ex_chinups",
        "underhand pullup" to "ex_chinups",
        "supinated pullup" to "ex_chinups",

        // #6 Assisted Pull-ups
        "assisted pullup" to "ex_assisted_pullups",
        "machine assisted pullup" to "ex_assisted_pullups",
        "band assisted pullup" to "ex_assisted_pullups",

        // #7 Straight-Arm Cable Pulldown
        "straight arm cable pulldown" to "ex_straight_arm_pulldown",
        "straight arm pulldown" to "ex_straight_arm_pulldown",
        "cable pullover" to "ex_straight_arm_pulldown",
        "stiff arm pulldown" to "ex_straight_arm_pulldown",

        // #8 Single-Arm Lat Pulldown
        "single arm lat pulldown" to "ex_single_arm_lat_pulldown",
        "one arm lat pulldown" to "ex_single_arm_lat_pulldown",
        "unilateral lat pulldown" to "ex_single_arm_lat_pulldown",

        // #9 Dumbbell Pullover
        "dumbbell pullover" to "ex_db_pullover",
        "straight arm dumbbell pullover" to "ex_db_pullover",

        // B. Middle Back — Back Thickness
        // #10 Bent-Over Barbell Row (covered by existing ex_barbell_row)
        "bent over barbell row" to "ex_barbell_row",
        "barbell bent over row" to "ex_barbell_row",
        "barbell row" to "ex_barbell_row",

        // #11 Reverse-Grip Barbell Row
        "reverse grip barbell row" to "ex_reverse_grip_bb_row",
        "underhand barbell row" to "ex_reverse_grip_bb_row",
        "yates row" to "ex_reverse_grip_bb_row",

        // #12 Single-Arm Dumbbell Row (covered by existing ex_db_row)
        "single arm dumbbell row" to "ex_db_row",
        "one arm dumbbell row" to "ex_db_row",
        "unilateral dumbbell row" to "ex_db_row",

        // #13 Bent-Over Dumbbell Row
        "bent over dumbbell row" to "ex_bent_over_db_row",
        "dumbbell bent over row" to "ex_bent_over_db_row",
        "two arm dumbbell row" to "ex_bent_over_db_row",

        // #14 Close-Grip Seated Cable Row (covered by existing ex_seated_row)
        "seated cable row" to "ex_seated_row",
        "close grip seated cable row" to "ex_seated_row",
        "v bar seated row" to "ex_seated_row",
        "narrow seated cable row" to "ex_seated_row",

        // #15 Wide-Grip Seated Cable Row
        "wide grip seated cable row" to "ex_wide_grip_seated_row",
        "wide seated cable row" to "ex_wide_grip_seated_row",

        // #16 T-Bar Row
        "t bar row" to "ex_t_bar_row",
        "tbar row" to "ex_t_bar_row",
        "landmine t bar row" to "ex_t_bar_row",

        // #17 Chest-Supported Dumbbell Row
        "chest supported dumbbell row" to "ex_chest_supported_db_row",
        "incline dumbbell row" to "ex_chest_supported_db_row",
        "seal dumbbell row" to "ex_chest_supported_db_row",

        // #18 Seated Machine Row
        "seated machine row" to "ex_seated_machine_row",
        "machine row" to "ex_seated_machine_row",
        "chest supported machine row" to "ex_seated_machine_row",

        // #19 Pendlay Row
        "pendlay row" to "ex_pendlay_row",
        "strict floor barbell row" to "ex_pendlay_row",

        // #20 Meadows Row
        "meadows row" to "ex_meadows_row",
        "single arm landmine row" to "ex_meadows_row",

        // #21 Inverted Row
        "inverted row" to "ex_inverted_row",
        "australian pullup" to "ex_inverted_row",
        "bodyweight row" to "ex_inverted_row",
        "bar row" to "ex_inverted_row",

        // C. Upper Back and Trapezius
        // #22 Cable Face Pull (covered by existing ex_face_pull)
        "face pull" to "ex_face_pull",
        "cable face pull" to "ex_face_pull",
        "rope face pull" to "ex_face_pull",

        // #23 Reverse Pec Deck Fly
        "reverse pec deck fly" to "ex_reverse_pec_deck",
        "reverse pec deck" to "ex_reverse_pec_deck",
        "reverse butterfly" to "ex_reverse_pec_deck",
        "rear delt machine fly" to "ex_reverse_pec_deck",

        // #24 Bent-Over Dumbbell Reverse Fly (REUSED from Shoulders: ex_rear_delt_fly)
        "rear delt dumbbell fly" to "ex_rear_delt_fly",
        "bent over dumbbell reverse fly" to "ex_rear_delt_fly",
        "dumbbell reverse fly" to "ex_rear_delt_fly",
        "bent over reverse fly" to "ex_rear_delt_fly",

        // #25 Dumbbell Shrugs
        "dumbbell shrug" to "ex_db_shrugs",

        // #26 Barbell Shrugs
        "barbell shrug" to "ex_barbell_shrugs",

        // #27 Cable Shrugs
        "cable shrug" to "ex_cable_shrugs",

        // #28 Incline Y-Raise
        "incline y raise" to "ex_incline_y_raise",
        "y raise" to "ex_incline_y_raise",
        "prone y raise" to "ex_incline_y_raise",

        // #29 Scapular Pull-ups
        "scapular pullup" to "ex_scapular_pullups",
        "scapula pullup" to "ex_scapular_pullups",
        "active hang shrug" to "ex_scapular_pullups",

        // D. Lower Back and Posterior Chain
        // #30 Conventional Deadlift
        "conventional deadlift" to "ex_conventional_deadlift",
        "barbell deadlift" to "ex_conventional_deadlift",
        "deadlift" to "ex_conventional_deadlift",

        // #31 Romanian Deadlift (REUSED from Legs: ex_rdl)
        "romanian deadlift" to "ex_rdl",
        "rdl" to "ex_rdl",
        "barbell rdl" to "ex_rdl",

        // #32 Rack Pull
        "rack pull" to "ex_rack_pull",
        "block pull" to "ex_rack_pull",

        // #33 Back Extension
        "back extension" to "ex_back_extension",
        "hyperextension" to "ex_back_extension",
        "45 degree back extension" to "ex_back_extension",
        "roman chair back extension" to "ex_back_extension",

        // #34 Reverse Hyperextension
        "reverse hyperextension" to "ex_reverse_hyper",
        "reverse hyper" to "ex_reverse_hyper",

        // #35 Barbell Good Morning
        "barbell good morning" to "ex_good_morning",
        "good morning" to "ex_good_morning",

        // #36 Superman Exercise
        "superman exercise" to "ex_superman",
        "superman" to "ex_superman",
        "superman hold" to "ex_superman",

        // #37 Bird Dog
        "bird dog" to "ex_bird_dog",
        "quadruped opposite arm and leg raise" to "ex_bird_dog",
        "opposite arm leg raise" to "ex_bird_dog"
    )

    private val aliasesById: Map<String, List<String>> = canonicalAliases.entries
        .groupBy({ it.value }, { it.key })

    private val regionById: Map<String, String> = mapOf(
        // Lats — Back Width
        "ex_lat_pulldown" to "Lats",
        "ex_close_grip_lat_pulldown" to "Lats",
        "ex_reverse_grip_lat_pulldown" to "Lats",
        "ex_pullups" to "Lats",
        "ex_chinups" to "Lats",
        "ex_assisted_pullups" to "Lats",
        "ex_straight_arm_pulldown" to "Lats",
        "ex_single_arm_lat_pulldown" to "Lats",
        "ex_db_pullover" to "Lats",
        // Middle Back — Back Thickness
        "ex_barbell_row" to "Middle Back",
        "ex_reverse_grip_bb_row" to "Middle Back",
        "ex_db_row" to "Middle Back",
        "ex_bent_over_db_row" to "Middle Back",
        "ex_seated_row" to "Middle Back",
        "ex_wide_grip_seated_row" to "Middle Back",
        "ex_t_bar_row" to "Middle Back",
        "ex_chest_supported_db_row" to "Middle Back",
        "ex_seated_machine_row" to "Middle Back",
        "ex_pendlay_row" to "Middle Back",
        "ex_meadows_row" to "Middle Back",
        "ex_inverted_row" to "Middle Back",
        // Upper Back & Trapezius
        "ex_face_pull" to "Upper Back & Traps",
        "ex_reverse_pec_deck" to "Upper Back & Traps",
        "ex_rear_delt_fly" to "Upper Back & Traps",
        "ex_db_shrugs" to "Upper Back & Traps",
        "ex_barbell_shrugs" to "Upper Back & Traps",
        "ex_cable_shrugs" to "Upper Back & Traps",
        "ex_incline_y_raise" to "Upper Back & Traps",
        "ex_scapular_pullups" to "Upper Back & Traps",
        // Lower Back & Posterior Chain
        "ex_conventional_deadlift" to "Lower Back",
        "ex_rdl" to "Lower Back",
        "ex_rack_pull" to "Lower Back",
        "ex_back_extension" to "Lower Back",
        "ex_reverse_hyper" to "Lower Back",
        "ex_good_morning" to "Lower Back",
        "ex_superman" to "Lower Back",
        "ex_bird_dog" to "Lower Back"
    )

    fun normalizeName(raw: String): String {
        var s = raw.lowercase()
            .replace("pull-ups", "pullup")
            .replace("pull-up", "pullup")
            .replace("pull ups", "pullup")
            .replace("pull up", "pullup")
            .replace("pullups", "pullup")
            .replace("chin-ups", "chinup")
            .replace("chin-up", "chinup")
            .replace("chin ups", "chinup")
            .replace("chin up", "chinup")
            .replace("chinups", "chinup")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        s = s.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { token ->
                when (token) {
                    "db" -> "dumbbell"
                    "bb" -> "barbell"
                    "shrugs" -> "shrug"
                    "flies", "flys", "flyes" -> "fly"
                    "rows" -> "row"
                    "raises" -> "raise"
                    "extensions" -> "extension"
                    "hyperextensions" -> "hyperextension"
                    "deadlifts" -> "deadlift"
                    "mornings" -> "morning"
                    "pulls" -> "pull"
                    "pulldowns" -> "pulldown"
                    "pullovers" -> "pullover"
                    else -> token
                }
            }
        return s
    }

    fun canonicalKey(name: String): String {
        val norm = normalizeName(name)
        return canonicalAliases[norm] ?: norm
    }

    fun isAssociatedWithBack(exerciseId: String, muscleGroup: String): Boolean =
        muscleGroup.equals("Back", ignoreCase = true) || exerciseId in crossCategoryReusedIds

    fun targetRegionFor(exerciseId: String, name: String): String? {
        regionById[exerciseId]?.let { return it }
        return regionById[canonicalKey(name)]
    }

    fun matchesBackQuery(exerciseId: String, name: String, equipment: String, query: String): Boolean {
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
