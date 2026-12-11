package com.liftai.workout.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.liftai.workout.ai.AiProgressionEngine
import com.liftai.workout.data.WorkoutSessionEntity
import com.liftai.workout.data.WorkoutSetEntity
import com.liftai.workout.ui.theme.ElectricTeal
import com.liftai.workout.ui.theme.LimeAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProgressHistoryScreen(
    sessions: List<WorkoutSessionEntity>,
    allSets: List<WorkoutSetEntity>
) {
    val exerciseNames = remember(allSets) {
        allSets.map { it.exerciseName }.distinct().sorted()
    }
    var selectedExercise by remember(exerciseNames) {
        mutableStateOf(exerciseNames.firstOrNull())
    }
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Text(
                text = "Progress & History",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (exerciseNames.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(exerciseNames) { name ->
                        FilterChip(
                            selected = name == selectedExercise,
                            onClick = { selectedExercise = name },
                            label = { Text(name) }
                        )
                    }
                }
            }

            item {
                val points = remember(selectedExercise, allSets) {
                    allSets
                        .filter { it.exerciseName == selectedExercise }
                        .groupBy { it.sessionId }
                        .values
                        .map { sets ->
                            val ts = sets.minOf { it.loggedAt }
                            val best1Rm = sets.maxOf { AiProgressionEngine.estimate1RM(it.weightKg, it.reps) }
                            ts to best1Rm
                        }
                        .sortedBy { it.first }
                        .map { it.second }
                }
                if (points.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${selectedExercise ?: ""} — Est. 1RM Trend",
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Best: ${AiProgressionEngine.formatKg(points.max())} kg",
                                color = LimeAccent,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            StrengthTrendChart(points = points, modifier = Modifier.fillMaxWidth().height(140.dp))
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Completed & Logged Sessions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (sessions.isEmpty()) {
            item {
                Text(
                    text = "No workouts logged yet. Start a session on the Today tab!",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(sessions, key = { it.id }) { session ->
                val sessionSets = allSets.filter { it.sessionId == session.id }
                val totalVolume = sessionSets.sumOf { it.weightKg * it.reps }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(session.routineName, fontWeight = FontWeight.Bold)
                        Text(
                            text = dateFormat.format(Date(session.startedAt)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${sessionSets.size} sets logged • Volume: ${AiProgressionEngine.formatKg(totalVolume)} kg",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ElectricTeal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StrengthTrendChart(points: List<Double>, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.padding(top = 8.dp, bottom = 4.dp)) {
        if (points.size == 1) {
            drawCircle(
                color = LimeAccent,
                radius = 10f,
                center = Offset(size.width / 2f, size.height / 2f)
            )
            return@Canvas
        }
        val minVal = (points.minOrNull() ?: 0.0) * 0.95
        val maxVal = ((points.maxOrNull() ?: 1.0) * 1.05).coerceAtLeast(minVal + 1.0)
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)

        val path = Path()
        points.forEachIndexed { idx, value ->
            val x = idx * stepX
            val normalizedY = ((value - minVal) / (maxVal - minVal)).toFloat()
            val y = size.height - (normalizedY * size.height)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color = ElectricTeal, radius = 8f, center = Offset(x, y))
        }
        drawPath(
            path = path,
            color = LimeAccent,
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
    }
}
