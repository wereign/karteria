package com.wereign.karteria.library

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.wereign.karteria.data.Exercise
import com.wereign.karteria.data.KarteriaStore
import com.wereign.karteria.data.Routine
import com.wereign.karteria.data.RoutineExercise
import com.wereign.karteria.data.newId
import com.wereign.karteria.ui.ExerciseFigure
import com.wereign.karteria.ui.RoutineColor
import kotlinx.coroutines.flow.first

internal enum class EditorMode(val title: String) {
    New("New routine"),
    Copy("Edit copy"),
    Edit("Edit routine"),
}

/**
 * A routine while it is being edited. It is read once, and from then on every change is shown at
 * once and saved in the background.
 *
 * It lives as long as its screen can be gone back to.
 */
internal class RoutineEditor(private val store: KarteriaStore, private val id: String, val mode: EditorMode) : ViewModel() {
    /** Null until it has been read. */
    var routine by mutableStateOf<Routine?>(null)
        private set
    var exercises by mutableStateOf(emptyList<RoutineExercise>())
        private set

    /** Set when an exercise was added, until the screen has scrolled to it. */
    var hasNewExercise by mutableStateOf(false)

    /** The routine as last saved, or null while there is nothing worth saving. */
    private var saved by mutableStateOf<Routine?>(null)
    private var firstName = ""

    /** The name for which someone chose to have two routines. */
    private var keptBothFor by mutableStateOf<String?>(null)

    /** There is nothing to duplicate or archive in an untouched new routine. */
    val isSaved get() = saved != null

    /**
     * Reads the routine, once. To be called from the screen after it has appeared: a change made while
     * the screen is still being put together, or from another thread, can go unnoticed.
     */
    suspend fun load() {
        if (routine != null) return
        val (stored, plan, count) = store.afterChanges {
            Triple(routine(id)?.takeUnless { it.deleted }, routineExercises(id).first(), routines.first().size)
        }
        if (routine != null) return
        saved = stored
        if (mode != EditorMode.New) firstName = stored?.name.orEmpty()
        exercises = plan
        routine = stored ?: Routine(
            name = "",
            color = RoutineColor.entries[count % RoutineColor.entries.size].hex,
            figure = ExerciseFigure.Press.key,
            id = id,
        )
    }

    fun rename(name: String) = edit { it.copy(name = name) }
    fun describe(description: String) = edit { it.copy(description = description.ifEmpty { null }) }
    fun setFigure(figure: ExerciseFigure) = edit { it.copy(figure = figure.key) }

    /** With [save] off the colour is only shown, for while a finger is still moving. */
    fun setColor(hex: String, save: Boolean = true) {
        routine = routine?.copy(color = hex)
        if (save) save()
    }

    private fun edit(change: (Routine) -> Routine) {
        routine = routine?.let(change)
        save()
    }

    /** A new routine with nothing in it is never kept, however it is left. */
    private fun save() {
        val current = routine ?: return
        if (current == saved) return
        val isUntouched = current.name.isBlank() && current.description.isNullOrBlank() && exercises.isEmpty()
        if (mode == EditorMode.New && isUntouched) {
            if (saved != null) store.change { deleteRoutine(id) }
            saved = null
        } else {
            store.change { save(current) }
            saved = current
        }
    }

    /** Adds an exercise to the end. [isChanged] tells that the exercise itself has to be saved too. */
    fun add(exercise: Exercise, isChanged: Boolean, targets: RoutineExercise) {
        val position = (exercises.maxOfOrNull { it.position } ?: -1) + 1
        val added = targets.copy(id = newId(), routineId = id, exerciseId = exercise.id, position = position)
        exercises += added
        save()
        store.change { if (isChanged) saveBoth(exercise, added) else save(added) }
        hasNewExercise = true
    }

    fun change(exercise: RoutineExercise) {
        exercises = exercises.map { if (it.id == exercise.id) exercise else it }
        store.change { save(exercise) }
    }

    fun remove(exercise: RoutineExercise) {
        exercises = exercises.filter { it.id != exercise.id }
        store.change { deleteRoutineExercise(exercise.id) }
        save()
    }

    fun move(from: Int, to: Int) {
        if (from == to || from !in exercises.indices || to !in exercises.indices) return
        val before = exercises
        val after = before.toMutableList().apply { add(to, removeAt(from)) }.mapIndexed { index, it -> it.copy(position = index) }
        exercises = after
        store.change { saveAll(after - before.toSet()) }
    }

    /** An archived routine with the name this one was just given, unless both were already wanted. */
    fun archivedNamesake(routines: List<Routine>): Routine? {
        val name = routine?.name?.trim().orEmpty()
        if (name.isEmpty() || name.isSameNameAs(firstName) || keptBothFor?.isSameNameAs(name) == true) return null
        return routines.find { it.archived && it.id != id && it.name.isSameNameAs(name) }
    }

    fun keepBoth() {
        keptBothFor = routine?.name
    }

    /** Brings [namesake] back in place of this routine, which only stays if it has exercises. */
    fun restoreInstead(namesake: Routine) {
        store.change { routine(namesake.id)?.let { save(it.copy(archived = false)) } }
        if (exercises.isEmpty() && saved != null) {
            store.change { deleteRoutine(id) }
            saved = null
        }
    }

    fun archive() {
        tidy()
        edit { it.copy(archived = true) }
    }

    /** Returns the ID of the copy. */
    suspend fun duplicate(): String {
        tidy()
        return store.afterChanges {
            val original = checkNotNull(routine(id))
            duplicateRoutine(id, copyName(original.name, routines.first().map { it.name })).id
        }
    }

    /** What is left to do once nobody is typing any more. */
    private fun tidy() {
        if (saved == null) return
        edit { it.copy(name = it.name.trim().ifEmpty { UNNAMED_ROUTINE }, description = it.description?.trim()?.ifEmpty { null }) }
    }

    override fun onCleared() = tidy()
}
