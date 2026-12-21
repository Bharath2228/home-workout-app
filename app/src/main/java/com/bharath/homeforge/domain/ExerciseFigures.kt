package com.bharath.homeforge.domain

/** The drawn demonstration for every exercise. See [Pose] for what the angles mean. */
object ExerciseFigures {

    fun forExercise(name: String): Figure? = figures[name]

    private fun limb(upper: Int, lower: Int = upper) = upper.toFloat() to lower.toFloat()

    private fun pose(
        torso: Int,
        leg: Pair<Float, Float>,
        arm: Pair<Float, Float>,
        legB: Pair<Float, Float> = leg,
        armB: Pair<Float, Float> = arm,
        foot: Int = 90,
        footB: Int = foot,
        head: Int = torso,
        lift: Float = 0f,
        shift: Float = 0f,
    ) = Pose(torso.toFloat(), head.toFloat(), leg, legB, arm, armB, foot.toFloat(), footB.toFloat(), lift, shift)

    /** Seen from the front. Limbs are given for the right-hand side and mirrored for the left. */
    private fun facing(
        leg: Pair<Float, Float>,
        arm: Pair<Float, Float>,
        otherLeg: Pair<Float, Float> = leg,
        otherArm: Pair<Float, Float> = arm,
        torso: Int = 0,
        lift: Float = 0f,
        shift: Float = 0f,
    ) = Pose(
        torso.toFloat(), torso.toFloat(), mirror(otherLeg), leg, mirror(otherArm), arm, 230f, 130f, lift, shift,
    )

    private fun mirror(limb: Pair<Float, Float>) = -limb.first to -limb.second

    private val straight = limb(180)
    private val hands = setOf(Joint.HAND_A, Joint.HAND_B)

    // Standing work
    private val rackArm = limb(210, 10)
    private val chestArm = limb(150, 45)
    private val hipArm = limb(215, 130)
    private val squatLeg = limb(100, 200)

    private fun squat(top: Pair<Float, Float>, bottom: Pair<Float, Float>, load: Load) = Figure(
        listOf(pose(0, straight, top), pose(35, squatLeg, bottom, head = 15)),
        load = load,
    )

    private fun hinge(load: Load, bottom: Pose = pose(78, limb(160, 190), straight, head = 65)) =
        Figure(listOf(pose(0, straight, straight), bottom), load = load)

    private fun lunge(arm: Pair<Float, Float>, load: Load) = Figure(
        listOf(pose(0, straight, arm), pose(4, limb(90, 180), arm, legB = limb(188, 272), footB = 180)),
        load = load,
    )

    private fun rearFootUp(arm: Pair<Float, Float>, load: Load) = Figure(
        listOf(
            pose(4, limb(155, 190), arm, legB = limb(205, 280), footB = 240),
            pose(8, limb(95, 185), arm, legB = limb(195, 300), footB = 240),
        ),
        pins = setOf(Joint.FOOT_B),
        load = load,
        scenery = listOf(Scenery.Box(Joint.FOOT_B)),
    )

    private fun calfRaise(arm: Pair<Float, Float>, load: Load, legB: Pair<Float, Float> = straight) = Figure(
        listOf(pose(0, straight, arm, legB = legB), pose(0, straight, arm, legB = legB, foot = 145)),
        anchor = Joint.TOE_A,
        load = load,
    )

    private fun curl(load: Load) = Figure(listOf(pose(0, straight, straight), pose(0, straight, limb(178, 35))), load = load)

    private fun bentOver(from: Pair<Float, Float>, to: Pair<Float, Float>, load: Load, toFar: Pair<Float, Float> = to) = Figure(
        listOf(
            pose(72, limb(158, 192), from, head = 60),
            pose(72, limb(158, 192), to, armB = toFar, head = 60),
        ),
        load = load,
    )

    // Floor work, face down
    private fun pushUp(tilt: Int, low: Int, elbow: Pair<Float, Float> = limb(245, 160), farElbow: Pair<Float, Float>? = null) = Figure(
        listOf(
            pose(tilt, limb(tilt + 180), straight, foot = 180, head = tilt - 5),
            pose(low, limb(low + 180), elbow, armB = farElbow ?: elbow, foot = 180, head = low - 5),
        ),
        pins = if (farElbow == null) hands else setOf(Joint.HAND_A),
    )

