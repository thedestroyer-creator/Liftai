package com.liftai.workout.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liftai.workout.LiftAiApplication
import com.liftai.workout.ai.AiProgressionEngine
import com.liftai.workout.ai.ProgressionRecommendation
import com.liftai.workout.data.EquipmentType
import com.liftai.workout.data.RoutineEntity
import com.liftai.workout.data.RoutineExerciseEntity
import com.liftai.workout.data.WorkoutSessionEntity
import com.liftai.workout.data.WorkoutSetEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ActiveWorkoutState(
    val session: WorkoutSessionEntity? = null,
    val routine: RoutineEntity? = null,
    val exercises: List<RoutineExerciseEntity> = emptyList(),
    val recommendations: Map<String, ProgressionRecommendation> = emptyMap(),
    val loggedSets: List<WorkoutSetEntity> = emptyList()
)

class WorkoutViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as LiftAiApplication).repository
    private val prefs = application.getSharedPreferences("liftai_prefs", Context.MODE_PRIVATE)

    val routines: StateFlow<List<RoutineEntity>> = repo.routines
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRoutineExercises: StateFlow<List<RoutineExerciseEntity>> = repo.allRoutineExercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<WorkoutSessionEntity>> = repo.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSets: StateFlow<List<WorkoutSetEntity>> = repo.allSets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeSessionId = MutableStateFlow<Long?>(null)
    private val _activeRoutineId = MutableStateFlow<Long?>(null)

    private val _restTimerSeconds = MutableStateFlow(0)
    val restTimerSeconds: StateFlow<Int> = _restTimerSeconds.asStateFlow()

    private val _geminiApiKey = MutableStateFlow(prefs.getString("gemini_api_key", "") ?: "")
    val geminiApiKey: StateFlow<String> = _geminiApiKey.asStateFlow()

    private val _aiCoachingNote = MutableStateFlow<String?>(null)
    val aiCoachingNote: StateFlow<String?> = _aiCoachingNote.asStateFlow()

    private val _isLoadingAiNote = MutableStateFlow(false)
    val isLoadingAiNote: StateFlow<Boolean> = _isLoadingAiNote.asStateFlow()

    val activeWorkout: StateFlow<ActiveWorkoutState> = combine(
        _activeSessionId,
        _activeRoutineId,
        routines,
        allRoutineExercises,
        sessions,
        allSets
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val sessionId = values[0] as Long?
        val routineId = values[1] as Long?
        @Suppress("UNCHECKED_CAST")
        val routineList = values[2] as List<RoutineEntity>
        @Suppress("UNCHECKED_CAST")
        val exerciseList = values[3] as List<RoutineExerciseEntity>
        @Suppress("UNCHECKED_CAST")
        val sessionList = values[4] as List<WorkoutSessionEntity>
        @Suppress("UNCHECKED_CAST")
        val setList = values[5] as List<WorkoutSetEntity>

        val routine = routineList.find { it.id == routineId } ?: routineList.firstOrNull()
        val session = sessionList.find { it.id == sessionId }
        val routineExercises = exerciseList.filter { it.routineId == routine?.id }
        val historicalSets = if (session != null) {
            setList.filter { it.sessionId != session.id }
        } else {
            setList
        }
        val recs = routineExercises.associate { ex ->
            ex.exerciseName to AiProgressionEngine.computeRecommendation(ex, historicalSets)
        }
        val currentSets = if (session != null) {
            setList.filter { it.sessionId == session.id }.sortedBy { it.id }
        } else {
            emptyList()
        }
        ActiveWorkoutState(
            session = session,
            routine = routine,
            exercises = routineExercises,
            recommendations = recs,
            loggedSets = currentSets
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ActiveWorkoutState())

    init {
        viewModelScope.launch {
            repo.seedDefaultRoutinesIfEmpty()
        }
        viewModelScope.launch {
            while (true) {
                delay(1000)
                if (_restTimerSeconds.value > 0) {
                    _restTimerSeconds.value -= 1
                }
            }
        }
    }

    fun selectRoutine(routineId: Long) {
        _activeRoutineId.value = routineId
        _aiCoachingNote.value = null
    }

    fun startWorkout(routine: RoutineEntity) {
        viewModelScope.launch {
            _activeRoutineId.value = routine.id
            val id = repo.startSession(routine)
            _activeSessionId.value = id
        }
    }

    fun finishWorkout() {
        val session = activeWorkout.value.session ?: return
        viewModelScope.launch {
            repo.completeSession(session)
            _activeSessionId.value = null
            _restTimerSeconds.value = 0
        }
    }

    fun logSet(exerciseName: String, setNumber: Int, weightKg: Double, reps: Int, rpe: Double) {
        val session = activeWorkout.value.session ?: return
        viewModelScope.launch {
            repo.logSet(session.id, exerciseName, setNumber, weightKg, reps, rpe)
            _restTimerSeconds.value = 90
        }
    }

    fun deleteSet(set: WorkoutSetEntity) {
        viewModelScope.launch { repo.deleteSet(set) }
    }

    fun resetRestTimer(seconds: Int = 90) {
        _restTimerSeconds.value = seconds
    }

    fun saveRoutine(id: Long, name: String, description: String, scheduledDays: String) {
        viewModelScope.launch {
            val savedId = repo.saveRoutine(
                RoutineEntity(
                    id = id,
                    name = name.trim(),
                    description = description.trim(),
                    scheduledDays = scheduledDays.trim()
                )
            )
            if (_activeRoutineId.value == null) {
                _activeRoutineId.value = savedId
            }
        }
    }

    fun deleteRoutine(routine: RoutineEntity) {
        viewModelScope.launch { repo.deleteRoutine(routine) }
    }

    fun saveRoutineExercise(
        id: Long,
        routineId: Long,
        exerciseName: String,
        muscleGroup: String,
        equipmentType: EquipmentType,
        targetSets: Int,
        minReps: Int,
        maxReps: Int,
        startingWeightKg: Double
    ) {
        viewModelScope.launch {
            repo.saveRoutineExercise(
                RoutineExerciseEntity(
                    id = id,
                    routineId = routineId,
                    exerciseName = exerciseName.trim(),
                    muscleGroup = muscleGroup.trim(),
                    equipmentType = equipmentType,
                    targetSets = targetSets,
                    minReps = minReps,
                    maxReps = maxReps,
                    startingWeightKg = startingWeightKg
                )
            )
        }
    }

    fun deleteRoutineExercise(exercise: RoutineExerciseEntity) {
        viewModelScope.launch { repo.deleteRoutineExercise(exercise) }
    }

    fun saveGeminiApiKey(key: String) {
        val trimmed = key.trim()
        prefs.edit().putString("gemini_api_key", trimmed).apply()
        _geminiApiKey.value = trimmed
    }

    fun generateAiCoachingBrief() {
        val state = activeWorkout.value
        val routine = state.routine ?: return
        val recs = state.exercises.mapNotNull { state.recommendations[it.exerciseName] }
        if (recs.isEmpty()) return

        viewModelScope.launch {
            _isLoadingAiNote.value = true
            val result = AiProgressionEngine.fetchGeminiCoachingNote(
                apiKey = _geminiApiKey.value,
                routineName = routine.name,
                recommendations = recs
            )
            _aiCoachingNote.value = result.getOrElse { err ->
                "Unable to fetch Gemini coaching note: ${err.message}"
            }
            _isLoadingAiNote.value = false
        }
    }
}
