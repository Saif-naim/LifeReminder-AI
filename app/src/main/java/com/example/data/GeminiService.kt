package com.example.data

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiService {
    private const val TAG = "GeminiService"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Sends a custom prompt to Gemini and returns the textual response.
     */
    suspend fun generateContent(prompt: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API key is not configured or is a placeholder")
            return@withContext "API key not configured. Please add your GEMINI_API_KEY in the Secrets panel in AI Studio."
        }

        try {
            // Build the JSON payload structurally
            val requestBodyJson = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", prompt)
                            })
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.7)
                })
            }

            val requestBody = requestBodyJson.toString()
                .toRequestBody("application/json; charset=utf-8".toMediaType())

            val url = "$BASE_URL?key=$apiKey"

            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string() ?: "Empty body"
                    Log.e(TAG, "Unsuccessful response from Gemini API: ${response.code} - $errorBody")
                    return@withContext "Error: Failed to fetch suggestions from Gemini (${response.code})"
                }

                val responseString = response.body?.string() ?: return@withContext "No response from companion"
                val responseJson = JSONObject(responseString)
                val candidates = responseJson.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val candidate = candidates.getJSONObject(0)
                    val content = candidate.optJSONObject("content")
                    if (content != null) {
                        val parts = content.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            return@withContext parts.getJSONObject(0).optString("text", "No text generated.")
                        }
                    }
                }
                return@withContext "No suggestions found."
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception during Gemini service call", e)
            return@withContext "Failed to connect to AI companion: ${e.message}"
        }
    }

    /**
     * Asks Gemini to suggest healthy adjustments for the user's current reminder list
     */
    suspend fun getScheduleSuggestions(currentReminders: List<Reminder>): String {
        val remindersStr = if (currentReminders.isEmpty()) {
            "No reminders currently set."
        } else {
            currentReminders.joinToString("\n") { r ->
                "- [${r.category}] ${r.title} at ${r.time} (Priority: ${r.priority}, Completed: ${r.isCompleted}, Food items: ${r.foodItems})"
            }
        }

        val prompt = """
            You are "LifeReminder AI", a highly encouraging, smart health routine advisor.
            Here is the user's current daily schedule of reminders:
            $remindersStr
            
            Give them exact, highly personalized feedback in 3-4 bullet points:
            1. Suggest improvements to their timing (meals, bedtime gap, water interval, meeting rest/breaks).
            2. Point out any missed gaps, like medicine intake times or healthy exercise routines if none exist.
            3. Recommend 2 meal or food items if they are missing breakfast/dinner details, as the user wants breakfast food item recommendations.
            4. Be highly motivational, concise, and professional. Avoid markdown files or URLs. Use bullet points. Keep it brief and friendly.
        """.trimIndent()

        return generateContent(prompt)
    }

    /**
     * Gets a motivational health tip for today
     */
    suspend fun getMotivationalTip(waterConsumedMl: Double, completedCount: Int, pendingCount: Int): String {
        val prompt = """
            You are "LifeReminder AI", a smart routine advisor.
            Today's stats:
            - Water consumed: ${waterConsumedMl}ml
            - Reminders completed: $completedCount
            - Reminders pending: $pendingCount
            
            Generate a single, short (max 2 sentences) encouraging tip of the day or direct advice to help the user stay healthy, drink water, sleep sufficiently, and hit their targets. Do not use complex markdown, just direct text.
        """.trimIndent()

        return generateContent(prompt)
    }
}
