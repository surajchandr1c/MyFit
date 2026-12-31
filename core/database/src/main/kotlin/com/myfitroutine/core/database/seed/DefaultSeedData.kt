package com.myfitroutine.core.database.seed

import com.myfitroutine.core.database.entity.AlarmConfigEntity
import com.myfitroutine.core.database.entity.ExerciseEntity
import com.myfitroutine.core.database.entity.RoutineExerciseEntity
import com.myfitroutine.core.database.entity.WorkoutDayEntity

object DefaultSeedData {

    fun builtInExercises(now: Long = System.currentTimeMillis()): List<ExerciseEntity> = listOf(
        // CHEST (5 existing preserved + 14 missing canonical exercises added = 19 unique Chest exercises)
        // Upper Chest (5 total: #1 existing + #2-#5 new)
        ex("ex_incline_bench", "Incline Bench Press", "Chest", "Intermediate", "Barbell & Incline Bench",
            "Set bench to 30-45°. Retract shoulder blades, grip slightly wider than shoulder width, lower bar cleanly to upper chest, press smoothly up.",
            "Flaring elbows too wide, bouncing bar off chest, arching lower back excessively.", "3-4 × 8-10", "chest", now),
        ex("ex_incline_db_press", "Incline Dumbbell Press", "Chest", "Intermediate", "Dumbbells & Incline Bench",
            "Target: Upper Chest | Aliases: Incline DB Press, Dumbbell Incline Press | Secondary: Anterior Deltoids, Triceps | Rest: 75-90s.\n" +
                "Start: Sit on a 30-45° incline bench with feet planted, shoulder blades retracted, dumbbells held above upper chest with palms forward.\n" +
                "Execution: Lower dumbbells smoothly to upper-chest level with elbows angled ~45° from torso, then press up in a slight converging arc without clanking weights.\n" +
                "Breathing: Inhale on the controlled descent; exhale as you press up.\n" +
                "Safety & Benefits: Avoid excessive bench incline (>45°) to limit shoulder takeover. Builds balanced clavicular upper-chest thickness and fixes left-right strength imbalances.",
            "Setting bench too steep, bouncing at bottom, flaring elbows straight out to 90°.", "3-4 × 8-12", "chest", now),
        ex("ex_incline_db_fly", "Incline Dumbbell Fly", "Chest", "Intermediate", "Dumbbells & Incline Bench",
            "Target: Upper Chest | Aliases: Dumbbell Incline Fly, Incline Chest Fly | Secondary: Anterior Deltoids | Rest: 60-75s.\n" +
                "Start: Lie on a 30° incline bench holding light-to-moderate dumbbells above chest with palms facing inward and soft elbow bend.\n" +
                "Execution: Open arms in a wide arc until you feel a gentle stretch across the upper chest, then squeeze pecs to bring dumbbells back above upper chest.\n" +
                "Breathing: Inhale while lowering wide; exhale while sweeping weights together.\n" +
                "Safety & Benefits: Never drop elbows excessively below shoulder level. Isolates upper-chest fibers with deep stretch tension.",
            "Bending elbows into a press, using overly heavy dumbbells, overstretching shoulders.", "3 × 12-15", "chest", now),
        ex("ex_cable_fly_low_high", "Low-to-High Cable Fly", "Chest", "Intermediate", "Dual Cable Machine",
            "Target: Upper Chest | Aliases: Cable Fly Low to High, Low Cable Fly | Secondary: Anterior Deltoids | Rest: 60s.\n" +
                "Start: Set both pulleys at the lowest setting, grab handles, step forward into a staggered stance with palms up and slight elbow bend.\n" +
                "Execution: Sweep hands upward and inward in a scooping arc until handles meet near collarbone/chin height, hold peak squeeze 1 second, return slowly.\n" +
                "Breathing: Exhale lifting and squeezing; inhale on controlled return.\n" +
                "Safety & Benefits: Keep torso stable and ribs down. Delivers continuous upward resistance across the upper pectorals.",
            "Shrugging traps, bending elbows aggressively, swinging body forward.", "3 × 12-15", "chest", now),
        ex("ex_decline_pushups", "Decline Push-ups", "Chest", "Intermediate", "Bodyweight & Bench/Box",
            "Target: Upper Chest | Aliases: Feet-Elevated Push-ups | Secondary: Anterior Deltoids, Triceps, Core | Rest: 60s.\n" +
                "Start: Place feet on a stable bench or box and hands slightly wider than shoulder width on the floor, forming a rigid straight line from heels to head.\n" +
                "Execution: Brace core and glutes, lower upper chest slowly toward the floor with elbows ~45°, then push powerfully back to full lockout.\n" +
                "Breathing: Inhale lowering down; exhale driving up.\n" +
                "Safety & Benefits: Keep wrists neutral and neck aligned. Great bodyweight progression to emphasize the upper chest.",
            "Sagging lower back, dipping head forward first, rushing shallow reps.", "3 × 10-20", "chest", now),

        // Middle & Overall Chest (9 total: #6, #7, #10 + Wide-Grip existing; #8, #9, #11, #12, #13 new)
        ex("ex_flat_bench", "Barbell Flat Bench Press", "Chest", "Intermediate", "Barbell & Flat Bench",
            "Keep feet planted, shoulders pinned back, lower barbell to mid-chest with controlled tempo, press evenly upward.",
            "Lifting hips off the bench, uneven lockout, wrists bending backward.", "3 × 8-10", "chest", now),
        ex("ex_db_flat_bench", "Dumbbell Flat Bench Press", "Chest", "Beginner", "Dumbbells & Flat Bench",
            "Hold dumbbells at chest level with palms forward, press up in a slight arc without clanking, lower slowly for full stretch.",
            "Dropping elbows below bench too fast, incomplete range of motion.", "2-3 × 10", "chest", now),
        ex("ex_flat_db_fly", "Flat Dumbbell Fly", "Chest", "Beginner", "Dumbbells & Flat Bench",
            "Target: Middle & Overall Chest | Aliases: Dumbbell Fly, Dumbbell Chest Fly | Secondary: Anterior Deltoids | Rest: 60-75s.\n" +
                "Start: Lie flat on bench with feet grounded, dumbbells pressed above mid-chest, palms facing each other and elbows softly bent.\n" +
                "Execution: Lower arms out wide along a smooth arc until chest feels a comfortable stretch at torso height, then sweep back together squeezing pecs.\n" +
                "Breathing: Inhale opening wide; exhale squeezing dumbbells to the top.\n" +
                "Safety & Benefits: Stop descent before front-shoulder discomfort. Enhances horizontal adduction and mid-chest hypertrophy.",
            "Locking elbows straight, using too much load, dropping below bench level.", "3 × 12-15", "chest", now),
        ex("ex_pec_deck_fly", "Pec Deck Machine Fly", "Chest", "Beginner", "Pec Deck / Butterfly Machine",
            "Target: Middle & Overall Chest | Aliases: Butterfly Machine, Machine Fly | Secondary: Anterior Deltoids | Rest: 60s.\n" +
                "Start: Adjust seat so handles or pads align with mid-chest. Sit tall with back pinned against pad and slight elbow bend.\n" +
                "Execution: Bring handles smoothly together directly in front of your sternum, pause for 1 second of peak contraction, then return slowly.\n" +
                "Breathing: Exhale bringing arms together; inhale opening back to stretch.\n" +
                "Safety & Benefits: Keep shoulders down and retracted. Beginner-friendly isolation machine with constant resistance throughout the rep.",
            "Slamming weight stack, letting shoulders roll forward, going past natural stretch.", "3 × 12-15", "chest", now),
        ex("ex_cable_fly", "Cable Chest Fly", "Chest", "Intermediate", "Cable Machine",
            "Keep slight bend in elbows, sweep handles together in front of lower chest, squeeze for 1 second, return slowly.",
            "Turning the movement into a press, using torso momentum.", "3 × 12-15", "chest", now),
        ex("ex_machine_chest_press", "Machine Chest Press", "Chest", "Beginner", "Chest Press Machine",
            "Target: Middle & Overall Chest | Aliases: Seated Chest Press, Chest Press Machine | Secondary: Anterior Deltoids, Triceps | Rest: 60-75s.\n" +
                "Start: Adjust seat height so handles align with mid-chest. Plant feet firmly, pin shoulder blades against the pad, grip handles neutrally or overhand.\n" +
                "Execution: Press handles smoothly forward until arms are nearly extended without locking elbows aggressively, return slowly keeping tension.\n" +
                "Breathing: Exhale pressing forward; inhale returning.\n" +
                "Safety & Benefits: Fixed path improves safety near fatigue. Excellent stable stimulus for overall chest mass and strength.",
            "Lifting upper back off pad, shrugging shoulders upward, locking out harshly.", "3 × 10-12", "chest", now),
        ex("ex_standard_pushups", "Standard Push-ups", "Chest", "Beginner", "Bodyweight",
            "Target: Middle & Overall Chest | Aliases: Push-up, Regular Push-ups | Secondary: Triceps, Anterior Deltoids, Core | Rest: 60s.\n" +
                "Start: High plank with hands slightly wider than shoulder width directly under shoulders, body straight from head to heels.\n" +
                "Execution: Lower chest close to floor keeping elbows angled ~45° from body, pause briefly, press evenly back to top plank position.\n" +
                "Breathing: Inhale descending; exhale pushing up.\n" +
                "Safety & Benefits: Drop to knees to scale cleanly if form breaks. Foundational bodyweight press building chest, core, and scapular stability.",
            "Flaring elbows to 90°, sagging hips, incomplete depth.", "3 × 12-20", "chest", now),
        ex("ex_wide_pushups", "Wide-Grip Push-ups", "Chest", "Beginner", "Bodyweight",
            "Place hands wider than shoulder width, brace core, lower chest nearly to floor, push back up explosively.",
            "Sagging hips, flaring neck forward, shallow reps.", "2-3 × 8-12", "chest", now),
        ex("ex_db_squeeze_press", "Dumbbell Squeeze Press", "Chest", "Intermediate", "Dumbbells & Flat Bench",
            "Target: Middle & Overall Chest | Aliases: Hex Press, Crush Press | Secondary: Triceps, Anterior Deltoids | Rest: 60-75s.\n" +
                "Start: Lie on a flat bench holding hex/round dumbbells pressed firmly together (palms facing inward) directly above mid-chest.\n" +
                "Execution: Maintain continuous inward squeezing pressure as you lower dumbbells straight down to chest, then press back up while crushing them together.\n" +
                "Breathing: Inhale lowering; exhale pressing and squeezing inward.\n" +
                "Safety & Benefits: Use moderate weights to sustain constant adduction. Maximizes inner-chest contraction and time under tension.",
            "Relaxing inward squeeze, drifting dumbbells toward neck, rushing lockout.", "3 × 10-15", "chest", now),

        // Lower Chest (5 total: #14-#18 new)
        ex("ex_decline_barbell_bench", "Decline Barbell Bench Press", "Chest", "Intermediate", "Barbell & Decline Bench",
            "Target: Lower Chest | Aliases: Decline Bench Press, Barbell Decline Press | Secondary: Triceps, Anterior Deltoids | Rest: 75-90s.\n" +
                "Start: Secure ankles firmly under pads on a -15° to -30° decline bench. Retract shoulders and unrack bar slightly wider than shoulder width.\n" +
                "Execution: Lower barbell cleanly to the lower sternum/bottom edge of chest, pause briefly, and press straight up over shoulders.\n" +
                "Breathing: Inhale descending; exhale driving up.\n" +
                "Safety & Benefits: Always use a spotter or safety pins. Reduces shoulder stress while emphasizing the sternocostal lower chest fibers.",
            "Bouncing bar off lower ribs, flaring elbows, losing ankle brace.", "3-4 × 8-12", "chest", now),
        ex("ex_decline_db_press", "Decline Dumbbell Press", "Chest", "Intermediate", "Dumbbells & Decline Bench",
            "Target: Lower Chest | Aliases: Decline DB Press, Dumbbell Decline Bench Press | Secondary: Triceps, Anterior Deltoids | Rest: 75s.\n" +
                "Start: Anchor legs securely on a -15° to -30° decline bench, holding dumbbells above lower chest with palms facing forward.\n" +
                "Execution: Lower dumbbells smoothly past lower chest edges with controlled elbows (~45°), press upward along a subtle converging arc.\n" +
                "Breathing: Inhale lowering; exhale pressing up.\n" +
                "Safety & Benefits: Keep spotter nearby when getting into position. Offers deeper lower-chest stretch and natural wrist path.",
            "Too steep decline angle, dropping weights carelessly, partial reps.", "3 × 8-12", "chest", now),
        ex("ex_chest_dips", "Chest Dips", "Chest", "Intermediate", "Parallel Dip Bars",
            "Target: Lower Chest | Aliases: Parallel Bar Chest Dips, Forward-Lean Dips | Secondary: Triceps, Anterior Deltoids | Rest: 75s.\n" +
                "Start: Support bodyweight on parallel bars with slightly flared elbows, chin tucked, and torso leaned forward ~25-30°.\n" +
                "Execution: Lower body smoothly until upper arms reach parallel (or mild chest stretch), then drive down through palms keeping forward lean to target chest.\n" +
                "Breathing: Inhale descending; exhale pressing up.\n" +
                "Safety & Benefits: Stop short of pain if shoulders feel pinched; add band assistance if needed. Premier compound builder for lower-chest sweep.",
            "Staying completely upright (shifts work to triceps), dropping too deep, swinging legs.", "3 × 8-12", "chest", now),
        ex("ex_cable_fly_high_low", "High-to-Low Cable Fly", "Chest", "Intermediate", "Dual Cable Machine",
            "Target: Lower Chest | Aliases: Cable Fly High to Low, High Cable Fly | Secondary: Anterior Deltoids | Rest: 60s.\n" +
                "Start: Set both cable pulleys above head height, step forward into a staggered stance with torso leaned slightly forward and soft elbow bend.\n" +
                "Execution: Pull handles downward and inward in a wide arc until hands cross or meet in front of hips/lower abs, squeeze 1 second, return slowly.\n" +
                "Breathing: Exhale pulling down and together; inhale returning upward.\n" +
                "Safety & Benefits: Control the eccentric return to protect front shoulders. Directly lines up resistance with lower pectoral fibers.",
            "Turning into a pressdown, shrugging shoulders, leaning wildly forward.", "3 × 12-15", "chest", now),
        ex("ex_incline_pushups", "Incline Push-ups", "Chest", "Beginner", "Bodyweight & Bench/Box",
            "Target: Lower Chest | Aliases: Hands-Elevated Push-ups | Secondary: Triceps, Anterior Deltoids, Core | Rest: 60s.\n" +
                "Start: Place hands slightly wider than shoulder width on a sturdy bench, box, or wall, stepping feet back into a straight plank.\n" +
                "Execution: Lower lower-chest cleanly to the bench edge with elbows tucked ~45°, then push steadily back to full extension.\n" +
                "Breathing: Inhale lowering; exhale pressing up.\n" +
                "Safety & Benefits: Ensure surface cannot slide. Joint-friendly lower-chest builder ideal for beginners, warm-ups, or high-rep finishers.",
            "Sagging lower back, shrugging neck, hands too far forward.", "3 × 12-20", "chest", now),

        // BACK (6 existing preserved + 29 newly added = 35 Back rows + 2 reused cross-category [ex_rdl, ex_rear_delt_fly] = 37 unique Back tab exercises)
        // A. Lats — Back Width (9 total: #1 & #4 existing; #2, #3, #5, #6, #7, #8, #9 new)
        ex("ex_pullups", "Pull-Ups", "Back", "Intermediate", "Pull-Up Bar",
            "Hang with overhand grip slightly wider than shoulders, pull chest toward the bar driving elbows down, lower fully.",
            "Kipping momentum, half reps, shrugging shoulders at top.", "3 × 6-10", "back", now),
        ex("ex_lat_pulldown", "Lat Pulldown", "Back", "Beginner", "Cable Machine",
            "Grip wide, lean slightly back, pull bar down to upper chest squeezing lats, control return to full stretch.",
            "Pulling behind the neck, swinging torso backward.", "3 × 10-12", "back", now),
        ex("ex_close_grip_lat_pulldown", "Close-Grip Lat Pulldown", "Back", "Beginner", "Cable Machine & V-Bar",
            "Target: Lats | Aliases: V-Bar Lat Pulldown, Narrow-Grip Lat Pulldown | Secondary: Biceps, Rhomboids, Brachialis | Rest: 75s.\n" +
                "Start: Attach a close neutral V-bar handle, lock thighs under pad, grip with palms facing each other and sit tall.\n" +
                "Execution: Drive elbows straight down along your ribs pulling the handle to your upper chest, squeeze lower lats for 1 second, extend slowly to full stretch.\n" +
                "Breathing: Exhale pulling down; inhale returning overhead.\n" +
                "Safety & Benefits: Avoid excessive backward lean. Builds lower-lat sweep and strong mid-back pull power.",
            "Turning it into a seated row, shrugging shoulders, bouncing weight stack.", "3 × 10-12", "back", now),
        ex("ex_reverse_grip_lat_pulldown", "Reverse-Grip Lat Pulldown", "Back", "Beginner", "Cable Machine & Straight Bar",
            "Target: Lats | Aliases: Underhand Lat Pulldown, Supinated Pulldown | Secondary: Biceps, Lower Lats | Rest: 75s.\n" +
                "Start: Grip bar shoulder-width with palms facing toward you, sit upright with chest proud and thighs secured.\n" +
                "Execution: Pull bar smoothly down to upper chest while keeping elbows tucked forward/down close to torso, pause briefly, return smoothly.\n" +
                "Breathing: Exhale pulling down; inhale extending arms.\n" +
                "Safety & Benefits: Use a wrist-friendly shoulder-width grip. Allows strong biceps assist for deep lower-lat overload.",
            "Gripping too wide, pulling below chest, swinging torso.", "3 × 10-12", "back", now),
        ex("ex_chinups", "Chin-ups", "Back", "Intermediate", "Pull-Up Bar",
            "Target: Lats | Aliases: Underhand Pull-ups, Supinated Pull-ups | Secondary: Biceps, Brachialis, Core | Rest: 90s.\n" +
                "Start: Hang from bar with shoulder-width underhand (palms facing you) grip, shoulders depressed, core braced.\n" +
                "Execution: Drive elbows down and pull chin clearly over the bar squeezing lats and biceps, lower with full control to dead hang.\n" +
                "Breathing: Exhale pulling up; inhale descending.\n" +
                "Safety & Benefits: Keep ribs down and avoid kipping. Builds impressive vertical pulling strength, lats, and arm mass.",
            "Half reps, kicking legs, shrugging at top.", "3 × 6-12", "back", now),
        ex("ex_assisted_pullups", "Assisted Pull-ups", "Back", "Beginner", "Assisted Pull-Up Machine / Band",
            "Target: Lats | Aliases: Machine-Assisted Pull-ups, Band-Assisted Pull-ups | Secondary: Biceps, Rear Delts, Rhomboids | Rest: 75s.\n" +
                "Start: Select appropriate counterweight or resistance band, step/kneel cleanly, grasp handles slightly wider than shoulders.\n" +
                "Execution: Initiate by pulling shoulder blades down, drive elbows toward hips until chin clears bar height, return slowly to stretch.\n" +
                "Breathing: Exhale pulling up; inhale lowering.\n" +
                "Safety & Benefits: Step on/off machine smoothly. Ideal scalable builder toward strict unassisted pull-ups.",
            "Using too much assistance, bouncing off bottom, cutting range short.", "3 × 8-12", "back", now),
        ex("ex_straight_arm_pulldown", "Straight-Arm Cable Pulldown", "Back", "Beginner", "Cable Machine & Straight Bar/Rope",
            "Target: Lats | Aliases: Stiff-Arm Pulldown, Cable Pullover | Secondary: Long Head Triceps, Teres Major, Core | Rest: 60s.\n" +
                "Start: Set pulley high, step back with slight hip hinge, arms straight with soft elbow bend holding bar/rope at shoulder height.\n" +
                "Execution: Keeping elbows fixed, sweep bar down in an arc to your thighs squeezing lats hard for 1 second, return slowly overhead.\n" +
                "Breathing: Exhale pulling down; inhale lifting back up.\n" +
                "Safety & Benefits: Keep lower back neutral and brace abs. Pure lat isolation removing biceps fatigue.",
            "Bending elbows into a pushdown, rocking torso, letting shoulders shrug.", "3 × 12-15", "back", now),
        ex("ex_single_arm_lat_pulldown", "Single-Arm Lat Pulldown", "Back", "Intermediate", "Cable Machine & D-Handle",
            "Target: Lats | Aliases: One-Arm Lat Pulldown, Unilateral Pulldown | Secondary: Biceps, Obliques, Teres Major | Rest: 60s.\n" +
                "Start: Sit or kneel tall beside a high pulley, grip D-handle neutrally, brace core to prevent side bending.\n" +
                "Execution: Pull elbow cleanly down toward your hip pocket rotating palm slightly inward at the bottom, squeeze lat, return to full stretch.\n" +
                "Breathing: Exhale pulling down; inhale returning.\n" +
                "Safety & Benefits: Stop torso twisting. Fixes left-right lat asymmetries and enables optimal shoulder path.",
            "Leaning sideways to cheat, cutting top stretch short, rushing reps.", "3 × 10-12 per arm", "back", now),
        ex("ex_db_pullover", "Dumbbell Pullover", "Back", "Intermediate", "Dumbbell & Flat Bench",
            "Target: Lats | Aliases: Straight-Arm Dumbbell Pullover | Secondary: Chest, Teres Major, Serratus, Long Head Triceps | Rest: 75s.\n" +
                "Start: Lie flat or perpendicular across a bench holding one dumbbell vertically with both hands cupped under the top plate above chest.\n" +
                "Execution: With slight fixed elbow bend, lower dumbbell slowly backward behind your head until lats stretch deeply, then pull smoothly back above chest.\n" +
                "Breathing: Inhale lowering behind head; exhale pulling over.\n" +
                "Safety & Benefits: Stop before shoulder discomfort and keep ribcage controlled. Classic lat-expansion and rib-cage mobility movement.",
            "Dropping hips excessively, flaring elbows, going too heavy overhead.", "3 × 10-15", "back", now),

        // B. Middle Back — Back Thickness (12 total: #10, #12, #14 existing; #11, #13, #15-#21 new)
        ex("ex_barbell_row", "Barbell Bent-Over Row", "Back", "Intermediate", "Barbell",
            "Hinge at hips to ~45° with flat spine, row barbell toward lower ribs, pause, lower under control.",
            "Rounding lower back, standing too upright, jerking weight up.", "3 × 8-10", "back", now),
        ex("ex_reverse_grip_bb_row", "Reverse-Grip Barbell Row", "Back", "Intermediate", "Barbell",
            "Target: Middle Back | Aliases: Underhand Barbell Row, Yates Row | Secondary: Lats, Biceps, Rhomboids | Rest: 90s.\n" +
                "Start: Hold barbell with shoulder-width underhand grip, hinge at hips (~45-60° torso angle) keeping spine completely flat.\n" +
                "Execution: Pull bar tightly along thighs toward lower abdomen driving elbows backward close to ribs, hold squeeze, lower smoothly.\n" +
                "Breathing: Exhale rowing up; inhale lowering.\n" +
                "Safety & Benefits: Avoid heavy jerky loads that strain distal biceps tendons. Strong lower-lat and mid-back thickness builder.",
            "Standing too upright, rounding spine, bouncing reps with legs.", "3 × 8-12", "back", now),
        ex("ex_seated_row", "Seated Cable Row", "Back", "Beginner", "Cable Machine",
            "Sit tall with soft knees, pull handle to waist pulling shoulders back, extend arms forward without rounding spine.",
            "Rocking excessively back and forth.", "3 × 10-12", "back", now),
        ex("ex_db_row", "Single-Arm Dumbbell Row", "Back", "Beginner", "Dumbbell & Bench",
            "Brace one hand and knee on bench, pull dumbbell toward hip pocket driving elbow back, lower smoothly.",
            "Twisting torso to lift heavier weight.", "3 × 10 each", "back", now),
        ex("ex_bent_over_db_row", "Bent-Over Dumbbell Row", "Back", "Intermediate", "Dumbbells",
            "Target: Middle Back | Aliases: Two-Arm Dumbbell Row | Secondary: Lats, Rear Delts, Biceps, Erectors | Rest: 75s.\n" +
                "Start: Hold dumbbells at sides, hinge hips back to ~45° with neutral spine and soft knees.\n" +
                "Execution: Row both dumbbells simultaneously toward your waist/lower ribs squeezing shoulder blades together, lower smoothly.\n" +
                "Breathing: Exhale pulling up; inhale lowering.\n" +
                "Safety & Benefits: Brace core throughout to protect lower back. Allows natural wrist angles and full balanced mid-back contraction.",
            "Rounding lumbar spine, jerking upright, shrugging traps.", "3 × 10-12", "back", now),
        ex("ex_wide_grip_seated_row", "Wide-Grip Seated Cable Row", "Back", "Intermediate", "Cable Machine & Wide Bar",
            "Target: Middle Back | Aliases: Wide Seated Cable Row | Secondary: Rear Delts, Rhomboids, Mid Traps | Rest: 75s.\n" +
                "Start: Attach a wide straight/lat bar to a low cable pulley, sit upright with knees soft and grip wider than shoulders.\n" +
                "Execution: Pull bar cleanly to mid/upper abdomen with elbows flared ~45-60°, squeezing upper and middle back hard, return slowly.\n" +
                "Breathing: Exhale pulling in; inhale returning.\n" +
                "Safety & Benefits: Avoid rocking backward. Shifts tension squarely onto rhomboids, mid-traps, and rear delts for upper-back thickness.",
            "Swinging torso, shrugging traps, pulling too low to hips.", "3 × 10-12", "back", now),
        ex("ex_t_bar_row", "T-Bar Row", "Back", "Intermediate", "T-Bar Row Machine / Landmine",
            "Target: Middle Back | Aliases: Landmine T-Bar Row | Secondary: Lats, Rhomboids, Traps, Biceps, Erectors | Rest: 90s.\n" +
                "Start: Straddle bar with flat back angled ~45°, brace core, grip V-handle or machine grips securely.\n" +
                "Execution: Drive elbows back pulling weight tightly to lower chest/sternum, pause for 1 second squeeze, lower under control.\n" +
                "Breathing: Exhale pulling up; inhale descending.\n" +
                "Safety & Benefits: Use smaller plates to preserve full range of motion. Heavy compound cornerstone for dense middle-back thickness.",
            "Cutting depth short, rounding lower back, heaving with hips.", "3-4 × 8-12", "back", now),
        ex("ex_chest_supported_db_row", "Chest-Supported Dumbbell Row", "Back", "Beginner", "Dumbbells & Incline Bench",
            "Target: Middle Back | Aliases: Incline Dumbbell Row, Seal Row | Secondary: Lats, Rear Delts, Rhomboids, Biceps | Rest: 75s.\n" +
                "Start: Set bench to ~30-45° incline, lie chest-down with feet grounded and dumbbells hanging straight below shoulders.\n" +
                "Execution: Pull dumbbells toward hips/lower ribs retracting shoulder blades hard at top, lower slowly to full scapular stretch.\n" +
                "Breathing: Exhale pulling up; inhale lowering.\n" +
                "Safety & Benefits: Eliminates lower-back fatigue and cheating momentum. Pure strict mid-back hypertrophy stimulus.",
            "Lifting chest off pad, shrugging shoulders toward ears, rushing bottom stretch.", "3 × 10-12", "back", now),
        ex("ex_seated_machine_row", "Seated Machine Row", "Back", "Beginner", "Row Machine",
            "Target: Middle Back | Aliases: Machine Row, Chest-Supported Machine Row | Secondary: Lats, Rhomboids, Biceps, Rear Delts | Rest: 60-75s.\n" +
                "Start: Adjust seat height so chest pad supports lower sternum and handles align with mid-torso. Plant feet firmly.\n" +
                "Execution: Pull handles smoothly backward squeezing shoulder blades together for 1 second, return slowly until arms extend.\n" +
                "Breathing: Exhale pulling back; inhale returning.\n" +
                "Safety & Benefits: Fixed track maximizes safety and control near failure. Excellent thickness builder for all experience levels.",
            "Pulling away from chest pad, twisting shoulders, partial reps.", "3 × 10-15", "back", now),
        ex("ex_pendlay_row", "Pendlay Row", "Back", "Advanced", "Barbell & Plates",
            "Target: Middle Back | Aliases: Strict Floor Barbell Row | Secondary: Lats, Traps, Erectors, Rear Delts, Biceps | Rest: 90s.\n" +
                "Start: Barbell rests dead on the floor. Hinge torso nearly parallel to ground (~90° hip angle) with rigid flat back.\n" +
                "Execution: Explode barbell strictly from the floor straight to lower chest/upper abdomen, then lower cleanly back to a dead stop each rep.\n" +
                "Breathing: Brace and exhale explosively pulling up; reset breath on floor.\n" +
                "Safety & Benefits: Requires solid hamstring mobility and bracing. Builds explosive pulling power and upper/mid-back density.",
            "Raising torso upright while pulling, bouncing bar off floor, rounding back.", "3 × 6-10", "back", now),
        ex("ex_meadows_row", "Meadows Row", "Back", "Intermediate", "Landmine Barbell & Strap/Handle",
            "Target: Middle Back | Aliases: Single-Arm Landmine Row | Secondary: Lats, Rear Delts, Rhomboids, Obliques | Rest: 75s.\n" +
                "Start: Stand perpendicular to a landmine barbell in a staggered stance, brace non-working elbow on front thigh, grip bar sleeve end overhand.\n" +
                "Execution: Pull elbow high and backward in an arc driving the weighted sleeve toward upper ribs/hip, hold 1 second, lower to deep stretch.\n" +
                "Breathing: Exhale pulling up; inhale lowering.\n" +
                "Safety & Benefits: Use 25 lb plates for maximal stretch. Unique angled pull that lights up outer lats and upper/mid-back.",
            "Twisting torso violently, cutting bottom stretch short, standing too tall.", "3 × 10-12 per arm", "back", now),
        ex("ex_inverted_row", "Inverted Row", "Back", "Beginner", "Barbell Rack / Smith / Rings",
            "Target: Middle Back | Aliases: Australian Pull-ups, Bodyweight Row | Secondary: Lats, Rear Delts, Biceps, Core | Rest: 60-75s.\n" +
                "Start: Hang underneath a waist-high bar with heels on floor, body rigid like a straight plank, gripping slightly wider than shoulders.\n" +
                "Execution: Pull chest smoothly up to touch the bar squeezing shoulder blades back, pause briefly, lower under control.\n" +
                "Breathing: Exhale pulling up; inhale descending.\n" +
                "Safety & Benefits: Adjust bar height to scale difficulty cleanly. Builds postural strength, scapular control, and pulling endurance.",
            "Sagging hips, craning neck forward, pulling with bent wrists.", "3 × 10-15", "back", now),

        // C. Upper Back and Trapezius (8 total: #22 existing + #24 reused from Shoulders [ex_rear_delt_fly]; #23, #25-#29 new)
        ex("ex_face_pull", "Face Pulls", "Back", "Beginner", "Cable Rope",
            "Set rope at upper chest/face height, pull handles toward ears while externally rotating wrists, squeeze rear delts.",
            "Using too much weight and leaning backward.", "3 × 15", "back", now),
        ex("ex_reverse_pec_deck", "Reverse Pec Deck Fly", "Back", "Beginner", "Pec Deck / Rear Delt Machine",
            "Target: Upper Back & Traps | Aliases: Reverse Butterfly, Rear Delt Machine Fly | Secondary: Rear Deltoids, Rhomboids | Rest: 60s.\n" +
                "Start: Face the chest pad with seat adjusted so handles align with shoulder height, arms extended with slight elbow bend.\n" +
                "Execution: Sweep arms outward and back in a wide horizontal arc squeezing rear delts and upper back for 1 second, return slowly.\n" +
                "Breathing: Exhale opening outward; inhale returning.\n" +
                "Safety & Benefits: Keep shoulders depressed away from ears. Constant tension isolates upper back, traps, and posterior delts.",
            "Shrugging traps, bending elbows heavily, slamming weight stack.", "3 × 12-15", "back", now),
        ex("ex_db_shrugs", "Dumbbell Shrugs", "Back", "Beginner", "Dumbbells",
            "Target: Upper Back & Traps | Aliases: DB Shrugs | Secondary: Levator Scapulae, Forearms (Grip) | Rest: 60s.\n" +
                "Start: Stand tall holding dumbbells at your sides with neutral grip, shoulders relaxed down and neck neutral.\n" +
                "Execution: Elevate shoulders straight upward toward ears (do not roll them), hold peak squeeze for 1-2 seconds, lower slowly to full stretch.\n" +
                "Breathing: Exhale lifting; inhale lowering.\n" +
                "Safety & Benefits: Keep head aligned straight forward. Builds thick upper trapezius and improves shoulder/neck stability.",
            "Rolling shoulders in circles, bending elbows, jutting chin forward.", "3 × 12-15", "back", now),
        ex("ex_barbell_shrugs", "Barbell Shrugs", "Back", "Intermediate", "Barbell",
            "Target: Upper Back & Traps | Aliases: BB Shrugs | Secondary: Forearms (Grip), Rhomboids | Rest: 60-75s.\n" +
                "Start: Stand upright holding a loaded barbell in front of thighs with shoulder-width overhand grip and straight arms.\n" +
                "Execution: Shrug shoulders vertically straight up as high as possible, pause 1 second at top, lower smoothly to bottom stretch.\n" +
                "Breathing: Exhale shrugging up; inhale lowering.\n" +
                "Safety & Benefits: Use lifting straps for heavy sets if grip limits traps. Permits maximal overload for upper-trap size and strength.",
            "Rolling shoulders, bouncing knees/hips, poking head forward.", "3 × 10-15", "back", now),
        ex("ex_cable_shrugs", "Cable Shrugs", "Back", "Beginner", "Cable Machine & Straight Bar",
            "Target: Upper Back & Traps | Aliases: Low-Pulley Shrugs | Secondary: Forearms (Grip) | Rest: 60s.\n" +
                "Start: Stand slightly back from a low cable pulley holding straight bar/handles at thigh height with arms extended.\n" +
                "Execution: Shrug shoulders upward and slightly back against the angled cable pull, pause for 1-2 seconds, lower slowly under tension.\n" +
                "Breathing: Exhale elevating; inhale lowering.\n" +
                "Safety & Benefits: Smooth cable line matches upper-trap fiber angle nicely for crisp peak contraction.",
            "Leaning excessively backward, bending elbows, rushing tempo.", "3 × 12-15", "back", now),
        ex("ex_incline_y_raise", "Incline Y-Raise", "Back", "Beginner", "Light Dumbbells & Incline Bench",
            "Target: Upper Back & Traps | Aliases: Prone Y-Raise, Y-Raise | Secondary: Lower Traps, Rear Delts, Rotator Cuff | Rest: 60s.\n" +
                "Start: Lie chest-down on a 30-45° incline bench holding light dumbbells with thumbs angled upward.\n" +
                "Execution: Raise straight arms upward and outward ~30-45° forming a 'Y' shape, squeezing lower traps between shoulder blades, lower slowly.\n" +
                "Breathing: Exhale raising up; inhale lowering.\n" +
                "Safety & Benefits: Go very light for clean mechanics. Crucial postural drill strengthening lower traps and stabilizing shoulders.",
            "Using heavy weights, shrugging into neck, arching lower back off bench.", "2-3 × 12-15", "back", now),
        ex("ex_scapular_pullups", "Scapular Pull-ups", "Back", "Beginner", "Pull-Up Bar",
            "Target: Upper Back & Traps | Aliases: Active Hang Shrugs, Scapula Pull-ups | Secondary: Lower Traps, Serratus, Forearms | Rest: 45-60s.\n" +
                "Start: Hang from pull-up bar with completely straight arms and relaxed elevated shoulders (passive dead hang).\n" +
                "Execution: Without bending elbows, depress and retract shoulder blades pulling body upward 1-2 inches, pause 1 second, return smoothly to hang.\n" +
                "Breathing: Breathe steadily; exhale slightly pulling blades down.\n" +
                "Safety & Benefits: Essential warm-up and shoulder-health drill improving pull-up initiation and scapular stability.",
            "Bending elbows, swinging body, rushing reps.", "3 × 10-15", "back", now),

        // D. Lower Back and Posterior Chain (8 total: #31 reused from Legs [ex_rdl]; #30, #32-#37 new)
        ex("ex_conventional_deadlift", "Conventional Deadlift", "Back", "Advanced", "Barbell & Plates",
            "Target: Lower Back | Aliases: Barbell Deadlift, Deadlift | Secondary: Glutes, Hamstrings, Lats, Traps, Forearms, Core | Rest: 120-180s.\n" +
                "Start: Feet hip-width under bar (over mid-foot), hinge to grip just outside shins, brace core 360°, flatten back, engage lats.\n" +
                "Execution: Push the floor away with legs keeping bar glued to shins/thighs until hips and knees lock out tall together; lower by hinging back cleanly.\n" +
                "Breathing: Deep diaphragmatic brace before pulling; exhale cleanly near lockout or reset between reps.\n" +
                "Safety & Benefits: Never round lumbar spine under load. Premier full-body strength builder reinforcing spinal erectors and posterior chain.",
            "Jerking bar off floor, rounding lower back, drifting bar away from shins, hyperextending top.", "3 × 4-8", "back", now),
        ex("ex_rack_pull", "Rack Pull", "Back", "Intermediate", "Barbell & Power Rack Pins",
            "Target: Lower Back | Aliases: Block Pull | Secondary: Upper Traps, Glutes, Hamstrings, Forearms | Rest: 90-120s.\n" +
                "Start: Set safety pins just below or at knee height. Approach bar close, hinge with flat back, pack lats and brace hard.\n" +
                "Execution: Drive hips forward standing tall cleanly to lockout squeezing traps and glutes, lower back to pins with full control.\n" +
                "Breathing: Brace before pull; exhale at lockout or reset.\n" +
                "Safety & Benefits: Avoid violently bouncing off pins. Heavy partial overload strengthening lockout, traps, grip, and spinal erectors.",
            "Setting pins too high (tiny ROM), rounding spine, hyperextending lower back.", "3 × 6-10", "back", now),
        ex("ex_back_extension", "Back Extension", "Back", "Beginner", "45° Hyperextension Bench",
            "Target: Lower Back | Aliases: Hyperextension, 45-Degree Back Extension | Secondary: Glutes, Hamstrings | Rest: 60s.\n" +
                "Start: Lock hips comfortably on pad edge (free to bend at hips), cross arms over chest or hold light plate, spine neutral.\n" +
                "Execution: Hinge slowly down feeling hamstring/glute stretch, then lift torso smoothly to a straight line (do not overarch past neutral).\n" +
                "Breathing: Inhale lowering; exhale raising to straight line.\n" +
                "Safety & Benefits: Keep neck neutral with spine. Safely builds lower-back endurance, posture, and hip-hinge strength.",
            "Hyperextending past straight line, swinging rapidly, rounding upper back haphazardly.", "3 × 12-15", "back", now),
        ex("ex_reverse_hyper", "Reverse Hyperextension", "Back", "Intermediate", "Reverse Hyper Machine / Bench",
            "Target: Lower Back | Aliases: Reverse Hyper | Secondary: Glutes, Hamstrings | Rest: 60-75s.\n" +
                "Start: Lie prone on padded table with hips anchored at the edge, torso braced tightly gripping side handles, legs hanging down.\n" +
                "Execution: Squeeze glutes and hamstrings to raise legs backward smoothly until body aligns horizontally, lower with control.\n" +
                "Breathing: Exhale lifting legs; inhale lowering.\n" +
                "Safety & Benefits: Avoid wild momentum swings. Decompresses lumbar spine while strengthening erectors, glutes, and hamstrings.",
            "Using excessive swing, over-arching lumbar spine at top.", "3 × 12-15", "back", now),
        ex("ex_good_morning", "Barbell Good Morning", "Back", "Intermediate", "Barbell & Rack",
            "Target: Lower Back | Aliases: Good Morning | Secondary: Hamstrings, Glutes, Core | Rest: 75-90s.\n" +
                "Start: Rest barbell securely across upper traps/rear delts like a back squat, feet shoulder-width, slight fixed knee bend.\n" +
                "Execution: Brace core tightly and hinge hips straight backward keeping spine completely flat until torso nears 45° (or hamstring limit), drive hips forward to stand.\n" +
                "Breathing: Inhale hinging back; exhale returning upright.\n" +
                "Safety & Benefits: Start light with impeccable bracing. Powerful posterior-chain strength builder for erectors, glutes, and hamstrings.",
            "Rounding lower back, bending knees into squat, going too heavy too soon.", "3 × 10-12", "back", now),
        ex("ex_superman", "Superman Exercise", "Back", "Beginner", "Bodyweight / Floor Mat",
            "Target: Lower Back | Aliases: Superman Hold | Secondary: Glutes, Upper Back, Posterior Delts | Rest: 45-60s.\n" +
                "Start: Lie face-down on mat with arms extended overhead and legs straight, eyes looking gently down at the floor.\n" +
                "Execution: Simultaneously lift chest, arms, and legs a few inches off the mat by squeezing lower back and glutes; hold 1-2 seconds, lower slowly.\n" +
                "Breathing: Breathe calmly throughout; exhale lifting.\n" +
                "Safety & Benefits: Stop short of any pinching discomfort. Gentle zero-equipment drill building spinal extensor endurance.",
            "Craning neck upward, jerking limbs too high, holding breath.", "3 × 10-15", "back", now),
        ex("ex_bird_dog", "Bird Dog", "Back", "Beginner", "Bodyweight / Floor Mat",
            "Target: Lower Back | Aliases: Quadruped Opposite Arm and Leg Raise | Secondary: Deep Core, Glutes, Shoulders | Rest: 45-60s.\n" +
                "Start: Kneel on all fours with wrists under shoulders, knees under hips, spine neutral and abs gently braced.\n" +
                "Execution: Extend right arm straight forward and left leg straight back simultaneously until level with torso, hold 2 seconds without hip shift, return slowly and alternate.\n" +
                "Breathing: Exhale extending; inhale returning.\n" +
                "Safety & Benefits: Move deliberately keeping pelvis square to floor. Premier spinal-stability and anti-rotation rehabilitation exercise.",
            "Arching lower back, twisting hips open, kicking leg too high.", "3 × 10-12 per side", "back", now),

        // SHOULDERS (5 existing preserved + 39 newly added = 44 Shoulder rows + 6 reused from Back = 50 unique Shoulder tab exercises)
        // A. Front Deltoids — Anterior Deltoids (13 total: #1, #5, #7 existing; #2-#4, #6, #8-#13 new)
        ex("ex_ohp", "Overhead Barbell Press", "Shoulders", "Intermediate", "Barbell",
            "Start bar at collarbone, brace glutes and core, press straight overhead pushing head slightly through at lockout.",
            "Excessive lower-back arch, pressing forward in an arc.", "3 × 8-10", "shoulders", now),
        ex("ex_seated_bb_press", "Seated Barbell Shoulder Press", "Shoulders", "Intermediate", "Barbell & Upright Bench",
            "Target: Front Deltoids | Aliases: Seated OHP | Secondary: Lateral Delts, Triceps, Upper Chest | Rest: 90s.\n" +
                "Start: Sit upright against back pad (80-90°), grip bar slightly wider than shoulders resting at upper chest/collarbone.\n" +
                "Execution: Press barbell straight overhead in a smooth line to lockout without bouncing, lower slowly to chin/upper-chest level.\n" +
                "Breathing: Exhale pressing up; inhale descending.\n" +
                "Safety & Benefits: Use safety pins or a spotter. Eliminates leg drive for strict anterior deltoid strength.",
            "Arching lower back off pad, flaring elbows straight sideways, partial descent.", "3-4 × 8-12", "shoulders", now),
        ex("ex_standing_db_press", "Standing Dumbbell Shoulder Press", "Shoulders", "Intermediate", "Dumbbells",
            "Target: Front Deltoids | Aliases: Standing DB Overhead Press | Secondary: Lateral Delts, Triceps, Core | Rest: 75-90s.\n" +
                "Start: Stand hip-width apart bracing glutes and abs, dumbbells at shoulder height with elbows angled slightly forward (~30°).\n" +
                "Execution: Press dumbbells overhead in a subtle arc without clanking, lower smoothly back to ear/shoulder level.\n" +
                "Breathing: Exhale pressing up; inhale lowering.\n" +
                "Safety & Benefits: Keep ribs down. Develops bilateral overhead strength plus core anti-extension stability.",
            "Leaning backward into lower-back arch, using knee dip momentum.", "3 × 8-12", "shoulders", now),
        ex("ex_seated_db_press", "Seated Dumbbell Shoulder Press", "Shoulders", "Beginner", "Dumbbells & Upright Bench",
            "Target: Front Deltoids | Aliases: Seated DB Shoulder Press | Secondary: Lateral Delts, Triceps | Rest: 75-90s.\n" +
                "Start: Sit firmly on high-back bench, kick dumbbells cleanly to shoulders with palms facing forward and elbows slightly forward of torso.\n" +
                "Execution: Press overhead smoothly to near lockout, lower slowly until dumbbells reach ear height keeping constant tension.\n" +
                "Breathing: Exhale pressing up; inhale lowering.\n" +
                "Safety & Benefits: Never let wrists bend backward. Classic mass builder with natural scapular-plane joint comfort.",
            "Flaring elbows too far back, clanking weights together, bouncing off shoulders.", "3-4 × 8-12", "shoulders", now),
        ex("ex_arnold_press", "Dumbbell Arnold Press", "Shoulders", "Intermediate", "Dumbbells",
            "Start with dumbbells in front of face and palms facing you. Rotate palms outward while pressing overhead; reverse smoothly.",
            "Rushing rotation, arching back, locking elbows aggressively.", "2-3 × 10", "shoulders", now),
        ex("ex_machine_shoulder_press", "Machine Shoulder Press", "Shoulders", "Beginner", "Shoulder Press Machine",
            "Target: Front Deltoids | Aliases: Shoulder Press Machine | Secondary: Lateral Delts, Triceps | Rest: 60-75s.\n" +
                "Start: Set seat height so handles align near chin/ear level, plant feet firmly, keep upper back flat against pad.\n" +
                "Execution: Press handles smoothly overhead to just short of harsh lockout, lower under control keeping tension on front delts.\n" +
                "Breathing: Exhale pressing up; inhale lowering.\n" +
                "Safety & Benefits: Fixed track maximizes control near failure. Ideal beginner or finisher overhead press.",
            "Lifting hips/back off pad, slamming weight stack, half reps.", "3 × 10-12", "shoulders", now),
        ex("ex_front_raise", "Dumbbell Front Raises", "Shoulders", "Beginner", "Dumbbells",
            "Stand tall, raise dumbbells straight forward to eye level keeping core tight, lower slowly without swinging.",
            "Leaning backward for momentum, lifting too heavy.", "2-3 × 12", "shoulders", now),
        ex("ex_barbell_front_raise", "Barbell Front Raise", "Shoulders", "Intermediate", "Barbell / EZ-Bar",
            "Target: Front Deltoids | Secondary: Upper Chest, Serratus, Core | Rest: 60s.\n" +
                "Start: Stand tall holding barbell overhand shoulder-width against thighs, slight soft bend in elbows.\n" +
                "Execution: Raise bar smoothly forward to shoulder height with wrists neutral, pause briefly, lower over 2-3 seconds.\n" +
                "Breathing: Exhale raising up; inhale lowering.\n" +
                "Safety & Benefits: Stop at shoulder/eye level to avoid impingement. Isolates anterior deltoids cleanly with bilateral tension.",
            "Swinging hips forward, leaning back, lifting overhead.", "3 × 10-15", "shoulders", now),
        ex("ex_cable_front_raise", "Cable Front Raise", "Shoulders", "Beginner", "Cable Machine & Bar/Rope",
            "Target: Front Deltoids | Secondary: Upper Chest, Core | Rest: 60s.\n" +
                "Start: Face away from low cable pulley holding straight bar or rope behind/between thighs, slight forward lean, core braced.\n" +
                "Execution: Sweep arms smoothly forward and upward to shoulder height keeping elbows soft, return slowly under constant cable tension.\n" +
                "Breathing: Exhale lifting; inhale lowering.\n" +
                "Safety & Benefits: Continuous tension throughout bottom and top ranges makes this superior for clean front-delt control.",
            "Pulling with traps/neck, swinging body, bending elbows too much.", "3 × 12-15", "shoulders", now),
        ex("ex_plate_front_raise", "Plate Front Raise", "Shoulders", "Beginner", "Weight Plate",
            "Target: Front Deltoids | Secondary: Core, Upper Chest, Grip | Rest: 60s.\n" +
                "Start: Stand tall gripping a weight plate firmly at 3 and 9 o'clock in front of thighs with straight posture.\n" +
                "Execution: Lift plate steadily forward to eye height keeping arms extended with slight elbow bend, pause, lower with control.\n" +
                "Breathing: Exhale raising; inhale lowering.\n" +
                "Safety & Benefits: Neutral steering-wheel grip feels joint-friendly on shoulders and wrists.",
            "Using hip heave, letting shoulders shrug up, dropping plate rapidly.", "3 × 12-15", "shoulders", now),
        ex("ex_single_arm_landmine_press", "Single-Arm Landmine Press", "Shoulders", "Intermediate", "Landmine Barbell",
            "Target: Front Deltoids | Aliases: One-Arm Landmine Press | Secondary: Upper Chest, Triceps, Serratus, Core | Rest: 60-75s.\n" +
                "Start: Stand tall in staggered stance (or half-kneeling) holding weighted bar sleeve at shoulder with elbow slightly tucked.\n" +
                "Execution: Press barbell upward and forward in a natural arc to full arm reach without twisting torso, lower cleanly to shoulder.\n" +
                "Breathing: Exhale pressing; inhale returning.\n" +
                "Safety & Benefits: Friendly angled press for anyone with overhead shoulder sensitivity; trains core anti-rotation.",
            "Rotating torso violently, arching lower back, shrugging trap.", "3 × 10-12 per arm", "shoulders", now),
        ex("ex_pike_pushups", "Pike Push-ups", "Shoulders", "Intermediate", "Bodyweight",
            "Target: Front Deltoids | Secondary: Lateral Delts, Triceps, Upper Chest, Core | Rest: 75s.\n" +
                "Start: High inverted-V (downward-dog) pike position with hips elevated high, hands slightly wider than shoulders, head between arms.\n" +
                "Execution: Bend elbows back/down lowering crown of head forward toward floor (forming tripod with hands), push strongly back up to pike.\n" +
                "Breathing: Inhale descending; exhale pressing up.\n" +
                "Safety & Benefits: Great progression toward handstand push-ups. Elevate feet slightly only after mastering floor form.",
            "Dropping straight between hands instead of forward, flattening into regular push-up.", "3 × 8-15", "shoulders", now),
        ex("ex_handstand_pushups", "Handstand Push-ups", "Shoulders", "Advanced", "Wall & Mat / Bodyweight",
            "Target: Front Deltoids | Aliases: HSPU | Secondary: Lateral Delts, Triceps, Traps, Core | Rest: 90-120s.\n" +
                "Start: Kick safely into a braced wall handstand (chest- or back-to-wall) with hands shoulder-width, core tight and glutes squeezed.\n" +
                "Execution: Lower crown of head gently toward a mat keeping elbows angled forward slightly, then drive straight back to lockout.\n" +
                "Breathing: Brace and inhale lowering; exhale pressing up.\n" +
                "Safety & Benefits: Beginner alternative: perform Pike Push-ups or Seated DB Shoulder Press first. Master strict control before adding depth.",
            "Hyperextending lower back on wall, flaring elbows wide, crashing head to floor.", "3 × 4-10", "shoulders", now),

        // B. Side Deltoids — Lateral Deltoids (11 total: #14 existing; #15-#24 new)
        ex("ex_lateral_raise", "Dumbbell Lateral Raises", "Shoulders", "Beginner", "Dumbbells",
            "Raise dumbbells out to sides to shoulder height with soft elbow bend, control the lowering phase.",
            "Shrugging traps, swinging hips, lifting above shoulder line.", "3 × 12-15", "shoulders", now),
        ex("ex_seated_db_lateral_raise", "Seated Dumbbell Lateral Raise", "Shoulders", "Beginner", "Dumbbells & Bench",
            "Target: Side Deltoids | Aliases: Seated Lateral Raise | Secondary: Upper Traps (minimal), Supraspinatus | Rest: 60s.\n" +
                "Start: Sit upright on bench edge holding dumbbells at sides with palms facing inward and soft elbow bend.\n" +
                "Execution: Sweep arms out to sides slightly forward (~15-30° scapular plane) to shoulder height, pause briefly, lower slowly.\n" +
                "Breathing: Exhale lifting; inhale lowering.\n" +
                "Safety & Benefits: Seated position removes hip swing for ultra-strict lateral-deltoid isolation.",
            "Using leg momentum, shrugging shoulders up, bending elbows past 90°.", "3 × 12-15", "shoulders", now),
        ex("ex_cable_lateral_raise", "Single-Arm Cable Lateral Raise", "Shoulders", "Intermediate", "Cable Machine & D-Handle",
            "Target: Side Deltoids | Aliases: Cable Side Raise | Secondary: Core (anti-lateral flexion) | Rest: 60s.\n" +
                "Start: Set pulley near wrist height, stand sideways to machine, grip handle across front of thighs with working arm outside.\n" +
                "Execution: Lead with elbow raising arm out to side to shoulder level under continuous tension, lower slowly to hip without resting.\n" +
                "Breathing: Exhale raising; inhale lowering.\n" +
                "Safety & Benefits: Maximizes tension right at the bottom stretched position where dumbbells drop to zero load.",
            "Jerking body sideways, lifting way above shoulder, turning palm upward.", "3 × 12-20 per arm", "shoulders", now),
        ex("ex_behind_body_cable_lateral", "Behind-the-Body Cable Lateral Raise", "Shoulders", "Intermediate", "Cable Machine & D-Handle",
            "Target: Side Deltoids | Aliases: Behind-the-Back Cable Lateral Raise | Secondary: Core | Rest: 60s.\n" +
                "Start: Stand beside a low pulley with the cable passing smoothly behind your glutes/lower back, torso tall and brace set.\n" +
                "Execution: Raise working arm laterally slightly forward to shoulder height, pause 1 second, control descent across back.\n" +
                "Breathing: Exhale lifting; inhale lowering.\n" +
                "Safety & Benefits: Offers deep stretched-position resistance along the natural lateral deltoid fiber line.",
            "Pulling too heavy, shrugging trap, leaning dramatically away.", "3 × 12-15", "shoulders", now),
        ex("ex_leaning_db_lateral_raise", "Leaning Dumbbell Lateral Raise", "Shoulders", "Intermediate", "Dumbbell & Post/Rack",
            "Target: Side Deltoids | Aliases: Leaning-Away Lateral Raise | Secondary: Core, Grip | Rest: 60s.\n" +
                "Start: Grab a sturdy rack upright with non-working hand and lean body sideways ~15-20° holding dumbbell in outside hand.\n" +
                "Execution: Raise working arm smoothly outward to parallel with the floor keeping soft elbow bend, lower slowly keeping constant tension.\n" +
                "Breathing: Exhale lifting; inhale descending.\n" +
                "Safety & Benefits: Leaning shifts the resistance curve so side delts stay loaded right from the start of the rep.",
            "Swinging body inward/outward, rushing bottom, lifting too high.", "3 × 12-15 per arm", "shoulders", now),
        ex("ex_machine_lateral_raise", "Machine Lateral Raise", "Shoulders", "Beginner", "Lateral Raise Machine",
            "Target: Side Deltoids | Aliases: Lateral Raise Machine | Secondary: Upper Traps (minimal) | Rest: 60s.\n" +
                "Start: Adjust seat so shoulder joint aligns cleanly with machine pivot, tuck arms behind pads, sit tall.\n" +
                "Execution: Drive elbows outward and upward smoothly until arms hit shoulder height, hold 1 second squeeze, return slowly.\n" +
                "Breathing: Exhale raising; inhale lowering.\n" +
                "Safety & Benefits: Eliminates grip fatigue and stabilizes torso for focused side-delt volume.",
            "Shrugging traps aggressively, bouncing stack, leaning chest forward.", "3-4 × 12-20", "shoulders", now),
        ex("ex_side_lying_lateral_raise", "Side-Lying Dumbbell Lateral Raise", "Shoulders", "Intermediate", "Light Dumbbell & Flat/Incline Bench",
            "Target: Side Deltoids | Secondary: Supraspinatus, Rotator Cuff | Rest: 60s.\n" +
                "Start: Lie sideways on a flat or low-incline bench holding a light dumbbell in top hand resting against top hip.\n" +
                "Execution: Keeping elbow softly bent, lift dumbbell smoothly upward ~75-90° perpendicular to torso, lower slowly to hip.\n" +
                "Breathing: Exhale lifting; inhale descending.\n" +
                "Safety & Benefits: Peak load happens at the bottom range — go light to build crisp side-delt and cuff strength.",
            "Rolling chest open, using heavy weight, stopping too low.", "3 × 12-15", "shoulders", now),
        ex("ex_band_lateral_raise", "Resistance Band Lateral Raise", "Shoulders", "Beginner", "Resistance Band",
            "Target: Side Deltoids | Aliases: Band Lateral Raise | Secondary: Core | Rest: 45-60s.\n" +
                "Start: Stand centered on resistance band with feet hip-width, holding handles at sides with gentle tension.\n" +
                "Execution: Raise arms outward slightly forward to shoulder height resisting band tension smoothly, lower slowly under control.\n" +
                "Breathing: Exhale raising; inhale lowering.\n" +
                "Safety & Benefits: Portable shoulder pump ideal for home workouts or high-rep metabolic finishers.",
            "Snapping arms down quickly, shrugging traps, bending elbows excessively.", "3 × 15-20", "shoulders", now),
        ex("ex_barbell_upright_row", "Barbell Upright Row", "Shoulders", "Intermediate", "Barbell / EZ-Bar",
            "Target: Side Deltoids | Secondary: Upper Traps, Biceps, Brachialis | Rest: 60-75s.\n" +
                "Start: Stand tall gripping bar slightly wider than shoulder width (easier on shoulders than narrow grip) resting against thighs.\n" +
                "Execution: Lead with elbows pulling bar cleanly upward along torso to lower-chest/armpit height (stop at or below chest line if shoulders pinch), lower slowly.\n" +
                "Breathing: Exhale pulling up; inhale lowering.\n" +
                "Safety & Benefits: Pain-free range is key — never force elbows painfully high above shoulders or use an overly narrow grip.",
            "Gripping too narrow (impingement risk), pulling past chin forcefully, swinging hips.", "3 × 10-12", "shoulders", now),
        ex("ex_db_upright_row", "Dumbbell Upright Row", "Shoulders", "Beginner", "Dumbbells",
            "Target: Side Deltoids | Secondary: Upper Traps, Biceps | Rest: 60s.\n" +
                "Start: Stand upright holding dumbbells against front of thighs slightly wider than hip width, palms facing you.\n" +
                "Execution: Pull elbows outward and upward smoothly until hands reach lower/mid-chest height in a comfortable pain-free arc, lower slowly.\n" +
                "Breathing: Exhale pulling up; inhale lowering.\n" +
                "Safety & Benefits: Dumbbells allow wrists and elbows to move independently for safer, more joint-friendly upright rows.",
            "Internal pinching from pulling too high, leaning back, jerking dumbbells.", "3 × 10-12", "shoulders", now),
        ex("ex_cable_upright_row", "Cable Upright Row", "Shoulders", "Beginner", "Cable Machine & Rope/Straight Bar",
            "Target: Side Deltoids | Secondary: Upper Traps, Rear Delts | Rest: 60s.\n" +
                "Start: Stand slightly back from a low cable pulley holding rope (allows natural outward spread) or wide bar.\n" +
                "Execution: Draw elbows out and up cleanly to mid/upper chest height keeping range pain-free and shoulders packed, lower under steady tension.\n" +
                "Breathing: Exhale pulling up; inhale lowering.\n" +
                "Safety & Benefits: Rope attachment minimizes wrist/shoulder stress while keeping smooth constant lateral-delt tension.",
            "Pulling too high into impingement zone, jerking with lower back.", "3 × 12-15", "shoulders", now),

        // C. Rear Deltoids — Posterior Deltoids (11 total: #25 existing + #28 & #31 reused from Back; #26-#27, #29-#30, #32-#35 new)
        ex("ex_rear_delt_fly", "Rear Delt Dumbbell Fly", "Shoulders", "Beginner", "Dumbbells",
            "Hinge forward at hips, lift dumbbells outward in a wide arc squeezing rear delts and upper back.",
            "Pulling elbows close to torso like a row.", "3 × 15", "shoulders", now),
        ex("ex_seated_db_reverse_fly", "Seated Dumbbell Reverse Fly", "Shoulders", "Beginner", "Dumbbells & Bench",
            "Target: Rear Deltoids | Aliases: Seated Rear Delt Fly | Secondary: Rhomboids, Mid Traps | Rest: 60s.\n" +
                "Start: Sit near edge of bench, hinge torso forward over thighs holding light dumbbells underneath legs.\n" +
                "Execution: Sweep arms outward in a wide horizontal arc focusing on rear delts without shrugging, pause 1 second, lower slowly.\n" +
                "Breathing: Exhale raising outward; inhale lowering.\n" +
                "Safety & Benefits: Seated hinge removes lower-back sway for crisp posterior-deltoid isolation.",
            "Bouncing torso upward, pulling like a row, using too much weight.", "3 × 12-15", "shoulders", now),
        ex("ex_chest_supported_reverse_fly", "Chest-Supported Reverse Fly", "Shoulders", "Beginner", "Dumbbells & Incline Bench",
            "Target: Rear Deltoids | Aliases: Incline Reverse Fly | Secondary: Rhomboids, Mid Traps | Rest: 60s.\n" +
                "Start: Lie chest-down on a 30-45° incline bench letting light dumbbells hang directly beneath shoulders.\n" +
                "Execution: Raise arms straight out to sides with soft elbow bend, squeezing posterior delts at top, lower smoothly.\n" +
                "Breathing: Exhale opening outward; inhale lowering.\n" +
                "Safety & Benefits: Zero momentum or lower-back stress makes this one of the cleanest rear-delt builders.",
            "Lifting chest off pad, shrugging traps, bending elbows past 45°.", "3 × 12-15", "shoulders", now),
        ex("ex_cable_reverse_fly", "Cable Reverse Fly", "Shoulders", "Intermediate", "Dual Cable Machine",
            "Target: Rear Deltoids | Aliases: Bilateral Cable Reverse Fly | Secondary: Rhomboids, Mid Traps | Rest: 60s.\n" +
                "Start: Set pulleys at shoulder height without handles (grab rubber ball ends or D-handles crossed over), step back tall.\n" +
                "Execution: Open both arms wide and backward keeping elbows softly bent until arms align with torso, squeeze 1 second, return slowly.\n" +
                "Breathing: Exhale sweeping out; inhale returning.\n" +
                "Safety & Benefits: Straight cable pull keeps even tension across every inch of the rear-delt arc.",
            "Leaning backward to cheat, shrugging neck, bending elbows into rows.", "3 × 12-15", "shoulders", now),
        ex("ex_single_arm_cable_reverse_fly", "Single-Arm Cable Reverse Fly", "Shoulders", "Intermediate", "Cable Machine",
            "Target: Rear Deltoids | Aliases: One-Arm Cable Reverse Fly | Secondary: Rhomboids, Core | Rest: 60s.\n" +
                "Start: Stand sideways to a shoulder-height pulley, brace free hand on machine upright, grab cable across chest.\n" +
                "Execution: Sweep working arm outward across body in a clean horizontal arc without rotating torso, hold squeeze, control return.\n" +
                "Breathing: Exhale sweeping open; inhale returning.\n" +
                "Safety & Benefits: Unilateral focus balances left-right posterior delt strength and stability.",
            "Twisting torso violently, shrugging trap, cutting stretch short.", "3 × 12-15 per arm", "shoulders", now),
        ex("ex_band_face_pull", "Resistance Band Face Pull", "Shoulders", "Beginner", "Resistance Band & Anchor",
            "Target: Rear Deltoids | Aliases: Band Face Pull | Secondary: External Rotators, Mid/Lower Traps | Rest: 45-60s.\n" +
                "Start: Anchor resistance band at eye height, grab with both hands thumbs pointing backward, step back for light tension.\n" +
                "Execution: Pull hands toward ears/temples separating band while externally rotating shoulders so forearms finish vertical, lower slowly.\n" +
                "Breathing: Exhale pulling back; inhale returning.\n" +
                "Safety & Benefits: Essential shoulder-health and posture builder easily performed anywhere.",
            "Pulling too low to chest, flaring ribs, shrugging neck.", "3 × 15-20", "shoulders", now),
        ex("ex_db_rear_delt_row", "Dumbbell Rear Delt Row", "Shoulders", "Intermediate", "Dumbbells",
            "Target: Rear Deltoids | Secondary: Rhomboids, Mid Traps, Biceps | Rest: 60-75s.\n" +
                "Start: Hinge forward ~45° (or chest-supported on incline bench) holding dumbbells with palms facing legs.\n" +
                "Execution: Pull elbows wide (~60-75° from torso) toward shoulder/chest height targeting rear delts rather than lats, lower cleanly.\n" +
                "Breathing: Exhale rowing wide; inhale lowering.\n" +
                "Safety & Benefits: Allows heavier progressive overload on posterior deltoids than straight-arm flies.",
            "Tucking elbows tight (shifts to lats), jerking upright, rounding back.", "3 × 10-15", "shoulders", now),
        ex("ex_barbell_rear_delt_row", "Barbell Rear Delt Row", "Shoulders", "Intermediate", "Barbell",
            "Target: Rear Deltoids | Secondary: Mid Traps, Rhomboids, Upper Back | Rest: 75s.\n" +
                "Start: Hinge torso ~45° with flat braced back, grip barbell noticeably wider than shoulder width overhand.\n" +
                "Execution: Row bar straight up toward mid/upper chest keeping elbows flared wide, pause squeezing rear delts, lower slowly.\n" +
                "Breathing: Exhale pulling up; inhale descending.\n" +
                "Safety & Benefits: High-leverage compound exercise packing mass onto posterior delts and upper back.",
            "Rounding lumbar spine, bouncing torso, using too narrow grip.", "3 × 10-12", "shoulders", now),
        ex("ex_band_pull_apart", "Resistance Band Pull-Apart", "Shoulders", "Beginner", "Light Resistance Band",
            "Target: Rear Deltoids | Aliases: Band Pull-Apart | Secondary: Rhomboids, Mid Traps, Rotator Cuff | Rest: 45s.\n" +
                "Start: Stand tall holding a light band straight out in front at shoulder height with palms down or neutral and ribs braced.\n" +
                "Execution: Pull band apart horizontally until it lightly touches upper chest while squeezing shoulder blades together, return smoothly.\n" +
                "Breathing: Exhale pulling apart; inhale returning.\n" +
                "Safety & Benefits: Superb daily posture drill and warm-up before bench or overhead pressing.",
            "Arching lower back, shrugging upper traps, letting wrists bend.", "3 × 15-20", "shoulders", now),

        // D. Trapezius (7 total: #36, #37, #38, #42 reused from Back; #39-#41 new)
        ex("ex_machine_shrugs", "Machine Shrugs", "Shoulders", "Beginner", "Shrug / Leverage Machine",
            "Target: Trapezius | Aliases: Shrug Machine | Secondary: Forearms (Grip) | Rest: 60s.\n" +
                "Start: Step inside shrug machine (or sit upright gripping handles) with arms fully straight and neck neutral.\n" +
                "Execution: Elevate shoulders straight upward toward ears, hold peak contraction 1-2 seconds, lower smoothly to full stretch.\n" +
                "Breathing: Exhale shrugging up; inhale lowering.\n" +
                "Safety & Benefits: Guided track removes bar rub against thighs and allows controlled heavy trap overload.",
            "Rolling shoulders, bending elbows, poking chin forward.", "3 × 12-15", "shoulders", now),
        ex("ex_trap_bar_shrugs", "Trap Bar Shrugs", "Shoulders", "Intermediate", "Trap / Hex Bar",
            "Target: Trapezius | Aliases: Hex Bar Shrugs | Secondary: Forearms (Grip), Upper Back | Rest: 75s.\n" +
                "Start: Stand centered inside a loaded trap bar, deadlift smoothly to tall standing posture with neutral grip.\n" +
                "Execution: Keeping arms locked straight, shrug shoulders directly upward to peak height, pause 1 second, lower cleanly.\n" +
                "Breathing: Exhale shrugging up; inhale descending.\n" +
                "Safety & Benefits: Balanced centered load maximizes heavy upper-trap strength without awkward forward bar drift.",
            "Bending knees to bounce weight, rolling shoulders, craning neck.", "3 × 10-15", "shoulders", now),
        ex("ex_farmers_walk", "Farmer's Walk", "Shoulders", "Intermediate", "Heavy Dumbbells / Kettlebells / Handles",
            "Target: Trapezius | Aliases: Farmer's Carry | Secondary: Forearms (Grip), Core, Glutes, Legs | Rest: 60-90s.\n" +
                "Start: Pick up heavy weights cleanly with neutral spine, stand tall with shoulders packed down and slightly back, ribs braced.\n" +
                "Execution: Walk briskly with short controlled steps for 30-60 seconds without letting weights sway or torso tilt.\n" +
                "Breathing: Short rhythmic breaths under tight abdominal brace.\n" +
                "Safety & Benefits: Elite functional builder for thick upper traps, crushing grip strength, and core stability.",
            "Slouching forward, swinging weights wildly, holding breath.", "3 × 30-60s", "shoulders", now),

        // E. Rotator Cuff & Shoulder Stability (8 total: #43-#50 new)
        ex("ex_cable_ext_rotation", "Cable External Rotation", "Shoulders", "Beginner", "Cable Machine & D-Handle",
            "Target: Rotator Cuff & Stability | Secondary: Infraspinatus, Teres Minor | Rest: 45-60s.\n" +
                "Start: Set pulley to elbow height, stand sideways with working arm farthest from pulley, elbow bent 90° tucked gently against ribs (optional rolled towel).\n" +
                "Execution: Rotate forearm smoothly outward away from abdomen keeping elbow pinned stationary, pause 1 second, return slowly.\n" +
                "Breathing: Exhale rotating outward; inhale returning.\n" +
                "Safety & Benefits: Always use light, pain-free loads. Fortifies external rotators to stabilize the shoulder joint during heavy pressing.",
            "Flaring elbow away from ribs, twisting torso, using heavy weight.", "2-3 × 12-15", "shoulders", now),
        ex("ex_cable_int_rotation", "Cable Internal Rotation", "Shoulders", "Beginner", "Cable Machine & D-Handle",
            "Target: Rotator Cuff & Stability | Secondary: Subscapularis | Rest: 45-60s.\n" +
                "Start: Set pulley to elbow height, stand sideways with working arm closest to machine, elbow bent 90° pinned gently against torso.\n" +
                "Execution: Rotate forearm cleanly inward across stomach keeping upper arm fixed, pause briefly, return smoothly.\n" +
                "Breathing: Exhale pulling inward; inhale returning.\n" +
                "Safety & Benefits: Keep tempo slow and strictly pain-free to balance cuff stability.",
            "Drifting elbow outward, shrugging trap, using trunk rotation.", "2-3 × 12-15", "shoulders", now),
        ex("ex_side_lying_ext_rotation", "Side-Lying Dumbbell External Rotation", "Shoulders", "Beginner", "Light Dumbbell & Mat/Bench",
            "Target: Rotator Cuff & Stability | Secondary: Infraspinatus, Teres Minor | Rest: 45-60s.\n" +
                "Start: Lie on non-working side with top elbow bent 90° resting smoothly against ribs (towel roll optional) holding very light dumbbell.\n" +
                "Execution: Rotate forearm upward toward ceiling keeping elbow anchored to side, stop before wrist/shoulder strain, lower slowly.\n" +
                "Breathing: Exhale lifting; inhale lowering.\n" +
                "Safety & Benefits: Gold-standard physiotherapy exercise strengthening posterior rotator cuff against gravity.",
            "Rolling chest open backward, lifting too heavy, moving wrist.", "2-3 × 12-15", "shoulders", now),
        ex("ex_band_ext_rotation", "Resistance Band External Rotation", "Shoulders", "Beginner", "Light Resistance Band",
            "Target: Rotator Cuff & Stability | Aliases: Band External Rotation | Secondary: Infraspinatus, Teres Minor | Rest: 45s.\n" +
                "Start: Anchor light band at elbow height, stand sideways with elbows at 90° tucked cleanly against torso.\n" +
                "Execution: Rotate forearm steadily outward against gentle band resistance keeping upper arm completely still, return with control.\n" +
                "Breathing: Breathe smoothly; exhale rotating out.\n" +
                "Safety & Benefits: Quick warm-up before push or pull sessions promoting healthy rotator cuff tracking.",
            "Flaring elbow out, arching back, snapping band inward.", "2-3 × 15-20", "shoulders", now),
        ex("ex_band_int_rotation", "Resistance Band Internal Rotation", "Shoulders", "Beginner", "Light Resistance Band",
            "Target: Rotator Cuff & Stability | Aliases: Band Internal Rotation | Secondary: Subscapularis | Rest: 45s.\n" +
                "Start: Anchor light band at elbow height, stand with working arm nearest anchor, elbow bent 90° snug to ribs.\n" +
                "Execution: Pull forearm smoothly inward across belly without shifting elbow or twisting ribs, control slow return.\n" +
                "Breathing: Exhale rotating in; inhale returning.\n" +
                "Safety & Benefits: Balanced pain-free internal cuff control ideal for rehab and prehab.",
            "Shrugging shoulder, using arm extension instead of rotation.", "2-3 × 15-20", "shoulders", now),
        ex("ex_scapular_pushups", "Scapular Push-ups", "Shoulders", "Beginner", "Bodyweight",
            "Target: Rotator Cuff & Stability | Aliases: Scapula Push-ups, Push-up Plus | Secondary: Serratus Anterior, Core | Rest: 45-60s.\n" +
                "Start: Solid high plank (or kneeling plank) with hands under shoulders, elbows completely straight, body aligned.\n" +
                "Execution: Without bending elbows, gently squeeze shoulder blades together letting chest dip slightly, then push floor away separating blades wide (protraction).\n" +
                "Breathing: Inhale dipping blades together; exhale pushing floor away.\n" +
                "Safety & Benefits: Activates serratus anterior for smooth pain-free upward rotation during overhead pressing.",
            "Bending elbows, sagging hips, dropping head downward.", "2-3 × 12-15", "shoulders", now),
        ex("ex_shoulder_wall_slides", "Shoulder Wall Slides", "Shoulders", "Beginner", "Wall / Bodyweight",
            "Target: Rotator Cuff & Stability | Aliases: Wall Slides | Secondary: Lower Traps, Serratus Anterior | Rest: 45s.\n" +
                "Start: Stand with back, head, lower back (gently braced), elbows, and wrists resting softly against a wall in goalpost position.\n" +
                "Execution: Slowly slide arms upward into a high 'Y' keeping ribs down and wrists near wall without pinching, pause, slide smoothly down.\n" +
                "Breathing: Inhale sliding up; exhale lowering.\n" +
                "Safety & Benefits: Stop cleanly before any arching or discomfort. Restores overhead mobility and scapular control.",
            "Arching lower back off wall, shrugging ears, letting wrists peel far away.", "2-3 × 10-15", "shoulders", now),
        ex("ex_prone_ytw", "Prone Y-T-W Raises", "Shoulders", "Beginner", "Bodyweight / Very Light Dumbbells",
            "Target: Rotator Cuff & Stability | Aliases: Y-T-W Raises | Secondary: Lower/Mid Traps, Rear Delts, Rhomboids | Rest: 60s.\n" +
                "Start: Lie face-down on mat or incline bench with forehead resting neutral and arms extended.\n" +
                "Execution: Perform controlled raises into a 'Y' (thumbs up), then 'T' (out to sides), then 'W' (elbows bent squeezing shoulder blades down/back). That equals 1 sequence.\n" +
                "Breathing: Exhale lightly on each lift; inhale lowering.\n" +
                "Safety & Benefits: Start with zero weight. Unmatched stability circuit reinforcing rotator cuff, mid/lower traps, and posture.",
            "Craning neck up, using heavy weights, arching lower back.", "2-3 × 8-12 per position", "shoulders", now),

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
    ) + RemainingExercisesSeed.allMissingExercises(now)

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
