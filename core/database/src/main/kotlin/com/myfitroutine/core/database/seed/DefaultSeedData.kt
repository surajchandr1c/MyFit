package com.myfitroutine.core.database.seed

import com.myfitroutine.core.database.entity.AlarmConfigEntity
import com.myfitroutine.core.database.entity.ExerciseEntity
import com.myfitroutine.core.database.entity.RoutineExerciseEntity
import com.myfitroutine.core.database.entity.WorkoutDayEntity

object DefaultSeedData {

    fun builtInExercises(now: Long = System.currentTimeMillis()): List<ExerciseEntity> = listOf(
        // CHEST
        ex("ex_incline_bench", "Incline Bench Press", "Chest", "Intermediate", "Barbell & Incline Bench",
            "Set bench to 30-45°. Retract shoulder blades, grip slightly wider than shoulder width, lower bar cleanly to upper chest, press smoothly up.",
            "Flaring elbows too wide, bouncing bar off chest, arching lower back excessively.", "3-4 × 8-10", "chest", now),
        ex("ex_flat_bench", "Barbell Flat Bench Press", "Chest", "Intermediate", "Barbell & Flat Bench",
            "Keep feet planted, shoulders pinned back, lower barbell to mid-chest with controlled tempo, press evenly upward.",
            "Lifting hips off the bench, uneven lockout, wrists bending backward.", "3 × 8-10", "chest", now),
        ex("ex_db_flat_bench", "Dumbbell Flat Bench Press", "Chest", "Beginner", "Dumbbells & Flat Bench",
            "Hold dumbbells at chest level with palms forward, press up in a slight arc without clanking, lower slowly for full stretch.",
            "Dropping elbows below bench too fast, incomplete range of motion.", "2-3 × 10", "chest", now),
        ex("ex_wide_pushups", "Wide-Grip Push-ups", "Chest", "Beginner", "Bodyweight",
            "Place hands wider than shoulder width, brace core, lower chest nearly to floor, push back up explosively.",
            "Sagging hips, flaring neck forward, shallow reps.", "2-3 × 8-12", "chest", now),
        ex("ex_cable_fly", "Cable Chest Fly", "Chest", "Intermediate", "Cable Machine",
            "Keep slight bend in elbows, sweep handles together in front of lower chest, squeeze for 1 second, return slowly.",
            "Turning the movement into a press, using torso momentum.", "3 × 12-15", "chest", now),

        // BACK
        ex("ex_pullups", "Pull-Ups", "Back", "Intermediate", "Pull-Up Bar",
            "Hang with overhand grip slightly wider than shoulders, pull chest toward the bar driving elbows down, lower fully.",
            "Kipping momentum, half reps, shrugging shoulders at top.", "3 × 6-10", "back", now),
        ex("ex_lat_pulldown", "Lat Pulldown", "Back", "Beginner", "Cable Machine",
            "Grip wide, lean slightly back, pull bar down to upper chest squeezing lats, control return to full stretch.",
            "Pulling behind the neck, swinging torso backward.", "3 × 10-12", "back", now),
        ex("ex_barbell_row", "Barbell Bent-Over Row", "Back", "Intermediate", "Barbell",
            "Hinge at hips to ~45° with flat spine, row barbell toward lower ribs, pause, lower under control.",
            "Rounding lower back, standing too upright, jerking weight up.", "3 × 8-10", "back", now),
        ex("ex_seated_row", "Seated Cable Row", "Back", "Beginner", "Cable Machine",
            "Sit tall with soft knees, pull handle to waist pulling shoulders back, extend arms forward without rounding spine.",
            "Rocking excessively back and forth.", "3 × 10-12", "back", now),
        ex("ex_db_row", "Single-Arm Dumbbell Row", "Back", "Beginner", "Dumbbell & Bench",
            "Brace one hand and knee on bench, pull dumbbell toward hip pocket driving elbow back, lower smoothly.",
            "Twisting torso to lift heavier weight.", "3 × 10 each", "back", now),
        ex("ex_face_pull", "Face Pulls", "Back", "Beginner", "Cable Rope",
            "Set rope at upper chest/face height, pull handles toward ears while externally rotating wrists, squeeze rear delts.",
            "Using too much weight and leaning backward.", "3 × 15", "back", now),

        // SHOULDERS
        ex("ex_ohp", "Overhead Barbell Press", "Shoulders", "Intermediate", "Barbell",
            "Start bar at collarbone, brace glutes and core, press straight overhead pushing head slightly through at lockout.",
            "Excessive lower-back arch, pressing forward in an arc.", "3 × 8-10", "shoulders", now),
        ex("ex_arnold_press", "Dumbbell Arnold Press", "Shoulders", "Intermediate", "Dumbbells",
            "Start with dumbbells in front of face and palms facing you. Rotate palms outward while pressing overhead; reverse smoothly.",
            "Rushing rotation, arching back, locking elbows aggressively.", "2-3 × 10", "shoulders", now),
        ex("ex_lateral_raise", "Dumbbell Lateral Raises", "Shoulders", "Beginner", "Dumbbells",
            "Raise dumbbells out to sides to shoulder height with soft elbow bend, control the lowering phase.",
            "Shrugging traps, swinging hips, lifting above shoulder line.", "3 × 12-15", "shoulders", now),
        ex("ex_front_raise", "Dumbbell Front Raises", "Shoulders", "Beginner", "Dumbbells",
            "Stand tall, raise dumbbells straight forward to eye level keeping core tight, lower slowly without swinging.",
            "Leaning backward for momentum, lifting too heavy.", "2-3 × 12", "shoulders", now),
        ex("ex_rear_delt_fly", "Rear Delt Dumbbell Fly", "Shoulders", "Beginner", "Dumbbells",
            "Hinge forward at hips, lift dumbbells outward in a wide arc squeezing rear delts and upper back.",
            "Pulling elbows close to torso like a row.", "3 × 15", "shoulders", now),

        // BICEPS
        ex("ex_barbell_curl", "Barbell Bicep Curl", "Biceps", "Beginner", "Barbell",
            "Keep elbows pinned near sides, curl bar smoothly toward shoulders, squeeze at top, lower over 2-3 seconds.",
            "Swinging torso, letting elbows drift forward.", "3 × 10-12", "biceps", now),
        ex("ex_hammer_curl", "Dumbbell Hammer Curl", "Biceps", "Beginner", "Dumbbells",
            "Hold dumbbells with neutral (palms facing in) grip, curl up alternating or together keeping wrists straight.",
            "Using shoulder heave, dropping weights rapidly.", "3 × 12", "biceps", now),
        ex("ex_incline_curl", "Incline Dumbbell Curl", "Biceps", "Intermediate", "Dumbbells & Bench",
            "Sit back on 45° incline bench letting arms hang straight, curl upward keeping elbows stationary.",
            "Shifting shoulders forward at the top.", "3 × 10-12", "biceps", now),

        // TRICEPS
        ex("ex_close_pushups", "Close-Grip Push-ups", "Triceps", "Beginner", "Bodyweight",
            "Place hands shoulder-width or narrower under chest, tuck elbows close to ribs, lower slowly and drive up.",
            "Flaring elbows out, sagging lower back.", "2-3 × 8-12", "triceps", now),
        ex("ex_tricep_pushdown", "Cable Triceps Pushdown", "Triceps", "Beginner", "Cable Rope/Bar",
            "Keep upper arms locked to torso, extend elbows fully down, pause briefly, return cleanly to 90°.",
            "Letting shoulders roll forward or elbows drift.", "3 × 12-15", "triceps", now),
        ex("ex_overhead_ext", "Overhead Dumbbell Extension", "Triceps", "Intermediate", "Dumbbell",
            "Hold one dumbbell overhead with both hands, bend elbows to lower behind head, press back up squeezing triceps.",
            "Flaring elbows wide, arching ribs.", "3 × 10-12", "triceps", now),
        ex("ex_dips", "Parallel Bar Dips", "Triceps", "Intermediate", "Dip Bars",
            "Keep torso relatively upright for triceps focus, lower until elbows reach ~90°, press firmly back to lockout.",
            "Dropping shoulders too deep causing joint strain.", "3 × 8-12", "triceps", now),

        // LEGS
        ex("ex_barbell_squat", "Barbell Back Squat", "Legs", "Intermediate", "Barbell & Rack",
            "Feet shoulder-width apart, brace core, sit hips down and back keeping chest tall, drive through mid-foot to stand.",
            "Knees caving inward, heels lifting, rounding spine.", "3-4 × 8-10", "legs", now),
        ex("ex_leg_press", "Leg Press", "Legs", "Beginner", "Leg Press Machine",
            "Place feet shoulder-width on sled, lower until knees hit ~90° without pelvis lifting, press smoothly without locking knees.",
            "Locking knees violently, hips curling off seat.", "3 × 10-12", "legs", now),
        ex("ex_rdl", "Romanian Deadlift", "Legs", "Intermediate", "Barbell / Dumbbells",
            "With slight knee bend, hinge hips straight back keeping bar close to thighs until hamstring stretch, drive hips forward.",
            "Rounding upper/lower back, bending knees into a squat.", "3 × 8-10", "legs", now),
        ex("ex_lunges", "Walking Dumbbell Lunges", "Legs", "Beginner", "Dumbbells",
            "Step forward into lunge keeping front knee stacked over ankle, tap rear knee softly, push through front heel.",
            "Short choppy steps, leaning torso heavily forward.", "3 × 10 each", "legs", now),
        ex("ex_leg_curl", "Lying Leg Curl", "Legs", "Beginner", "Leg Curl Machine",
            "Align knees with machine pivot, curl pad smoothly toward glutes, squeeze hamstrings, lower slowly.",
            "Lifting hips off pad to heave weight.", "3 × 12", "legs", now),

        // GLUTES
        ex("ex_hip_thrust", "Barbell Hip Thrust", "Glutes", "Intermediate", "Barbell & Bench",
            "Rest upper back against bench, drive hips upward squeezing glutes hard at top with shins vertical, pause 1 second.",
            "Hyperextending lower back instead of tucking pelvis.", "3 × 10-12", "glutes", now),
        ex("ex_glute_bridge", "Single-Leg Glute Bridge", "Glutes", "Beginner", "Bodyweight",
            "Lie supine with one heel planted, lift hips into straight line from shoulder to knee, control down.",
            "Overarching spine, letting pelvis tilt sideways.", "3 × 12 each", "glutes", now),
        ex("ex_bulgarian", "Bulgarian Split Squat", "Glutes", "Advanced", "Dumbbells & Bench",
            "Rear foot elevated on bench, lean torso slightly forward for glute emphasis, drop smoothly and drive through front foot.",
            "Rear leg pushing too hard, unstable front knee.", "3 × 10 each", "glutes", now),

        // CALVES
        ex("ex_standing_calf", "Standing Calf Raises", "Calves", "Beginner", "Bodyweight / Machine",
            "Lower heels fully for deep stretch, rise high onto balls of feet, hold peak contraction 1 second.",
            "Bouncing rapidly through Achilles tendon.", "4 × 15", "calves", now),
        ex("ex_seated_calf", "Seated Calf Raises", "Calves", "Beginner", "Calf Machine / Dumbbells",
            "With knees bent 90°, press through toes lifting weight high, lower slowly to full stretch.",
            "Partial range of motion.", "3 × 15-20", "calves", now),

        // ABS & CORE
        ex("ex_plank", "Forearm Plank", "Abs and Core", "Beginner", "Bodyweight",
            "Elbows under shoulders, body straight from head to heels, squeeze glutes and draw ribs toward pelvis.",
            "Sagging hips or piking glutes upward.", "3 × 45-60s", "core", now),
        ex("ex_hanging_leg", "Hanging Knee/Leg Raises", "Abs and Core", "Intermediate", "Pull-Up Bar",
            "Control body sway, curl pelvis upward lifting knees or legs toward chest, lower slowly.",
            "Swinging forward using momentum.", "3 × 12-15", "core", now),
        ex("ex_russian_twist", "Weighted Russian Twists", "Abs and Core", "Beginner", "Plate / Dumbbell",
            "Sit tall with slight lean back, rotate ribcage cleanly side-to-side touching weight gently near floor.",
            "Only moving arms while torso stays frozen.", "3 × 20 total", "core", now),

        // CARDIO
        ex("ex_jump_rope", "Jump Rope Conditioning", "Cardio", "Beginner", "Jump Rope",
            "Stay light on balls of feet, small quick jumps, elbows tucked rotating rope with wrists.",
            "Jumping too high, landing flat-footed.", "3 × 2 min", "cardio", now),
        ex("ex_shadow_boxing", "Shadow Boxing Rounds", "Cardio", "Beginner", "Bodyweight",
            "Maintain high guard, mix jabs, crosses, hooks, slips and footwork with steady breathing.",
            "Dropping chin, crossing feet when moving.", "3 × 3 min", "cardio", now),
        ex("ex_burpees", "Burpees", "Cardio", "Intermediate", "Bodyweight",
            "Squat down, kick feet to solid plank, perform push-up, jump feet back in and explode upward.",
            "Collapsing lower back in plank.", "3 × 10-12", "cardio", now)
    )

