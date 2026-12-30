package com.wereign.karteria.data

import com.wereign.karteria.weight.Weight
import com.wereign.karteria.weight.WeightUnit
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/** Runs on the desktop and, as a device test, on Android. Each supplies its own openTestStore. */
class KarteriaStoreTest {
    private class TestClock(var time: Instant) : Clock {
        override fun now() = time
    }

    private val start = Instant.parse("2026-12-30T07:00:00Z")
    private val clock = TestClock(start)
    private val directory = Files.createTempDirectory("karteria-test").toFile()
    private val file = File(directory, "test.db")
    private var store = openTestStore(file, clock)

    @AfterTest
    fun cleanUp() {
        store.close()
        assertTrue(directory.deleteRecursively(), "The database file is still open")
    }

    private fun restart() {
        store.close()
        store = openTestStore(file, clock)
    }

    private val bench = Exercise("Bench press", Equipment.Barbell, listOf(Muscle.Chest), listOf(Muscle.Triceps, Muscle.FrontDelts))
    private val pullUp = Exercise("Pull-up", Equipment.Bodyweight, listOf(Muscle.Lats, Muscle.UpperBack))
    private val push = Routine("Push", color = "#C2410C", figure = "atlas")

    /** Push: bench press 3 x 5 at 135 lb, then pull-ups 2 x 8. */
    private suspend fun savePushRoutine(): List<RoutineExercise> {
        store.save(bench)
        store.save(pullUp)
        store.save(push)
        return listOf(
            store.save(RoutineExercise(push.id, bench.id, 0, 3, 5, Weight.of(135.0, WeightUnit.Pounds), 120)),
            store.save(RoutineExercise(push.id, pullUp.id, 1, targetSets = 2, targetReps = 8)),
        )
    }

    private suspend fun contents(workout: Workout) = store.workoutExercises(workout.id).first().map { exercise ->
        exercise to store.sets(exercise.id).first()
    }

    @Test
    fun everyKindOfRecordSurvivesARestart() = runBlocking {
        val exercises = listOf(store.save(bench), store.save(pullUp.copy(archived = true)))
        val fullRoutine = store.save(push.copy(description = "Heavy day", archived = true))
        val bareRoutine = store.save(Routine("Rest", color = "#0f766e", figure = "hermes"))
        val routineExercises = listOf(
            store.save(RoutineExercise(push.id, bench.id, 0, 3, 5, Weight.of(135.0, WeightUnit.Pounds), 120)),
            store.save(RoutineExercise(push.id, pullUp.id, 1, targetSets = 2, targetReps = 8)),
        )
        val finished = store.save(Workout("Push", start, start + 1.hours, push.id))
        val inProgress = store.save(Workout("Freestyle", start + 2.hours))
        val workoutExercise = store.save(WorkoutExercise(finished.id, bench.id, 0))
        val sets = SetType.entries.mapIndexed { position, type ->
            store.save(
                WorkoutSet(
                    workoutExercise.id,
                    position,
                    reps = 5,
                    weight = if (position == 0) null else Weight.of(45.25 * position, WeightUnit.Pounds),
                    type = type,
                    completedAt = if (position == 0) null else start + position.minutes,
                ),
            )
        }
        val settings = store.save(Settings(WeightUnit.Pounds, Theme.System, WorkoutPageStyle.GiantPlate))

        restart()

        assertEquals(exercises, store.exercises.first())
        assertEquals(listOf(fullRoutine, bareRoutine), store.routines.first())
        assertEquals(routineExercises, store.routineExercises(push.id).first())
        assertEquals(listOf(inProgress, finished), store.workouts.first())
        assertEquals(listOf(workoutExercise), store.workoutExercises(finished.id).first())
        assertEquals(sets, store.sets(workoutExercise.id).first())
        assertEquals(settings, store.settings.first())

        val all = exercises + fullRoutine + bareRoutine + routineExercises + finished + inProgress + workoutExercise + sets + settings
        assertEquals(all.size, all.map { it.id }.toSet().size, "IDs are unique")
        assertTrue(all.all { it.updatedAt == start && !it.deleted })
    }

    @Test
    fun settingsHaveDefaultsUntilChanged() = runBlocking {
        assertEquals(Settings(WeightUnit.Kilograms, Theme.Dark, WorkoutPageStyle.Movers), store.settings.first())
    }

