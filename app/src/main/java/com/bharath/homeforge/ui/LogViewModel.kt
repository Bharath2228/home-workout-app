package com.bharath.homeforge.ui

import kotlinx.coroutines.flow.map
import com.bharath.homeforge.data.pastResults
import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bharath.homeforge.data.ActiveExerciseSnapshot
import com.bharath.homeforge.data.ActiveSetSnapshot
import com.bharath.homeforge.data.ActiveWorkoutSnapshot
import com.bharath.homeforge.data.ActiveWorkoutStore
import com.bharath.homeforge.data.CustomWorkoutRepository
import com.bharath.homeforge.data.EquipmentRepository
import com.bharath.homeforge.data.HealthSync
import com.bharath.homeforge.data.HomeForgeDatabase
import com.bharath.homeforge.data.LoggedSet
import com.bharath.homeforge.data.Measurement
import com.bharath.homeforge.data.RotationRepository
import com.bharath.homeforge.data.SwapRepository
import com.bharath.homeforge.data.UserPrefsRepository
import com.bharath.homeforge.data.WorkoutSession
import com.bharath.homeforge.data.UserPrefs
import com.bharath.homeforge.data.observeLevelStatus
import com.bharath.homeforge.data.observeReadiness
import com.bharath.homeforge.data.observeSchedule
import com.bharath.homeforge.domain.Adaptation
import com.bharath.homeforge.domain.CalorieEstimator
import com.bharath.homeforge.domain.Circuit
import com.bharath.homeforge.domain.CustomWorkout
import com.bharath.homeforge.domain.Difficulty
import com.bharath.homeforge.domain.Effort
import com.bharath.homeforge.domain.Equipment
import com.bharath.homeforge.domain.Exercise
import com.bharath.homeforge.domain.ExerciseLibrary
import com.bharath.homeforge.domain.GeneralWarmUp
import com.bharath.homeforge.domain.Goal
import com.bharath.homeforge.domain.GoalProfile
import com.bharath.homeforge.domain.Level
import com.bharath.homeforge.domain.LevelStatus
import com.bharath.homeforge.domain.MeasurementType
import com.bharath.homeforge.domain.Movement
import com.bharath.homeforge.domain.PersonalRecords
import com.bharath.homeforge.domain.PlannedExercise
import com.bharath.homeforge.domain.Routine
import com.bharath.homeforge.domain.RoutineGenerator
import com.bharath.homeforge.domain.ScheduleResult
import com.bharath.homeforge.domain.SetResult
import com.bharath.homeforge.domain.Split
import com.bharath.homeforge.domain.WarmUpMove
import com.bharath.homeforge.domain.WarmUpSet
import com.bharath.homeforge.domain.WorkoutShaper
import com.bharath.homeforge.reminders.RestTimerNotifier
import com.bharath.homeforge.widget.NextWorkoutWidget
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.ceil
import kotlin.math.roundToInt

class SetDraft(weight: String, reps: String, difficulty: Difficulty? = null) {
    var weight by mutableStateOf(weight)
    var reps by mutableStateOf(reps)
    var done by mutableStateOf(false)
    var difficulty by mutableStateOf(difficulty)
}

class ExerciseDraft(
    val id: Int,
    val planned: PlannedExercise,
    val lastText: String?,
    val note: String?,
    sets: List<SetDraft>,
    /** Sets already done of the exercise this one replaced, so circuits and supersets carry on in step. */
    val setsBefore: Int = 0,
) {
    val sets = mutableStateListOf<SetDraft>().apply { addAll(sets) }

    /** True when this exercise is paired with the next one as a superset: no rest between them. */
    var isSuperset by mutableStateOf(false)

    val setsDone: Int get() = setsBefore + sets.count { it.done }
}