    private fun ex(
        id: String,
        name: String,
        muscle: String,
        difficulty: String,
        equipment: String,
        instructions: String,
        mistakes: String,
        rec: String,
        imageKey: String,
        now: Long
    ) = ExerciseEntity(
        id = id,
        ownerUserId = null,
        name = name,
        muscleGroup = muscle,
        difficulty = difficulty,
        equipment = equipment,
        instructions = instructions,
        commonMistakes = mistakes,
        recommendedSetsReps = rec,
        imageKey = imageKey,
        isCustom = false,
        updatedAt = now
    )

    fun defaultWorkoutDays(userId: String, now: Long = System.currentTimeMillis()): List<WorkoutDayEntity> = listOf(
        WorkoutDayEntity("${userId}_day_1", userId, 1, "Push A", "Chest, Shoulders & Triceps", "Chest,Shoulders,Triceps", false, now),
        WorkoutDayEntity("${userId}_day_2", userId, 2, "Pull A", "Back, Biceps & Rear Deltoids", "Back,Biceps,Shoulders", false, now),
        WorkoutDayEntity("${userId}_day_3", userId, 3, "Legs A", "Quads, Hamstrings, Glutes, Calves & Core", "Legs,Glutes,Calves,Abs and Core", false, now),
        WorkoutDayEntity("${userId}_day_4", userId, 4, "Push B", "Upper Chest, Delts & Push Strength", "Chest,Shoulders,Triceps", false, now),
        WorkoutDayEntity("${userId}_day_5", userId, 5, "Pull B", "Back Width, Biceps & Rear Deltoids", "Back,Biceps,Shoulders", false, now),
        WorkoutDayEntity("${userId}_day_6", userId, 6, "Legs B", "Legs, Glutes, Calves & Core Power", "Legs,Glutes,Calves,Abs and Core", false, now),
        WorkoutDayEntity("${userId}_day_7", userId, 7, "Rest Day", "Active Recovery & Mobility", "Cardio,Abs and Core", true, now)
    )

