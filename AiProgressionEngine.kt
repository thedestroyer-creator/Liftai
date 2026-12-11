package com.liftai.workout.ai

import com.liftai.workout.data.EquipmentType
import com.liftai.workout.data.RoutineExerciseEntity
import com.liftai.workout.data.WorkoutSetEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

enum class ProgressionAction(val badge: String) {
    INCREASE_WEIGHT("Level Up +Weight"),
    INCREASE_REPS("Build Reps"),
    HOLD_CONSOLIDATE("Consolidate"),
    DELOAD("Smart Deload"),
    BASELINE("Starting Target")
}

data class ProgressionRecommendation(
    val exerciseName: String,
    val recommendedWeightKg: Double,
    val recommendedReps: Int,
    val targetSets: Int,
    val action: ProgressionAction,
    val rationale: String,
    val estimated1RM: Double,
    val lastSessionSummary: String?
)

object AiProgressionEngine {

    fun computeRecommendation(
        exercise: RoutineExerciseEntity,
        historySets: List<WorkoutSetEntity>
    ): ProgressionRecommendation {
        val exerciseSets = historySets
            .filter { it.exerciseName.equals(exercise.exerciseName, ignoreCase = true) }
            .sortedByDescending { it.loggedAt }

        if (exerciseSets.isEmpty()) {
            return ProgressionRecommendation(
                exerciseName = exercise.exerciseName,
                recommendedWeightKg = roundToGymIncrement(exercise.startingWeightKg, exercise.equipmentType),
                recommendedReps = exercise.minReps,
                targetSets = exercise.targetSets,
                action = ProgressionAction.BASELINE,
                rationale = "First tracked session. Start at ${formatKg(exercise.startingWeightKg)} kg for ${exercise.minReps} reps to calibrate your baseline.",
                estimated1RM = estimate1RM(exercise.startingWeightKg, exercise.minReps),
                lastSessionSummary = null
            )
        }

        val sessions = exerciseSets.groupBy { it.sessionId }.values.toList()
        val lastSession = sessions.first()
        val avgWeight = lastSession.map { it.weightKg }.average()
        val avgReps = lastSession.map { it.reps }.average()
        val minLoggedReps = lastSession.minOf { it.reps }
        val avgRpe = lastSession.map { it.rpe }.average()
        val best1RM = exerciseSets.maxOf { estimate1RM(it.weightKg, it.reps) }
        val increment = exercise.equipmentType.defaultIncrementKg

        val lastSummary = "${formatKg(avgWeight)} kg × ${avgReps.roundToInt()} reps (RPE ${String.format("%.1f", avgRpe)})"

        if (sessions.size >= 3) {
            val s0Max = sessions[0].maxOf { estimate1RM(it.weightKg, it.reps) }
            val s1Max = sessions[1].maxOf { estimate1RM(it.weightKg, it.reps) }
            val s2Max = sessions[2].maxOf { estimate1RM(it.weightKg, it.reps) }
            val stalled = s0Max <= s1Max && s1Max <= s2Max && avgRpe >= 9.0
            if (stalled && avgWeight > 0) {
                val deloadWeight = roundToGymIncrement(avgWeight * 0.90, exercise.equipmentType)
                return ProgressionRecommendation(
                    exerciseName = exercise.exerciseName,
                    recommendedWeightKg = deloadWeight,
                    recommendedReps = exercise.minReps,
                    targetSets = exercise.targetSets,
                    action = ProgressionAction.DELOAD,
                    rationale = "Fatigue/plateau detected across 3 sessions at high RPE. Drop 10% to ${formatKg(deloadWeight)} kg to resensitize strength gains.",
                    estimated1RM = best1RM,
                    lastSessionSummary = lastSummary
                )
            }
        }

        if (minLoggedReps >= exercise.maxReps && avgRpe <= 9.0) {
            val nextWeight = if (exercise.equipmentType == EquipmentType.BODYWEIGHT) {
                avgWeight
            } else {
                roundToGymIncrement(avgWeight + increment, exercise.equipmentType)
            }
            val nextReps = if (exercise.equipmentType == EquipmentType.BODYWEIGHT) {
                exercise.maxReps + 1
            } else {
                exercise.minReps
            }
            return ProgressionRecommendation(
                exerciseName = exercise.exerciseName,
                recommendedWeightKg = nextWeight,
                recommendedReps = nextReps,
                targetSets = exercise.targetSets,
                action = ProgressionAction.INCREASE_WEIGHT,
                rationale = "You hit ${exercise.maxReps}+ reps cleanly (RPE ${String.format("%.1f", avgRpe)}). Add +${formatKg(increment)} kg and reset target to $nextReps reps.",
                estimated1RM = best1RM,
                lastSessionSummary = lastSummary
            )
        }

        if (avgRpe <= 7.5 && avgReps >= exercise.minReps) {
            val nextReps = (avgReps.roundToInt() + 2).coerceAtMost(exercise.maxReps)
            return ProgressionRecommendation(
                exerciseName = exercise.exerciseName,
                recommendedWeightKg = roundToGymIncrement(avgWeight, exercise.equipmentType),
                recommendedReps = nextReps,
                targetSets = exercise.targetSets,
                action = ProgressionAction.INCREASE_REPS,
                rationale = "Last session felt light (RPE ${String.format("%.1f", avgRpe)}). Push to $nextReps reps at ${formatKg(avgWeight)} kg.",
                estimated1RM = best1RM,
                lastSessionSummary = lastSummary
            )
        }

        if (avgReps >= exercise.minReps && avgRpe < 9.5) {
            val nextReps = (avgReps.roundToInt() + 1).coerceAtMost(exercise.maxReps)
            return ProgressionRecommendation(
                exerciseName = exercise.exerciseName,
                recommendedWeightKg = roundToGymIncrement(avgWeight, exercise.equipmentType),
                recommendedReps = nextReps,
                targetSets = exercise.targetSets,
                action = ProgressionAction.INCREASE_REPS,
                rationale = "Progressive overload step: keep ${formatKg(avgWeight)} kg and aim for $nextReps reps per set.",
                estimated1RM = best1RM,
                lastSessionSummary = lastSummary
            )
        }

        return ProgressionRecommendation(
            exerciseName = exercise.exerciseName,
            recommendedWeightKg = roundToGymIncrement(avgWeight, exercise.equipmentType),
            recommendedReps = exercise.minReps,
            targetSets = exercise.targetSets,
            action = ProgressionAction.HOLD_CONSOLIDATE,
            rationale = "Consolidate ${formatKg(avgWeight)} kg until all sets reach ${exercise.minReps} reps with cleaner form (RPE < 9).",
            estimated1RM = best1RM,
            lastSessionSummary = lastSummary
        )
    }

