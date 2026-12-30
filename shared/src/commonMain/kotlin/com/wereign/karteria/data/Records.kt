package com.wereign.karteria.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.wereign.karteria.weight.Weight
import com.wereign.karteria.weight.WeightUnit
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * What every record needs to sync between devices, where the latest change wins.
 *
 * [KarteriaStore] sets [updatedAt] whenever it saves. Deleting only sets [deleted], so the deletion
 * can reach the other device too.
 *
 * Records refer to each other by ID without database foreign keys, because sync may deliver a
 * record before the one it refers to.
 */
interface SyncedRecord {
    val id: String
    val updatedAt: Instant
    val deleted: Boolean
}

@OptIn(ExperimentalUuidApi::class)
internal fun newId(): String = Uuid.random().toString()

private val notSavedYet = Instant.fromEpochMilliseconds(0)

// The constant names of the enums below are saved in the database, so never rename them.

enum class Equipment { Barbell, Dumbbell, Cable, Machine, Bodyweight }

enum class SetType { Normal, WarmUp, Drop, Failure }

enum class Theme { Dark, Light, System }

enum class WorkoutPageStyle { Movers, GiantPlate }

@Entity(tableName = "exercise")
data class Exercise(
    val name: String,
    val equipment: Equipment,
    @ColumnInfo(name = "primary_muscles") val primaryMuscles: List<Muscle>,
    @ColumnInfo(name = "secondary_muscles") val secondaryMuscles: List<Muscle> = emptyList(),
    val archived: Boolean = false,
    @PrimaryKey override val id: String = newId(),
    @ColumnInfo(name = "updated_at") override val updatedAt: Instant = notSavedYet,
    override val deleted: Boolean = false,
) : SyncedRecord {
    init {
        require(primaryMuscles.isNotEmpty()) { "An exercise needs at least one primary muscle" }
    }
}

/** [color] is written as #RRGGBB. [figure] is the key of the routine's picture. */
@Entity(tableName = "routine")
data class Routine(
    val name: String,
    val color: String,
    val figure: String,
    val description: String? = null,
    val archived: Boolean = false,
    @PrimaryKey override val id: String = newId(),
    @ColumnInfo(name = "updated_at") override val updatedAt: Instant = notSavedYet,
    override val deleted: Boolean = false,
) : SyncedRecord {
    init {
        require(hexColor.matches(color)) { "Not a #RRGGBB colour: $color" }
    }

    private companion object {
        val hexColor = Regex("#[0-9A-Fa-f]{6}")
    }
}

@Entity(tableName = "routine_exercise", indices = [Index("routine_id"), Index("exercise_id")])
data class RoutineExercise(
    @ColumnInfo(name = "routine_id") val routineId: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    val position: Int,
    @ColumnInfo(name = "target_sets") val targetSets: Int,
    @ColumnInfo(name = "target_reps") val targetReps: Int,
    @ColumnInfo(name = "target_weight_kg") val targetWeight: Weight? = null,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int? = null,
    @PrimaryKey override val id: String = newId(),
    @ColumnInfo(name = "updated_at") override val updatedAt: Instant = notSavedYet,
    override val deleted: Boolean = false,
) : SyncedRecord

/** [name] is the name as logged, and [endedAt] is empty while the workout is in progress. */
@Entity(tableName = "workout", indices = [Index("started_at")])
data class Workout(
    val name: String,
    @ColumnInfo(name = "started_at") val startedAt: Instant,
    @ColumnInfo(name = "ended_at") val endedAt: Instant? = null,
    @ColumnInfo(name = "source_routine_id") val sourceRoutineId: String? = null,
    @PrimaryKey override val id: String = newId(),
    @ColumnInfo(name = "updated_at") override val updatedAt: Instant = notSavedYet,
    override val deleted: Boolean = false,
) : SyncedRecord

@Entity(tableName = "workout_exercise", indices = [Index("workout_id"), Index("exercise_id")])
data class WorkoutExercise(
    @ColumnInfo(name = "workout_id") val workoutId: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    val position: Int,
    @PrimaryKey override val id: String = newId(),
    @ColumnInfo(name = "updated_at") override val updatedAt: Instant = notSavedYet,
    override val deleted: Boolean = false,
) : SyncedRecord

/** [completedAt] is empty until the set is ticked. */
@Entity(tableName = "workout_set", indices = [Index("workout_exercise_id")])
data class WorkoutSet(
    @ColumnInfo(name = "workout_exercise_id") val workoutExerciseId: String,
    val position: Int,
    val reps: Int,
    @ColumnInfo(name = "weight_kg") val weight: Weight? = null,
    val type: SetType = SetType.Normal,
    @ColumnInfo(name = "completed_at") val completedAt: Instant? = null,
    @PrimaryKey override val id: String = newId(),
    @ColumnInfo(name = "updated_at") override val updatedAt: Instant = notSavedYet,
    override val deleted: Boolean = false,
) : SyncedRecord

/** There is one settings record, with the same ID on every device so that the devices share it. */
@Entity(tableName = "settings")
data class Settings(
    @ColumnInfo(name = "weight_unit") val weightUnit: WeightUnit = WeightUnit.Kilograms,
    val theme: Theme = Theme.Dark,
    @ColumnInfo(name = "workout_page_style") val workoutPageStyle: WorkoutPageStyle = WorkoutPageStyle.Movers,
    @PrimaryKey override val id: String = ID,
    @ColumnInfo(name = "updated_at") override val updatedAt: Instant = notSavedYet,
    override val deleted: Boolean = false,
) : SyncedRecord {
    companion object {
        const val ID = "00000000-0000-4000-8000-000000000001"
    }
}