    fun defaultRoutineExercises(userId: String, now: Long = System.currentTimeMillis()): List<RoutineExerciseEntity> {
        val builtInById = builtInExercises(now).associateBy { it.id }

        fun item(day: Int, order: Int, exId: String, sets: Int, reps: String, weight: Double, rest: Int): RoutineExerciseEntity {
            val e = builtInById.getValue(exId)
            return RoutineExerciseEntity(
                id = "${userId}_re_${day}_${order}",
                userId = userId,
                workoutDayId = "${userId}_day_$day",
                exerciseId = e.id,
                exerciseName = e.name,
                muscleGroup = e.muscleGroup,
                sets = sets,
                reps = reps,
                weightKg = weight,
                restSeconds = rest,
                instructions = e.instructions,
                imageKey = e.imageKey,
                orderIndex = order,
                isCompletedToday = false,
                lastCompletedDate = null,
                updatedAt = now
            )
        }

        return listOf(
            // MONDAY – PUSH A
            item(1, 0, "ex_flat_bench", 3, "8-10", 40.0, 90),
            item(1, 1, "ex_ohp", 3, "8-10", 30.0, 90),
            item(1, 2, "ex_cable_fly", 3, "12", 15.0, 60),
            item(1, 3, "ex_lateral_raise", 3, "12-15", 7.5, 60),
            item(1, 4, "ex_tricep_pushdown", 3, "12", 20.0, 60),
            item(1, 5, "ex_dips", 2, "8-12", 0.0, 75),

            // TUESDAY – PULL A
            item(2, 0, "ex_pullups", 3, "6-10", 0.0, 90),
            item(2, 1, "ex_barbell_row", 3, "8-10", 45.0, 90),
            item(2, 2, "ex_seated_row", 3, "10-12", 35.0, 75),
            item(2, 3, "ex_face_pull", 3, "15", 15.0, 60),
            item(2, 4, "ex_barbell_curl", 3, "10-12", 20.0, 60),
            item(2, 5, "ex_hammer_curl", 2, "12", 10.0, 60),

            // WEDNESDAY – LEGS A
            item(3, 0, "ex_barbell_squat", 3, "8-10", 60.0, 90),
            item(3, 1, "ex_rdl", 3, "10", 50.0, 90),
            item(3, 2, "ex_hip_thrust", 3, "12", 40.0, 75),
            item(3, 3, "ex_standing_calf", 4, "15", 20.0, 60),
            item(3, 4, "ex_plank", 3, "45s", 0.0, 60),

            // THURSDAY – PUSH B (Exact user-specified workout!)
            item(4, 0, "ex_incline_bench", 2, "10", 35.0, 75),
            item(4, 1, "ex_db_flat_bench", 2, "10", 15.0, 75),
            item(4, 2, "ex_wide_pushups", 2, "8-12", 0.0, 60),
            item(4, 3, "ex_arnold_press", 2, "10", 10.0, 75),
            item(4, 4, "ex_front_raise", 2, "12", 6.0, 60),
            item(4, 5, "ex_close_pushups", 2, "8", 0.0, 60),

            // FRIDAY – PULL B
            item(5, 0, "ex_lat_pulldown", 3, "10-12", 40.0, 75),
            item(5, 1, "ex_db_row", 3, "10", 17.5, 75),
            item(5, 2, "ex_seated_row", 3, "12", 35.0, 75),
            item(5, 3, "ex_rear_delt_fly", 3, "15", 6.0, 60),
            item(5, 4, "ex_incline_curl", 3, "10-12", 10.0, 60),
            item(5, 5, "ex_hammer_curl", 2, "12", 10.0, 60),

            // SATURDAY – LEGS B
            item(6, 0, "ex_leg_press", 3, "10-12", 80.0, 90),
            item(6, 1, "ex_bulgarian", 3, "10", 10.0, 75),
            item(6, 2, "ex_leg_curl", 3, "12", 30.0, 60),
            item(6, 3, "ex_glute_bridge", 3, "12", 0.0, 60),
            item(6, 4, "ex_seated_calf", 3, "15-20", 25.0, 60),
            item(6, 5, "ex_hanging_leg", 3, "12-15", 0.0, 60)
        )
    }

    fun defaultAlarms(userId: String, now: Long = System.currentTimeMillis()): List<AlarmConfigEntity> = listOf(
        AlarmConfigEntity("${userId}_al_1", userId, 1, "Push A", 6, 0, true, false, "alarm_classic", null, true, 10, now),
        AlarmConfigEntity("${userId}_al_2", userId, 2, "Pull A", 6, 0, true, false, "alarm_classic", null, true, 10, now),
        AlarmConfigEntity("${userId}_al_3", userId, 3, "Legs A", 6, 0, true, false, "alarm_classic", null, true, 10, now),
        AlarmConfigEntity("${userId}_al_4", userId, 4, "Push B", 6, 0, true, false, "alarm_bell", null, true, 10, now),
        AlarmConfigEntity("${userId}_al_5", userId, 5, "Pull B", 6, 0, true, false, "alarm_classic", null, true, 10, now),
        AlarmConfigEntity("${userId}_al_6", userId, 6, "Legs B", 6, 30, true, false, "alarm_pulse", null, true, 10, now),
        AlarmConfigEntity("${userId}_al_7", userId, 7, "Rest Day", 8, 30, false, true, "alarm_pulse", null, false, 15, now)
    )
}