    fun estimate1RM(weightKg: Double, reps: Int): Double {
        if (weightKg <= 0 || reps <= 0) return 0.0
        if (reps == 1) return weightKg
        return weightKg * (1.0 + reps / 30.0)
    }

    fun roundToGymIncrement(weight: Double, equipment: EquipmentType): Double {
        if (equipment == EquipmentType.BODYWEIGHT) return 0.0
        val step = if (equipment == EquipmentType.DUMBBELL) 1.0 else 2.5
        return ((weight / step).roundToInt() * step).coerceAtLeast(0.0)
    }

    fun formatKg(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString() else String.format("%.1f", value)
    }

    suspend fun fetchGeminiCoachingNote(
        apiKey: String,
        routineName: String,
        recommendations: List<ProgressionRecommendation>
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("No Gemini API key configured"))
        }
        runCatching {
            val summaryLines = recommendations.joinToString("\n") { rec ->
                "- ${rec.exerciseName}: Target ${formatKg(rec.recommendedWeightKg)} kg x ${rec.recommendedReps} reps (${rec.targetSets} sets) | Action: ${rec.action.badge} | Last: ${rec.lastSessionSummary ?: "None"}"
            }
            val prompt = """
                You are an expert strength & hypertrophy coach. Review today's "$routineName" AI progression plan and give a concise 3-bullet coaching brief (focus cues, warm-up tip, and recovery/RPE guidance). Keep it under 90 words.
                Plan:
                $summaryLines
            """.trimIndent()

            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${apiKey.trim()}")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                connectTimeout = 10000
                readTimeout = 15000
            }

            val payload = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", prompt)
                            })
                        })
                    })
                })
            }

            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) {
                error("Gemini API error ($code): $responseText")
            }
            val json = JSONObject(responseText)
            json.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
                .trim()
        }
    }
}
