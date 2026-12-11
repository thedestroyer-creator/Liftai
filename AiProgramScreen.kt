package com.liftai.workout.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.liftai.workout.ai.AiProgressionEngine
import com.liftai.workout.ai.ProgressionAction
import com.liftai.workout.data.RoutineEntity
import com.liftai.workout.ui.ActiveWorkoutState
import com.liftai.workout.ui.theme.ElectricTeal
import com.liftai.workout.ui.theme.LimeAccent
import com.liftai.workout.ui.theme.WarnAmber

@Composable
fun AiProgramScreen(
    routines: List<RoutineEntity>,
    activeWorkout: ActiveWorkoutState,
    geminiApiKey: String,
    aiCoachingNote: String?,
    isLoadingAiNote: Boolean,
    onSelectRoutine: (Long) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onGenerateCoachingBrief: () -> Unit
) {
    var showKeyDialog by remember { mutableStateOf(false) }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Progression Program",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Automatic weight & rep targets from your logged RPE & volume",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { showKeyDialog = true }) {
                    Icon(Icons.Default.Key, contentDescription = "Gemini API Key")
                }
            }
        }

        if (routines.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(routines) { routine ->
                        FilterChip(
                            selected = routine.id == activeWorkout.routine?.id,
                            onClick = { onSelectRoutine(routine.id) },
                            label = { Text(routine.name.substringBefore(" (")) }
                        )
                    }
                }
            }
        }

        if (geminiApiKey.isNotBlank()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Gemini AI Coach", fontWeight = FontWeight.Bold, color = ElectricTeal)
                            Button(onClick = onGenerateCoachingBrief, enabled = !isLoadingAiNote) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isLoadingAiNote) "Thinking..." else "Coach Brief")
                            }
                        }
                        if (aiCoachingNote != null) {
                            Text(aiCoachingNote, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        items(activeWorkout.exercises, key = { it.id }) { ex ->
            val rec = activeWorkout.recommendations[ex.exerciseName] ?: return@items
            val actionColor = when (rec.action) {
                ProgressionAction.INCREASE_WEIGHT -> LimeAccent
                ProgressionAction.INCREASE_REPS -> ElectricTeal
                ProgressionAction.DELOAD -> WarnAmber
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(ex.exerciseName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        AssistChip(
                            onClick = {},
                            label = { Text(rec.action.badge, color = actionColor) }
                        )
                    }
                    Text(
                        text = "Next Session: ${AiProgressionEngine.formatKg(rec.recommendedWeightKg)} kg × ${rec.recommendedReps} reps (${rec.targetSets} sets)",
                        style = MaterialTheme.typography.titleSmall,
                        color = LimeAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = rec.rationale,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Last: ${rec.lastSessionSummary ?: "No prior logs"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Est. 1RM: ${AiProgressionEngine.formatKg(rec.estimated1RM)} kg",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricTeal
                        )
                    }
                }
            }
        }
    }

    if (showKeyDialog) {
        var keyInput by remember { mutableStateOf(geminiApiKey) }
        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            title = { Text("Optional Gemini API Key") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "The AI progression engine works 100% offline. Add a Gemini API key if you also want personalized coaching briefs.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text("Gemini API Key") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveApiKey(keyInput)
                    showKeyDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showKeyDialog = false }) { Text("Cancel") }
            }
        )
    }
}
