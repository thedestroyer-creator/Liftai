# LiftAI — Android Workout Tracker & AI Progression App

A complete Android Studio project (Kotlin + Jetpack Compose + Material 3 + Room) for tracking gym workouts, creating/editing routines, and automatically prescribing next-session weights and reps.

## Features
- **Today's Session & Live Logging**: Start any routine, view AI-prescribed **target weight (kg) & reps** per exercise, log sets with weight, reps, and RPE, and use the built-in 90s rest timer.
- **Routine Builder & Editor**: Pre-seeded with Push / Pull / Legs routines. Add, edit, or delete routines and exercises (muscle group, equipment type, target sets, rep range, starting weight).
- **AI Progression Engine (Offline + Optional Gemini API)**:
  - Uses **Double Progression + RPE Autoregulation + 3-Session Plateau/Deload Detection** (`AiProgressionEngine.kt`) to automatically calculate when to add weight (`+2.5 kg` barbell/machine, `+1.0 kg` dumbbell), add reps, consolidate, or deload (`-10%`).
  - Optionally add a **Gemini API Key** in the **AI Plan** tab to generate a live coaching brief for your session.
- **Progress & History**: Tracks completed sessions, total volume, and renders an **Estimated 1RM** trend chart per exercise.

## How to Build & Run
1. Unzip `LiftAI_Workout_Android_App.zip`.
2. Open the `LiftAI` folder in **Android Studio** (Ladybug or newer).
3. Wait for Gradle sync to finish, then click **Run** on an Android emulator or physical device (Android 8.0 / API 26+).
