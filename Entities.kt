package com.liftai.workout.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class EquipmentType(val label: String, val defaultIncrementKg: Double) {
    BARBELL("Barbell", 2.5),
    DUMBBELL("Dumbbell", 2.0),
    MACHINE("Machine / Cable", 2.5),
    BODYWEIGHT("Bodyweight", 0.0)
}

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val scheduledDays: String = "Mon, Wed, Fri",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "routine_exercises",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("routineId")]
)
data class RoutineExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val exerciseName: String,
    val muscleGroup: String,
    val equipmentType: EquipmentType = EquipmentType.BARBELL,
    val targetSets: Int = 3,
    val minReps: Int = 8,
    val maxReps: Int = 12,
    val startingWeightKg: Double = 20.0,
    val orderIndex: Int = 0
)

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val routineName: String,
    val startedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val notes: String = ""
)

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("exerciseName")]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseName: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val rpe: Double = 8.0,
    val loggedAt: Long = System.currentTimeMillis()
)
