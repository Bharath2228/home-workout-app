package com.bharath.homeforge.domain

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec(val x: Float, val y: Float) {
    operator fun plus(o: Vec) = Vec(x + o.x, y + o.y)
    operator fun minus(o: Vec) = Vec(x - o.x, y - o.y)
    operator fun times(k: Float) = Vec(x * k, y * k)
}

/**
 * A body position given as limb directions in degrees: 0 points up, 90 forward (right), 180 down, 270 back.
 * Each limb is upper part, then lower part. Side A is the near side, or the left side seen from the front.
 */
data class Pose(
    val torso: Float,
    val head: Float,
    val legA: Pair<Float, Float>,
    val legB: Pair<Float, Float>,
    val armA: Pair<Float, Float>,
    val armB: Pair<Float, Float>,
    val footA: Float,
    val footB: Float,
    val lift: Float,
    val shift: Float,
)

enum class Joint { HIP, SHOULDER, HAND_A, HAND_B, KNEE_A, FOOT_A, FOOT_B, TOE_A }

enum class Load { NONE, DUMBBELLS, DUMBBELL_ONE_HAND, DUMBBELL_BOTH_HANDS, BAR_HANDS, BAR_BACK, BAR_HIPS }

sealed interface Scenery {
    /** Something solid under [joint] to stand, sit or lean on. */
    data class Box(val joint: Joint, val width: Float = 0.22f) : Scenery
    data class Table(val joint: Joint) : Scenery
    data class Wall(val joint: Joint, val offset: Float) : Scenery
    data object PullUpBar : Scenery
}

/**
 * Key positions that play in a loop. [anchor] stays put sideways; with [holdHeight] it also keeps its height,
 * for moves that hang or start on a box. [pins] are hands and feet that must not slide.
 */
data class Figure(
    val poses: List<Pose>,
    val anchor: Joint = Joint.FOOT_A,
    val holdHeight: Boolean = false,
    val pins: Set<Joint> = emptySet(),
    val load: Load = Load.NONE,
    val scenery: List<Scenery> = emptyList(),
    val front: Boolean = false,
    val floor: Boolean = true,
)

enum class InkRole { BODY, BODY_FAR, WORKING, WEIGHT, SCENERY }

sealed interface Ink {
    val role: InkRole

    data class Stroke(val from: Vec, val to: Vec, val width: Float, override val role: InkRole) : Ink
    data class Dot(val center: Vec, val radius: Float, override val role: InkRole) : Ink
}

data class FigureBounds(val left: Float, val bottom: Float, val right: Float, val top: Float)

/** Turns a [Figure] into lines and dots. One unit is roughly the height of a standing person; y points up. */
class FigureRenderer(private val figure: Figure, private val movement: Movement) {

    private class Body(
        val hip: Vec, val shoulder: Vec, val head: Vec,
        val hipA: Vec, val hipB: Vec, val shoulderA: Vec, val shoulderB: Vec,
        val kneeA: Vec, val kneeB: Vec, val footA: Vec, val footB: Vec, val toeA: Vec, val toeB: Vec,
        val elbowA: Vec, val elbowB: Vec, val handA: Vec, val handB: Vec,
    ) {
        fun at(joint: Joint): Vec = when (joint) {
            Joint.HIP -> hip
            Joint.SHOULDER -> shoulder
            Joint.HAND_A -> handA
            Joint.HAND_B -> handB
            Joint.KNEE_A -> kneeA
            Joint.FOOT_A -> footA
            Joint.FOOT_B -> footB
            Joint.TOE_A -> toeA
        }

        fun lowest(): Float = listOf(hip, shoulder, kneeA, kneeB, footA, footB, toeA, toeB, elbowA, elbowB, handA, handB).minOf { it.y }

        fun moved(d: Vec) = Body(
            hip + d, shoulder + d, head + d, hipA + d, hipB + d, shoulderA + d, shoulderB + d, kneeA + d, kneeB + d,
            footA + d, footB + d, toeA + d, toeB + d, elbowA + d, elbowB + d, handA + d, handB + d,
        )

        fun with(
            kneeA: Vec = this.kneeA, footA: Vec = this.footA, kneeB: Vec = this.kneeB, footB: Vec = this.footB,
            elbowA: Vec = this.elbowA, handA: Vec = this.handA, elbowB: Vec = this.elbowB, handB: Vec = this.handB,
        ) = Body(
            hip, shoulder, head, hipA, hipB, shoulderA, shoulderB, kneeA, kneeB, footA, footB,
            toeA + (footA - this.footA), toeB + (footB - this.footB), elbowA, elbowB, handA, handB,
        )
    }

