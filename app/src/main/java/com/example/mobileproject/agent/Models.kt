package com.example.mobileproject.agent
import org.json.JSONObject

data class ToolParam(
    val name: String,
    val type: String,
    val description: String,
    val required: Boolean = false,
    val enumValues: List<String>? = null
)

data class ToolSpec(val name: String, val description: String, val params: List<ToolParam>)

data class ToolCall(val name: String, val args: JSONObject)

sealed class ChatMessage {
    data class User(val text: String) : ChatMessage()
    data class Model(val text: String) : ChatMessage()
    data class ModelCalls(val calls: List<ToolCall>) : ChatMessage()
    data class ToolResults(val results: List<Pair<ToolCall, String>>) : ChatMessage()
}

sealed class LlmReply {
    data class Text(val text: String) : LlmReply()
    data class Calls(val calls: List<ToolCall>) : LlmReply()
}

interface LlmClient {
    suspend fun generate(history: List<ChatMessage>, tools: List<ToolSpec>): LlmReply
}

data class UiMessage(val text: String, val fromUser: Boolean, val isError: Boolean = false)