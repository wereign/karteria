package com.wereign.karteria.library

import androidx.compose.runtime.Immutable
import com.wereign.karteria.data.Exercise
import com.wereign.karteria.data.KarteriaStore
import com.wereign.karteria.data.Routine
import com.wereign.karteria.data.RoutineExercise
import com.wereign.karteria.data.Settings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * The whole library, kept in memory while the app is open. It is small, and this way every screen
 * can draw itself at once instead of starting empty.
 */
@Immutable
data class LibraryData(
    val exercises: List<Exercise>,
    val routines: List<Routine>,
    private val routineExercises: List<RoutineExercise>,
    val settings: Settings,
) {
    private val exercisesById = exercises.associateBy { it.id }
    private val exercisesByRoutine = routineExercises.groupBy { it.routineId }

    fun exercise(id: String): Exercise? = exercisesById[id]
    fun routine(id: String): Routine? = routines.find { it.id == id }
    fun exercisesOf(routine: Routine): List<RoutineExercise> = exercisesByRoutine[routine.id].orEmpty()
}

internal fun KarteriaStore.library(): Flow<LibraryData> =
    combine(exercises, routines, allRoutineExercises, settings, ::LibraryData)

internal fun count(number: Int, one: String, many: String = "${one}s") = if (number == 1) "1 $one" else "$number $many"