    private fun inclinePushUp(elbow: Pair<Float, Float>) = Figure(
        listOf(
            pose(48, limb(228), limb(138), foot = 160),
            pose(60, limb(240), elbow, foot = 170),
        ),
        pins = hands,
        scenery = listOf(Scenery.Box(Joint.HAND_A, 0.26f)),
    )

    private val pikeTop = pose(130, limb(205), limb(140), foot = 160, head = 150)

    // Floor work, face up
    private val bentKnees = limb(45, 135)

    private fun floorPress(load: Load) = Figure(
        listOf(pose(270, bentKnees, limb(0)), pose(270, bentKnees, limb(88, 0))),
        anchor = Joint.HIP,
        load = load,
    )

    private fun bridge(load: Load, legB: Pair<Float, Float>? = null) = Figure(
        listOf(
            pose(270, bentKnees, limb(90), legB = legB ?: bentKnees),
            pose(245, limb(80, 170), limb(90), legB = legB ?: limb(80, 170), head = 270),
        ),
        anchor = Joint.SHOULDER,
        pins = if (legB == null) setOf(Joint.FOOT_A, Joint.FOOT_B) else setOf(Joint.FOOT_A),
        load = load,
    )

    private fun invertedRow(low: Int, high: Int, raised: Boolean) = Figure(
        listOf(
            pose(low, limb(low + 180), limb(0), foot = 0, lift = if (raised) 0.12f else 0f),
            pose(high, limb(high + 180), limb(250, 20), foot = 0, lift = if (raised) 0.12f else 0f),
        ),
        holdHeight = raised,
        pins = hands,
        scenery = listOfNotNull(Scenery.Table(Joint.HAND_A), if (raised) Scenery.Box(Joint.FOOT_A) else null),
    )

    // Hanging work
    private fun hang(vararg poses: Pose, front: Boolean = false) = Figure(
        poses.toList(),
        anchor = Joint.HAND_B,
        holdHeight = true,
        scenery = listOf(Scenery.PullUpBar),
        front = front,
    )

    private val pullUpBottom = facing(limb(178), limb(20, 10), lift = 0.12f)
    private val pullUpTop = facing(limb(178), limb(125, -20), lift = 0.12f)

    private val tallPlank = pose(73, limb(253), straight, foot = 180, head = 68)
    private val crouch = pose(60, limb(70, 200), straight, head = 60)

