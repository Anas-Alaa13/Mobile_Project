package com.example.mobileproject.agent

import java.io.IOException
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * The model name lives in ONE place. If Google retires it, only this line changes
 * (check the current names in Google AI Studio / the Gemini API docs).
 */
const val GEMINI_MODEL = "gemini-3.5-flash"

private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/"

/** Fixed instructions sent with every request (system prompt). */
val SYSTEM_PROMPT = """
You are the assistant inside a To-Do app. You manage the user's tasks ONLY by calling the provided tools.

Rules:
1. Never say you added, changed, completed or deleted something unless a tool result with "ok":true confirms it.
2. Task ids are known only from list_tasks / search_tasks. Whenever you need an id, call one of them first. Never guess an id.
3. Before ANY deletion (including "delete all completed tasks"), ask the user to confirm and call delete_task only after they clearly say yes.
4. If a tool returns "ok":false, read the error, fix your arguments and retry, or explain the problem briefly.
5. Priority values: 0 = Low, 1 = Medium, 2 = High. Use 1 when the user does not say.
6. For "what is my most important task", list the active tasks and answer with the highest-priority one(s).
7. Answer briefly, in the same language the user writes in (Arabic or English).
""".trimIndent()

/** A readable failure (network, key, quota, ...). AssistantViewModel shows its message as an error bubble. */
class LlmException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * [LlmClient] implementation for the Gemini REST API with function calling.
 *
 * Gemini 3 models return an encrypted "thoughtSignature" next to every functionCall and reject the
 * next request if it is not sent back. The shared [ToolCall] model has no field for it, so this
 * class remembers the signature per ToolCall instance (identity) and re-attaches it when building
 * the next request. Nothing outside this file needs to know about it.
 */
class GeminiClient(
    private val apiKey: String,
    private val model: String = GEMINI_MODEL,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) : LlmClient {

    private val signatures: MutableMap<ToolCall, String> =
        Collections.synchronizedMap(IdentityHashMap())

    // Network work must not run on the main thread, hence Dispatchers.IO.
    override suspend fun generate(history: List<ChatMessage>, tools: List<ToolSpec>): LlmReply =
        withContext(Dispatchers.IO) {
            val trimmedKey = apiKey.trim()
            if (trimmedKey.isEmpty() ||
                trimmedKey == "put_your_key_here" ||
                trimmedKey == "ضع_المفتاح_هنا" ||
                trimmedKey.any { it.code !in 0x21..0x7E }
            ) {
                throw LlmException("Missing or invalid API key. Add LLM_API_KEY to local.properties and rebuild the app.")
            }
            forgetOldSignatures(history)

            val body = GeminiMapper.buildRequest(history, tools) { signatures[it] }
            val request = Request.Builder()
                .url("$BASE_URL$model:generateContent")
                .header("x-goog-api-key", trimmedKey)
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val call = http.newCall(request)
            // If the coroutine is cancelled (user pressed Clear), cancel the HTTP call too.
            val handle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
                if (cause != null) call.cancel()
            }
            try {
                val (code, text) = try {
                    call.execute().use { it.code to it.body?.string().orEmpty() }
                } catch (e: IOException) {
                    currentCoroutineContext().ensureActive()
                    throw LlmException(
                        "Can't reach the AI service. Check your internet connection and try again.",
                        e
                    )
                }
                if (code != 200) throw httpError(code, text)

                val json = try {
                    JSONObject(text)
                } catch (e: Exception) {
                    throw LlmException("The AI service returned an unreadable response.", e)
                }
                GeminiMapper.parseReply(json) { toolCall, signature -> signatures[toolCall] = signature }
            } catch (e: CancellationException) {
                throw e
            } finally {
                handle?.dispose()
            }
        }

    /** Keeps the signature map from growing: only calls still present in the history matter. */
    private fun forgetOldSignatures(history: List<ChatMessage>) {
        val live = history.filterIsInstance<ChatMessage.ModelCalls>().flatMap { it.calls }
        synchronized(signatures) {
            signatures.keys.retainAll { key -> live.any { it === key } }
        }
    }

    private fun httpError(code: Int, body: String): LlmException {
        val detail = runCatching { JSONObject(body).getJSONObject("error").getString("message") }
            .getOrDefault("")
        val message = when {
            code == 429 -> "Rate limit reached (429). Wait a minute and try again."
            code == 401 || code == 403 -> "The API key was rejected ($code). Check LLM_API_KEY."
            code == 400 && detail.contains("API key", ignoreCase = true) ->
                "The API key is not valid. Check LLM_API_KEY."
            code == 404 -> "Model \"$model\" was not found. Change GEMINI_MODEL in GeminiClient.kt."
            code >= 500 -> "The AI service is temporarily unavailable ($code). Try again later."
            else -> "The AI service rejected the request ($code). $detail".trim()
        }
        return LlmException(message)
    }
}

