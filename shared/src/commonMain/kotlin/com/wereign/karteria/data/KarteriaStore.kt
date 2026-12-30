package com.wereign.karteria.data

import androidx.room3.RoomDatabase
import androidx.room3.withWriteTransaction
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Everything kartería keeps on this device.
 *
 * Every save returns the record as stored, with its new last-changed time. Lists leave deleted
 * records out; lookups by ID include them. Times are kept to the millisecond.
 */
class KarteriaStore internal constructor(
    private val database: KarteriaDatabase,
    private val clock: Clock,
) : AutoCloseable {
    private val dao = database.dao()

    private val changes = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    private val changing = CoroutineScope(Dispatchers.Default).launch { for (change in changes) change() }

    val exercises: Flow<List<Exercise>> = dao.observeExercises()
    val routines: Flow<List<Routine>> = dao.observeRoutines()

    /** Newest first, including any workout still in progress. */
    val workouts: Flow<List<Workout>> = dao.observeWorkouts()

    /** The defaults until someone changes a setting, so a new device can't overwrite synced settings. */
    val settings: Flow<Settings> = dao.observeSettings(Settings.ID).map { it ?: Settings() }

    /** The exercises of every routine, in order. */
    val allRoutineExercises: Flow<List<RoutineExercise>> = dao.observeAllRoutineExercises()

    fun routineExercises(routineId: String): Flow<List<RoutineExercise>> = dao.observeRoutineExercises(routineId)
    fun workoutExercises(workoutId: String): Flow<List<WorkoutExercise>> = dao.observeWorkoutExercises(workoutId)
    fun sets(workoutExerciseId: String): Flow<List<WorkoutSet>> = dao.observeSets(workoutExerciseId)

    suspend fun exercise(id: String): Exercise? = dao.exercise(id)
    suspend fun routine(id: String): Routine? = dao.routine(id)
    suspend fun routineExercise(id: String): RoutineExercise? = dao.routineExercise(id)
    suspend fun workout(id: String): Workout? = dao.workout(id)
    suspend fun workoutExercise(id: String): WorkoutExercise? = dao.workoutExercise(id)
    suspend fun set(id: String): WorkoutSet? = dao.set(id)

    suspend fun save(exercise: Exercise): Exercise = write {
        exercise.copy(updatedAt = changeTime(dao.exercise(exercise.id))).also { dao.upsert(it) }
    }

    suspend fun save(routine: Routine): Routine = write {
        routine.copy(updatedAt = changeTime(dao.routine(routine.id))).also { dao.upsert(it) }
    }

    suspend fun save(routineExercise: RoutineExercise): RoutineExercise = write {
        routineExercise.copy(updatedAt = changeTime(dao.routineExercise(routineExercise.id))).also { dao.upsert(it) }
    }

    /** Saves an exercise together with its place in a routine. */
    suspend fun saveBoth(exercise: Exercise, routineExercise: RoutineExercise) = write {
        dao.upsert(exercise.copy(updatedAt = changeTime(dao.exercise(exercise.id))))
        dao.upsert(routineExercise.copy(updatedAt = changeTime(dao.routineExercise(routineExercise.id))))
    }

    /** Saves all of them or, if something goes wrong, none. */
    suspend fun saveAll(routineExercises: List<RoutineExercise>) = write {
        for (exercise in routineExercises) {
            dao.upsert(exercise.copy(updatedAt = changeTime(dao.routineExercise(exercise.id))))
        }
    }

    suspend fun save(workout: Workout): Workout = write {
        workout.copy(updatedAt = changeTime(dao.workout(workout.id))).also { dao.upsert(it) }
    }

    suspend fun save(workoutExercise: WorkoutExercise): WorkoutExercise = write {
        workoutExercise.copy(updatedAt = changeTime(dao.workoutExercise(workoutExercise.id))).also { dao.upsert(it) }
    }

    suspend fun save(set: WorkoutSet): WorkoutSet = write {
        set.copy(updatedAt = changeTime(dao.set(set.id))).also { dao.upsert(it) }
    }

    suspend fun save(settings: Settings): Settings = write {
        settings.copy(updatedAt = changeTime(dao.settings(settings.id))).also { dao.upsert(it) }
    }

    /**
     * Adds the starter exercises this device has never had. Edited, archived and deleted ones still
     * have their row, so they are left alone. Safe to call at every start.
     */
    suspend fun addStarterExercises() = dao.addMissing(starterExercises)

    /** Past workouts and routines keep pointing at the exercise, which can still be looked up by ID. */
    suspend fun deleteExercise(id: String) = dao.deleteExercise(id, now())

    /** Workouts started from the routine are kept. */
    suspend fun deleteRoutine(id: String) = write {
        val now = now()
        dao.deleteRoutine(id, now)
        dao.deleteExercisesOfRoutine(id, now)
    }

    /** Copies the routine and its exercises, without linking the copy to the original. */
    suspend fun duplicateRoutine(id: String, name: String): Routine = write {
        val original = requireNotNull(dao.routine(id)) { "No routine with ID $id" }
        val now = now()
        val copy = original.copy(id = newId(), name = name, archived = false, updatedAt = now, deleted = false)
        dao.upsert(copy)
        for (exercise in dao.routineExercises(id)) {
            dao.upsert(exercise.copy(id = newId(), routineId = copy.id, updatedAt = now))
        }
        copy
    }

    suspend fun deleteRoutineExercise(id: String) = dao.deleteRoutineExercise(id, now())

    /** Also deletes the workout's exercises and sets. */
    suspend fun deleteWorkout(id: String) = write {
        val now = now()
        dao.deleteSetsOfWorkout(id, now)
        dao.deleteExercisesOfWorkout(id, now)
        dao.deleteWorkout(id, now)
    }

    /** Also deletes the sets logged for it. */
    suspend fun deleteWorkoutExercise(id: String) = write {
        val now = now()
        dao.deleteSetsOfWorkoutExercise(id, now)
        dao.deleteWorkoutExercise(id, now)
    }

    suspend fun deleteSet(id: String) = dao.deleteSet(id, now())

    /**
     * Starts a workout from a routine. The routine's name, exercises and targets are copied, so later
     * changes to the routine never reach the workout. Each target set becomes a set to tick.
     */
    suspend fun startWorkout(routineId: String): Workout = write {
        val routine = dao.routine(routineId)
        require(routine != null && !routine.deleted) { "No routine with ID $routineId" }
        val now = now()
        val workout = Workout(name = routine.name, startedAt = now, sourceRoutineId = routine.id, updatedAt = now)
        dao.upsert(workout)
        dao.routineExercises(routineId).forEachIndexed { exercisePosition, planned ->
            val exercise = WorkoutExercise(
                workoutId = workout.id,
                exerciseId = planned.exerciseId,
                position = exercisePosition,
                updatedAt = now,
            )
            dao.upsert(exercise)
            repeat(planned.targetSets) { setPosition ->
                dao.upsert(
                    WorkoutSet(
                        workoutExerciseId = exercise.id,
                        position = setPosition,
                        reps = planned.targetReps,
                        weight = planned.targetWeight,
                        updatedAt = now,
                    ),
                )
            }
        }
        workout
    }

    /**
     * Makes a [change] in the background, even if the screen that asked for it closes meanwhile.
     * Changes are made one at a time, in the order they were asked for.
     */
    fun change(change: suspend KarteriaStore.() -> Unit) {
        changes.trySend { change() }
    }

    /** Runs [block] after every earlier [change], and returns its result. */
    suspend fun <R> afterChanges(block: suspend KarteriaStore.() -> R): R {
        val result = CompletableDeferred<Result<R>>()
        changes.send { result.complete(runCatching { block() }) }
        return result.await().getOrThrow()
    }

    /** Finishes the changes already asked for first. */
    override fun close() {
        changes.close()
        runBlocking { changing.join() }
        database.close()
    }

    private suspend fun <R> write(block: suspend () -> R): R = database.withWriteTransaction { block() }

    // The database keeps milliseconds, so drop the rest here and saved records equal reloaded ones.
    private fun now(): Instant = Instant.fromEpochMilliseconds(clock.now().toEpochMilliseconds())

    /** Always later than the stored change, even if the device clock was set back. */
    private fun changeTime(stored: SyncedRecord?): Instant {
        val now = now()
        return if (stored == null) now else maxOf(now, stored.updatedAt + 1.milliseconds)
    }
}

internal const val DATABASE_FILE_NAME = "karteria.db"

internal fun RoomDatabase.Builder<KarteriaDatabase>.openStore(clock: Clock = Clock.System) =
    KarteriaStore(setDriver(BundledSQLiteDriver()).build(), clock)