    private val figures: Map<String, Figure> = mapOf(
        // Squat
        "Goblet squat" to squat(chestArm, limb(155, 55), Load.DUMBBELL_BOTH_HANDS),
        "Barbell back squat" to squat(rackArm, limb(225, 35), Load.BAR_BACK),
        "Barbell front squat" to squat(limb(85, 290), limb(85, 290), Load.BAR_HANDS),
        "Dumbbell squat" to squat(straight, straight, Load.DUMBBELLS),
        "Bodyweight squat" to squat(straight, limb(90), Load.NONE),
        "Wall sit" to Figure(
            listOf(pose(0, limb(90, 180), limb(170, 110))),
            scenery = listOf(Scenery.Wall(Joint.HIP, -0.06f)),
        ),
        "Jump squat" to Figure(
            listOf(
                pose(35, squatLeg, limb(215, 200), head = 15),
                pose(0, straight, limb(40, 20), foot = 150, lift = 0.16f),
            ),
        ),
        "Assisted pistol squat" to Figure(
            listOf(
                pose(0, straight, limb(120, 100), legB = limb(150)),
                pose(30, squatLeg, limb(80, 70), legB = limb(85), footB = 0, head = 10),
            ),
            pins = setOf(Joint.HAND_A),
            scenery = listOf(Scenery.Box(Joint.HAND_A, 0.1f)),
        ),

        // Hinge
        "Romanian deadlift" to hinge(Load.BAR_HANDS),
        "Dumbbell Romanian deadlift" to hinge(Load.DUMBBELLS),
        "Barbell deadlift" to hinge(Load.BAR_HANDS, pose(66, limb(113, 200), straight, head = 45)),
        "Barbell glute bridge" to bridge(Load.BAR_HIPS),
        "Glute bridge" to bridge(Load.NONE),
        "Good morning" to Figure(
            listOf(pose(0, straight, limb(70, 310)), pose(76, limb(162, 188), limb(146, 26))),
        ),
        "Single-leg glute bridge" to bridge(Load.NONE, legB = limb(65)),
        "Single-leg Romanian deadlift" to hinge(
            Load.NONE,
            pose(82, limb(170, 186), straight, legB = limb(265), footB = 180, head = 70),
        ),

        // Lunge
        "Dumbbell reverse lunge" to lunge(straight, Load.DUMBBELLS),
        "Split squat" to rearFootUp(straight, Load.DUMBBELLS),
        "Goblet reverse lunge" to lunge(chestArm, Load.DUMBBELL_BOTH_HANDS),
        "Bodyweight reverse lunge" to lunge(hipArm, Load.NONE),
        "Step-up" to Figure(
            listOf(
                pose(12, limb(98, 180), limb(170, 140), legB = limb(180, 184)),
                pose(0, straight, limb(180), legB = limb(178, 182)),
            ),
            holdHeight = true,
            scenery = listOf(Scenery.Box(Joint.FOOT_A, 0.26f)),
        ),
        "Rear-foot elevated split squat" to rearFootUp(hipArm, Load.NONE),
        "Jumping lunge" to Figure(
            listOf(
                pose(4, limb(90, 180), limb(215, 120), legB = limb(188, 272), armB = limb(150, 60), footB = 180),
                pose(0, limb(160, 185), limb(150, 60), legB = limb(205, 215), armB = limb(215, 120), foot = 140, lift = 0.16f),
            ),
        ),

        // Horizontal push
        "Dumbbell floor press" to floorPress(Load.DUMBBELLS),
        "Barbell floor press" to floorPress(Load.BAR_HANDS),
        "Push-up" to pushUp(73, 84),
        "Close-grip push-up" to pushUp(73, 84, elbow = limb(262, 170)),
        "Incline push-up" to inclinePushUp(limb(230, 100)),
        "Knee push-up" to Figure(
            listOf(
                pose(59, limb(239, 290), straight, foot = 300, head = 55),
                pose(75, limb(255, 290), limb(245, 160), foot = 300, head = 70),
            ),
            anchor = Joint.KNEE_A,
            pins = hands,
        ),
        "Diamond push-up" to pushUp(73, 85, elbow = limb(262, 170)),
        "Decline push-up" to Figure(
            listOf(
                pose(92, limb(272), straight, foot = 190),
                pose(101, limb(281), limb(255, 160), foot = 190),
            ),
            holdHeight = true,
            pins = hands,
            scenery = listOf(Scenery.Box(Joint.TOE_A)),
        ),
        "Archer push-up" to pushUp(73, 84, farElbow = limb(118)),

        // Vertical push
        "Barbell overhead press" to Figure(
            listOf(pose(0, straight, limb(140, 10)), pose(0, straight, limb(4, 0))),
            load = Load.BAR_HANDS,
        ),
        "Dumbbell shoulder press" to Figure(
            listOf(facing(limb(176), limb(115, 0)), facing(limb(176), limb(18, -10))),
            anchor = Joint.HIP,
            load = Load.DUMBBELLS,
            front = true,
        ),
        "Pike push-up" to Figure(
            listOf(pikeTop, pose(145, limb(212), limb(200, 120), foot = 160, head = 165)),
            pins = hands,
        ),
        "Hands-elevated pike push-up" to Figure(
            listOf(
                pose(115, limb(202), limb(140), foot = 160, head = 130),
                pose(130, limb(206), limb(205, 110), foot = 160, head = 150),
            ),
            pins = hands,
            scenery = listOf(Scenery.Box(Joint.HAND_A)),
        ),
        "Pike hold" to Figure(listOf(pikeTop)),
        "Feet-elevated pike push-up" to Figure(
            listOf(
                pose(160, limb(238), limb(176), foot = 190, head = 170),
                pose(162, limb(254), limb(235, 130), foot = 190, head = 175),
            ),
            holdHeight = true,
            pins = hands,
            scenery = listOf(Scenery.Box(Joint.TOE_A)),
        ),

        // Horizontal pull
        "Barbell bent-over row" to bentOver(straight, limb(275, 180), Load.BAR_HANDS),
        "One-arm dumbbell row" to Figure(
            listOf(
                pose(74, limb(165, 188), straight, armB = limb(165), head = 65),
                pose(74, limb(165, 188), limb(275, 180), armB = limb(165), head = 65),
            ),
            load = Load.DUMBBELL_ONE_HAND,
            scenery = listOf(Scenery.Box(Joint.HAND_B)),
        ),
        "Dumbbell bent-over row" to bentOver(straight, limb(275, 180), Load.DUMBBELLS),
        "Barbell upright row" to Figure(
            listOf(facing(limb(177), limb(178, 190)), facing(limb(177), limb(75, 240))),
            anchor = Joint.HIP,
            load = Load.BAR_HANDS,
            front = true,
        ),
        "Superman" to Figure(
            listOf(
                pose(90, limb(270), limb(90), foot = 270),
                pose(72, limb(288), limb(66), foot = 288, head = 62),
            ),
            anchor = Joint.HIP,
        ),
        // Seen from above, lying face down.
        "Reverse snow angel" to Figure(
            listOf(facing(limb(177), limb(165)), facing(limb(177), limb(15))),
            anchor = Joint.HIP,
            front = true,
            floor = false,
        ),
        "Table inverted row" to invertedRow(82, 67, raised = false),
        "Feet-elevated inverted row" to invertedRow(97, 82, raised = true),

        // Vertical pull
        "Dumbbell pullover" to Figure(
            listOf(pose(270, bentKnees, limb(5, 0)), pose(270, bentKnees, limb(290, 280))),
            anchor = Joint.HIP,
            load = Load.DUMBBELL_BOTH_HANDS,
        ),
        "Dead hang" to hang(facing(limb(178), limb(12, 4), lift = 0.12f), front = true),
        "Scapular pull-up" to hang(
            facing(limb(178), limb(20, 10), lift = 0.12f),
            facing(limb(178), limb(48, -14), lift = 0.12f),
            front = true,
        ),
        "Negative pull-up" to hang(pullUpTop.copy(lift = 0.35f), pullUpBottom.copy(lift = 0.35f), front = true),
        "Chin-up" to hang(
            pose(0, limb(178, 200), limb(0), foot = 140, lift = 0.12f),
            pose(350, limb(170, 200), limb(135, 0), foot = 140, head = 0, lift = 0.12f),
        ),
        "Pull-up" to hang(pullUpBottom, pullUpTop, front = true),
        "Wide-grip pull-up" to hang(
            facing(limb(178), limb(48, 38), lift = 0.12f),
            facing(limb(178), limb(105, 22), lift = 0.12f),
            front = true,
        ),

        // Biceps
        "Dumbbell curl" to curl(Load.DUMBBELLS),
        "Hammer curl" to curl(Load.DUMBBELLS),
        "Barbell curl" to curl(Load.BAR_HANDS),
        "Towel curl" to Figure(
            listOf(
                pose(5, straight, limb(178, 150), legB = limb(105, 190)),
                pose(5, straight, limb(178, 60), legB = limb(75, 165)),
            ),
        ),
        "Underhand inverted row" to invertedRow(82, 67, raised = false),
        "Concentration curl" to Figure(
            listOf(
                pose(42, limb(95, 180), limb(168), armB = limb(170, 110)),
                pose(42, limb(95, 180), limb(168, 40), armB = limb(170, 110)),
            ),
            load = Load.DUMBBELL_ONE_HAND,
            scenery = listOf(Scenery.Box(Joint.HIP)),
        ),
        "Cross-body hammer curl" to Figure(
            listOf(facing(limb(177), limb(172, 176)), facing(limb(177), limb(172, -42), otherArm = limb(172, 176))),
            anchor = Joint.HIP,
            load = Load.DUMBBELLS,
            front = true,
        ),
        "Zottman curl" to curl(Load.DUMBBELLS),

        // Triceps
        "Overhead triceps extension" to Figure(
            listOf(pose(0, straight, limb(8, 0)), pose(0, straight, limb(8, 215))),
            load = Load.DUMBBELL_BOTH_HANDS,
        ),
        "Close-grip floor press" to floorPress(Load.BAR_HANDS),
        "Triceps kickback" to bentOver(limb(262, 180), limb(262), Load.DUMBBELLS),
        "Chair dip" to Figure(
            listOf(pose(0, limb(108, 140), limb(192), foot = 40), pose(0, limb(84, 152), limb(245, 170), foot = 40)),
            pins = hands,
            scenery = listOf(Scenery.Box(Joint.HAND_A)),
        ),
        "Close-grip incline push-up" to inclinePushUp(limb(240, 110)),
        "Table triceps extension" to inclinePushUp(limb(120, 60)),
        "Feet-elevated chair dip" to Figure(
            listOf(
                pose(0, limb(92), limb(192), foot = 0, lift = 0.28f),
                pose(0, limb(72), limb(245, 170), foot = 0, lift = 0.28f),
            ),
            holdHeight = true,
            pins = hands,
            scenery = listOf(Scenery.Box(Joint.HAND_A), Scenery.Box(Joint.FOOT_A)),
        ),

        // Shoulder isolation
        "Lateral raise" to Figure(
            listOf(facing(limb(177), limb(172)), facing(limb(177), limb(88, 92))),
            anchor = Joint.HIP,
            load = Load.DUMBBELLS,
            front = true,
        ),
        "Rear delt fly" to bentOver(straight, limb(250, 262), Load.DUMBBELLS, toFar = limb(110, 98)),
        "Front raise" to Figure(listOf(pose(0, straight, straight), pose(0, straight, limb(90))), load = Load.DUMBBELLS),
        "Plank shoulder tap" to Figure(
            listOf(tallPlank, tallPlank.copy(armA = limb(200, 30)), tallPlank, tallPlank.copy(armB = limb(200, 30))),
        ),
        "Arm circles" to Figure(
            listOf(facing(limb(177), limb(70)), facing(limb(177), limb(110))),
            anchor = Joint.HIP,
            front = true,
        ),
        "Pike shoulder tap" to Figure(
            listOf(pikeTop, pikeTop.copy(armA = limb(230, 60)), pikeTop, pikeTop.copy(armB = limb(230, 60))),
        ),
        "Single-arm lateral raise" to Figure(
            listOf(facing(limb(177), limb(172)), facing(limb(177), limb(88, 92), otherArm = limb(172))),
            anchor = Joint.HIP,
            load = Load.DUMBBELL_ONE_HAND,
            front = true,
        ),
        "Wall handstand hold" to Figure(
            listOf(pose(180, limb(0, 356), limb(180), foot = 340, head = 170)),
            scenery = listOf(Scenery.Wall(Joint.FOOT_A, -0.07f)),
        ),

        // Core
        "Plank" to Figure(listOf(pose(84, limb(264), limb(180, 90), foot = 180, head = 78))),
        "Russian twist" to Figure(
            listOf(
                pose(325, limb(50, 112), limb(140, 165), foot = 60),
                pose(325, limb(50, 112), limb(95, 80), foot = 60),
            ),
            anchor = Joint.HIP,
            load = Load.DUMBBELL_BOTH_HANDS,
        ),
        "Dead bug" to Figure(
            listOf(
                pose(270, limb(0, 90), limb(0), foot = 0),
                pose(270, limb(0, 90), limb(290), legB = limb(76), armB = limb(0), foot = 0),
                pose(270, limb(0, 90), limb(0), foot = 0),
                pose(270, limb(76), limb(0), legB = limb(0, 90), armB = limb(290), foot = 0),
            ),
            anchor = Joint.HIP,
        ),
        "Side plank" to Figure(listOf(pose(80, limb(260), limb(180, 90), armB = limb(0), foot = 170))),
        "Leg raise" to Figure(
            listOf(pose(270, limb(85), limb(90), foot = 40), pose(270, limb(5), limb(90), foot = 320)),
            anchor = Joint.HIP,
        ),
        "Bicycle crunch" to Figure(
            listOf(
                pose(298, limb(15, 115), limb(20, 250), legB = limb(74), foot = 60),
                pose(298, limb(74), limb(20, 250), legB = limb(15, 115), foot = 60),
            ),
            anchor = Joint.HIP,
        ),
        "Weighted crunch" to Figure(
            listOf(pose(270, bentKnees, limb(20, 350)), pose(306, bentKnees, limb(45, 10))),
            anchor = Joint.HIP,
            load = Load.DUMBBELL_BOTH_HANDS,
        ),
        "Barbell rollout" to Figure(
            listOf(
                pose(66, limb(180, 270), limb(172), foot = 270),
                pose(86, limb(220, 270), limb(124), foot = 270),
            ),
            anchor = Joint.KNEE_A,
            load = Load.BAR_HANDS,
        ),
        "Mountain climber" to Figure(
            listOf(
                tallPlank.copy(legA = limb(128, 250)),
                tallPlank.copy(legB = limb(128, 250)),
            ),
            anchor = Joint.HAND_A,
        ),
        "Crunch" to Figure(
            listOf(pose(270, bentKnees, limb(330, 230)), pose(304, bentKnees, limb(10, 262))),
            anchor = Joint.HIP,
        ),
        "Bird dog" to Figure(
            listOf(
                pose(79, limb(180, 270), straight, foot = 270),
                pose(79, limb(180, 270), straight, legB = limb(268), armB = limb(84), foot = 270),
                pose(79, limb(180, 270), straight, foot = 270),
                pose(79, limb(268), limb(84), legB = limb(180, 270), armB = straight, foot = 270),
            ),
            anchor = Joint.HIP,
        ),
        "Flutter kicks" to Figure(
            listOf(
                pose(278, limb(68), limb(90), legB = limb(84), foot = 60),
                pose(278, limb(84), limb(90), legB = limb(68), foot = 60),
            ),
            anchor = Joint.HIP,
        ),
        "V-up" to Figure(
            listOf(pose(270, limb(90), limb(272), foot = 70), pose(325, limb(38), limb(68), foot = 30)),
            anchor = Joint.HIP,
        ),
        "Hollow hold" to Figure(listOf(pose(284, limb(76), limb(292), foot = 60)), anchor = Joint.HIP),

        // Calves
        "Dumbbell calf raise" to calfRaise(straight, Load.DUMBBELLS),
        "Bodyweight calf raise" to calfRaise(hipArm, Load.NONE),
        "Barbell calf raise" to calfRaise(rackArm, Load.BAR_BACK),
        "Single-leg calf raise" to calfRaise(hipArm, Load.NONE, legB = limb(172, 262)),
        "Seated calf raise" to Figure(
            listOf(pose(0, limb(90, 180), limb(165, 110)), pose(0, limb(79, 180), limb(160, 100), foot = 135)),
            anchor = Joint.HIP,
            holdHeight = true,
            scenery = listOf(Scenery.Box(Joint.HIP)),
        ),
        "Pogo hop" to Figure(
            listOf(pose(3, limb(172, 187), limb(190, 110)), pose(0, straight, limb(180, 95), foot = 155, lift = 0.12f)),
        ),

        // Conditioning
        "Step jack" to Figure(
            listOf(
                facing(limb(178), limb(172)),
                facing(limb(152), limb(28, 12), otherLeg = limb(178)),
                facing(limb(178), limb(172)),
                facing(limb(178), limb(28, 12), otherLeg = limb(152)),
            ),
            anchor = Joint.HIP,
            front = true,
        ),
        "Shadow boxing" to Figure(
            listOf(
                pose(8, limb(158, 188), limb(150, 25), legB = limb(202, 200)),
                pose(12, limb(158, 188), limb(150, 25), legB = limb(202, 200), armB = limb(88)),
                pose(8, limb(158, 188), limb(150, 25), legB = limb(202, 200)),
                pose(12, limb(158, 188), limb(88), legB = limb(202, 200), armB = limb(150, 25)),
            ),
        ),
        "Marching knee drive" to Figure(
            listOf(
                pose(0, limb(88, 180), limb(205, 120), legB = straight, armB = limb(150, 40)),
                pose(0, straight, limb(150, 40), legB = limb(88, 180), armB = limb(205, 120)),
            ),
            anchor = Joint.HIP,
        ),
        "Jumping jack" to Figure(
            listOf(facing(limb(178), limb(172)), facing(limb(154), limb(24, 8), lift = 0.05f)),
            anchor = Joint.HIP,
            front = true,
        ),
        "Skater hop" to Figure(
            listOf(
                facing(limb(152, 190), limb(140, 200), otherLeg = limb(150, 225), otherArm = limb(120, 170), torso = 14, shift = 0.16f),
                facing(limb(178), limb(150), lift = 0.1f),
                facing(limb(150, 225), limb(120, 170), otherLeg = limb(152, 190), otherArm = limb(140, 200), torso = -14, shift = -0.16f),
                facing(limb(178), limb(150), lift = 0.1f),
            ),
            anchor = Joint.HIP,
            front = true,
        ),
        "Squat thrust" to Figure(listOf(crouch, tallPlank), anchor = Joint.HAND_A),
        "Burpee" to Figure(
            listOf(
                pose(0, straight, straight),
                crouch,
                tallPlank.copy(shift = -0.63f),
                crouch,
                pose(0, straight, limb(12, 4), foot = 150, lift = 0.16f),
            ),
        ),
        "High knees" to Figure(
            listOf(
                pose(4, limb(80, 180), limb(210, 120), legB = limb(182), armB = limb(145, 40), footB = 130, lift = 0.04f),
                pose(4, limb(182), limb(145, 40), legB = limb(80, 180), armB = limb(210, 120), foot = 130, footB = 90, lift = 0.04f),
            ),
            anchor = Joint.HIP,
        ),
    )
}
