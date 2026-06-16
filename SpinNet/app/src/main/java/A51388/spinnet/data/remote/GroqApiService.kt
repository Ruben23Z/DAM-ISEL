package A51388.spinnet.data.remote

import A51388.spinnet.BuildConfig
import A51388.spinnet.data.model.GeneratedPlan
import A51388.spinnet.data.model.GeneratedRoutine
import A51388.spinnet.data.model.GeneratedShot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GroqApiService {

    private val API_KEY = BuildConfig.GROQ_API_KEY
    private const val BASE_URL = "https://api.groq.com/openai/v1/chat/completions"
    private const val MODEL = "llama-3.3-70b-versatile"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val routineSystemPrompt = """
        You are a specialized high-performance table tennis coach assistant.
        You must return ONLY a valid JSON object with this schema:
        {
          "title": "string",
          "shots": [
            { "index": 1, "zone": 9, "spinName": "Top Spin", "velocity": 45, "freq": "High", "racketSide": "Forehand" }
          ]
        }
        Rules:
        1. INTERLEAVE ZONES: The 1st shot must be zone 1-8 (player side), the 2nd shot must be zone 9-16 (opponent side), the 3rd back to 1-8, etc.
        2. "zone": 1-8 (player), 9-16 (opponent).
        3. "spinName": "Top Spin", "Back Spin", "Left Topspin", "Right Topspin", "Left Side-Spin", "Right Side-Spin", "Left Backspin", "Right Backspin".
        4. "velocity": 20-70.
        5. "freq": "Low", "Med", "High".
        6. "racketSide": "Forehand", "Backhand", "Both".
        Return ONLY the JSON.
    """.trimIndent()

    private val planSystemPrompt = """
        You are a table tennis coach.
        Generate a COMPLETE TRAINING PLAN (JSON) with this schema:
        {
          "title": "Title",
          "description": "Description",
          "routines": [
            { "title": "Ex 1", "shots": [ { "index": 1, "zone": 3, "spinName": "Top Spin", "velocity": 40, "freq": "Med", "racketSide": "Forehand" } ] }
          ]
        }
        Rules:
        - Each routine must INTERLEAVE ZONES (1-8 then 9-16).
        - Generate 2 to 4 routines.
        Return ONLY the JSON.
    """.trimIndent()

    suspend fun generateRoutine(userPrompt: String): Result<GeneratedRoutine> =
        withContext(Dispatchers.IO) {
            callGroq(routineSystemPrompt, userPrompt).mapCatching { content ->
                val cleaned = cleanJson(content)
                if (cleaned.isEmpty()) throw Exception("AI returned empty response")
                parseRoutine(JSONObject(cleaned))
            }
        }

    suspend fun generateTrainingPlan(userPrompt: String): Result<GeneratedPlan> =
        withContext(Dispatchers.IO) {
            callGroq(planSystemPrompt, userPrompt, maxTokens = 4096).mapCatching { content ->
                val cleaned = cleanJson(content)
                if (cleaned.isEmpty()) throw Exception("AI returned empty response when generating plan")
                val json = JSONObject(cleaned)
                val routinesArray = json.optJSONArray("routines") ?: JSONArray()
                val routines = (0 until routinesArray.length()).map { i ->
                    parseRoutine(routinesArray.getJSONObject(i))
                }
                GeneratedPlan(
                    title = json.optString("title", "AI Plan"),
                    description = json.optString("description", ""),
                    routines = routines
                )
            }
        }

    private fun parseRoutine(json: JSONObject): GeneratedRoutine { // usa o opt para ignorar campos vazios e não dar erro
        val title = json.optString("title", "Routine")
        val shotsArray = json.optJSONArray("shots") ?: JSONArray()
        val shots = (0 until shotsArray.length()).map { i ->
            val s = shotsArray.getJSONObject(i)
            GeneratedShot(
                index = s.optInt("index", i + 1),
                zone = s.optInt("zone", 1),
                spinName = s.optString("spinName", "Top Spin"),
                velocity = s.optInt("velocity", 40),
                freq = s.optString("freq", "Med"),
                racketSide = s.optString("racketSide", "Forehand")
            )
        }
        return GeneratedRoutine(title, shots)
    }

    private suspend fun callGroq(system: String, user: String, maxTokens: Int = 2048): Result<String> {
        return try {
            val messages = JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", system))
                put(JSONObject().put("role", "user").put("content", user))
            }
            val body = JSONObject()
                .put("model", MODEL)
                .put("messages", messages)
                .put("temperature", 0.7)
                .put("max_tokens", maxTokens)
                .toString()
                .toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url(BASE_URL)
                .addHeader("Authorization", "Bearer $API_KEY")
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: return Result.failure(Exception("Network error"))
            
            if (!response.isSuccessful) return Result.failure(Exception("API Error (${response.code})"))

            val jsonResponse = JSONObject(responseBody)
            val choices = jsonResponse.optJSONArray("choices")
            if (choices == null || choices.length() == 0) {
                return Result.failure(Exception("AI did not return results"))
            }
            
            val content = choices
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
            Result.success(content)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun cleanJson(content: String): String { // para somente extrair o essencial do testo que deu, que é o json do treino
        val c = content.trim()
        val start = c.indexOf('{')
        val end = c.lastIndexOf('}')
        if (start != -1 && end != -1 && end > start) {
            return c.substring(start, end + 1)
        }
        return c
    }

    suspend fun analyzeSession(
        routineTitle: String,
        durationMinutes: Int,
        reps: Int,
        accuracy: Int,
        racketSide: String,
        notes: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val sessionPrompt = """
                Analyze this table tennis training session and give constructive feedback in English:
                Routine: $routineTitle
                Duration: $durationMinutes min
                Repetitions: $reps
                Accuracy: $accuracy%
                Racket Side: $racketSide
                Notes: ${notes.ifBlank { "None" }}
            """.trimIndent()

            val messages = JSONArray().apply {
                put(JSONObject().put("role", "user").put("content", sessionPrompt))
            }
            val body = JSONObject()
                .put("model", MODEL)
                .put("messages", messages)
                .put("temperature", 0.6)
                .toString()
                .toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url(BASE_URL)
                .addHeader("Authorization", "Bearer $API_KEY")
                .post(body)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: return@withContext Result.failure(Exception("Empty"))
            val content = JSONObject(responseBody)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
            Result.success(content.trim())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
