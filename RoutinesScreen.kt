package com.liftai.workout.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.liftai.workout.ai.AiProgressionEngine
import com.liftai.workout.data.EquipmentType
import com.liftai.workout.data.RoutineEntity
import com.liftai.workout.data.RoutineExerciseEntity

@Composable
fun RoutinesScreen(
    routines: List<RoutineEntity>,
    allExercises: List<RoutineExerciseEntity>,
    onSaveRoutine: (Long, String, String, String) -> Unit,
    onDeleteRoutine: (RoutineEntity) -> Unit,
    onSaveExercise: (Long, Long, String, String, EquipmentType, Int, Int, Int, Double) -> Unit,
    onDeleteExercise: (RoutineExerciseEntity) -> Unit
) {
    var editingRoutine by remember { mutableStateOf<RoutineEntity?>(null) }
    var showNewRoutineDialog by remember { mutableStateOf(false) }
    var targetRoutineForExercise by remember { mutableStateOf<RoutineEntity?>(null) }
    var editingExercise by remember { mutableStateOf<RoutineExerciseEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNewRoutineDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New Routine") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            item {
                Text(
                    text = "Workout Routines",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            items(routines, key = { it.id }) { routine ->
                val exercises = allExercises.filter { it.routineId == routine.id }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = routine.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${routine.scheduledDays} • ${exercises.size} exercises",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { editingRoutine = routine }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Routine")
                                }
                                IconButton(onClick = { onDeleteRoutine(routine) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Routine", tint = Color(0xFFFF6B6B))
                                }
                            }
                        }

                        HorizontalDivider()

                        exercises.forEach { ex ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ex.exerciseName, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = "${ex.muscleGroup} • ${ex.equipmentType.label} • ${ex.targetSets}×${ex.minReps}-${ex.maxReps} @ ${AiProgressionEngine.formatKg(ex.startingWeightKg)} kg",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(onClick = { editingExercise = ex }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Exercise", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteExercise(ex) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Exercise", tint = Color(0xFFFF6B6B), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        TextButton(onClick = { targetRoutineForExercise = routine }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Exercise")
                        }
                    }
                }
            }
        }
    }

    if (showNewRoutineDialog || editingRoutine != null) {
        RoutineDialog(
            initial = editingRoutine,
            onDismiss = {
                showNewRoutineDialog = false
                editingRoutine = null
            },
            onSave = { name, desc, days ->
                onSaveRoutine(editingRoutine?.id ?: 0L, name, desc, days)
                showNewRoutineDialog = false
                editingRoutine = null
            }
        )
    }

    if (targetRoutineForExercise != null || editingExercise != null) {
        val rId = editingExercise?.routineId ?: targetRoutineForExercise!!.id
        ExerciseDialog(
            initial = editingExercise,
            onDismiss = {
                targetRoutineForExercise = null
                editingExercise = null
            },
            onSave = { name, muscle, equip, sets, minR, maxR, startW ->
                onSaveExercise(editingExercise?.id ?: 0L, rId, name, muscle, equip, sets, minR, maxR, startW)
                targetRoutineForExercise = null
                editingExercise = null
            }
        )
    }
}

@Composable
private fun RoutineDialog(
    initial: RoutineEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var days by remember { mutableStateOf(initial?.scheduledDays ?: "Mon, Thu") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Routine" else "Edit Routine") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Routine Name") })
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Focus / Notes") })
                OutlinedTextField(value = days, onValueChange = { days = it }, label = { Text("Days (e.g. Mon, Thu)") })
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name, desc, days) },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseDialog(
    initial: RoutineExerciseEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, EquipmentType, Int, Int, Int, Double) -> Unit
) {
    var name by remember { mutableStateOf(initial?.exerciseName ?: "") }
    var muscle by remember { mutableStateOf(initial?.muscleGroup ?: "Chest") }
    var equipment by remember { mutableStateOf(initial?.equipmentType ?: EquipmentType.BARBELL) }
    var sets by remember { mutableStateOf((initial?.targetSets ?: 3).toString()) }
    var minReps by remember { mutableStateOf((initial?.minReps ?: 8).toString()) }
    var maxReps by remember { mutableStateOf((initial?.maxReps ?: 12).toString()) }
    var weight by remember { mutableStateOf((initial?.startingWeightKg ?: 20.0).toString()) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Exercise" else "Edit Exercise") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Exercise Name") })
                OutlinedTextField(value = muscle, onValueChange = { muscle = it }, label = { Text("Muscle Group") })
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = equipment.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Equipment") },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        EquipmentType.entries.forEach { eq ->
                            DropdownMenuItem(
                                text = { Text(eq.label) },
                                onClick = {
                                    equipment = eq
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sets,
                        onValueChange = { sets = it },
                        label = { Text("Sets") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minReps,
                        onValueChange = { minReps = it },
                        label = { Text("Min Reps") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxReps,
                        onValueChange = { maxReps = it },
                        label = { Text("Max Reps") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it },
                    label = { Text("Starting Weight (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            name,
                            muscle,
                            equipment,
                            sets.toIntOrNull() ?: 3,
                            minReps.toIntOrNull() ?: 8,
                            maxReps.toIntOrNull() ?: 12,
                            weight.toDoubleOrNull() ?: 20.0
                        )
                    }
                },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
