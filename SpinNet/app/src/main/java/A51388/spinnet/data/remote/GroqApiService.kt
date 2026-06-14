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
        És um assistente especializado em ténis de mesa.
        Deves devolver APENAS um objeto JSON válido com este schema:
        {
          "title": "string",
          "shots": [
            { "index": 1, "zone": 9, "spinName": "Top Spin", "velocity": 45, "freq": "High", "racketSide": "Forehand" }
          ]
        }
        Regras:
        1. INTERCALA ZONAS: O 1º disparo deve ser zona 1-8, o 2º zona 9-16, o 3º zona 1-8, etc.
        2. "zone": 1-8 (jogador), 9-16 (adversário).
        3. "spinName": "Top Spin", "Back Spin", "Left Topspin", "Right Topspin", "Left Side-Spin", "Right Side-Spin", "Left Backspin", "Right Backspin".
        4. "velocity": 20-70.
        5. "freq": "Low", "Med", "High".
        6. "racketSide": "Forehand", "Backhand", "Both".
        Devolve APENAS o JSON.
    """.trimIndent()

    private val planSystemPrompt = """
        És um treinador de ténis de mesa.
        Gera um PLANO DE TREINO COMPLETO (JSON) com este schema:
        {
          "title": "Título",
          "description": "Desc",
          "routines": [
            { "title": "Ex 1", "shots": [ { "index": 1, "zone": 3, "spinName": "Top Spin", "velocity": 40, "freq": "Med", "racketSide": "Forehand" } ] }
          ]
        }
        Regras:
        - Cada rotina deve INTERCALAR ZONAS (1-8 depois 9-16).
        - Gera 2 a 4 rotinas.
        Devolve APENAS o JSON.
    """.trimIndent()

    suspend fun generateRoutine(userPrompt: String): Result<GeneratedRoutine> =
        withContext(Dispatchers.IO) {
            callGroq(routineSystemPrompt, userPrompt).mapCatching { content ->
                val cleaned = cleanJson(content)
                if (cleaned.isEmpty()) throw Exception("IA devolveu resposta vazia")
                parseRoutine(JSONObject(cleaned))
            }
        }

    suspend fun generateTrainingPlan(userPrompt: String): Result<GeneratedPlan> =
        withContext(Dispatchers.IO) {
            callGroq(planSystemPrompt, userPrompt, maxTokens = 4096).mapCatching { content ->
                val cleaned = cleanJson(content)
                if (cleaned.isEmpty()) throw Exception("IA devolveu resposta vazia ao gerar plano")
                val json = JSONObject(cleaned)
                val routinesArray = json.optJSONArray("routines") ?: JSONArray()
                val routines = (0 until routinesArray.length()).map { i ->
                    parseRoutine(routinesArray.getJSONObject(i))
                }
                GeneratedPlan(
                    title = json.optString("title", "Plano IA"),
                    description = json.optString("description", ""),
                    routines = routines
                )
            }
        }

    private fun parseRoutine(json: JSONObject): GeneratedRoutine {
        val title = json.optString("title", "Rotina")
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
            val responseBody = response.body?.string() ?: return Result.failure(Exception("Resposta vazia da rede"))
            
            if (!response.isSuccessful) {
                return Result.failure(Exception("Erro API (${response.code})"))
            }

            val jsonResponse = JSONObject(responseBody)
            val choices = jsonResponse.optJSONArray("choices")
            if (choices == null || choices.length() == 0) {
                return Result.failure(Exception("IA não devolveu resultados"))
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

    private fun cleanJson(content: String): String {
        var c = content.trim()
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
                Analisa esta sessão de treino e dá feedback construtivo em português de Portugal:
                Rotina: $routineTitle
                Duração: $durationMinutes min
                Repetições: $reps
                Precisão: $accuracy%
                Lado raquete: $racketSide
                Notas: ${notes.ifBlank { "Nenhuma" }}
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
            val responseBody = response.body?.string() ?: return@withContext Result.failure(Exception("Vazio"))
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