    private val base: Body = grounded(build(figure.poses.first()), figure.poses.first().lift)

    val isStill: Boolean = figure.poses.size == 1

    /** Everything ever drawn, so the picture doesn't resize while it moves. */
    val bounds: FigureBounds = run {
        val ink = (0..(figure.poses.size * SAMPLES)).flatMap { frame(it / (figure.poses.size * SAMPLES).toFloat(), withFloor = false) }
        val boxes = ink.map {
            when (it) {
                is Ink.Dot -> FigureBounds(it.center.x - it.radius, it.center.y - it.radius, it.center.x + it.radius, it.center.y + it.radius)
                is Ink.Stroke -> FigureBounds(
                    minOf(it.from.x, it.to.x) - it.width / 2, minOf(it.from.y, it.to.y) - it.width / 2,
                    maxOf(it.from.x, it.to.x) + it.width / 2, maxOf(it.from.y, it.to.y) + it.width / 2,
                )
            }
        }
        val left = boxes.minOf { it.left }
        val right = boxes.maxOf { it.right }
        val spare = maxOf(0f, MIN_WIDTH - (right - left)) / 2
        FigureBounds(left - spare, minOf(boxes.minOf { it.bottom }, -LIMB), right + spare, boxes.maxOf { it.top })
    }

    /** The clearest single picture of the exercise: the working position. */
    fun still(): List<Ink> = frame(if (isStill) 0f else 1f / figure.poses.size)

    /** [time] runs from 0 to 1 over the whole loop. */
    fun frame(time: Float, withFloor: Boolean = true): List<Ink> {
        val count = figure.poses.size
        val position = (time.coerceIn(0f, 1f) * count) % count
        val index = position.toInt()
        val pose = mix(figure.poses[index], figure.poses[(index + 1) % count], ease(position - index))
        val built = build(pose)
        var body = if (figure.holdHeight) {
            built.moved(Vec(0f, base.at(figure.anchor).y - built.at(figure.anchor).y + pose.lift - figure.poses.first().lift))
        } else {
            grounded(built, pose.lift)
        }
        body = body.moved(Vec(base.at(figure.anchor).x - body.at(figure.anchor).x + pose.shift, 0f))
        return draw(pin(body), withFloor)
    }

    private fun grounded(body: Body, lift: Float) = body.moved(Vec(0f, lift - body.lowest()))

    private fun build(p: Pose): Body {
        val hip = Vec(0f, 0f)
        val shoulder = hip + dir(p.torso) * TORSO
        val hipGap = if (figure.front) HIP_HALF else 0f
        val shoulderGap = if (figure.front) SHOULDER_HALF else 0f
        val across = dir(p.torso + 90f)
        val hipA = hip - across * hipGap
        val hipB = hip + across * hipGap
        val shoulderA = shoulder - across * shoulderGap
        val shoulderB = shoulder + across * shoulderGap
        val kneeA = hipA + dir(p.legA.first) * THIGH
        val kneeB = hipB + dir(p.legB.first) * THIGH
        val footA = kneeA + dir(p.legA.second) * SHIN
        val footB = kneeB + dir(p.legB.second) * SHIN
        val elbowA = shoulderA + dir(p.armA.first) * UPPER_ARM
        val elbowB = shoulderB + dir(p.armB.first) * UPPER_ARM
        val toe = if (figure.front) FOOT * 0.6f else FOOT
        return Body(
            hip, shoulder, shoulder + dir(p.head) * NECK, hipA, hipB, shoulderA, shoulderB, kneeA, kneeB, footA, footB,
            footA + dir(p.footA) * toe, footB + dir(p.footB) * toe, elbowA, elbowB,
            elbowA + dir(p.armA.second) * FOREARM, elbowB + dir(p.armB.second) * FOREARM,
        )
    }

    private fun pin(body: Body): Body {
        var b = body
        figure.pins.forEach { joint ->
            val target = base.at(joint)
            b = when (joint) {
                Joint.HAND_A -> bend(b.shoulderA, target, UPPER_ARM, FOREARM, b.elbowA).let { b.with(elbowA = it.first, handA = it.second) }
                Joint.HAND_B -> bend(b.shoulderB, target, UPPER_ARM, FOREARM, b.elbowB).let { b.with(elbowB = it.first, handB = it.second) }
                Joint.FOOT_A -> bend(b.hipA, target, THIGH, SHIN, b.kneeA).let { b.with(kneeA = it.first, footA = it.second) }
                Joint.FOOT_B -> bend(b.hipB, target, THIGH, SHIN, b.kneeB).let { b.with(kneeB = it.first, footB = it.second) }
                else -> b
            }
        }
        return b
    }

