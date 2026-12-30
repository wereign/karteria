package com.wereign.karteria.data

import androidx.room3.ColumnTypeConverter
import androidx.room3.ColumnTypeConverters
import androidx.room3.ConstructedBy
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.Upsert
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow

@Database(
    entities = [
        Exercise::class,
        Routine::class,
        RoutineExercise::class,
        Workout::class,
        WorkoutExercise::class,
        WorkoutSet::class,
        Settings::class,
    ],
    version = 1,
)
@ConstructedBy(KarteriaDatabaseConstructor::class)
@ColumnTypeConverters(Converters::class)
internal abstract class KarteriaDatabase : RoomDatabase() {
    abstract fun dao(): KarteriaDao
}

// Room generates the actual objects.
@Suppress("KotlinNoActualForExpect")
internal expect object KarteriaDatabaseConstructor : RoomDatabaseConstructor<KarteriaDatabase> {
    override fun initialize(): KarteriaDatabase
}

internal class Converters {
    @ColumnTypeConverter
    fun instantToMillis(instant: Instant): Long = instant.toEpochMilliseconds()

    @ColumnTypeConverter
    fun millisToInstant(millis: Long): Instant = Instant.fromEpochMilliseconds(millis)

    @ColumnTypeConverter
    fun musclesToKeys(muscles: List<Muscle>): String = muscles.joinToString(",") { it.key }

    @ColumnTypeConverter
    fun keysToMuscles(keys: String): List<Muscle> =
        if (keys.isEmpty()) emptyList() else keys.split(",").map(Muscle::fromKey)
}

/**
 * Lists leave deleted records out. Lookups by ID include them, so a past workout can still show the
 * name of an exercise that was deleted later.
 */
@Dao
internal interface KarteriaDao {
    @Upsert suspend fun upsert(exercise: Exercise)
    @Upsert suspend fun upsert(routine: Routine)
    @Upsert suspend fun upsert(routineExercise: RoutineExercise)
    @Upsert suspend fun upsert(workout: Workout)
    @Upsert suspend fun upsert(workoutExercise: WorkoutExercise)
    @Upsert suspend fun upsert(set: WorkoutSet)
    @Upsert suspend fun upsert(settings: Settings)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMissing(exercises: List<Exercise>)

    @Query("SELECT * FROM exercise WHERE id = :id")
    suspend fun exercise(id: String): Exercise?

    @Query("SELECT * FROM routine WHERE id = :id")
    suspend fun routine(id: String): Routine?

    @Query("SELECT * FROM routine_exercise WHERE id = :id")
    suspend fun routineExercise(id: String): RoutineExercise?

    @Query("SELECT * FROM workout WHERE id = :id")
    suspend fun workout(id: String): Workout?

    @Query("SELECT * FROM workout_exercise WHERE id = :id")
    suspend fun workoutExercise(id: String): WorkoutExercise?

    @Query("SELECT * FROM workout_set WHERE id = :id")
    suspend fun set(id: String): WorkoutSet?

    @Query("SELECT * FROM settings WHERE id = :id")
    suspend fun settings(id: String): Settings?

    @Query("SELECT * FROM exercise WHERE deleted = 0 ORDER BY name COLLATE NOCASE, id")
    fun observeExercises(): Flow<List<Exercise>>

    @Query("SELECT * FROM routine WHERE deleted = 0 ORDER BY name COLLATE NOCASE, id")
    fun observeRoutines(): Flow<List<Routine>>

    @Query("SELECT * FROM routine_exercise WHERE deleted = 0 ORDER BY routine_id, position, id")
    fun observeAllRoutineExercises(): Flow<List<RoutineExercise>>

    @Query("SELECT * FROM routine_exercise WHERE routine_id = :routineId AND deleted = 0 ORDER BY position, id")
    fun observeRoutineExercises(routineId: String): Flow<List<RoutineExercise>>

    @Query("SELECT * FROM routine_exercise WHERE routine_id = :routineId AND deleted = 0 ORDER BY position, id")
    suspend fun routineExercises(routineId: String): List<RoutineExercise>

    @Query("SELECT * FROM workout WHERE deleted = 0 ORDER BY started_at DESC, id")
    fun observeWorkouts(): Flow<List<Workout>>

    @Query("SELECT * FROM workout_exercise WHERE workout_id = :workoutId AND deleted = 0 ORDER BY position, id")
    fun observeWorkoutExercises(workoutId: String): Flow<List<WorkoutExercise>>

    @Query("SELECT * FROM workout_set WHERE workout_exercise_id = :workoutExerciseId AND deleted = 0 ORDER BY position, id")
    fun observeSets(workoutExerciseId: String): Flow<List<WorkoutSet>>

    @Query("SELECT * FROM settings WHERE id = :id AND deleted = 0")
    fun observeSettings(id: String): Flow<Settings?>

    // MAX keeps the last-changed time moving forward even if the device clock was set back.

    @Query("UPDATE exercise SET deleted = 1, updated_at = MAX(:now, updated_at + 1) WHERE id = :id AND deleted = 0")
    suspend fun deleteExercise(id: String, now: Instant)

    @Query("UPDATE routine SET deleted = 1, updated_at = MAX(:now, updated_at + 1) WHERE id = :id AND deleted = 0")
    suspend fun deleteRoutine(id: String, now: Instant)

    @Query("UPDATE routine_exercise SET deleted = 1, updated_at = MAX(:now, updated_at + 1) WHERE id = :id AND deleted = 0")
    suspend fun deleteRoutineExercise(id: String, now: Instant)

    @Query("UPDATE routine_exercise SET deleted = 1, updated_at = MAX(:now, updated_at + 1) WHERE routine_id = :routineId AND deleted = 0")
    suspend fun deleteExercisesOfRoutine(routineId: String, now: Instant)

    @Query("UPDATE workout SET deleted = 1, updated_at = MAX(:now, updated_at + 1) WHERE id = :id AND deleted = 0")
    suspend fun deleteWorkout(id: String, now: Instant)

    @Query("UPDATE workout_exercise SET deleted = 1, updated_at = MAX(:now, updated_at + 1) WHERE id = :id AND deleted = 0")
    suspend fun deleteWorkoutExercise(id: String, now: Instant)

    @Query("UPDATE workout_exercise SET deleted = 1, updated_at = MAX(:now, updated_at + 1) WHERE workout_id = :workoutId AND deleted = 0")
    suspend fun deleteExercisesOfWorkout(workoutId: String, now: Instant)

    @Query("UPDATE workout_set SET deleted = 1, updated_at = MAX(:now, updated_at + 1) WHERE id = :id AND deleted = 0")
    suspend fun deleteSet(id: String, now: Instant)

    @Query("UPDATE workout_set SET deleted = 1, updated_at = MAX(:now, updated_at + 1) WHERE workout_exercise_id = :workoutExerciseId AND deleted = 0")
    suspend fun deleteSetsOfWorkoutExercise(workoutExerciseId: String, now: Instant)

    @Query(
        "UPDATE workout_set SET deleted = 1, updated_at = MAX(:now, updated_at + 1) WHERE deleted = 0 AND " +
            "workout_exercise_id IN (SELECT id FROM workout_exercise WHERE workout_id = :workoutId)",
    )
    suspend fun deleteSetsOfWorkout(workoutId: String, now: Instant)
}
