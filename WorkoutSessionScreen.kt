package com.liftai.workout.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.liftai.workout.ai.AiProgressionEngine
import com.liftai.workout.ai.ProgressionAction
import com.liftai.workout.ai.ProgressionRecommendation
import com.liftai.workout.data.RoutineEntity
import com.liftai.workout.data.RoutineExerciseEntity
import com.liftai.workout.data.WorkoutSetEntity
import com.liftai.workout.ui.ActiveWorkoutState
import com.liftai.workout.ui.theme.ElectricTeal
import com.liftai.workout.ui.theme.LimeAccent
import com.liftai.workout.ui.theme.SuccessGreen
import com.liftai.workout.ui.theme.WarnAmber

@Composable
fun WorkoutSessionScreen(
    routines: List<RoutineEntity>,
    activeWorkout: ActiveWorkoutState,
    restTimerSeconds: Int,
    onSelectRoutine: (Long) -> Unit,
    onStartWorkout: (RoutineEntity) -> Unit,
    onFinishWorkout: () -> Unit,
    onLogSet: (String, Int, Double, Int, Double) -> Unit,
    onDeleteSet: (WorkoutSetEntity) -> Unit,
    onResetTimer: () -> Unit
) {
    val selectedRoutine = activeWorkout.routine
    val isSessionActive = activeWorkout.session != null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isSessionActive) "Live Session" else "Today's Workout",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = selectedRoutine?.name ?: "Create a routine to begin",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isSessionActive) {
                    Button(
                        onClick = onFinishWorkout,
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Finish")
                    }
                } else if (selectedRoutine != null) {
                    Button(onClick = { onStartWorkout(selectedRoutine) }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Start")
                    }
                }
            }
        }

        if (!isSessionActive && routines.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(routines) { routine ->
                        FilterChip(
                            selected = routine.id == selectedRoutine?.id,
                            onClick = { onSelectRoutine(routine.id) },
                            label = { Text(routine.name.substringBefore(" (")) }
                        )
                    }
                }
            }
        }

        if (restTimerSeconds > 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = ElectricTeal)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Rest Timer: ${restTimerSeconds / 60}:${String.format("%02d", restTimerSeconds % 60)}",
                                fontWeight = FontWeight.SemiBold,
                                color = ElectricTeal
                            )
                        }
                        TextButton(onClick = onResetTimer) {
                            Text("Reset 90s")
                        }
                    }
                }
            }
        }

        items(activeWorkout.exercises, key = { it.id }) { exercise ->
            val rec = activeWorkout.recommendations[exercise.exerciseName]
            val logged = activeWorkout.loggedSets.filter {
                it.exerciseName.equals(exercise.exerciseName, ignoreCase = true)
            }
            ExerciseSessionCard(
                exercise = exercise,
                recommendation = rec,
                loggedSets = logged,
                isSessionActive = isSessionActive,
                onLogSet = { weight, reps, rpe ->
                    onLogSet(exercise.exerciseName, logged.size + 1, weight, reps, rpe)
                },
                onDeleteSet = onDeleteSet
            )
        }
    }
}

@Composable
private fun ExerciseSessionCard(
    exercise: RoutineExerciseEntity,
    recommendation: ProgressionRecommendation?,
    loggedSets: List<WorkoutSetEntity>,
    isSessionActive: Boolean,
    onLogSet: (Double, Int, Double) -> Unit,
    onDeleteSet: (WorkoutSetEntity) -> Unit
) {
    var weightInput by remember(recommendation?.recommendedWeightKg) {
        mutableStateOf(
            recommendation?.let { AiProgressionEngine.formatKg(it.recommendedWeightKg) }
                ?: AiProgressionEngine.formatKg(exercise.startingWeightKg)
        )
    }
    var repsInput by remember(recommendation?.recommendedReps) {
        mutableStateOf((recommendation?.recommendedReps ?: exercise.minReps).toString())
    }
    var rpeInput by remember { mutableStateOf("8.0") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.exerciseName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${exercise.muscleGroup} • ${exercise.targetSets} sets × ${exercise.minReps}–${exercise.maxReps} reps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (recommendation != null) {
                val badgeColor = when (recommendation.action) {
                    ProgressionAction.INCREASE_WEIGHT -> LimeAccent
                    ProgressionAction.INCREASE_REPS -> ElectricTeal
                    ProgressionAction.DELOAD -> WarnAmber
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "AI Target: ${AiProgressionEngine.formatKg(recommendation.recommendedWeightKg)} kg × ${recommendation.recommendedReps} reps",
                                fontWeight = FontWeight.Bold,
                                color = badgeColor
                            )
                        }
                        Text(
                            text = recommendation.rationale,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (loggedSets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    loggedSets.forEach { set ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Set ${set.setNumber}: ${AiProgressionEngine.formatKg(set.weightKg)} kg × ${set.reps} reps (RPE ${set.rpe})",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            IconButton(onClick = { onDeleteSet(set) }, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete set",
                                    tint = Color(0xFFFF6B6B),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isSessionActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it },
                        label = { Text("kg") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = repsInput,
                        onValueChange = { repsInput = it },
                        label = { Text("Reps") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rpeInput,
                        onValueChange = { rpeInput = it },
                        label = { Text("RPE") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.9f)
                    )
                    FilledIconButton(
                        onClick = {
                            val w = weightInput.toDoubleOrNull() ?: 0.0
                            val r = repsInput.toIntOrNull() ?: 0
                            val rpe = rpeInput.toDoubleOrNull()?.coerceIn(5.0, 10.0) ?: 8.0
                            if (r > 0) {
                                onLogSet(w, r, rpe)
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Log set")
                    }
                }
            }
        }
    }
}
