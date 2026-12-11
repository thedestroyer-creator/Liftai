package com.liftai.workout

import android.app.Application
import com.liftai.workout.data.LiftAiDatabase
import com.liftai.workout.data.WorkoutRepository

class LiftAiApplication : Application() {
    val database by lazy { LiftAiDatabase.getInstance(this) }
    val repository by lazy { WorkoutRepository(database.workoutDao()) }
}
