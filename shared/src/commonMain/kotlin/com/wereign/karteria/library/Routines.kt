package com.wereign.karteria.library

import com.wereign.karteria.data.Routine
import com.wereign.karteria.data.RoutineExercise
import com.wereign.karteria.weight.WeightUnit

/** What a routine is called until it gets a name of its own. */
internal const val UNNAMED_ROUTINE = "New routine"

/** The app may close before a routine being written has a name. */
internal val Routine.displayName: String get() = name.ifBlank { UNNAMED_ROUTINE }

internal fun String.isSameNameAs(other: String) = trim().equals(other.trim(), ignoreCase = true)

/** "Push day copy", then "Push day copy 2", skipping names that are [taken]. */
internal fun copyName(name: String, taken: List<String>): String {
    val copy = "$name copy"
    return generateSequence(1) { it + 1 }
        .map { if (it == 1) copy else "$copy $it" }
        .first { candidate -> taken.none(candidate::isSameNameAs) }
}

/** For example "4 sets × 8 reps at 60 kg". */
internal fun RoutineExercise.target(unit: WeightUnit): String {
    val weight = targetWeight?.let { " at ${it.format(unit)} ${unit.symbol}" }.orEmpty()
    return "${count(targetSets, "set")} × ${count(targetReps, "rep")}$weight"
}

/** For example "Rest 1:30". */
internal val RoutineExercise.rest: String
    get() = restSeconds?.takeIf { it > 0 }?.let { "Rest ${minutes(it)}" } ?: "No rest timer"

/** For example "1:30". */
internal fun minutes(seconds: Int): String = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
