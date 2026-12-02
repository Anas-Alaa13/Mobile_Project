package com.example.mobileproject.agent

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito
import org.json.JSONObject

class AgentLoopTest {

    @Test
    fun `returns model text when no tool call is needed`() = runBlocking {
        val llm = FakeLlmClient(
            mutableListOf(LlmReply.Text("Hello!"))
        )
        val executor = Mockito.mock(ToolExecutor::class.java)
        val history = mutableListOf<ChatMessage>(ChatMessage.User("Hi"))

        val result = AgentLoop(llm, executor).run(history)

        assertEquals("Hello!", result)
        assertTrue(history.last() is ChatMessage.Model)
        Mockito.verifyNoInteractions(executor)
    }

    @Test
    fun `executes tool then asks model again and returns final text`() = runBlocking {
        val call = ToolCall(
            name = "add_task",
            args = JSONObject("""{"title":"Study Kotlin"}""")
        )
        val toolJson = """{"ok":true,"message":"Task added"}"""
        val llm = FakeLlmClient(
            mutableListOf(
                LlmReply.Calls(listOf(call)),
                LlmReply.Text("Your task was added.")
            )
        )
        val executor = Mockito.mock(ToolExecutor::class.java)
        Mockito.`when`(executor.execute(call)).thenReturn(toolJson)
        val history = mutableListOf<ChatMessage>(ChatMessage.User("Add a task"))

        val result = AgentLoop(llm, executor).run(history)

        assertEquals("Your task was added.", result)
        assertEquals(2, llm.callCount)
        assertTrue(history[1] is ChatMessage.ModelCalls)

        val toolResults = history[2] as ChatMessage.ToolResults
        assertEquals(toolJson, toolResults.results.single().second)
        assertTrue(history.last() is ChatMessage.Model)
        Mockito.verify(executor, Mockito.times(1)).execute(call)
    }

    @Test
    fun `stops after max steps and returns limit message`() = runBlocking {
        val call = ToolCall("list_tasks", JSONObject())
        val llm = FakeLlmClient(
            MutableList(5) { LlmReply.Calls(listOf(call)) }
        )
        val executor = Mockito.mock(ToolExecutor::class.java)
        Mockito.`when`(executor.execute(call)).thenReturn("""{"ok":true,"tasks":[]}""")
        val history = mutableListOf<ChatMessage>(ChatMessage.User("List tasks"))

        val result = AgentLoop(llm, executor, maxSteps = 5).run(history)

        assertTrue(result.contains("within 5 steps"))
        assertEquals(5, llm.callCount)
        Mockito.verify(executor, Mockito.times(5)).execute(call)
        assertTrue(history.last() is ChatMessage.Model)
    }

    private class FakeLlmClient(
        private val replies: MutableList<LlmReply>
    ) : LlmClient {
        var callCount: Int = 0
            private set

        override suspend fun generate(
            history: List<ChatMessage>,
            tools: List<ToolSpec>
        ): LlmReply {
            callCount++
            check(replies.isNotEmpty()) { "FakeLlmClient has no reply left." }
            return replies.removeAt(0)
        }
    }
}