/**
 * Pure JSON conversion (no network), kept separate so it can be unit-tested on the JVM.
 */
internal object GeminiMapper {

    fun buildRequest(
        history: List<ChatMessage>,
        tools: List<ToolSpec>,
        signatureOf: (ToolCall) -> String? = { null }
    ): JSONObject = JSONObject().apply {
        put("systemInstruction", JSONObject().put("parts", JSONArray().put(textPart(SYSTEM_PROMPT))))
        put("contents", JSONArray().apply { history.forEach { put(toContent(it, signatureOf)) } })
        if (tools.isNotEmpty()) {
            put(
                "tools",
                JSONArray().put(
                    JSONObject().put("functionDeclarations", JSONArray().apply { tools.forEach { put(toDeclaration(it)) } })
                )
            )
        }
    }

    private fun textPart(text: String) = JSONObject().put("text", text)

    private fun toContent(message: ChatMessage, signatureOf: (ToolCall) -> String?): JSONObject =
        when (message) {
            is ChatMessage.User -> content("user", JSONArray().put(textPart(message.text)))
            is ChatMessage.Model -> content("model", JSONArray().put(textPart(message.text)))
            is ChatMessage.ModelCalls -> content("model", JSONArray().apply {
                message.calls.forEach { call ->
                    val part = JSONObject().put(
                        "functionCall",
                        JSONObject().put("name", call.name).put("args", call.args)
                    )
                    signatureOf(call)?.let { part.put("thoughtSignature", it) }
                    put(part)
                }
            })
            is ChatMessage.ToolResults -> content("user", JSONArray().apply {
                message.results.forEach { (call, result) ->
                    put(
                        JSONObject().put(
                            "functionResponse",
                            JSONObject().put("name", call.name).put("response", toResponseObject(result))
                        )
                    )
                }
            })
        }

    private fun content(role: String, parts: JSONArray) =
        JSONObject().put("role", role).put("parts", parts)

    // functionResponse.response must be a JSON object. Our tools already return objects.
    private fun toResponseObject(result: String): JSONObject =
        runCatching { JSONObject(result) }.getOrElse { JSONObject().put("result", result) }

    private fun toDeclaration(spec: ToolSpec): JSONObject {
        val declaration = JSONObject().put("name", spec.name).put("description", spec.description)
        if (spec.params.isNotEmpty()) {
            val properties = JSONObject()
            spec.params.forEach { p ->
                val schema = JSONObject()
                    .put("type", p.type.uppercase())
                    .put("description", p.description)
                p.enumValues?.let { schema.put("enum", JSONArray(it)) }
                properties.put(p.name, schema)
            }
            val parameters = JSONObject().put("type", "OBJECT").put("properties", properties)
            val required = spec.params.filter { it.required }.map { it.name }
            if (required.isNotEmpty()) parameters.put("required", JSONArray(required))
            declaration.put("parameters", parameters)
        }
        return declaration
    }

    fun parseReply(json: JSONObject, onSignature: (ToolCall, String) -> Unit): LlmReply {
        val candidates = json.optJSONArray("candidates")
        if (candidates == null || candidates.length() == 0) {
            val blocked = json.optJSONObject("promptFeedback")?.optString("blockReason").orEmpty()
            throw LlmException(
                if (blocked.isNotEmpty()) "The request was blocked by the AI service ($blocked)."
                else "The AI returned an empty response."
            )
        }
        val parts = candidates.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts")
            ?: throw LlmException("The AI returned an empty response.")

        val calls = mutableListOf<ToolCall>()
        val text = StringBuilder()
        for (i in 0 until parts.length()) {
            val part = parts.getJSONObject(i)
            when {
                part.has("functionCall") -> {
                    val fc = part.getJSONObject("functionCall")
                    val call = ToolCall(fc.getString("name"), fc.optJSONObject("args") ?: JSONObject())
                    calls += call
                    part.optString("thoughtSignature").takeIf { it.isNotEmpty() }
                        ?.let { onSignature(call, it) }
                }
                part.has("text") && !part.optBoolean("thought", false) -> text.append(part.getString("text"))
            }
        }
        if (calls.isNotEmpty()) return LlmReply.Calls(calls)
        val answer = text.toString().trim()
        if (answer.isEmpty()) throw LlmException("The AI returned an empty response.")
        return LlmReply.Text(answer)
    }
}
