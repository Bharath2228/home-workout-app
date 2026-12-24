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
        shrug: Float = 0f,
    ) = Pose(
        torso.toFloat(), torso.toFloat(), mirror(otherLeg), leg, mirror(otherArm), arm, 230f, 130f, lift, shift, shrug,
    )

    private fun mirror(limb: Pair<Float, Float>) = -limb.first to -limb.second

    private val straight = limb(180)
    private val hands = setOf(Joint.HAND_A, Joint.HAND_B)

    // Standing work
    private val rackArm = limb(210, 10)
    private val chestArm = limb(165, 35)
    private val hipArm = limb(215, 130)
    private val squatLeg = limb(94, 200)

    private fun squat(top: Pair<Float, Float>, bottom: Pair<Float, Float>, load: Load, held: Held = Held.LEVEL) = Figure(
        listOf(pose(0, straight, top), pose(35, squatLeg, bottom, head = 15)),
        load = load,
        held = held,
    )

    private val hipsBack = limb(155, 183)

    /** Hips go back while the weight stays close to the legs. */
    private fun hinge(load: Load, bottom: Pose = pose(75, hipsBack, limb(205), head = 62)) =
        Figure(listOf(pose(0, straight, straight), bottom), load = load, held = Held.END_ON)

    private val lungeBack = limb(190, 286)

    private fun lunge(arm: Pair<Float, Float>, load: Load, held: Held = Held.LEVEL) = Figure(
        listOf(pose(0, straight, arm), pose(4, limb(90, 180), arm, legB = lungeBack, footB = 180)),
        load = load,
        held = held,
    )

    private fun rearFootUp(arm: Pair<Float, Float>, load: Load) = Figure(
        listOf(
            pose(4, limb(145, 180), arm, legB = limb(226, 262), footB = 270),
            pose(8, limb(90, 180), arm, legB = limb(220, 320), footB = 270),
        ),
        pins = setOf(Joint.FOOT_B),
        load = load,
        side = WorkingSide.A,
        scenery = listOf(Scenery.Box(Joint.FOOT_B, shift = -0.06f)),
    )

    private fun stepUp(top: Pair<Float, Float>, bottom: Pair<Float, Float>, load: Load) = Figure(
        listOf(
            pose(12, limb(98, 180), bottom, legB = limb(180, 184)),
            pose(0, straight, top, legB = limb(178, 182)),
        ),
        holdHeight = true,
        load = load,
        side = WorkingSide.A,
        scenery = listOf(Scenery.Box(Joint.FOOT_A, 0.26f)),
    )

    private fun calfRaise(arm: Pair<Float, Float>, load: Load, legB: Pair<Float, Float> = straight) = Figure(
        listOf(pose(0, straight, arm, legB = legB), pose(0, straight, arm, legB = legB, foot = 145)),
        anchor = Joint.TOE_A,
        load = load,
    )

    private fun curl(load: Load, held: Held = Held.END_ON) =
        Figure(listOf(pose(0, straight, straight), pose(0, straight, limb(178, 35))), load = load, held = held)

    private fun row(load: Load) = Figure(
        listOf(
            pose(50, limb(150, 184), limb(185), head = 42),
            pose(50, limb(150, 184), limb(245, 160), head = 42),
        ),
        load = load,
    )

    // Floor work, face down
    private fun pushUp(tilt: Int, low: Int, elbow: Pair<Float, Float> = limb(245, 160)) = Figure(
        listOf(
            pose(tilt, limb(tilt + 180), straight, foot = 180, head = tilt - 5),
            pose(low, limb(low + 180), elbow, foot = 180, head = low - 5),
        ),
        pins = hands,
    )

    private fun inclinePushUp(elbow: Pair<Float, Float>) = Figure(
        listOf(
            pose(48, limb(228), limb(138), foot = 160),
            pose(60, limb(240), elbow, foot = 170),
        ),
        pins = hands,
        scenery = listOf(Scenery.Box(Joint.HAND_A, 0.26f, shift = 0.1f)),
    )

    private val pikeTop = pose(145, limb(205), limb(152), foot = 160, head = 155)

    // Floor work, face up
    private val bentKnees = limb(45, 135)

    private fun floorPress(load: Load) = Figure(
        held = Held.END_ON,
        poses = listOf(pose(270, bentKnees, limb(0)), pose(270, bentKnees, limb(88, 0))),
        anchor = Joint.HIP,
        load = load,
    )

    private fun bridge(load: Load, legB: Pair<Float, Float>? = null): Figure {
        // A weight on the hips is held there with both hands.
        val low = if (load == Load.NONE) limb(90) else limb(78, 65)
        val high = if (load == Load.NONE) limb(90) else limb(62, 55)
        return Figure(
            listOf(
                pose(270, bentKnees, low, legB = legB ?: bentKnees),
                pose(248, limb(68, 145), high, legB = legB ?: limb(68, 145), head = 270),
            ),
            anchor = Joint.SHOULDER,
            pins = if (legB == null) setOf(Joint.FOOT_A, Joint.FOOT_B) else setOf(Joint.FOOT_A),
            load = load,
            held = Held.END_ON,
        )
    }

    private fun invertedRow(low: Int, high: Int, raised: Boolean) = Figure(
        listOf(
            pose(low, limb(low + 180), limb(332), foot = 0, lift = if (raised) 0.12f else 0f),
            pose(high, limb(high + 180), limb(245, 25), foot = 0, lift = if (raised) 0.12f else 0f),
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
    private val crouch = pose(78, limb(92, 205), straight, head = 68)

    /** Between a crouch and a plank, with the feet passing under the hips. */
    private val tuck = pose(72, limb(140, 285), straight, foot = 180, head = 66)
    private val standing = pose(0, straight, straight)
    private val chestDown = pose(87, limb(267), limb(257, 126), foot = 180, head = 80)
    private val kneeIn = limb(118, 272)
    private val passing = limb(150, 290)

    private val figures: Map<String, Figure> = mapOf(
        // Warm-up moves
        "March or jog in place" to Figure(
            listOf(
                pose(2, limb(120, 200), limb(205, 120), legB = straight, armB = limb(150, 40)),
                pose(0, straight, limb(180, 90)),
                pose(2, straight, limb(150, 40), legB = limb(120, 200), armB = limb(205, 120)),
                pose(0, straight, limb(180, 90)),
            ),
            anchor = Joint.HIP,
            stepMillis = 400,
        ),
        "Leg swings" to Figure(
            listOf(
                pose(0, straight, limb(165, 110), legB = limb(125), armB = straight),
                pose(4, straight, limb(165, 110), legB = limb(215, 225), armB = straight, footB = 130),
            ),
            pins = setOf(Joint.HAND_A),
            scenery = listOf(Scenery.Box(Joint.HAND_A, 0.2f)),
            stepMillis = 900,
        ),
        "Hip circles" to Figure(
            listOf(
                facing(limb(160), limb(130, 235), shift = 0.05f),
                facing(limb(158, 166), limb(130, 235)),
                facing(limb(160), limb(130, 235), shift = -0.05f),
                facing(limb(158, 162), limb(130, 235)),
            ),
            anchor = Joint.HIP,
            pins = setOf(Joint.FOOT_A, Joint.FOOT_B),
            front = true,
            smooth = true,
            stepMillis = 600,
        ),
        "Cat-cow" to Figure(
            listOf(
                pose(79, limb(180, 270), straight, foot = 270, head = 55).copy(arch = -0.05f),
                pose(79, limb(180, 270), straight, foot = 270, head = 125).copy(arch = 0.07f),
            ),
            anchor = Joint.HIP,
        ),
        "Shoulder rolls" to Figure(
            listOf(
                facing(limb(177), limb(174)),
                facing(limb(177), limb(170, 174), shrug = 0.03f),
                facing(limb(177), limb(168, 176), shrug = 0.045f),
                facing(limb(177), limb(172), shrug = 0.015f),
            ),
            anchor = Joint.HIP,
            front = true,
            smooth = true,
            stepMillis = 450,
        ),

        // Squat
        "Goblet squat" to squat(chestArm, chestArm, Load.DUMBBELL_BOTH_HANDS, Held.UPRIGHT),
        "Barbell back squat" to squat(rackArm, limb(225, 35), Load.BAR_BACK),
        "Barbell front squat" to Figure(
            listOf(pose(0, straight, limb(80, 290)), pose(22, limb(94, 205), limb(84, 294), head = 8)),
            load = Load.BAR_FRONT,
        ),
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
        "Dumbbell sumo squat" to Figure(
            listOf(facing(limb(158), limb(190, 200)), facing(limb(120, 184), limb(190, 200))),
            anchor = Joint.HIP,
            load = Load.DUMBBELL_BOTH_HANDS,
            held = Held.UPRIGHT,
            front = true,
        ),

        // Hinge
        "Romanian deadlift" to hinge(Load.BAR_HANDS),
        "Dumbbell Romanian deadlift" to hinge(Load.DUMBBELLS),
        "Barbell deadlift" to hinge(Load.BAR_HANDS, pose(72, limb(108, 195), limb(185), head = 52)),
        "Barbell glute bridge" to bridge(Load.BAR_HIPS),
        "Glute bridge" to bridge(Load.NONE),
        "Good morning" to Figure(
            listOf(pose(0, straight, limb(40, 285)), pose(75, hipsBack, limb(115, 0))),
        ),
        "Single-leg glute bridge" to bridge(Load.NONE, legB = limb(68)).copy(side = WorkingSide.A),
        "Single-leg Romanian deadlift" to hinge(
            Load.NONE,
            pose(82, limb(168, 186), straight, legB = limb(265), footB = 180, head = 70),
        ).copy(side = WorkingSide.A),
        "Dumbbell glute bridge" to bridge(Load.DUMBBELL_HIPS),
        "Donkey kick" to Figure(
            listOf(
                pose(79, limb(180, 270), straight, foot = 270),
                pose(79, limb(262, 355), straight, legB = limb(180, 270), foot = 265, footB = 270),
            ),
            anchor = Joint.HAND_A,
            side = WorkingSide.A,
        ),

        // Lunge
        "Dumbbell reverse lunge" to lunge(straight, Load.DUMBBELLS),
        "Split squat" to rearFootUp(straight, Load.DUMBBELLS),
        "Goblet reverse lunge" to lunge(chestArm, Load.DUMBBELL_BOTH_HANDS, Held.UPRIGHT),
        "Bodyweight reverse lunge" to lunge(hipArm, Load.NONE),
        "Step-up" to stepUp(straight, limb(170, 140), Load.NONE),
        "Rear-foot elevated split squat" to rearFootUp(hipArm, Load.NONE),
        "Jumping lunge" to Figure(
            listOf(
                pose(4, limb(90, 180), limb(215, 120), legB = lungeBack, armB = limb(150, 60), footB = 180),
                pose(0, straight, limb(180, 90), foot = 140, lift = 0.16f),
                pose(4, lungeBack, limb(150, 60), legB = limb(90, 180), armB = limb(215, 120), foot = 180, footB = 90),
                pose(0, straight, limb(180, 90), foot = 140, lift = 0.16f),
            ),
            anchor = Joint.HIP,
            clearFloor = true,
            stepMillis = 700,
        ),
        "Dumbbell step-up" to stepUp(straight, straight, Load.DUMBBELLS),
        "Lateral lunge" to Figure(
            listOf(
                facing(limb(178), limb(150, 280)),
                facing(limb(125, 180), limb(150, 280), otherLeg = limb(142), shift = 0.25f),
                facing(limb(178), limb(150, 280)),
                facing(limb(142), limb(150, 280), otherLeg = limb(125, 180), shift = -0.25f),
            ),
            anchor = Joint.HIP,
            front = true,
        ),

        // Horizontal push
        "Dumbbell floor press" to floorPress(Load.DUMBBELLS),
        "Barbell floor press" to floorPress(Load.BAR_HANDS),
        "Push-up" to pushUp(73, 87),
        "Close-grip push-up" to pushUp(73, 87, elbow = limb(262, 170)),
        "Incline push-up" to inclinePushUp(limb(230, 100)),
        "Knee push-up" to Figure(
            listOf(
                pose(59, limb(239, 290), straight, foot = 300, head = 55),
                pose(75, limb(255, 290), limb(245, 160), foot = 300, head = 70),
            ),
            anchor = Joint.KNEE_A,
            pins = hands,
        ),
        "Diamond push-up" to pushUp(73, 86, elbow = limb(262, 170)),
        "Decline push-up" to Figure(
            listOf(
                pose(92, limb(272), straight, foot = 190),
                pose(101, limb(281), limb(255, 160), foot = 190),
            ),
            holdHeight = true,
            pins = hands,
            scenery = listOf(Scenery.Box(Joint.TOE_A)),
        ),
        // Seen from above.
        "Archer push-up" to Figure(
            listOf(
                facing(limb(177), limb(135, 45)),
                facing(limb(177), limb(150, 20), otherArm = limb(100, 85), shift = 0.08f),
                facing(limb(177), limb(135, 45)),
                facing(limb(177), limb(100, 85), otherArm = limb(150, 20), shift = -0.08f),
            ),
            anchor = Joint.HIP,
            pins = hands,
            front = true,
            floor = false,
        ),

        // Vertical push
        "Barbell overhead press" to Figure(
            listOf(pose(0, straight, limb(140, 345)), pose(0, straight, limb(4, 0))),
            load = Load.BAR_HANDS,
        ),
        "Dumbbell shoulder press" to Figure(
            listOf(facing(limb(176), limb(115, 0)), facing(limb(176), limb(18, -10))),
            anchor = Joint.HIP,
            load = Load.DUMBBELLS,
            front = true,
        ),
        "Pike push-up" to Figure(
            listOf(pikeTop, pose(147, limb(223), limb(240, 130), foot = 160, head = 145)),
            pins = hands,
        ),
        "Hands-elevated pike push-up" to Figure(
            listOf(
                pose(120, limb(202), limb(125), foot = 160, head = 130),
                pose(106, limb(220), limb(240, 120), foot = 160, head = 130),
            ),
            pins = hands,
            scenery = listOf(Scenery.Box(Joint.HAND_A, shift = 0.05f)),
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
        "Arnold press" to Figure(
            listOf(
                facing(limb(176), limb(178, 350)),
                facing(limb(176), limb(100, 0)),
                facing(limb(176), limb(18, -10)),
                facing(limb(176), limb(100, 0)),
            ),
            anchor = Joint.HIP,
            load = Load.DUMBBELLS,
            front = true,
        ),

        // Horizontal pull
        "Barbell bent-over row" to row(Load.BAR_HANDS),
        "One-arm dumbbell row" to Figure(
            listOf(
                pose(74, limb(165, 188), straight, armB = limb(165), head = 65),
                pose(74, limb(165, 188), limb(275, 180), armB = limb(165), head = 65),
            ),
            load = Load.DUMBBELL_ONE_HAND,
            side = WorkingSide.A,
            scenery = listOf(Scenery.Box(Joint.HAND_B)),
        ),
        "Dumbbell bent-over row" to row(Load.DUMBBELLS),
        "Superman" to Figure(
            listOf(
                pose(90, limb(270), limb(90), foot = 270),
                pose(78, limb(281), limb(72), foot = 281, head = 74),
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
        "Prone Y raise" to Figure(
            listOf(pose(90, limb(270), limb(92), foot = 270), pose(86, limb(270), limb(68), foot = 270, head = 88)),
            anchor = Joint.HIP,
        ),
        "Table inverted row" to invertedRow(82, 70, raised = false),
        "Feet-elevated inverted row" to invertedRow(97, 85, raised = true),

        // Vertical pull
        "Dumbbell pullover" to Figure(
            listOf(pose(270, bentKnees, limb(5, 0)), pose(270, bentKnees, limb(290, 280))),
            anchor = Joint.HIP,
            load = Load.DUMBBELL_BOTH_HANDS,
            held = Held.ALONG_ARM,
        ),
        // Seen from above, lying face down.
        "Prone lat pulldown" to Figure(
            listOf(facing(limb(177), limb(22, 8)), facing(limb(177), limb(140, 5))),
            anchor = Joint.HIP,
            front = true,
            floor = false,
        ),
        "Dead hang" to hang(facing(limb(178), limb(12, 4), lift = 0.12f), front = true),
        "Scapular pull-up" to hang(
            facing(limb(178), limb(14, 6), lift = 0.12f, shrug = 0.035f),
            facing(limb(178), limb(14, 6), lift = 0.12f, shrug = -0.02f),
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
        "Hammer curl" to curl(Load.DUMBBELLS, Held.ACROSS_ARM),
        "Barbell curl" to curl(Load.BAR_HANDS),
        "Reverse curl" to curl(Load.BAR_HANDS),
        "Towel curl" to Figure(
            listOf(
                pose(5, limb(105, 190), limb(178, 150), legB = straight, armB = straight),
                pose(5, limb(60, 170), limb(178, 60), legB = straight, armB = straight),
            ),
            anchor = Joint.FOOT_B,
            load = Load.TOWEL,
            side = WorkingSide.A,
        ),
        "Underhand inverted row" to invertedRow(82, 70, raised = false),
        "Concentration curl" to Figure(
            listOf(
                pose(42, limb(95, 180), limb(168), armB = limb(170, 110)),
                pose(42, limb(95, 180), limb(168, 40), armB = limb(170, 110)),
            ),
            load = Load.DUMBBELL_ONE_HAND,
            held = Held.END_ON,
            side = WorkingSide.A,
            scenery = listOf(Scenery.Box(Joint.HIP)),
        ),
        "Cross-body hammer curl" to Figure(
            listOf(
                facing(limb(177), limb(172, 176)),
                facing(limb(177), limb(172, -42), otherArm = limb(172, 176)),
                facing(limb(177), limb(172, 176)),
                facing(limb(177), limb(172, 176), otherArm = limb(172, -42)),
            ),
            anchor = Joint.HIP,
            load = Load.DUMBBELLS,
            held = Held.END_ON,
            front = true,
        ),
        "Zottman curl" to curl(Load.DUMBBELLS),

        // Triceps
        "Overhead triceps extension" to Figure(
            listOf(pose(0, straight, limb(8, 0)), pose(0, straight, limb(8, 215))),
            load = Load.DUMBBELL_BOTH_HANDS,
            held = Held.UPRIGHT,
        ),
        "Lying triceps extension" to Figure(
            listOf(pose(270, bentKnees, limb(355)), pose(270, bentKnees, limb(350, 245))),
            anchor = Joint.HIP,
            load = Load.DUMBBELLS,
            held = Held.ACROSS_ARM,
        ),
        "Close-grip floor press" to floorPress(Load.BAR_HANDS),
        "Triceps kickback" to Figure(
            listOf(
                pose(72, hipsBack, limb(258, 180), head = 60),
                pose(72, hipsBack, limb(258), head = 60),
            ),
            load = Load.DUMBBELLS,
            held = Held.ACROSS_ARM,
        ),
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
            held = Held.END_ON,
            front = true,
        ),
        // Seen from the front, leaning toward you.
        "Rear delt fly" to Figure(
            listOf(facing(limb(176), limb(180)), facing(limb(176), limb(88, 95))),
            anchor = Joint.HIP,
            load = Load.DUMBBELLS,
            held = Held.END_ON,
            front = true,
            torsoLength = 0.3f,
        ),
        "Front raise" to Figure(
            listOf(pose(0, straight, straight), pose(0, straight, limb(90))),
            load = Load.DUMBBELLS,
            held = Held.END_ON,
        ),
        "Plank shoulder tap" to Figure(
            listOf(tallPlank, tallPlank.copy(armA = limb(200, 30)), tallPlank, tallPlank.copy(armB = limb(200, 30))),
            stepMillis = 900,
        ),
        "Arm circles" to Figure(
            listOf(
                facing(limb(177), limb(74)),
                facing(limb(177), limb(90)),
                facing(limb(177), limb(106)),
                facing(limb(177), limb(66, 114)),
            ),
            anchor = Joint.HIP,
            front = true,
            smooth = true,
            stepMillis = 350,
        ),
        "Pike shoulder tap" to Figure(
            listOf(pikeTop, pikeTop.copy(armA = limb(235, 60)), pikeTop, pikeTop.copy(armB = limb(235, 60))),
            stepMillis = 900,
        ),
        "Single-arm lateral raise" to Figure(
            listOf(facing(limb(177), limb(172)), facing(limb(177), limb(88, 92), otherArm = limb(172))),
            anchor = Joint.HIP,
            load = Load.DUMBBELL_ONE_HAND,
            held = Held.END_ON,
            side = WorkingSide.B,
            front = true,
        ),
        "Barbell upright row" to Figure(
            listOf(facing(limb(177), limb(178, 190)), facing(limb(177), limb(75, 240))),
            anchor = Joint.HIP,
            load = Load.BAR_HANDS,
            front = true,
        ),
        "Dumbbell shrug" to Figure(
            listOf(facing(limb(177), limb(174)), facing(limb(177), limb(174), shrug = 0.05f)),
            anchor = Joint.HIP,
            load = Load.DUMBBELLS,
            held = Held.END_ON,
            front = true,
        ),
        "Wall handstand hold" to Figure(
            listOf(pose(185, limb(5), limb(184), foot = 25, head = 178)),
            scenery = listOf(Scenery.Wall(Joint.TOE_A, 0.035f, height = 1.2f)),
        ),

        // Core
        "Plank" to Figure(listOf(pose(84, limb(264), limb(180, 90), foot = 180, head = 78))),
        "Russian twist" to Figure(
            listOf(
                facing(limb(40, 185), limb(158, 266)),
                facing(limb(40, 185), limb(116, 215), otherArm = limb(-129)),
                facing(limb(40, 185), limb(158, 266)),
                facing(limb(40, 185), limb(-129), otherArm = limb(116, 215)),
            ),
            anchor = Joint.HIP,
            load = Load.DUMBBELL_BOTH_HANDS,
            front = true,
            stepMillis = 800,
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
                pose(298, limb(15, 115), limb(350, 215), legB = limb(74), armB = limb(35, 265), foot = 60),
                pose(298, limb(74), limb(35, 265), legB = limb(15, 115), armB = limb(350, 215), foot = 60),
            ),
            anchor = Joint.HIP,
        ),
        "Weighted crunch" to Figure(
            listOf(pose(270, bentKnees, limb(80, 320)), pose(292, bentKnees, limb(102, 342), head = 300)),
            anchor = Joint.HIP,
            load = Load.DUMBBELL_BOTH_HANDS,
            held = Held.END_ON,
        ),
        "Barbell rollout" to Figure(
            listOf(
                pose(66, limb(180, 270), limb(172), foot = 270),
                pose(82, limb(220, 270), limb(120), foot = 270),
            ),
            anchor = Joint.KNEE_A,
            load = Load.BAR_HANDS,
        ),
        "Mountain climber" to Figure(
            listOf(
                tallPlank.copy(legA = kneeIn),
                tallPlank.copy(legA = passing, legB = passing),
                tallPlank.copy(legB = kneeIn),
                tallPlank.copy(legA = passing, legB = passing),
            ),
            anchor = Joint.HAND_A,
            smooth = true,
            clearFloor = true,
            stepMillis = 300,
        ),
        "Crunch" to Figure(
            listOf(pose(270, bentKnees, limb(330, 230)), pose(292, bentKnees, limb(352, 252), head = 298)),
            anchor = Joint.HIP,
        ),
        "Reverse crunch" to Figure(
            listOf(
                pose(270, limb(5, 95), limb(90), foot = 5),
                pose(248, limb(300, 40), limb(90), foot = 310, head = 270),
            ),
            anchor = Joint.SHOULDER,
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
        "Bear hold" to Figure(listOf(pose(85, limb(165, 282), straight, foot = 180, head = 80))),
        "Flutter kicks" to Figure(
            listOf(
                pose(278, limb(72), limb(90), legB = limb(84), foot = 60),
                pose(278, limb(84), limb(90), legB = limb(72), foot = 60),
            ),
            anchor = Joint.HIP,
            smooth = true,
            stepMillis = 350,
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
        "Single-leg calf raise" to calfRaise(hipArm, Load.NONE, legB = limb(172, 262)).copy(side = WorkingSide.A),
        "Seated calf raise" to Figure(
            listOf(pose(0, limb(90, 180), limb(165, 110)), pose(0, limb(79, 180), limb(160, 100), foot = 135)),
            anchor = Joint.HIP,
            holdHeight = true,
            scenery = listOf(Scenery.Box(Joint.HIP)),
        ),
        "Pogo hop" to Figure(
            listOf(pose(2, limb(174, 186), hipArm), pose(0, straight, hipArm, foot = 150, lift = 0.07f)),
            stepMillis = 350,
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
                pose(0, straight, limb(180, 90)),
                pose(0, straight, limb(150, 40), legB = limb(88, 180), armB = limb(205, 120)),
                pose(0, straight, limb(180, 90)),
            ),
            anchor = Joint.HIP,
            stepMillis = 550,
        ),
        "Inchworm" to Figure(
            listOf(
                standing,
                pose(150, limb(182), limb(140), head = 160),
                tallPlank,
                pose(150, limb(182), limb(140), head = 160),
            ),
        ),
        "Jumping jack" to Figure(
            listOf(facing(limb(178), limb(172)), facing(limb(154), limb(24, 8))),
            anchor = Joint.HIP,
            front = true,
            stepMillis = 550,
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
        "Squat thrust" to Figure(
            listOf(standing, crouch, tuck.copy(shift = -0.21f), tallPlank.copy(shift = -0.59f), tuck.copy(shift = -0.21f), crouch),
            clearFloor = true,
            stepMillis = 650,
        ),
        "Burpee" to Figure(
            listOf(
                standing,
                crouch,
                tuck.copy(shift = -0.21f),
                tallPlank.copy(shift = -0.59f),
                chestDown.copy(shift = -0.59f),
                tallPlank.copy(shift = -0.59f),
                tuck.copy(shift = -0.21f),
                crouch,
                pose(0, straight, limb(12, 4), foot = 150, lift = 0.16f),
            ),
            clearFloor = true,
            stepMillis = 600,
        ),
        "High knees" to Figure(
            listOf(
                pose(4, limb(80, 180), limb(210, 120), legB = limb(182), armB = limb(145, 40), footB = 130),
                pose(3, limb(180), limb(180, 90), foot = 145, lift = 0.05f),
                pose(4, limb(182), limb(145, 40), legB = limb(80, 180), armB = limb(210, 120), foot = 130, footB = 90),
                pose(3, limb(180), limb(180, 90), foot = 145, lift = 0.05f),
            ),
            anchor = Joint.HIP,
            smooth = true,
            stepMillis = 260,
        ),
        "Butt kicks" to Figure(
            listOf(
                pose(4, limb(184, 300), limb(210, 120), legB = limb(180), armB = limb(145, 40), foot = 210, footB = 120),
                pose(3, limb(180), limb(180, 90), foot = 145, lift = 0.05f),
                pose(4, limb(180), limb(145, 40), legB = limb(184, 300), armB = limb(210, 120), foot = 120, footB = 210),
                pose(3, limb(180), limb(180, 90), foot = 145, lift = 0.05f),
            ),
            anchor = Joint.HIP,
            smooth = true,
            stepMillis = 260,
        ),
    )
}
