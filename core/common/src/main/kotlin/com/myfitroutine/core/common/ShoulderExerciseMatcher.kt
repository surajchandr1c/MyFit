package com.myfitroutine.core.common

/**
 * Shared pure-Kotlin Shoulder exercise normalization, alias matching, cross-category reuse,
 * target-region lookup, and search helpers. Used by both :core:database and :feature:exercises.
 *
 * Distinct variations (e.g. standing vs seated press, barbell vs dumbbell press,
 * Arnold press vs standard DB press, front vs lateral raise, standing vs seated lateral raise,
 * DB/cable/machine/band lateral raise, reverse fly vs rear delt row, cable vs band face pull,
 * single-arm vs bilateral cable reverse fly, DB/barbell/cable/machine shrugs,
 * pike vs handstand push-ups, internal vs external rotation) remain SEPARATE canonical keys.
 */
object ShoulderExerciseMatcher {

    /**
     * Canonical records stored primarily under Back that are REUSED in the Shoulders tab
     * without duplicating database rows. (ex_rear_delt_fly already has primary Shoulders.)
     */
    val crossCategoryReusedIds: Set<String> = setOf(
        "ex_reverse_pec_deck", // Reverse Pec Deck Fly (primary: Back)
        "ex_face_pull",        // Cable Face Pull (primary: Back)
        "ex_db_shrugs",        // Dumbbell Shrugs (primary: Back)
        "ex_barbell_shrugs",   // Barbell Shrugs (primary: Back)
        "ex_cable_shrugs",     // Cable Shrugs (primary: Back)
        "ex_incline_y_raise"   // Incline Y-Raise (primary: Back)
    )

