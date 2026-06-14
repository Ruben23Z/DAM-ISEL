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
        Quando o utilizador pedir um plano de treino, deves devolver APENAS um objeto JSON válido com este schema exato:
        {
          "title": "string",
          "shots": [
            {
              "index": 1,
              "zone": 9,
              "spinName": "Top Spin",
              "velocity": 45,
              "freq": "High",
              "racketSide": "Forehand"
            }
          ]
        }
        
        Regras CRÍTICAS para os disparos (shots):
        1. INTERCALA AS ZONAS: O primeiro disparo DEVE ser numa zona do jogador (1-8), o segundo DEVE ser numa zona do adversário (9-16), o terceiro volta para o jogador (1-8), e assim sucessivamente.
        2. "zone": Zonas 1-8 (jogador), Zonas 9-16 (adversário).
        3. "spinName": "Top Spin", "Back Spin", "Left Topspin", "Right Topspin", "Left Side-Spin", "Right Side-Spin", "Left Backspin", "Right Backspin".
        4. "velocity": 20-70.
        5. "freq": "Low", "Med", "High".
        6. "racketSide": "Forehand", "Backhand", "Both".
        
        Gera entre 6 e 12 shots. Devolve APENAS o JSON sem markdown.
    """.trimIndent()

    private val planSystemPrompt = """
        És um treinador de ténis de mesa de elite.
        Deves gerar um PLANO DE TREINO COMPLETO composto por várias rotinas (exercícios).
        Devolve APENAS um objeto JSON com este schema:
        {
          "title": "Título do Plano",
          "description": "Breve descrição",
          "routines": [
            {
              "title": "Nome do Exercício 1",
              "shots": [
                { "index": 1, "zone": 3, "spinName": "Top Spin", "velocity": 40, "freq": "Med", "racketSide": "Forehand" },
                { "index": 2, "zone": 12, "spinName": "Back Spin", "velocity": 35, "freq": "Low", "racketSide": "Backhand" }
              ]
            }
          ]
        }
        
        Regras:
        - Cada rotina deve ter disparos INTERCALADOS (Zona 1-8 depois Zona 9-16, etc).
        - Gera entre 2 e 4 rotinas diferentes para o plano.
        - Devolve APENAS o JSON sem markdown.
    """.trimIndent()

    suspend fun generateRoutine(userPrompt: String): Result<GeneratedRoutine> =
        withContext(Dispatchers.IO) {
            callGroq(routineSystemPrompt, userPrompt).map { content ->
                parseRoutine(JSONObject(cleanJson(content)))
            }
        }

    suspend fun generateTrainingPlan(userPrompt: String): Result<GeneratedPlan> =
        withContext(Dispatchers.IO) {
            callGroq(planSystemPrompt, userPrompt).map { content ->
                val json = JSONObject(cleanJson(content))
                val routinesArray = json.getJSONArray("routines")
                val routines = (0 until routinesArray.length()).map { i ->
                    parseRoutine(routinesArray.getJSONObject(i))
                }
                GeneratedPlan(
                    title = json.getString("title"),
                    description = json.getString("description"),
                    routines = routines
                )
            }
        }

    private fun parseRoutine(json: JSONObject): GeneratedRoutine {
        val title = json.getString("title")
        val shotsArray = json.getJSONArray("shots")
        val shots = (0 until shotsArray.length()).map { i ->
            val s = shotsArray.getJSONObject(i)
            GeneratedShot(
                index = s.getInt("index"),
                zone = s.getInt("zone"),
                spinName = s.getString("spinName"),
                velocity = s.getInt("velocity"),
                freq = s.getString("freq"),
                racketSide = s.optString("racketSide", "Forehand")
            )
        }
        return GeneratedRoutine(title, shots)
    }

    private suspend fun callGroq(system: String, user: String): Result<String> {
        return try {
            val messages = JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", system))
                put(JSONObject().put("role", "user").put("content", user))
            }
            val body = JSONObject()
                .put("model", MODEL)
                .put("messages", messages)
                .put("temperature", 0.7)
                .toString()
                .toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url(BASE_URL)
                .addHeader("Authorization", "Bearer $API_KEY")
                .post(body)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: return Result.failure(Exception("Vazio"))
            
            if (!response.isSuccessful) return Result.failure(Exception("Erro API: $responseBody"))

            val content = JSONObject(responseBody)
                .getJSONArray("choices")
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
        if (c.startsWith("```")) {
            c = c.substringAfter("```json").substringAfter("```").substringBeforeLast("```").trim()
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
                Analisa esta sessão de treino de ténis de mesa e dá feedback construtivo em português de Portugal (máximo 4 parágrafos curtos):
                
                Rotina: $routineTitle
                Duração: $durationMinutes minutos
                Repetições: $reps
                Precisão sentida: $accuracy%
                Lado da raquete dominante: $racketSide
                Notas do jogador: ${notes.ifBlank { "Nenhuma" }}
                
                Foca-te em: o que correu bem, o que melhorar, sugestão para o próximo treino.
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
            
            if (!response.isSuccessful) return@withContext Result.failure(Exception("Erro API: $responseBody"))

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
