package com.liftai.workout.data

import kotlinx.coroutines.flow.Flow

class WorkoutRepository(private val dao: WorkoutDao) {
    val routines: Flow<List<RoutineEntity>> = dao.observeRoutines()
    val allRoutineExercises: Flow<List<RoutineExerciseEntity>> = dao.observeAllRoutineExercises()
    val sessions: Flow<List<WorkoutSessionEntity>> = dao.observeSessions()
    val allSets: Flow<List<WorkoutSetEntity>> = dao.observeAllSets()

    fun observeExercisesForRoutine(routineId: Long): Flow<List<RoutineExerciseEntity>> =
        dao.observeExercisesForRoutine(routineId)

    fun observeSetsForSession(sessionId: Long): Flow<List<WorkoutSetEntity>> =
        dao.observeSetsForSession(sessionId)

    suspend fun seedDefaultRoutinesIfEmpty() {
        if (dao.getRoutineCount() > 0) return

        val pushId = dao.insertRoutine(
            RoutineEntity(
                name = "Push Day (Chest / Shoulders / Triceps)",
                description = "Compound pressing & hypertrophy focus",
                scheduledDays = "Mon, Thu"
            )
        )
        listOf(
            RoutineExerciseEntity(
                routineId = pushId,
                exerciseName = "Barbell Bench Press",
                muscleGroup = "Chest",
                equipmentType = EquipmentType.BARBELL,
                targetSets = 3,
                minReps = 6,
                maxReps = 10,
                startingWeightKg = 60.0,
                orderIndex = 0
            ),
            RoutineExerciseEntity(
                routineId = pushId,
                exerciseName = "Overhead Dumbbell Press",
                muscleGroup = "Shoulders",
                equipmentType = EquipmentType.DUMBBELL,
                targetSets = 3,
                minReps = 8,
                maxReps = 12,
                startingWeightKg = 16.0,
                orderIndex = 1
            ),
            RoutineExerciseEntity(
                routineId = pushId,
                exerciseName = "Incline Dumbbell Press",
                muscleGroup = "Chest",
                equipmentType = EquipmentType.DUMBBELL,
                targetSets = 3,
                minReps = 8,
                maxReps = 12,
                startingWeightKg = 20.0,
                orderIndex = 2
            ),
            RoutineExerciseEntity(
                routineId = pushId,
                exerciseName = "Cable Triceps Pushdown",
                muscleGroup = "Triceps",
                equipmentType = EquipmentType.MACHINE,
                targetSets = 3,
                minReps = 10,
                maxReps = 15,
                startingWeightKg = 22.5,
                orderIndex = 3
            )
        ).forEach { dao.insertRoutineExercise(it) }

        val pullId = dao.insertRoutine(
            RoutineEntity(
                name = "Pull Day (Back / Biceps)",
                description = "Vertical & horizontal pulling strength",
                scheduledDays = "Tue, Fri"
            )
        )
        listOf(
            RoutineExerciseEntity(
                routineId = pullId,
                exerciseName = "Barbell Bent-Over Row",
                muscleGroup = "Back",
                equipmentType = EquipmentType.BARBELL,
                targetSets = 3,
                minReps = 6,
                maxReps = 10,
                startingWeightKg = 55.0,
                orderIndex = 0
            ),
            RoutineExerciseEntity(
                routineId = pullId,
                exerciseName = "Lat Pulldown",
                muscleGroup = "Back",
                equipmentType = EquipmentType.MACHINE,
                targetSets = 3,
                minReps = 8,
                maxReps = 12,
                startingWeightKg = 45.0,
                orderIndex = 1
            ),
            RoutineExerciseEntity(
                routineId = pullId,
                exerciseName = "Dumbbell Hammer Curl",
                muscleGroup = "Biceps",
                equipmentType = EquipmentType.DUMBBELL,
                targetSets = 3,
                minReps = 10,
                maxReps = 14,
                startingWeightKg = 12.0,
                orderIndex = 2
            )
        ).forEach { dao.insertRoutineExercise(it) }

        val legsId = dao.insertRoutine(
            RoutineEntity(
                name = "Leg Day (Quads / Hamstrings / Calves)",
                description = "Lower body strength & stability",
                scheduledDays = "Wed, Sat"
            )
        )
        listOf(
            RoutineExerciseEntity(
                routineId = legsId,
                exerciseName = "Barbell Back Squat",
                muscleGroup = "Quads",
                equipmentType = EquipmentType.BARBELL,
                targetSets = 3,
                minReps = 5,
                maxReps = 8,
                startingWeightKg = 70.0,
                orderIndex = 0
            ),
            RoutineExerciseEntity(
                routineId = legsId,
                exerciseName = "Romanian Deadlift",
                muscleGroup = "Hamstrings",
                equipmentType = EquipmentType.BARBELL,
                targetSets = 3,
                minReps = 8,
                maxReps = 12,
                startingWeightKg = 60.0,
                orderIndex = 1
            ),
            RoutineExerciseEntity(
                routineId = legsId,
                exerciseName = "Leg Press",
                muscleGroup = "Quads",
                equipmentType = EquipmentType.MACHINE,
                targetSets = 3,
                minReps = 10,
                maxReps = 15,
                startingWeightKg = 100.0,
                orderIndex = 2
            )
        ).forEach { dao.insertRoutineExercise(it) }
    }

    suspend fun saveRoutine(routine: RoutineEntity): Long {
        return if (routine.id == 0L) {
            dao.insertRoutine(routine)
        } else {
            dao.updateRoutine(routine)
            routine.id
        }
    }

    suspend fun deleteRoutine(routine: RoutineEntity) = dao.deleteRoutine(routine)

    suspend fun saveRoutineExercise(exercise: RoutineExerciseEntity) {
        if (exercise.id == 0L) {
            dao.insertRoutineExercise(exercise)
        } else {
            dao.updateRoutineExercise(exercise)
        }
    }

    suspend fun deleteRoutineExercise(exercise: RoutineExerciseEntity) =
        dao.deleteRoutineExercise(exercise)

    suspend fun startSession(routine: RoutineEntity): Long =
        dao.insertSession(
            WorkoutSessionEntity(
                routineId = routine.id,
                routineName = routine.name
            )
        )

    suspend fun completeSession(session: WorkoutSessionEntity) {
        dao.updateSession(session.copy(completedAt = System.currentTimeMillis()))
    }

    suspend fun logSet(
        sessionId: Long,
        exerciseName: String,
        setNumber: Int,
        weightKg: Double,
        reps: Int,
        rpe: Double
    ) {
        dao.insertSet(
            WorkoutSetEntity(
                sessionId = sessionId,
                exerciseName = exerciseName,
                setNumber = setNumber,
                weightKg = weightKg,
                reps = reps,
                rpe = rpe
            )
        )
    }

    suspend fun deleteSet(set: WorkoutSetEntity) = dao.deleteSet(set)
}