    private val canonicalAliases: Map<String, String> = mapOf(
        // A. Front Deltoids — Anterior Deltoids
        // #1 Standing Barbell Overhead Press (covered by existing ex_ohp)
        "overhead barbell press" to "ex_ohp",
        "standing barbell overhead press" to "ex_ohp",
        "barbell overhead press" to "ex_ohp",
        "standing ohp" to "ex_ohp",
        "ohp" to "ex_ohp",
        "military press" to "ex_ohp",

        // #2 Seated Barbell Shoulder Press
        "seated barbell shoulder press" to "ex_seated_bb_press",
        "seated barbell overhead press" to "ex_seated_bb_press",
        "seated ohp" to "ex_seated_bb_press",

        // #3 Standing Dumbbell Shoulder Press
        "standing dumbbell shoulder press" to "ex_standing_db_press",
        "standing dumbbell overhead press" to "ex_standing_db_press",

        // #4 Seated Dumbbell Shoulder Press
        "seated dumbbell shoulder press" to "ex_seated_db_press",
        "seated dumbbell overhead press" to "ex_seated_db_press",

        // #5 Arnold Press (covered by existing ex_arnold_press)
        "dumbbell arnold press" to "ex_arnold_press",
        "arnold dumbbell press" to "ex_arnold_press",
        "arnold press" to "ex_arnold_press",

        // #6 Machine Shoulder Press
        "machine shoulder press" to "ex_machine_shoulder_press",
        "shoulder press machine" to "ex_machine_shoulder_press",
        "seated machine shoulder press" to "ex_machine_shoulder_press",

        // #7 Dumbbell Front Raise (covered by existing ex_front_raise)
        "dumbbell front raise" to "ex_front_raise",
        "front dumbbell raise" to "ex_front_raise",

        // #8 Barbell Front Raise
        "barbell front raise" to "ex_barbell_front_raise",

        // #9 Cable Front Raise
        "cable front raise" to "ex_cable_front_raise",

        // #10 Plate Front Raise
        "plate front raise" to "ex_plate_front_raise",
        "weight plate front raise" to "ex_plate_front_raise",

        // #11 Single-Arm Landmine Press
        "single arm landmine press" to "ex_single_arm_landmine_press",
        "one arm landmine press" to "ex_single_arm_landmine_press",
        "landmine shoulder press" to "ex_single_arm_landmine_press",

        // #12 Pike Push-ups
        "pike pushup" to "ex_pike_pushups",

        // #13 Handstand Push-ups
        "handstand pushup" to "ex_handstand_pushups",
        "hspu" to "ex_handstand_pushups",

        // B. Side Deltoids — Lateral Deltoids
        // #14 Standing Dumbbell Lateral Raise (covered by existing ex_lateral_raise)
        "dumbbell lateral raise" to "ex_lateral_raise",
        "standing dumbbell lateral raise" to "ex_lateral_raise",
        "side dumbbell raise" to "ex_lateral_raise",
        "lateral raise" to "ex_lateral_raise",

        // #15 Seated Dumbbell Lateral Raise
        "seated dumbbell lateral raise" to "ex_seated_db_lateral_raise",
        "seated lateral raise" to "ex_seated_db_lateral_raise",

        // #16 Single-Arm Cable Lateral Raise
        "single arm cable lateral raise" to "ex_cable_lateral_raise",
        "cable side raise" to "ex_cable_lateral_raise",
        "one arm cable lateral raise" to "ex_cable_lateral_raise",

        // #17 Behind-the-Body Cable Lateral Raise
        "behind the body cable lateral raise" to "ex_behind_body_cable_lateral",
        "behind the back cable lateral raise" to "ex_behind_body_cable_lateral",

        // #18 Leaning Dumbbell Lateral Raise
        "leaning dumbbell lateral raise" to "ex_leaning_db_lateral_raise",
        "leaning away lateral raise" to "ex_leaning_db_lateral_raise",

        // #19 Machine Lateral Raise
        "machine lateral raise" to "ex_machine_lateral_raise",
        "lateral raise machine" to "ex_machine_lateral_raise",

        // #20 Side-Lying Dumbbell Lateral Raise
        "side lying dumbbell lateral raise" to "ex_side_lying_lateral_raise",
        "side lying lateral raise" to "ex_side_lying_lateral_raise",

        // #21 Resistance Band Lateral Raise
        "resistance band lateral raise" to "ex_band_lateral_raise",
        "band lateral raise" to "ex_band_lateral_raise",

        // #22 Barbell Upright Row
        "barbell upright row" to "ex_barbell_upright_row",

        // #23 Dumbbell Upright Row
        "dumbbell upright row" to "ex_db_upright_row",

        // #24 Cable Upright Row
        "cable upright row" to "ex_cable_upright_row",

        // C. Rear Deltoids — Posterior Deltoids
        // #25 Bent-Over Dumbbell Reverse Fly (covered by existing ex_rear_delt_fly)
        "rear delt dumbbell fly" to "ex_rear_delt_fly",
        "bent over rear delt fly" to "ex_rear_delt_fly",
        "bent over dumbbell reverse fly" to "ex_rear_delt_fly",
        "dumbbell reverse fly" to "ex_rear_delt_fly",

        // #26 Seated Dumbbell Reverse Fly
        "seated dumbbell reverse fly" to "ex_seated_db_reverse_fly",
        "seated rear delt fly" to "ex_seated_db_reverse_fly",

        // #27 Chest-Supported Reverse Fly
        "chest supported reverse fly" to "ex_chest_supported_reverse_fly",
        "chest supported rear delt fly" to "ex_chest_supported_reverse_fly",
        "incline reverse fly" to "ex_chest_supported_reverse_fly",

        // #28 Reverse Pec Deck Fly (REUSED from Back: ex_reverse_pec_deck)
        "reverse pec deck fly" to "ex_reverse_pec_deck",
        "reverse pec deck" to "ex_reverse_pec_deck",
        "reverse butterfly" to "ex_reverse_pec_deck",
        "rear delt machine fly" to "ex_reverse_pec_deck",

        // #29 Cable Reverse Fly
        "cable reverse fly" to "ex_cable_reverse_fly",
        "bilateral cable reverse fly" to "ex_cable_reverse_fly",

        // #30 Single-Arm Cable Reverse Fly
        "single arm cable reverse fly" to "ex_single_arm_cable_reverse_fly",
        "one arm cable reverse fly" to "ex_single_arm_cable_reverse_fly",

        // #31 Cable Face Pull (REUSED from Back: ex_face_pull)
        "face pull" to "ex_face_pull",
        "cable face pull" to "ex_face_pull",
        "rope face pull" to "ex_face_pull",

        // #32 Resistance Band Face Pull
        "resistance band face pull" to "ex_band_face_pull",
        "band face pull" to "ex_band_face_pull",

        // #33 Dumbbell Rear Delt Row
        "dumbbell rear delt row" to "ex_db_rear_delt_row",
        "rear delt dumbbell row" to "ex_db_rear_delt_row",

        // #34 Barbell Rear Delt Row
        "barbell rear delt row" to "ex_barbell_rear_delt_row",
        "rear delt barbell row" to "ex_barbell_rear_delt_row",

        // #35 Resistance Band Pull-Apart
        "resistance band pull apart" to "ex_band_pull_apart",
        "band pull apart" to "ex_band_pull_apart",

        // D. Trapezius
        // #36 Dumbbell Shrugs (REUSED from Back: ex_db_shrugs)
        "dumbbell shrug" to "ex_db_shrugs",

        // #37 Barbell Shrugs (REUSED from Back: ex_barbell_shrugs)
        "barbell shrug" to "ex_barbell_shrugs",

        // #38 Cable Shrugs (REUSED from Back: ex_cable_shrugs)
        "cable shrug" to "ex_cable_shrugs",

        // #39 Machine Shrugs
        "machine shrug" to "ex_machine_shrugs",
        "shrug machine" to "ex_machine_shrugs",

        // #40 Trap Bar Shrugs
        "trap bar shrug" to "ex_trap_bar_shrugs",
        "hex bar shrug" to "ex_trap_bar_shrugs",

        // #41 Farmer's Walk
        "farmer walk" to "ex_farmers_walk",
        "farmers walk" to "ex_farmers_walk",
        "farmer carry" to "ex_farmers_walk",
        "farmers carry" to "ex_farmers_walk",

        // #42 Incline Y-Raise (REUSED from Back: ex_incline_y_raise)
        "incline y raise" to "ex_incline_y_raise",
        "prone y raise" to "ex_incline_y_raise",
        "y raise" to "ex_incline_y_raise",

        // E. Rotator Cuff & Shoulder Stability
        // #43 Cable External Rotation
        "cable external rotation" to "ex_cable_ext_rotation",

        // #44 Cable Internal Rotation
        "cable internal rotation" to "ex_cable_int_rotation",

        // #45 Side-Lying Dumbbell External Rotation
        "side lying dumbbell external rotation" to "ex_side_lying_ext_rotation",
        "side lying external rotation" to "ex_side_lying_ext_rotation",

        // #46 Resistance Band External Rotation
        "resistance band external rotation" to "ex_band_ext_rotation",
        "band external rotation" to "ex_band_ext_rotation",

        // #47 Resistance Band Internal Rotation
        "resistance band internal rotation" to "ex_band_int_rotation",
        "band internal rotation" to "ex_band_int_rotation",

        // #48 Scapular Push-ups
        "scapular pushup" to "ex_scapular_pushups",
        "scapula pushup" to "ex_scapular_pushups",
        "pushup plus" to "ex_scapular_pushups",

        // #49 Shoulder Wall Slides
        "shoulder wall slide" to "ex_shoulder_wall_slides",
        "wall slide" to "ex_shoulder_wall_slides",

        // #50 Prone Y-T-W Raises
        "prone y t w raise" to "ex_prone_ytw",
        "y t w raise" to "ex_prone_ytw",
        "ytw raise" to "ex_prone_ytw"
    )