    /** Places the middle joint of a two-part limb so its end reaches [target], bending the way [hint] does. */
    private fun bend(root: Vec, target: Vec, upper: Float, lower: Float, hint: Vec): Pair<Vec, Vec> {
        val gap = target - root
        val raw = hypot(gap.x, gap.y).coerceAtLeast(1e-4f)
        val length = raw.coerceIn(abs(upper - lower) + 1e-3f, upper + lower - 1e-3f)
        val unit = gap * (1f / raw)
        val along = (upper * upper - lower * lower + length * length) / (2 * length)
        val aside = sqrt((upper * upper - along * along).coerceAtLeast(0f))
        val middle = root + unit * along
        val side = Vec(-unit.y, unit.x) * aside
        val options = listOf(middle + side, middle - side)
        return options.minBy { hypot(it.x - hint.x, it.y - hint.y) } to root + unit * length
    }

    private fun draw(b: Body, withFloor: Boolean): List<Ink> = buildList {
        val working = workingParts(movement)
        fun role(part: Part, far: Boolean) = when {
            part in working -> InkRole.WORKING
            far -> InkRole.BODY_FAR
            else -> InkRole.BODY
        }
        fun limb(from: Vec, to: Vec, part: Part, far: Boolean = false) = add(Ink.Stroke(from, to, LIMB, role(part, far)))

        figure.scenery.forEach { addScenery(it) }
        if (withFloor && figure.floor) {
            add(Ink.Stroke(Vec(bounds.left, -LIMB / 2 - LINE), Vec(bounds.right, -LIMB / 2 - LINE), LINE, InkRole.SCENERY))
        }
        // A bar on the back or hips sits behind the body, or it would hide the head.
        val loadBehind = figure.load == Load.BAR_BACK || figure.load == Load.BAR_HIPS
        if (loadBehind) addLoad(b)
        val farLimbs = !figure.front
        limb(b.hipB, b.kneeB, Part.THIGH, farLimbs)
        limb(b.kneeB, b.footB, Part.SHIN, farLimbs)
        limb(b.footB, b.toeB, Part.FOOT, farLimbs)
        limb(b.shoulderB, b.elbowB, Part.UPPER_ARM, farLimbs)
        limb(b.elbowB, b.handB, Part.FOREARM, farLimbs)
        if (figure.front) {
            add(Ink.Stroke(b.shoulderA, b.shoulderB, LIMB, role(Part.SHOULDERS, false)))
            add(Ink.Stroke(b.hipA, b.hipB, LIMB, role(Part.TORSO, false)))
            add(Ink.Stroke(b.shoulder, b.hip, LIMB * 2.6f, role(Part.TORSO, false)))
        } else {
            add(Ink.Stroke(b.shoulder, b.hip, LIMB * 1.5f, role(Part.TORSO, false)))
        }
        limb(b.hipA, b.kneeA, Part.THIGH)
        limb(b.kneeA, b.footA, Part.SHIN)
        limb(b.footA, b.toeA, Part.FOOT)
        add(Ink.Dot(b.head, HEAD, InkRole.BODY))
        if (!loadBehind) addLoad(b)
        limb(b.shoulderA, b.elbowA, Part.UPPER_ARM)
        limb(b.elbowA, b.handA, Part.FOREARM)
    }

    private fun MutableList<Ink>.addScenery(item: Scenery) {
        fun line(from: Vec, to: Vec, width: Float = 0.022f) = add(Ink.Stroke(from, to, width, InkRole.SCENERY))
        when (item) {
            is Scenery.Box -> {
                val at = base.at(item.joint)
                val top = at.y - LIMB / 2 - 0.011f
                val half = item.width / 2
                line(Vec(at.x - half, top), Vec(at.x + half, top))
                line(Vec(at.x - half + 0.02f, top), Vec(at.x - half + 0.02f, 0f))
                line(Vec(at.x + half - 0.02f, top), Vec(at.x + half - 0.02f, 0f))
            }
            is Scenery.Table -> {
                val at = base.at(item.joint)
                line(Vec(at.x - 0.03f, at.y), Vec(at.x + 0.36f, at.y))
                line(Vec(at.x + 0.34f, at.y), Vec(at.x + 0.34f, 0f))
            }
            is Scenery.Wall -> {
                val x = base.at(item.joint).x + item.offset
                line(Vec(x, 0f), Vec(x, 0.95f))
            }
            Scenery.PullUpBar -> {
                val at = base.at(Joint.HAND_B)
                if (figure.front) line(Vec(-0.36f, at.y), Vec(0.36f, at.y)) else add(Ink.Dot(at, 0.022f, InkRole.SCENERY))
            }
        }
    }

