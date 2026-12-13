package com.example.mobileproject.agent

import com.example.mobileproject.data.Priority
import com.example.mobileproject.data.Task
import com.example.mobileproject.data.TaskRepository
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.kotlin.any

class ToolExecutorTest {

    private lateinit var repository: TaskRepository
    private lateinit var executor: ToolExecutor

    @Before
    fun setup() {
        repository = mock(TaskRepository::class.java)
        executor = ToolExecutor(repository)
    }

    @Test
    fun `add_task with valid title inserts task and returns ok true`() = runTest {
        val args = JSONObject().apply {
            put("title", "Finish graduation project")
            put("priority", 2)
        }

        val result = executor.execute(ToolCall("add_task", args))
        val json = JSONObject(result)

        assertTrue(json.optBoolean("ok", false))
        verify(repository).insertTask(any())
    }

    @Test
    fun `add_task with blank title returns ok false without inserting`() = runTest {
        val args = JSONObject().apply {
            put("title", "   ")
        }

        val result = executor.execute(ToolCall("add_task", args))
        val json = JSONObject(result)

        assertFalse(json.optBoolean("ok", true))
        verify(repository, never()).insertTask(any())
    }

    @Test
    fun `complete_task with missing id returns ok false`() = runTest {
        `when`(repository.getTaskById(999L)).thenReturn(null)
        val args = JSONObject().apply {
            put("id", 999L)
        }

        val result = executor.execute(ToolCall("complete_task", args))
        val json = JSONObject(result)

        assertFalse(json.optBoolean("ok", true))
    }

    @Test
    fun `list_tasks with active filter returns only incomplete tasks`() = runTest {
        `when`(repository.getAllTasksOnce()).thenReturn(
            listOf(
                Task(id = 1L, title = "Active task", isCompleted = false, priority = Priority.HIGH),
                Task(id = 2L, title = "Done task", isCompleted = true, priority = Priority.LOW)
            )
        )
        val args = JSONObject().apply {
            put("filter", "active")
        }

        val result = executor.execute(ToolCall("list_tasks", args))
        val json = JSONObject(result)
        val tasksArray = json.getJSONArray("tasks")

        assertTrue(json.optBoolean("ok", false))
        assertEquals(1, tasksArray.length())
        assertEquals("Active task", tasksArray.getJSONObject(0).getString("title"))
    }

    @Test
    fun `unknown tool returns ok false`() = runTest {
        val result = executor.execute(ToolCall("non_existent_tool", JSONObject()))
        val json = JSONObject(result)

        assertFalse(json.optBoolean("ok", true))
    }

    @Test
    fun `search_tasks returns matching tasks`() = runTest {
        `when`(repository.searchTasksByTitle("Study")).thenReturn(
            listOf(Task(id = 3L, title = "Study Android", priority = Priority.HIGH))
        )
        val args = JSONObject().put("query", "Study")

        val json = JSONObject(executor.execute(ToolCall("search_tasks", args)))

        assertTrue(json.optBoolean("ok", false))
        assertEquals(1, json.getJSONArray("tasks").length())
        assertEquals("Study Android", json.getJSONArray("tasks").getJSONObject(0).getString("title"))
    }

    @Test
    fun `complete_task marks existing task completed`() = runTest {
        val existing = Task(id = 5L, title = "Read", isCompleted = false, priority = Priority.MEDIUM)
        `when`(repository.getTaskById(5L)).thenReturn(existing)
        val args = JSONObject().put("id", 5L).put("completed", true)

        val json = JSONObject(executor.execute(ToolCall("complete_task", args)))

        assertTrue(json.optBoolean("ok", false))
        verify(repository).updateTask(existing.copy(isCompleted = true))
    }

    @Test
    fun `update_task updates fields on existing task`() = runTest {
        val existing = Task(id = 7L, title = "Old", description = "Desc", isCompleted = false, priority = Priority.LOW)
        `when`(repository.getTaskById(7L)).thenReturn(existing)
        val args = JSONObject().put("id", 7L).put("title", "New").put("priority", 2)

        val json = JSONObject(executor.execute(ToolCall("update_task", args)))

        assertTrue(json.optBoolean("ok", false))
        verify(repository).updateTask(existing.copy(title = "New", priority = Priority.HIGH))
    }

    @Test
    fun `delete_task deletes existing task`() = runTest {
        val existing = Task(id = 9L, title = "Temp")
        `when`(repository.getTaskById(9L)).thenReturn(existing)
        val args = JSONObject().put("id", 9L)

        val json = JSONObject(executor.execute(ToolCall("delete_task", args)))

        assertTrue(json.optBoolean("ok", false))
        assertEquals(9L, json.getLong("deletedId"))
        verify(repository).deleteTask(existing)
    }
}