    @Test
    fun switchingUnitsLeavesSavedSetsUntouched() = runBlocking {
        val set = store.save(WorkoutSet("workout-exercise", 0, reps = 5, weight = Weight.of(135.0, WeightUnit.Pounds)))
        for (unit in listOf(WeightUnit.Pounds, WeightUnit.Kilograms, WeightUnit.Pounds)) {
            clock.time += 1.minutes
            store.save(store.settings.first().copy(weightUnit = unit))
            restart()
            assertEquals(set, store.set(set.id))
        }
        assertEquals("135", assertNotNull(store.set(set.id)?.weight).format(WeightUnit.Pounds))
    }

    @Test
    fun savingMovesTheLastChangedTimeForward() = runBlocking {
        val first = store.save(bench)
        assertEquals(start, first.updatedAt)

        clock.time = start + 5.minutes
        val second = store.save(first.copy(name = "Paused bench press"))
        assertEquals(start + 5.minutes, second.updatedAt)

        clock.time = start - 24.hours
        val afterClockSetBack = store.save(second.copy(archived = true))
        assertEquals(second.updatedAt + 1.milliseconds, afterClockSetBack.updatedAt)

        store.deleteExercise(bench.id)
        assertEquals(second.updatedAt + 2.milliseconds, store.exercise(bench.id)?.updatedAt)
    }

    @Test
    fun deletingFlagsEveryKindOfRecordAndKeepsTheRow() = runBlocking {
        val planned = savePushRoutine()
        val workout = store.startWorkout(push.id)
        val (benchLogged, benchSets) = contents(workout)[0]
        val (pullUpLogged, pullUpSets) = contents(workout)[1]
        val deletedAt = start + 1.hours
        clock.time = deletedAt

        store.deleteSet(benchSets[0].id)
        assertEquals(benchSets.drop(1), store.sets(benchLogged.id).first())
        store.deleteWorkoutExercise(pullUpLogged.id)
        assertEquals(listOf(benchLogged), store.workoutExercises(workout.id).first())
        store.deleteRoutineExercise(planned[0].id)
        assertEquals(planned.drop(1), store.routineExercises(push.id).first())
        store.deleteWorkout(workout.id)
        store.deleteRoutine(push.id)
        store.deleteExercise(bench.id)

        restart()

        assertEquals(emptyList(), store.workouts.first())
        assertEquals(emptyList(), store.routines.first())
        assertEquals(listOf(pullUp.id), store.exercises.first().map { it.id })
        val deleted = listOf(
            store.workout(workout.id),
            store.workoutExercise(benchLogged.id),
            store.workoutExercise(pullUpLogged.id),
            store.routine(push.id),
            store.exercise(bench.id),
        ) + (benchSets + pullUpSets).map { store.set(it.id) } + planned.map { store.routineExercise(it.id) }
        for (record in deleted) {
            assertNotNull(record)
            assertTrue(record.deleted)
            assertEquals(deletedAt, record.updatedAt)
        }
    }

    @Test
    fun deletingTwiceDoesNotCountAsAnotherChange() = runBlocking {
        store.save(bench)
        store.deleteExercise(bench.id)
        val deleted = store.exercise(bench.id)
        clock.time = start + 1.hours
        store.deleteExercise(bench.id)
        assertEquals(deleted, store.exercise(bench.id))
    }

    @Test
    fun changesAreMadeInOrderAndFinishBeforeClosing() = runBlocking {
        repeat(200) { store.change { save(bench.copy(name = "Bench $it")) } }
        assertEquals("Bench 199", store.afterChanges { exercise(bench.id) }?.name)
        repeat(200) { store.change { save(bench.copy(name = "Press $it")) } }
        restart()
        assertEquals("Press 199", store.exercise(bench.id)?.name)
    }

    @Test
    fun duplicatingARoutineGivesTheCopyItsOwnRecords() = runBlocking {
        val planned = savePushRoutine()
        val copy = store.duplicateRoutine(push.id, "Push copy")
        assertEquals(push.copy(id = copy.id, name = "Push copy", updatedAt = start), copy)
        val copied = store.routineExercises(copy.id).first()
        assertEquals(planned.map { it.copy(id = "", routineId = "") }, copied.map { it.copy(id = "", routineId = "") })
        assertEquals(planned, store.routineExercises(push.id).first())
        assertEquals(4, (planned + copied).map { it.id }.toSet().size)
    }