class WorkoutDraft(
    val split: Split,
    val dayIndex: Int,
    val startedAt: Long,
    val warmUpMoves: List<WarmUpMove>,
    /** The name of a workout you made yourself. */
    val title: String? = null,
    /** One set of each exercise in turn, round after round. */
    val circuit: Boolean = false,
) {
    val name: String get() = title ?: split.dayNames[dayIndex]

    val exercises = mutableStateListOf<ExerciseDraft>()
    val warmUpDone = mutableStateListOf<Boolean>().apply { addAll(List(warmUpMoves.size) { false }) }
    var nextId = 0

    var pausedAt by mutableStateOf<Long?>(null)
    var pausedMs by mutableStateOf(0L)

    /** Seconds the workout has actually been running, not counting paused time. */
    fun elapsedSeconds(now: Long): Long = elapsedMs(now) / 1000

    /** How far into the workout the last set was ticked, not counting paused time. */
    var lastSetMs = 0L

    fun markSetDone(now: Long) {
        lastSetMs = elapsedMs(now)
    }

    private fun elapsedMs(now: Long): Long = (pausedAt ?: now) - startedAt - pausedMs

    /** The length to save. A workout left open long after its last set ends shortly after that set. */
    fun lengthMs(now: Long): Long {
        val elapsed = elapsedMs(now).coerceAtLeast(0)
        return if (lastSetMs > 0 && elapsed - lastSetMs > FORGOTTEN_MS) lastSetMs + WIND_DOWN_MS else elapsed
    }

    val totalSets: Int get() = exercises.sumOf { it.sets.size }
    val doneSets: Int get() = exercises.sumOf { e -> e.sets.count { it.done } }

    /** The exercise of every finished set. */
    val doneExerciseNames: List<String> get() = exercises.flatMap { e -> e.sets.filter { it.done }.map { e.planned.exercise.name } }

    /** Total weight moved in finished sets. Bodyweight exercises don't add to it. */
    val volumeKg: Double
        get() = exercises.filter { it.planned.exercise.rig != null }.sumOf { e ->
            e.sets.filter { it.done }.sumOf { ExerciseLibrary.liftedKg(e.planned.exercise.name, parseDecimal(it.weight), it.reps.toIntOrNull() ?: 0) }
        }

    /** The exercise to do now: the first unfinished one, or in a circuit the one furthest behind. */
    val current: ExerciseDraft?
        get() = if (circuit) {
            Circuit.next(doneCounts, setCounts)?.let { exercises[it] }
        } else {
            var index = exercises.indexOfFirst { e -> e.sets.any { !it.done } }
            // In a superset, its partner goes next once this one is a set ahead.
            while (index in 0 until exercises.lastIndex && exercises[index].isSuperset &&
                doneCounts[index] > doneCounts[index + 1] && doneCounts[index + 1] < setCounts[index + 1]
            ) {
                index++
            }
            exercises.getOrNull(index)
        }

    private val doneCounts get() = exercises.map { it.setsDone }
    private val setCounts get() = exercises.map { it.setsBefore + it.sets.size }

    /**
     * Puts [new] in the place of [old]. Sets already ticked stay, as their own exercise, ahead of the superset
     * [old] was in so the pair stays together.
     */
    fun swap(old: ExerciseDraft, new: ExerciseDraft) {
        val index = exercises.indexOf(old)
        if (index < 0) return
        new.isSuperset = old.isSuperset
        exercises[index] = new
        val done = old.sets.filter { it.done }
        if (done.isEmpty()) return
        var start = index
        while (start > 0 && exercises[start - 1].isSuperset) start--
        exercises.add(start, ExerciseDraft(old.id, old.planned.copy(sets = done.size), old.lastText, old.note, done, old.setsBefore))
    }

    val rounds: Int get() = setCounts.maxOrNull() ?: 0
    val round: Int get() = (current?.setsDone ?: (rounds - 1)) + 1

    /** How long to rest after a set of [exercise] that was just ticked. */
    fun restAfter(exercise: ExerciseDraft): Int = when {
        current == null -> 0
        circuit -> Circuit.restSeconds(doneCounts, setCounts, exercise.setsDone)
        // Only while the partner is really next: it may be finished, moved or removed.
        exercise.isSuperset && current === exercises.getOrNull(exercises.indexOf(exercise) + 1) -> 0
        else -> exercise.planned.restSeconds
    }

    private companion object {
        const val FORGOTTEN_MS = 20 * 60_000L
        const val WIND_DOWN_MS = 60_000L
    }
}

class LogViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = HomeForgeDatabase.get(app).workoutDao()
    private val health = HealthSync(app, dao)
    private val equipmentRepo = EquipmentRepository.get(app)
    private val swapRepo = SwapRepository.get(app)
    private val rotationRepo = RotationRepository.get(app)
    private val userPrefsRepo = UserPrefsRepository.get(app)
    private val activeWorkoutStore = ActiveWorkoutStore.get(app)
    private val customRepo = CustomWorkoutRepository.get(app)
    private val voice = VoiceCoach.get(app)

    val equipment: StateFlow<Equipment> = equipmentRepo.equipment

    val userPrefs: StateFlow<UserPrefs> = userPrefsRepo.userPrefs

    val schedule: StateFlow<ScheduleResult> = dao
        .observeSchedule(userPrefsRepo.userPrefs)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScheduleResult.Empty)

    val levelStatus: StateFlow<LevelStatus> = dao
        .observeLevelStatus(userPrefsRepo.userPrefs)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LevelStatus.Initial)

    private var level = Level.INTERMEDIATE

    /** Results by exercise, so Today shows the numbers the workout will start with. */
    val past: StateFlow<Map<String, List<List<SetResult>>>> = dao.observeAllSets().map(::pastResults)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val swaps = swapRepo.swaps
    val rotation = rotationRepo.rotation

    val customWorkouts: StateFlow<List<CustomWorkout>> = customRepo.workouts

    val sessions: StateFlow<List<WorkoutSession>> = dao.observeSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val measurements: StateFlow<List<Measurement>> = dao.observeMeasurements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Rough calories for finished sets, or null until a body weight is saved. */
    fun kcalFor(setExercises: List<String>, minutes: Double): Int? =
        health.bodyWeightKg?.let { CalorieEstimator.forWorkout(it, minutes, setExercises).roundToInt() }

    fun addWeight(kg: Double) {
        // Also stores the weight for calorie estimates and sends it to Health Connect when connected.
        viewModelScope.launch { runCatching { health.saveBodyWeight(kg) } }
    }

    /** Starts measuring progress from [currentKg]. [useWeightLossPlan] also switches the training goal. */
    fun setWeightTarget(currentKg: Double, targetKg: Double, heightCm: Double?, useWeightLossPlan: Boolean) {
        val prefs = userPrefsRepo.userPrefs.value
        val sameTarget = prefs.targetWeightKg == targetKg && prefs.startWeightKg != null
        if (measurements.value.lastOrNull { it.type == MeasurementType.BODY_WEIGHT.name }?.value != currentKg) addWeight(currentKg)
        userPrefsRepo.update {
            it.copy(
                startWeightKg = if (sameTarget) it.startWeightKg else currentKg,
                targetWeightKg = targetKg,
                heightCm = heightCm,
                goal = if (useWeightLossPlan) Goal.WEIGHT_LOSS else it.goal,
            )
        }
    }

    fun clearWeightTarget() = userPrefsRepo.update { it.copy(startWeightKg = null, targetWeightKg = null) }

    /** The workout [start] would build, before weights are adapted to your history. */
    fun routineFor(split: Split, dayIndex: Int, level: Level): Routine {
        val prefs = userPrefsRepo.userPrefs.value
        return RoutineGenerator.generate(
            split,
            dayIndex,
            equipmentRepo.equipment.value,
            SwapRepository.offsetsFor(swapRepo.swaps.value, split, dayIndex),
            rotationRepo.rotation.value.block(),
            prefs.goal,
            level,
            prefs.noEquipment,
            prefs.pullUpBar,
        )
    }

    fun customRoutine(workout: CustomWorkout, level: Level): Routine =
        workout.toRoutine(equipmentRepo.equipment.value, userPrefsRepo.userPrefs.value.goal, level)

    fun setNoEquipment(value: Boolean) = userPrefsRepo.update { it.copy(noEquipment = value) }

    fun setCircuit(value: Boolean) = userPrefsRepo.update { it.copy(circuit = value) }

    val warnings: StateFlow<List<String>> = dao.observeReadiness()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var workout by mutableStateOf<WorkoutDraft?>(null)
        private set

    init {
        workout = restoreActiveWorkout()
        // Keeps the home screen widget right after a workout, a deleted session or a change of plan.
        viewModelScope.launch {
            combine(dao.observeSchedule(userPrefsRepo.userPrefs), dao.observeSessions()) { _, _ -> }
                .collect { NextWorkoutWidget.refresh(app) }
        }
    }

    var message by mutableStateOf<String?>(null)
        private set

    var completedSummary by mutableStateOf<WorkoutSummary?>(null)
        private set

    fun dismissSummary() {
        completedSummary = null
    }

    var restRemaining by mutableIntStateOf(0)
        private set

    private var restEndsAt = 0L
    private var restJob: Job? = null
    private var pausedRestRemaining: Int? = null

    fun pause() {
        val draft = workout ?: return
        if (draft.pausedAt != null) return
        stopWork()
        voice.stop()
        draft.pausedAt = System.currentTimeMillis()
        if (restRemaining > 0) {
            pausedRestRemaining = restRemaining
            restJob?.cancel()
            RestTimerNotifier.unschedule(getApplication())
        }
        persistActiveWorkout()
    }

    fun resume() {
        val draft = workout ?: return
        val pausedAt = draft.pausedAt ?: return
        draft.pausedMs += System.currentTimeMillis() - pausedAt
        draft.pausedAt = null
        pausedRestRemaining?.let {
            startRest(it)
            pausedRestRemaining = null
        }
        persistActiveWorkout()
    }

    /** [minutes] shortens the workout to fit; null does all of it. */
    fun start(split: Split, dayIndex: Int, minutes: Int? = null) = begin(null, minutes) { routineFor(split, dayIndex, it) }

    fun startCustom(workout: CustomWorkout, minutes: Int? = null) = begin(workout.name, minutes) { customRoutine(workout, it) }

    /** Starts whatever the plan has next, for the home screen widget. Does nothing while a workout is running. */
    fun startNext() {
        if (workout != null) return
        viewModelScope.launch {
            val next = dao.observeSchedule(userPrefsRepo.userPrefs).first().nextDayIndex
            if (workout == null) start(userPrefsRepo.userPrefs.value.program, next)
        }
    }

    private fun begin(title: String?, minutes: Int?, routineAt: (Level) -> Routine) {
        viewModelScope.launch {
            message = null
            level = dao.observeLevelStatus(userPrefsRepo.userPrefs).first().level
            val circuit = userPrefsRepo.userPrefs.value.circuit
            val routine = WorkoutShaper.shape(routineAt(level), minutes, circuit)
            val movements = routine.items.map { it.exercise.movement }.toSet()
            val draft = WorkoutDraft(
                routine.split, routine.dayIndex, System.currentTimeMillis(), GeneralWarmUp.movesFor(movements), title, circuit,
            )
            routine.items.forEach {
                draft.exercises += buildExercise(draft, it.exercise, it.sets, it.reps, it.restSeconds)
            }
            workout = draft
            persistActiveWorkout()
        }
    }

    fun toggleWarmUp(index: Int) {
        val list = workout?.warmUpDone ?: return
        if (index in list.indices) list[index] = !list[index]
        persistActiveWorkout()
    }

    fun tickAllWarmUp() {
        val list = workout?.warmUpDone ?: return
        list.indices.forEach { list[it] = true }
        persistActiveWorkout()
    }

    fun toggleSuperset(exercise: ExerciseDraft) {
        exercise.isSuperset = !exercise.isSuperset
        persistActiveWorkout()
    }

    /** Called when a set is ticked done. A superset-linked exercise skips the rest until its partner finishes. */
    fun setDone(exercise: ExerciseDraft) {
        val draft = workout ?: return
        // Ticked by hand while a countdown was still running.
        if (workSet != null) stopWork()
        // Finishing a set means you are training again. The rest from before the pause is over.
        if (draft.pausedAt != null) {
            pausedRestRemaining = null
            restRemaining = 0
            resume()
        }
        draft.markSetDone(System.currentTimeMillis())
        val next = draft.current
        val rest = draft.restAfter(exercise)
        when {
            next == null -> {
                skipRest()
                say("That was the last set. Well done.")
            }
            rest > 0 -> {
                startRest(rest)
                // Too short a rest for a warning at ten seconds, so name the next exercise right away.
                if (rest < REST_WARNING_FROM && restRemaining > 0) say("Next, ${next.planned.exercise.name}.")
            }
            else -> say("Now ${next.planned.exercise.name}.")
        }
        persistActiveWorkout()
    }

    fun addExercise(exercise: Exercise) {
        val draft = workout ?: return
        viewModelScope.launch {
            // Not known yet if the workout was restored after the app was closed.
            level = dao.observeLevelStatus(userPrefsRepo.userPrefs).first().level
            val reps = if (exercise.timed) {
                30..45
            } else {
                GoalProfile.reps(userPrefsRepo.userPrefs.value.goal, exercise.movement, 8..12, false)
            }
            draft.exercises += buildExercise(draft, exercise, level.setsFor(3), reps)
            persistActiveWorkout()
        }
    }

    /** Does [exercise] instead of what is left of [old], in this workout only. */
    fun swapExercise(old: ExerciseDraft, exercise: Exercise) {
        val draft = workout ?: return
        viewModelScope.launch {
            level = dao.observeLevelStatus(userPrefsRepo.userPrefs).first().level
            val reps = when {
                exercise.timed -> 30..45
                // Weights keep the reps the plan has for this place. Bodyweight targets have grown with you.
                exercise.rig != null && old.planned.exercise.rig != null -> old.planned.reps
                else -> {
                    val base = if (exercise.movement == Movement.CORE || exercise.movement == Movement.CONDITIONING) 10..15 else 8..12
                    GoalProfile.reps(userPrefsRepo.userPrefs.value.goal, exercise.movement, base, false)
                }
            }
            val left = old.sets.count { !it.done }
            if (left == 0) return@launch
            val new = buildExercise(
                draft, exercise, left.coerceAtMost(old.planned.sets), reps, old.planned.restSeconds, old.setsDone,
            )
            if (workSet in old.sets) stopWork()
            draft.swap(old, new)
            // The notification at the end of a rest names the next exercise.
            if (restRemaining > 0 && draft.pausedAt == null) scheduleRestAlarm()
            persistActiveWorkout()
        }
    }

    fun moveExercise(index: Int, delta: Int) {
        val list = workout?.exercises ?: return
        val target = index + delta
        if (index !in list.indices || target !in list.indices) return
        list.add(target, list.removeAt(index))
        persistActiveWorkout()
    }

    fun removeExercise(index: Int) {
        val list = workout?.exercises ?: return
        if (index !in list.indices) return
        if (workSet in list[index].sets) stopWork()
        list.removeAt(index)
        persistActiveWorkout()
    }

    fun addSet(exercise: ExerciseDraft) {
        val last = exercise.sets.lastOrNull()
        exercise.sets += SetDraft(last?.weight.orEmpty(), last?.reps ?: "10")
        persistActiveWorkout()
    }

    fun removeLastSet(exercise: ExerciseDraft) {
        if (exercise.sets.size <= 1) return
        if (workSet == exercise.sets.last()) stopWork()
        exercise.sets.removeAt(exercise.sets.lastIndex)
        persistActiveWorkout()
    }

    fun addWarmUpSets(exercise: ExerciseDraft, warmUps: List<WarmUpSet>) {
        val newSets = warmUps.map {
            SetDraft(weight = formatKg(it.weightKg), reps = it.reps.toString())
        }
        exercise.sets.addAll(0, newSets)
        persistActiveWorkout()
    }

    /** The timed set being counted down right now, such as a plank. */
    var workSet by mutableStateOf<SetDraft?>(null)
        private set

    var workRemaining by mutableIntStateOf(0)
        private set

    /** True during the few seconds given to get into position. */
    var workPreparing by mutableStateOf(false)
        private set

    /** 1 or 2 while a timed set is done once per side, otherwise 0. */
    var workSide by mutableIntStateOf(0)
        private set

    private var workJob: Job? = null

    /** Counts a timed set down, ticks it done at zero and starts the rest. */
    fun startWork(exercise: ExerciseDraft, set: SetDraft) {
        val seconds = set.reps.toIntOrNull()?.takeIf { it in 1..3600 } ?: return
        if (workout?.pausedAt != null) return
        skipRest()
        stopWork()
        workSet = set
        workJob = viewModelScope.launch {
            val sides = if (exercise.planned.exercise.eachSide) 2 else 1
            repeat(sides) { side ->
                workSide = if (sides > 1) side + 1 else 0
                workPreparing = true
                if (side == 0) {
                    say("${exercise.planned.exercise.name}, $seconds seconds${if (sides > 1) " each side" else ""}. Get ready.")
                } else {
                    buzz()
                    beep()
                    say("Switch sides.")
                }
                countDown(GET_READY_SECONDS)
                workPreparing = false
                beep()
                countDown(seconds) { left ->
                    when {
                        left == 10 && seconds >= 20 -> say("10 seconds left.")
                        left == seconds / 2 && seconds >= 40 -> say("Halfway.")
                    }
                }
            }
            workSet = null
            set.done = true
            buzz()
            beep()
            setDone(exercise)
        }
    }

    fun stopWork() {
        workJob?.cancel()
        workSet = null
        workRemaining = 0
        workPreparing = false
    }

    /** [onSecond] gets each remaining second once. */
    private suspend fun countDown(seconds: Int, onSecond: (Int) -> Unit = {}) {
        val endsAt = SystemClock.elapsedRealtime() + seconds * 1000L
        var last = -1
        do {
            workRemaining = ceil((endsAt - SystemClock.elapsedRealtime()) / 1000.0).toInt().coerceAtLeast(0)
            if (workRemaining != last) {
                last = workRemaining
                onSecond(last)
            }
            delay(100)
        } while (SystemClock.elapsedRealtime() < endsAt)
    }

    fun startRest(seconds: Int) {
        if (!userPrefsRepo.userPrefs.value.restTimerEnabled || seconds <= 0) return
        restEndsAt = System.currentTimeMillis() + seconds * 1000L
        restJob?.cancel()
        refreshRest()
        scheduleRestAlarm()
        restJob = viewModelScope.launch {
            var last = restRemaining
            while (restRemaining > 0) {
                delay(250)
                refreshRest()
                if (restRemaining != last) {
                    last = restRemaining
                    if (restRemaining == 10 && seconds >= REST_WARNING_FROM) say("10 seconds. Next, ${nextSetText()}")
                }
            }
            alertRestOver()
        }
    }

    fun addRest(seconds: Int) {
        if (restRemaining <= 0) return
        restEndsAt += seconds * 1000L
        refreshRest()
        scheduleRestAlarm()
    }

    private fun scheduleRestAlarm() =
        RestTimerNotifier.schedule(getApplication(), restEndsAt, workout?.current?.planned?.exercise?.name)

    fun skipRest() {
        restJob?.cancel()
        restRemaining = 0
        RestTimerNotifier.unschedule(getApplication())
    }

    fun cancel() {
        stopWork()
        skipRest()
        pausedRestRemaining = null
        workout = null
        voice.stop()
        activeWorkoutStore.clear()
    }

    /** True while a finished workout is being written, so a second tap can't save it twice. */
    private var saving = false

    fun finish() {
        val draft = workout ?: return
        if (saving) return
        message = null
        val incomplete = draft.exercises.firstNotNullOfOrNull { exercise ->
            val loaded = exercise.planned.exercise.rig != null
            exercise.sets.indexOfFirst { set ->
                set.done && ((set.reps.toIntOrNull() ?: 0) <= 0 || (loaded && parseDecimal(set.weight) == null))
            }.takeIf { it >= 0 }?.let { exercise.planned.exercise to it + 1 }
        }
        if (incomplete != null) {
            val (exercise, number) = incomplete
            val missing = (if (exercise.rig != null) "weight and " else "") + if (exercise.timed) "seconds" else "reps"
            message = "Fill in the $missing for ${exercise.name}, set $number, or untick it."
            return
        }
        val now = System.currentTimeMillis()
        val endedAt = draft.startedAt + draft.lengthMs(now)
        val sets = draft.exercises.flatMap { exercise ->
            exercise.sets.mapIndexedNotNull { index, set ->
                if (!set.done) return@mapIndexedNotNull null
                val reps = set.reps.toIntOrNull()?.takeIf { it > 0 } ?: return@mapIndexedNotNull null
                LoggedSet(
                    sessionId = 0,
                    exerciseName = exercise.planned.exercise.name,
                    setNumber = index + 1,
                    weightKg = if (exercise.planned.exercise.rig == null) null else parseDecimal(set.weight),
                    reps = reps,
                    loggedAt = now,
                    difficulty = set.difficulty?.name,
                )
            }
        }
        if (sets.isEmpty()) {
            message = "Tick at least one set as done before finishing."
            return
        }
        stopWork()
        skipRest()
        saving = true
        viewModelScope.launch {
            val previous = dao.allSetsOnce().map { Effort(it.exerciseName, it.weightKg, it.reps) }
            val records = PersonalRecords.newRecords(previous, sets.map { Effort(it.exerciseName, it.weightKg, it.reps) })

            val sessionId = dao.saveWorkout(
                WorkoutSession(
                    startedAt = draft.startedAt,
                    endedAt = endedAt,
                    splitName = draft.split.name,
                    dayIndex = draft.dayIndex,
                    warmUpDone = draft.warmUpDone.all { it },
                    title = draft.title,
                ),
                sets,
            )
            val durationSecs = maxOf(0L, (endedAt - draft.startedAt) / 1000L)
            val totalVolume = sets.sumOf { ExerciseLibrary.liftedKg(it.exerciseName, it.weightKg, it.reps) }
            val dayName = draft.name

            workout = null
            saving = false
            activeWorkoutStore.clear()

            val recordText = if (records.isEmpty()) "" else " New PR: ${records.joinToString { effortText(it) }}."
            val saved = "Workout saved (${setsText(sets.size)}, ${durationText(endedAt - draft.startedAt)}).$recordText"
            var synced = false
            message = if (health.enabled) {
                runCatching { health.syncSessionIfEnabled(sessionId) }.fold(
                    onSuccess = {
                        synced = it
                        if (it) "$saved Synced to Health Connect." else "$saved Health Connect permission missing, open Settings."
                    },
                    onFailure = { "$saved Health Connect sync failed, retry from Settings." },
                )
            } else {
                saved
            }

            completedSummary = WorkoutSummary(
                title = dayName,
                durationSeconds = durationSecs,
                totalSets = sets.size,
                totalVolumeKg = totalVolume,
                newRecords = records,
                syncedToHealthConnect = synced,
                activeKcal = kcalFor(sets.map { it.exerciseName }, durationSecs / 60.0),
            )
        }
    }

    private suspend fun buildExercise(
        draft: WorkoutDraft,
        exercise: Exercise,
        sets: Int,
        reps: IntRange,
        /** From the planned workout, where a short version has shorter rests. Null for an exercise added by hand. */
        restSeconds: Int? = null,
        setsBefore: Int = 0,
    ): ExerciseDraft {
        val history = pastResults(dao.recentSetsFor(exercise.name))[exercise.name].orEmpty()
        val suggestion = Adaptation.suggest(
            equipmentRepo.equipment.value,
            exercise,
            history,
            sets,
            reps,
            level.startFactor,
        )
        val weight = suggestion.weightKg
        return ExerciseDraft(
            id = draft.nextId++,
            planned = PlannedExercise(
                slotIndex = -1,
                exercise = exercise,
                sets = suggestion.sets,
                reps = suggestion.reps,
                weightKg = weight,
                restSeconds = restSeconds ?: if (draft.circuit) {
                    WorkoutShaper.STATION_REST_SECONDS
                } else {
                    GoalProfile.restSeconds(userPrefsRepo.userPrefs.value.goal, exercise.movement)
                },
            ),
            lastText = lastText(Adaptation.workingSets(history.firstOrNull().orEmpty()), if (exercise.timed) "sec" else "reps"),
            note = suggestion.reason,
            sets = List(suggestion.sets) { SetDraft(weight?.let(::formatKg).orEmpty(), suggestion.reps.last.toString()) },
            setsBefore = setsBefore,
        )
    }

    private fun refreshRest() {
        restRemaining = maxOf(0.0, ceil((restEndsAt - System.currentTimeMillis()) / 1000.0)).toInt()
    }

    private fun alertRestOver() {
        buzz()
        beep()
        say("Rest over.")
    }

    /** Speaks after a short gap, so the beep before it stays audible. */
    private fun say(text: String) {
        if (userPrefsRepo.userPrefs.value.voiceCues) voice.say(text)
    }

    private fun nextSetText(): String {
        val next = workout?.current ?: return ""
        val set = next.sets.firstOrNull { !it.done } ?: return ""
        val weight = if (next.planned.exercise.rig != null) parseDecimal(set.weight)?.let { ", ${formatKg(it)} kilos" }.orEmpty() else ""
        val amount = "${set.reps} ${if (next.planned.exercise.timed) "seconds" else "reps"}${if (next.planned.exercise.eachSide) " each side" else ""}"
        return "${next.planned.exercise.name}, $amount$weight."
    }

    private fun buzz() {
        runCatching {
            val vibrator = getApplication<Application>().getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            vibrator.vibrate(VibrationEffect.createOneShot(600, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    private fun beep() {
        runCatching {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80).startTone(ToneGenerator.TONE_PROP_BEEP2, 400)
        }
    }

    private fun effortText(effort: Effort): String =
        if (effort.weightKg != null) "${effort.exercise} ${formatKg(effort.weightKg)} kg × ${effort.reps}"
        else "${effort.exercise} ${effort.reps} ${ExerciseLibrary.unitFor(effort.exercise)}"

    private fun lastText(last: List<SetResult>, unit: String): String? {
        if (last.isEmpty()) return null
        val weight = last.mapNotNull { it.weightKg }.maxOrNull()
        val reps = last.joinToString(", ") { it.reps.toString() }
        return if (weight != null) "Last time: ${formatKg(weight)} kg × $reps" else "Last time: $reps $unit"
    }

    /** Saves the in-progress workout to disk so it survives the app process being killed. Call after each edit. */
    fun persistActiveWorkout() {
        val draft = workout
        if (draft == null) {
            activeWorkoutStore.clear()
            return
        }
        activeWorkoutStore.save(
            ActiveWorkoutSnapshot(
                splitName = draft.split.name,
                dayIndex = draft.dayIndex,
                title = draft.title,
                circuit = draft.circuit,
                startedAt = draft.startedAt,
                pausedAt = draft.pausedAt,
                pausedMs = draft.pausedMs,
                lastSetMs = draft.lastSetMs,
                nextId = draft.nextId,
                warmUpMoveNames = draft.warmUpMoves.map { it.name },
                warmUpMoveDetails = draft.warmUpMoves.map { it.detail },
                warmUpDone = draft.warmUpDone.toList(),
                exercises = draft.exercises.map { e ->
                    ActiveExerciseSnapshot(
                        id = e.id,
                        exerciseName = e.planned.exercise.name,
                        sets = e.planned.sets,
                        repsFirst = e.planned.reps.first,
                        repsLast = e.planned.reps.last,
                        weightKg = e.planned.weightKg,
                        restSeconds = e.planned.restSeconds,
                        lastText = e.lastText,
                        note = e.note,
                        isSuperset = e.isSuperset,
                        setsBefore = e.setsBefore,
                        setDrafts = e.sets.map { s -> ActiveSetSnapshot(s.weight, s.reps, s.done, s.difficulty?.name) },
                    )
                },
            ),
        )
    }

    /** Rebuilds the draft from the last snapshot, skipping any exercise no longer in the library. */
    private fun restoreActiveWorkout(): WorkoutDraft? {
        val snapshot = activeWorkoutStore.load() ?: return null
        val split = runCatching { Split.valueOf(snapshot.splitName) }.getOrNull() ?: return null
        val warmUpMoves = snapshot.warmUpMoveNames.zip(snapshot.warmUpMoveDetails) { n, d -> WarmUpMove(n, d) }
        val draft = WorkoutDraft(split, snapshot.dayIndex, snapshot.startedAt, warmUpMoves, snapshot.title, snapshot.circuit)
        draft.pausedAt = snapshot.pausedAt
        draft.pausedMs = snapshot.pausedMs
        draft.lastSetMs = snapshot.lastSetMs
        draft.nextId = snapshot.nextId
        draft.warmUpDone.clear()
        draft.warmUpDone.addAll(
            if (snapshot.warmUpDone.size == warmUpMoves.size) snapshot.warmUpDone else List(warmUpMoves.size) { false },
        )
        snapshot.exercises.forEach { e ->
            val exercise = ExerciseLibrary.all.find { it.name == e.exerciseName } ?: return@forEach
            val exerciseDraft = ExerciseDraft(
                id = e.id,
                planned = PlannedExercise(
                    slotIndex = -1,
                    exercise = exercise,
                    sets = e.sets,
                    reps = e.repsFirst..e.repsLast,
                    weightKg = e.weightKg,
                    restSeconds = e.restSeconds,
                ),
                lastText = e.lastText,
                note = e.note,
                sets = e.setDrafts.map { s ->
                    SetDraft(s.weight, s.reps, s.difficulty?.let { d -> runCatching { Difficulty.valueOf(d) }.getOrNull() })
                        .apply { done = s.done }
                },
                setsBefore = e.setsBefore,
            )
            exerciseDraft.isSuperset = e.isSuperset
            draft.exercises += exerciseDraft
        }
        return draft.takeIf { it.exercises.isNotEmpty() }
    }

    private companion object {
        const val GET_READY_SECONDS = 5
        const val REST_WARNING_FROM = 25
    }
}

data class WorkoutSummary(
    val title: String,
    val durationSeconds: Long,
    val totalSets: Int,
    val totalVolumeKg: Double,
    val newRecords: List<Effort>,
    val syncedToHealthConnect: Boolean,
    /** Rough estimate. Null until a body weight is saved. */
    val activeKcal: Int?,
)

/** Up to two decimals, with no trailing zeros: 12, 12.5, 1.25. */
fun formatKg(kg: Double): String =
    BigDecimal(kg).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

fun formatClock(totalSeconds: Int): String = "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