    private val aliasesById: Map<String, List<String>> = canonicalAliases.entries
        .groupBy({ it.value }, { it.key })

    private val regionById: Map<String, String> = mapOf(
        // Front Deltoids
        "ex_ohp" to "Front Deltoids",
        "ex_seated_bb_press" to "Front Deltoids",
        "ex_standing_db_press" to "Front Deltoids",
        "ex_seated_db_press" to "Front Deltoids",
        "ex_arnold_press" to "Front Deltoids",
        "ex_machine_shoulder_press" to "Front Deltoids",
        "ex_front_raise" to "Front Deltoids",
        "ex_barbell_front_raise" to "Front Deltoids",
        "ex_cable_front_raise" to "Front Deltoids",
        "ex_plate_front_raise" to "Front Deltoids",
        "ex_single_arm_landmine_press" to "Front Deltoids",
        "ex_pike_pushups" to "Front Deltoids",
        "ex_handstand_pushups" to "Front Deltoids",
        // Side Deltoids
        "ex_lateral_raise" to "Side Deltoids",
        "ex_seated_db_lateral_raise" to "Side Deltoids",
        "ex_cable_lateral_raise" to "Side Deltoids",
        "ex_behind_body_cable_lateral" to "Side Deltoids",
        "ex_leaning_db_lateral_raise" to "Side Deltoids",
        "ex_machine_lateral_raise" to "Side Deltoids",
        "ex_side_lying_lateral_raise" to "Side Deltoids",
        "ex_band_lateral_raise" to "Side Deltoids",
        "ex_barbell_upright_row" to "Side Deltoids",
        "ex_db_upright_row" to "Side Deltoids",
        "ex_cable_upright_row" to "Side Deltoids",
        // Rear Deltoids
        "ex_rear_delt_fly" to "Rear Deltoids",
        "ex_seated_db_reverse_fly" to "Rear Deltoids",
        "ex_chest_supported_reverse_fly" to "Rear Deltoids",
        "ex_reverse_pec_deck" to "Rear Deltoids",
        "ex_cable_reverse_fly" to "Rear Deltoids",
        "ex_single_arm_cable_reverse_fly" to "Rear Deltoids",
        "ex_face_pull" to "Rear Deltoids",
        "ex_band_face_pull" to "Rear Deltoids",
        "ex_db_rear_delt_row" to "Rear Deltoids",
        "ex_barbell_rear_delt_row" to "Rear Deltoids",
        "ex_band_pull_apart" to "Rear Deltoids",
        // Trapezius
        "ex_db_shrugs" to "Trapezius",
        "ex_barbell_shrugs" to "Trapezius",
        "ex_cable_shrugs" to "Trapezius",
        "ex_machine_shrugs" to "Trapezius",
        "ex_trap_bar_shrugs" to "Trapezius",
        "ex_farmers_walk" to "Trapezius",
        "ex_incline_y_raise" to "Trapezius",
        // Rotator Cuff & Shoulder Stability
        "ex_cable_ext_rotation" to "Rotator Cuff & Stability",
        "ex_cable_int_rotation" to "Rotator Cuff & Stability",
        "ex_side_lying_ext_rotation" to "Rotator Cuff & Stability",
        "ex_band_ext_rotation" to "Rotator Cuff & Stability",
        "ex_band_int_rotation" to "Rotator Cuff & Stability",
        "ex_scapular_pushups" to "Rotator Cuff & Stability",
        "ex_shoulder_wall_slides" to "Rotator Cuff & Stability",
        "ex_prone_ytw" to "Rotator Cuff & Stability"
    )