    @Test
    fun startingARoutineCopiesItsPlan() = runBlocking {
        savePushRoutine()
        clock.time = start + 1.hours
        val workout = store.startWorkout(push.id)

        assertEquals("Push", workout.name)
        assertEquals(start + 1.hours, workout.startedAt)
        assertEquals(null, workout.endedAt)
        assertEquals(push.id, workout.sourceRoutineId)
        assertEquals(workout, store.workout(workout.id))

        val copied = contents(workout)
        assertEquals(listOf(bench.id, pullUp.id), copied.map { (exercise, _) -> exercise.exerciseId })
        assertEquals(listOf(3, 2), copied.map { (_, sets) -> sets.size })
        assertTrue(copied[0].second.all { it.reps == 5 && it.weight?.format(WeightUnit.Pounds) == "135" })
        assertTrue(copied[1].second.all { it.reps == 8 && it.weight == null })
        assertTrue(copied.flatMap { it.second }.all { it.type == SetType.Normal && it.completedAt == null })
    }

    @Test
    fun changingOrDeletingARoutineLeavesItsWorkoutsUnchanged() = runBlocking {
        val planned = savePushRoutine()
        val workout = store.startWorkout(push.id)
        val before = contents(workout)

        clock.time = start + 1.hours
        store.save(push.copy(name = "Upper body", color = "#000000"))
        store.save(planned[0].copy(exerciseId = pullUp.id, targetSets = 9, targetReps = 1, targetWeight = null))
        store.deleteRoutineExercise(planned[1].id)
        restart()
        assertEquals(workout, store.workout(workout.id))
        assertEquals(before, contents(workout))

        store.deleteRoutine(push.id)
        restart()
        assertEquals(listOf(workout), store.workouts.first())
        assertEquals(before, contents(workout))
    }

    @Test
    fun eachStartIsASeparateWorkout() = runBlocking {
        savePushRoutine()
        val first = store.startWorkout(push.id)
        val second = store.startWorkout(push.id)
        assertNotEquals(first.id, second.id)

        store.deleteWorkout(second.id)
        assertEquals(listOf(first), store.workouts.first())
        assertEquals(listOf(3, 2), contents(first).map { (_, sets) -> sets.size })
    }

    @Test
    fun aDeletedOrMissingRoutineCannotBeStarted() = runBlocking {
        savePushRoutine()
        store.deleteRoutine(push.id)
        for (id in listOf(push.id, "missing")) {
            assertFailsWith<IllegalArgumentException> { store.startWorkout(id) }
        }
        assertEquals(emptyList(), store.workouts.first())
    }

    @Test
    fun aNewInstallGetsTheStarterExercisesOnce() = runBlocking {
        store.addStarterExercises()
        restart()
        val seeded = store.exercises.first()
        assertEquals(starterExercises.toSet(), seeded.toSet())

        clock.time = start + 1.hours
        store.addStarterExercises()
        restart()
        assertEquals(seeded, store.exercises.first())
    }

    @Test
    fun seedingAgainKeepsEditedArchivedAndDeletedExercises() = runBlocking {
        store.addStarterExercises()
        val (first, second, third) = starterExercises
        val edited = store.save(first.copy(name = "Flat bench"))
        val archived = store.save(second.copy(archived = true))
        store.deleteExercise(third.id)
        val deleted = store.exercise(third.id)

        store.addStarterExercises()
        restart()

        assertEquals(edited, store.exercise(first.id))
        assertEquals(archived, store.exercise(second.id))
        assertEquals(deleted, store.exercise(third.id))
        assertTrue(assertNotNull(deleted).deleted)
        assertEquals(starterExercises.size - 1, store.exercises.first().size)
    }

    @Test
    fun invalidRecordsAreRejected() {
        assertFailsWith<IllegalArgumentException> { bench.copy(primaryMuscles = emptyList()) }
        assertFailsWith<IllegalArgumentException> { push.copy(color = "red") }
    }
}
