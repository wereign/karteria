package com.wereign.karteria.library

import androidx.compose.ui.text.input.KeyboardType
import com.wereign.karteria.data.RoutineExercise
import com.wereign.karteria.weight.Weight
import com.wereign.karteria.weight.WeightUnit

private const val MOST_SETS = 99
private const val MOST_REPS = 999
private const val LONGEST_REST = 9999
private const val HEAVIEST = 99_999.0

/** A number to aim for in a routine. [allowed] is what may be typed for it, including unfinished input. */
internal enum class Target(val allowed: Regex, val keyboard: KeyboardType = KeyboardType.Number) {
    Sets(Regex("[0-9]{0,2}")),
    Reps(Regex("[0-9]{0,3}")),
    Weight(Regex("[0-9]{0,5}([.,][0-9]{0,2})?"), KeyboardType.Decimal),
    Rest(Regex("[0-9]{0,4}")),
}

/** The name to show, for example "Added kg". */
internal fun Target.label(unit: WeightUnit, isBodyweight: Boolean): String = when (this) {
    Target.Sets -> "Sets"
    Target.Reps -> "Reps"
    Target.Weight -> if (isBodyweight) "Added ${unit.symbol}" else "Weight (${unit.symbol})"
    Target.Rest -> "Rest (sec)"
}

/** The number as it is typed, which is empty without a weight. */
internal fun RoutineExercise.number(target: Target, unit: WeightUnit): String = when (target) {
    Target.Sets -> "$targetSets"
    Target.Reps -> "$targetReps"
    Target.Weight -> targetWeight?.format(unit).orEmpty()
    Target.Rest -> "${restSeconds ?: 0}"
}

/** Unfinished or empty input counts as the least there can be. */
internal fun RoutineExercise.typed(target: Target, text: String, unit: WeightUnit): RoutineExercise = when (target) {
    Target.Sets -> copy(targetSets = (text.toIntOrNull() ?: 1).coerceIn(1, MOST_SETS))
    Target.Reps -> copy(targetReps = (text.toIntOrNull() ?: 1).coerceIn(1, MOST_REPS))
    Target.Weight -> copy(targetWeight = Weight.parse(text, unit))
    Target.Rest -> copy(restSeconds = (text.toIntOrNull() ?: 0).coerceIn(0, LONGEST_REST))
}

/** One step up or down, where [direction] is 1 or -1. Stepping a weight down to nothing takes it away. */
internal fun RoutineExercise.stepped(target: Target, direction: Int, unit: WeightUnit): RoutineExercise = when (target) {
    Target.Sets -> copy(targetSets = (targetSets + direction).coerceIn(1, MOST_SETS))
    Target.Reps -> copy(targetReps = (targetReps + direction).coerceIn(1, MOST_REPS))
    Target.Weight -> {
        val step = if (unit == WeightUnit.Kilograms) 2.5 else 5.0
        val amount = (targetWeight?.kilograms ?: 0.0) / unit.kilogramsPerUnit + direction * step
        copy(targetWeight = if (amount < 0.005) null else Weight.of(amount.coerceAtMost(HEAVIEST), unit))
    }
    Target.Rest -> copy(restSeconds = ((restSeconds ?: 0) + direction * 15).coerceIn(0, LONGEST_REST))
}
