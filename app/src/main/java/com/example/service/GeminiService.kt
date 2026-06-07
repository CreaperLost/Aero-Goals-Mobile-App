package com.example.service

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class Part(
    @Json(name = "text") val text: String
)

@JsonClass(generateAdapter = true)
data class Content(
    @Json(name = "parts") val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    @Json(name = "contents") val contents: List<Content>
)

@JsonClass(generateAdapter = true)
data class PartResponse(
    @Json(name = "text") val text: String?
)

@JsonClass(generateAdapter = true)
data class ContentResponse(
    @Json(name = "parts") val parts: List<PartResponse>?
)

@JsonClass(generateAdapter = true)
data class Candidate(
    @Json(name = "content") val content: ContentResponse?
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    @Json(name = "candidates") val candidates: List<Candidate>?
)

interface GeminiApi {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object GeminiService {
    private const val TAG = "GeminiService"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    fun isAiAvailable(): Boolean {
        val key = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }
        return key.isNotEmpty() && key != "MY_GEMINI_API_KEY"
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create())
        .build()

    private val api = retrofit.create(GeminiApi::class.java)

    suspend fun generateMotivation(tasksTotal: Int, tasksCompleted: Int, currentStreak: Int): String {
        val key = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (key.isEmpty() || key == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API Key is not set or placeholder. Falling back to offline motivation.")
            return getOfflineMotivation(tasksTotal, tasksCompleted, currentStreak)
        }

        val prompt = """
            You are a highly motivating personal success coach. 
            The user is tracking their daily list of goals.
            Here is their current progress for today:
            - Completing ${tasksCompleted} out of ${tasksTotal} goals.
            - Current daily completion streak: ${currentStreak} days.
            
            Based on these stats, write a brief, hyper-inspiring, 1-2 sentence daily reminder or quote to keep their drive extremely high. 
            Be active, direct, positive, and don't use boring corporate slogans. Make it punchy and genuine.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt))))
        )

        return try {
            val response = api.generateContent(key, request)
            val resultText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            resultText?.trim() ?: getOfflineMotivation(tasksTotal, tasksCompleted, currentStreak)
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching Gemini motivation", e)
            getOfflineMotivation(tasksTotal, tasksCompleted, currentStreak)
        }
    }

    private fun getOfflineMotivation(total: Int, completed: Int, streak: Int): String {
        val quotes = listOf(
            "Every step forward is progress. Keep pushing, you've got this!",
            "Small daily discipline leads to massive long-term success.",
            "Streaks are built one day at a time. Protect your progress!",
            "You are what you repeatedly do. Excellence is a daily habit.",
            "Energy flows where attention goes. Focus on your goals today!",
            "Success is the sum of small effort, repeated day in and day out.",
            "Don't limit your challenges. Challenge your limits!",
            "Action is the foundational key to all success. Complete your list!"
        )
        if (streak > 0) {
            return "You're on a $streak-day streak! Keep the fire burning bright today."
        }
        if (total > 0 && completed == total) {
            return "Amazing! 100% completed today. Rest up, protect your momentum!"
        }
        return quotes.random()
    }

    suspend fun analyzeReflectionMood(journalText: String): String {
        if (journalText.isBlank()) return "Neutral 😐"

        val key = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (key.isEmpty() || key == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API Key is not set or placeholder. Falling back to offline mood calculation.")
            return getOfflineMood(journalText)
        }

        val prompt = """
            You are an empathetic, insightful mental health companion. 
            A user has just written down their personal daily reflection:
            "${journalText}"
            
            Analyze the emotional vibe of their writing. 
            Identify their mood and represent it as a concise title and a single relevant emoji.
            Example outputs:
            - Balanced 🧘
            - Fired Up 🔥
            - Anxious 🌧️
            - Restless 🍃
            - Tired 😴
            - Overjoyed 🎉
            - Focused 🎯
            - Peaceful 🌿
            
            Respond ONLY with the mood title and emoji. Do not write any other letters, notes, or introductions. Keep it compact.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt))))
        )

        return try {
            val response = api.generateContent(key, request)
            val resultText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            resultText?.trim() ?: getOfflineMood(journalText)
        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing mood with Gemini", e)
            getOfflineMood(journalText)
        }
    }

    private fun getOfflineMood(text: String): String {
        val lowercase = text.lowercase()
        return when {
            lowercase.contains("happy") || lowercase.contains("glad") || lowercase.contains("good") || lowercase.contains("great") || lowercase.contains("awesome") -> "Happy 😊"
            lowercase.contains("sad") || lowercase.contains("cry") || lowercase.contains("bad") || lowercase.contains("hurt") -> "Melancholy 🌧️"
            lowercase.contains("tire") || lowercase.contains("sleep") || lowercase.contains("exhaust") || lowercase.contains("drain") -> "Tired 😴"
            lowercase.contains("angry") || lowercase.contains("mad") || lowercase.contains("furious") || lowercase.contains("annoy") -> "Frustrated 😤"
            lowercase.contains("calm") || lowercase.contains("peace") || lowercase.contains("relax") || lowercase.contains("meditat") -> "Peaceful 🧘"
            lowercase.contains("work") || lowercase.contains("busy") || lowercase.contains("comput") || lowercase.contains("code") || lowercase.contains("produce") -> "Productive 🔥"
            else -> "Reflective 📝"
        }
    }

    suspend fun generateHabitSuggestions(category: String): List<Pair<String, String>> {
        val key = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (key.isEmpty() || key == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API Key is not set or placeholder. Falling back to offline habit suggestions.")
            return getOfflineSuggestions(category)
        }

        val prompt = """
            You are an expert personal productivity coach specialized in James Clear's Atomic Habits principles.
            Generate exactly 3 SMART, highly actionable, and creative daily habit recommendations for the category "${category}".
            
            Format each recommendation exactly as:
            Title: [punchy habit title, max 5 words]
            Description: [very short, concrete instruction on what to do, max 15 words]
            --
            
            Make sure you strictly follow this format with double hyphens separating each recommendation. Keep the description simple and doable (e.g. "Do 10 pushups immediately after making your morning bed" or "Read 5 pages of a book before touching your phone"). Do not add any introduction or bullet points before or after.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt))))
        )

        return try {
            val response = api.generateContent(key, request)
            val resultText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (resultText != null) {
                parseHabitSuggestions(resultText, category)
            } else {
                getOfflineSuggestions(category)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error generating habit suggestions with Gemini", e)
            getOfflineSuggestions(category)
        }
    }

    private fun parseHabitSuggestions(text: String, category: String): List<Pair<String, String>> {
        val suggestions = mutableListOf<Pair<String, String>>()
        try {
            val items = text.split("--")
            for (item in items) {
                if (item.isBlank()) continue
                var title = ""
                var desc = ""
                val lines = item.trim().lines()
                for (line in lines) {
                    val trimmedLine = line.trim()
                    if (trimmedLine.startsWith("Title:", ignoreCase = true)) {
                        title = trimmedLine.substringAfter("Title:").trim()
                    } else if (trimmedLine.startsWith("Description:", ignoreCase = true)) {
                        desc = trimmedLine.substringAfter("Description:").trim()
                    }
                }
                if (title.isNotEmpty() && desc.isNotEmpty()) {
                    suggestions.add(Pair(title, desc))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing habit suggestions, using fallback", e)
        }
        return if (suggestions.isNotEmpty()) suggestions else getOfflineSuggestions(category)
    }

    fun getOfflineSuggestions(category: String): List<Pair<String, String>> {
        return when (category.lowercase()) {
            "health" -> listOf(
                Pair("Morning Hydration", "Drink 2 glasses of water right after waking up to activate your body."),
                Pair("Posture Check", "Stand flat against a wall for 2 minutes to reset your posture."),
                Pair("Daily Apple", "Eat one piece of fresh fruit as an afternoon snack.")
            )
            "fitness" -> listOf(
                Pair("Quick Pushup Set", "Do 10 clean pushups right next to your bed before breakfast."),
                Pair("Plank Hold", "Engage your core with a steady 60-second elbow plank."),
                Pair("Stretching Routine", "Complete 5 minutes of gentle full-body stretches after work.")
            )
            "mind" -> listOf(
                Pair("Five-Breath Pause", "Inhale deeply for 5 counts, hold for 5, and exhale for 5 to soothe stress."),
                Pair("Gratitude Scribble", "Write down 3 tiny things you are genuinely thankful for today."),
                Pair("Digital Silence", "Turn off all device notifications for 1 hour of quiet focus.")
            )
            "work" -> listOf(
                Pair("Clean Slate Desk", "Spend 2 minutes clearing your work area before starting your day."),
                Pair("Single-Task Block", "Work for 25 minutes without opening any secondary tabs."),
                Pair("Inbox Zero Sweep", "Sort your inbox for 10 minutes and archive non-essential threads.")
            )
            else -> listOf(
                Pair("Micro-Read Block", "Read 3 pages of your current book before sleeping."),
                Pair("Environment Warmup", "Tidy up your immediate workspace for exactly 5 minutes."),
                Pair("Wind-down Reflection", "Write 2 sentences about what went well today before bed.")
            )
        }
    }
}