    private fun MutableList<Ink>.addLoad(b: Body) {
        fun dumbbell(at: Vec) {
            add(Ink.Stroke(at - Vec(0.05f, 0f), at + Vec(0.05f, 0f), 0.018f, InkRole.WEIGHT))
            listOf(-0.05f, 0.05f).forEach {
                add(Ink.Stroke(at + Vec(it, -0.022f), at + Vec(it, 0.022f), 0.034f, InkRole.WEIGHT))
            }
        }
        fun barbell(at: Vec) {
            if (figure.front) {
                add(Ink.Stroke(at - Vec(0.36f, 0f), at + Vec(0.36f, 0f), 0.016f, InkRole.WEIGHT))
                listOf(-0.3f, 0.3f).forEach { add(Ink.Stroke(at + Vec(it, -0.08f), at + Vec(it, 0.08f), 0.04f, InkRole.WEIGHT)) }
            } else {
                add(Ink.Dot(at, 0.085f, InkRole.WEIGHT))
            }
        }
        val between = (b.handA + b.handB) * 0.5f
        when (figure.load) {
            Load.NONE -> Unit
            Load.DUMBBELLS -> {
                dumbbell(b.handB)
                dumbbell(b.handA)
            }
            Load.DUMBBELL_ONE_HAND -> dumbbell(if (figure.front) b.handB else b.handA)
            Load.DUMBBELL_BOTH_HANDS -> dumbbell(between)
            Load.BAR_HANDS -> barbell(between)
            Load.BAR_BACK -> barbell(b.shoulder + Vec(-0.035f, 0.02f))
            Load.BAR_HIPS -> barbell(b.hip + Vec(0f, 0.09f))
        }
    }

    private enum class Part { TORSO, SHOULDERS, THIGH, SHIN, FOOT, UPPER_ARM, FOREARM }

    private fun workingParts(movement: Movement): Set<Part> = when (movement) {
        Movement.SQUAT, Movement.HINGE, Movement.LUNGE -> setOf(Part.THIGH)
        Movement.HORIZONTAL_PUSH, Movement.VERTICAL_PUSH, Movement.TRICEP, Movement.BICEP -> setOf(Part.UPPER_ARM)
        Movement.HORIZONTAL_PULL, Movement.VERTICAL_PULL, Movement.CORE -> setOf(Part.TORSO)
        Movement.SHOULDER_ISOLATION -> setOf(Part.UPPER_ARM, Part.SHOULDERS)
        Movement.CALF -> setOf(Part.SHIN)
        Movement.CONDITIONING -> emptySet()
    }

    private companion object {
        const val TORSO = 0.30f
        const val NECK = 0.115f
        const val HEAD = 0.058f
        const val THIGH = 0.24f
        const val SHIN = 0.24f
        const val FOOT = 0.075f
        const val UPPER_ARM = 0.15f
        const val FOREARM = 0.14f
        const val HIP_HALF = 0.045f
        const val SHOULDER_HALF = 0.085f
        const val LIMB = 0.05f
        const val LINE = 0.012f
        const val SAMPLES = 6
        const val MIN_WIDTH = 0.6f

        fun dir(degrees: Float): Vec {
            val r = Math.toRadians(degrees.toDouble())
            return Vec(sin(r).toFloat(), cos(r).toFloat())
        }

        /** Moves most of the way in the middle of each step, so both ends read as a pause. */
        fun ease(t: Float): Float {
            val u = ((t - 0.12f) / 0.76f).coerceIn(0f, 1f)
            return u * u * (3 - 2 * u)
        }

        fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

        /** Turns the short way round. */
        fun turn(a: Float, b: Float, t: Float): Float {
            val difference = ((b - a) % 360f + 540f) % 360f - 180f
            return a + difference * t
        }

        fun turn(a: Pair<Float, Float>, b: Pair<Float, Float>, t: Float) = turn(a.first, b.first, t) to turn(a.second, b.second, t)

        fun mix(a: Pose, b: Pose, t: Float) = Pose(
            turn(a.torso, b.torso, t), turn(a.head, b.head, t), turn(a.legA, b.legA, t), turn(a.legB, b.legB, t),
            turn(a.armA, b.armA, t), turn(a.armB, b.armB, t), turn(a.footA, b.footA, t), turn(a.footB, b.footB, t),
            mix(a.lift, b.lift, t), mix(a.shift, b.shift, t),
        )
    }
}
