package com.example.mobileproject.agent

/**
 * Runs the tool-calling cycle between the LLM and the app's ToolExecutor.
 *
 * Expected shared types (defined by the team in Models.kt):
 * - LlmClient, LlmReply, ChatMessage, ToolCall, ToolSpec
 * - AgentTools.specs and ToolExecutor are supplied by Member 1.
 */
class AgentLoop(
    private val llm: LlmClient,
    private val executor: ToolExecutor,
    private val maxSteps: Int = 5
) {
    init {
        require(maxSteps > 0) { "maxSteps must be greater than zero." }
    }

    /**
     * Mutates [history] by appending model/tool messages and returns the final
     * assistant response. Each step is one LLM response; tool calls are
     * executed sequentially before asking the LLM for the next response.
     */
    suspend fun run(history: MutableList<ChatMessage>): String {
        repeat(maxSteps) {
            when (val reply = llm.generate(history, AgentTools.specs)) {
                is LlmReply.Text -> {
                    history += ChatMessage.Model(reply.text)
                    return reply.text
                }

                is LlmReply.Calls -> {
                    history += ChatMessage.ModelCalls(reply.calls)

                    val results = reply.calls.map { call ->
                        call to executor.execute(call)
                    }
                    history += ChatMessage.ToolResults(results)
                }
            }
        }

        val limitMessage =
            "I couldn't complete the request within $maxSteps steps. Please try a simpler request."
        history += ChatMessage.Model(limitMessage)
        return limitMessage
    }
}
