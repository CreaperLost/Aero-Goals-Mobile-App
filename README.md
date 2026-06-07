# 🎯 Daily Goals & Habit Tracker

[![Android Platform](https://img.shields.io/badge/Platform-Android-3DDC84.svg?style=flat-square&logo=android)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9+-7F52FF.svg?style=flat-square&logo=kotlin)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack-Compose-4285F4.svg?style=flat-square&logo=jetpackcompose)](https://developer.android.com/jetpack/compose)
[![Gemini](https://img.shields.io/badge/AI-Gemini%203.5%20Flash-F3A505.svg?style=flat-square)](https://ai.google.dev)

A modern, offline-first Android application designed to build habits, track statistics, and maintain personal streaks. Powered by an interactive Jetpack Compose UI and enhanced with **Gemini AI** to deliver personalized coach motivation, automated evening reflection mood analysis, and custom habit recommendation cards.

---

## 🌟 Key Features

*   📅 **Habit & Goal Logging:** Create, edit, and schedule daily routines categorized into **Health**, **Fitness**, **Mind**, and **Work**.
*   📊 **Visual Progress Insights:**
    *   **14-Day Completion Heatmap:** Beautiful color-graded visual grid showing goal completion patterns.
    *   **Weekly Analytics Card:** Displays relative completion percentages for the last 7 days.
    *   **Smart Streak Metrics:** Dynamic tracking of your **Current Streak** and all-time **Best Streak**.
*   🧠 **Gemini AI Intelligence:**
    *   **Success Coach Motivation:** Tailored motivation quotes based on your current completion rate and streaks.
    *   **Evening Reflections & Mood Tagging:** An empathetic journal companion that automatically tags your evening reflections with custom mood tags and emojis (e.g. *Focused 🎯*, *Frustrated 😤*, *Peaceful 🧘*).
    *   **Atomic Habits Suggestions:** Instantly generate SMART, concrete daily habit recommendations using James Clear's Atomic Habits principles based on selected categories.
*   ⏰ **Local Alarm Reminders:** Scheduled local habit reminders using Android's `AlarmManager` with custom times and active background notifications.
*   💾 **Offline-First Storage:** Local persistence powered by **Room Database** (SQLite), ensuring absolute privacy and instant performance. Falls back to graceful local defaults if the network or API keys are unavailable.

---

## 🛠️ Architecture & Tech Stack

This project is built using modern Android development practices:

*   **UI Framework:** Jetpack Compose (Declarative Material 3 Components)
*   **Database:** SQLite via Room ORM for offline persistence
*   **Asynchronous Flow:** Kotlin Coroutines & `StateFlow` reactive pipelines
*   **Networking:** Retrofit + OkHttp + Moshi for reliable Type-Safe JSON networking
*   **Secrets Management:** Secrets Gradle Plugin for secure environment injection
*   **Dependency Injection:** Android Architecture Components (`ViewModel`, `AndroidViewModel`)

---

## 🚀 Setup & Installation

Follow these steps to build, run, and customize the application locally:

### 1. Prerequisites
*   [Android Studio](https://developer.android.com/studio) (Koala or newer recommended)
*   JDK 11 or JDK 17
*   A [Gemini API Key](https://aistudio.google.com/) (Free tier works perfectly)

### 2. Import the Project
1.  Clone the repository or download the source code package.
2.  Open Android Studio, select **File -> Open**, and choose the project's root folder.
3.  Let Android Studio download dependencies and complete the Gradle sync.

### 3. Configure Gemini AI API Key
We use the **Secrets Gradle Plugin** to load key credentials safely. This ensures sensitive API keys are **never** committed to public repositories.

1.  Create a file named `.env` in the project root directory (same directory as `.env.example`).
2.  Add your Gemini API Key in the file like this:
    ```env
    GEMINI_API_KEY=your_actual_gemini_api_key_here
    ```
3.  *Note: The `.env` and `local.properties` files are already included in `.gitignore` to prevent secret leaks.*

### 4. Build and Run
1.  Connect your physical Android device via USB debugging or start an Android Emulator.
2.  Press **Run (Shift + F10 / Green Play Button)** in Android Studio.
3.  The application will automatically build, generate the `BuildConfig` bindings for the API key, and install the APK onto your device.

---

## 🧩 Extending & Customizing the Project

The codebase is highly modular and designed for easy extension by developers:

### Customizing the AI Assistant's Persona
You can easily adjust the assistant's behavior, prompt templates, or fallback values by editing the `GeminiService.kt` file:
*   **Coach Motivation Prompt:** Locate `generateMotivation(...)` in `GeminiService.kt` to change the tone, style, or specific questions of the motivation prompt.
*   **Reflection Mood Analysis Emojis:** Locate `analyzeReflectionMood(...)` in `GeminiService.kt` to modify the rules of mood categorization or append custom emojis.
*   **SMART Suggestions Formats:** Modify the instruction block in `generateHabitSuggestions(...)` in `GeminiService.kt` to refine recommended habit durations, difficulty levels, or structures.

### Adding New Habit Categories
1.  Open `DailyGoal.kt` (or wherever the Category definitions are situated).
2.  In `GeminiService.kt`, add your new category in the `getOfflineSuggestions` fallback switch statement to ensure robust offline functionality.
3.  Update your UI components in `MainActivity.kt` to list the newly added categories in dropdowns or filter chips.

---

## 🔒 Security Best Practices for Git
Before pushing your project to a public repository:
1.  **Check Untracked Files:** Run `git status` to ensure local workspace files are correctly omitted.
2.  **Ensure `.env` exclusion:** Check that your API key remains solely within your local `.env` file and has not been hardcoded into any `.gradle` or `.kt` source file.
3.  **Local Secrets Protection:** Our customized `.gitignore` ignores:
    *   `.env`
    *   `local.properties`
    *   `.build-outputs/`
    *   `debug.keystore`
    *   `debug.keystore.base64`
