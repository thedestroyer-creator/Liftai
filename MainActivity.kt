package com.liftai.workout

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.liftai.workout.ui.WorkoutViewModel
import com.liftai.workout.ui.screens.AiProgramScreen
import com.liftai.workout.ui.screens.ProgressHistoryScreen
import com.liftai.workout.ui.screens.RoutinesScreen
import com.liftai.workout.ui.screens.WorkoutSessionScreen
import com.liftai.workout.ui.theme.LiftAiTheme

private enum class NavTab(val label: String) {
    TODAY("Today"),
    AI_PLAN("AI Plan"),
    ROUTINES("Routines"),
    PROGRESS("Progress")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LiftAiTheme {
                LiftAiApp()
            }
        }
    }
}

@Composable
fun LiftAiApp(vm: WorkoutViewModel = viewModel()) {
    var currentTab by remember { mutableStateOf(NavTab.TODAY) }
    val routines by vm.routines.collectAsState()
    val allExercises by vm.allRoutineExercises.collectAsState()
    val sessions by vm.sessions.collectAsState()
    val allSets by vm.allSets.collectAsState()
    val activeWorkout by vm.activeWorkout.collectAsState()
    val restTimer by vm.restTimerSeconds.collectAsState()
    val apiKey by vm.geminiApiKey.collectAsState()
    val aiNote by vm.aiCoachingNote.collectAsState()
    val isLoadingNote by vm.isLoadingAiNote.collectAsState()

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == NavTab.TODAY,
                    onClick = { currentTab = NavTab.TODAY },
                    icon = { Icon(Icons.Default.FitnessCenter, contentDescription = null) },
                    label = { Text(NavTab.TODAY.label) }
                )
                NavigationBarItem(
                    selected = currentTab == NavTab.AI_PLAN,
                    onClick = { currentTab = NavTab.AI_PLAN },
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                    label = { Text(NavTab.AI_PLAN.label) }
                )
                NavigationBarItem(
                    selected = currentTab == NavTab.ROUTINES,
                    onClick = { currentTab = NavTab.ROUTINES },
                    icon = { Icon(Icons.Default.EditNote, contentDescription = null) },
                    label = { Text(NavTab.ROUTINES.label) }
                )
                NavigationBarItem(
                    selected = currentTab == NavTab.PROGRESS,
                    onClick = { currentTab = NavTab.PROGRESS },
                    icon = { Icon(Icons.Default.ShowChart, contentDescription = null) },
                    label = { Text(NavTab.PROGRESS.label) }
                )
            }
        }
    ) { innerPadding ->
        Surface(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                NavTab.TODAY -> WorkoutSessionScreen(
                    routines = routines,
                    activeWorkout = activeWorkout,
                    restTimerSeconds = restTimer,
                    onSelectRoutine = vm::selectRoutine,
                    onStartWorkout = vm::startWorkout,
                    onFinishWorkout = vm::finishWorkout,
                    onLogSet = vm::logSet,
                    onDeleteSet = vm::deleteSet,
                    onResetTimer = { vm.resetRestTimer(90) }
                )
                NavTab.AI_PLAN -> AiProgramScreen(
                    routines = routines,
                    activeWorkout = activeWorkout,
                    geminiApiKey = apiKey,
                    aiCoachingNote = aiNote,
                    isLoadingAiNote = isLoadingNote,
                    onSelectRoutine = vm::selectRoutine,
                    onSaveApiKey = vm::saveGeminiApiKey,
                    onGenerateCoachingBrief = vm::generateAiCoachingBrief
                )
                NavTab.ROUTINES -> RoutinesScreen(
                    routines = routines,
                    allExercises = allExercises,
                    onSaveRoutine = vm::saveRoutine,
                    onDeleteRoutine = vm::deleteRoutine,
                    onSaveExercise = vm::saveRoutineExercise,
                    onDeleteExercise = vm::deleteRoutineExercise
                )
                NavTab.PROGRESS -> ProgressHistoryScreen(
                    sessions = sessions,
                    allSets = allSets
                )
            }
        }
    }
}