    fun normalizeName(raw: String): String {
        var s = raw.lowercase()
            .replace("push-ups", "pushup")
            .replace("push-up", "pushup")
            .replace("push ups", "pushup")
            .replace("push up", "pushup")
            .replace("pushups", "pushup")
            .replace("pull-apart", "pull apart")
            .replace("farmer's", "farmers")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        s = s.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { token ->
                when (token) {
                    "db" -> "dumbbell"
                    "bb" -> "barbell"
                    "raises" -> "raise"
                    "shrugs" -> "shrug"
                    "flies", "flys", "flyes" -> "fly"
                    "rows" -> "row"
                    "pulls" -> "pull"
                    "slides" -> "slide"
                    "presses" -> "press"
                    "rotations" -> "rotation"
                    "walks" -> "walk"
                    "carries" -> "carry"
                    "scapula" -> "scapular"
                    else -> token
                }
            }
        return s
    }

    fun canonicalKey(name: String): String {
        val norm = normalizeName(name)
        return canonicalAliases[norm] ?: norm
    }

    fun isAssociatedWithShoulders(exerciseId: String, muscleGroup: String): Boolean =
        muscleGroup.equals("Shoulders", ignoreCase = true) || exerciseId in crossCategoryReusedIds

    fun targetRegionFor(exerciseId: String, name: String): String? {
        regionById[exerciseId]?.let { return it }
        return regionById[canonicalKey(name)]
    }

    fun matchesShoulderQuery(exerciseId: String, name: String, equipment: String, query: String): Boolean {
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
