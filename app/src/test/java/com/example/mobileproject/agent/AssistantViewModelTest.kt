package com.example.mobileproject.agent

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito

@OptIn(ExperimentalCoroutinesApi::class)
class AssistantViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `send appends user and model messages and resets loading`() = runTest {
        val llm = object : LlmClient {
            override suspend fun generate(history: List<ChatMessage>, tools: List<ToolSpec>): LlmReply =
                LlmReply.Text("Added your task.")
        }
        val executor = Mockito.mock(ToolExecutor::class.java)
        val viewModel = AssistantViewModel(AgentLoop(llm, executor))

        viewModel.send("  Add study task  ")

        assertFalse(viewModel.isLoading.value)
        assertEquals(2, viewModel.messages.value.size)
        assertEquals(UiMessage("Add study task", fromUser = true), viewModel.messages.value[0])
        assertEquals(UiMessage("Added your task.", fromUser = false), viewModel.messages.value[1])
    }

    @Test
    fun `send rolls back history and shows error bubble on failure`() = runTest {
        var calls = 0
        val llm = object : LlmClient {
            override suspend fun generate(history: List<ChatMessage>, tools: List<ToolSpec>): LlmReply {
                calls++
                if (calls == 1) throw LlmException("Network down")
                assertEquals(1, history.size)
                return LlmReply.Text("Recovered")
            }
        }
        val executor = Mockito.mock(ToolExecutor::class.java)
        val viewModel = AssistantViewModel(AgentLoop(llm, executor))

        viewModel.send("First try")
        assertFalse(viewModel.isLoading.value)
        assertTrue(viewModel.messages.value.last().isError)
        assertEquals("Network down", viewModel.messages.value.last().text)

        viewModel.send("Second try")
        assertEquals("Recovered", viewModel.messages.value.last().text)
    }
}
