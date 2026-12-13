package com.example.mobileproject.agent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Holds the assistant conversation and delegates each user request to AgentLoop.
 *
 * AgentLoop is injected so the ViewModel can be tested independently from
 * Gemini/network setup and from the Android database.
 */
class AssistantViewModel(
    private val agentLoop: AgentLoop
) : ViewModel() {

    private val _messages = MutableStateFlow<List<UiMessage>>(emptyList())
    val messages: StateFlow<List<UiMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Conversation history sent to the LLM. UI messages are kept separately.
    private val history = mutableListOf<ChatMessage>()
    private var activeJob: Job? = null
    private var currentRequestId = 0L

    fun send(text: String) {
        val cleanedText = text.trim()
        if (cleanedText.isEmpty() || _isLoading.value) return

        val historySizeBefore = history.size
        history += ChatMessage.User(cleanedText)
        _messages.update { current ->
            current + UiMessage(
                text = cleanedText,
                fromUser = true
            )
        }

        val requestId = ++currentRequestId
        _isLoading.value = true
        activeJob = viewModelScope.launch {
            try {
                val answer = agentLoop.run(history)
                _messages.update { current ->
                    current + UiMessage(
                        text = answer,
                        fromUser = false
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                // Drop the half-finished exchange so the next request starts from a valid history.
                while (history.size > historySizeBefore) history.removeAt(history.lastIndex)
                _messages.update { current ->
                    current + UiMessage(
                        text = error.message ?: "Something went wrong. Please try again.",
                        fromUser = false,
                        isError = true
                    )
                }
            } finally {
                // A cancelled old request must not change the loading state of a newer request.
                if (currentRequestId == requestId) {
                    activeJob = null
                    _isLoading.value = false
                }
            }
        }
    }

    /** Clears both the visible conversation and the LLM conversation history. */
    fun clear() {
        currentRequestId++
        activeJob?.cancel()
        activeJob = null
        history.clear()
        _messages.value = emptyList()
        _isLoading.value = false
    }
}
