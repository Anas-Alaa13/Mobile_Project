package com.example.mobileproject.agent

import com.example.mobileproject.data.Priority
import com.example.mobileproject.data.Task
import com.example.mobileproject.data.TaskRepository
import org.json.JSONArray
import org.json.JSONObject

class ToolExecutor(private val repository: TaskRepository) {

    suspend fun execute(call: ToolCall): String {
        return try {
            when (call.name) {
                "add_task" -> handleAddTask(call.args)
                "list_tasks" -> handleListTasks(call.args)
                "search_tasks" -> handleSearchTasks(call.args)
                "complete_task" -> handleCompleteTask(call.args)
                "update_task" -> handleUpdateTask(call.args)
                "delete_task" -> handleDeleteTask(call.args)
                else -> errorJson("Unknown tool: ${call.name}")
            }
        } catch (e: Exception) {
            errorJson(e.message ?: "Execution failed")
        }
    }

    private suspend fun handleAddTask(args: JSONObject): String {
        val title = args.optNonNullString("title").trim()
        if (title.isEmpty()) {
            return errorJson("Title must not be blank")
        }

        val description = args.optNonNullString("description")
        val priorityInt = if (args.has("priority") && !args.isNull("priority")) {
            args.optInt("priority", -1)
        } else {
            1
        }

        val priority = priorityFromInt(priorityInt)
            ?: return errorJson("Priority must be between 0 and 2")

        val task = Task(
            title = title,
            description = description,
            priority = priority,
            isCompleted = false
        )
        repository.insertTask(task)

        return JSONObject().apply {
            put("ok", true)
            put("title", title)
            put("priority", priorityInt)
        }.toString()
    }

    private suspend fun handleListTasks(args: JSONObject): String {
        val filter = args.optNonNullString("filter", "all").lowercase()
        val tasks = repository.getAllTasksOnce()

        val filtered = when (filter) {
            "all", "" -> tasks
            "active" -> tasks.filter { !it.isCompleted }
            "completed" -> tasks.filter { it.isCompleted }
            else -> return errorJson("Invalid filter: $filter")
        }

        return JSONObject().apply {
            put("ok", true)
            put("tasks", tasksToJsonArray(filtered))
        }.toString()
    }

    private suspend fun handleSearchTasks(args: JSONObject): String {
        val query = args.optNonNullString("query").trim()
        if (query.isEmpty()) {
            return errorJson("Search query must not be blank")
        }

        val tasks = repository.searchTasksByTitle(query)
        return JSONObject().apply {
            put("ok", true)
            put("tasks", tasksToJsonArray(tasks))
        }.toString()
    }

    private suspend fun handleCompleteTask(args: JSONObject): String {
        if (!args.has("id") || args.isNull("id")) {
            return errorJson("Task id is required")
        }

        val id = args.optLong("id", -1L)
        if (id <= 0L) {
            return errorJson("Invalid task id")
        }

        val existing = repository.getTaskById(id)
            ?: return errorJson("Task with id $id not found")

        val completed = if (args.has("completed") && !args.isNull("completed")) {
            args.optBoolean("completed", true)
        } else {
            true
        }
        val updated = existing.copy(isCompleted = completed)
        repository.updateTask(updated)

        return JSONObject().apply {
            put("ok", true)
            put("id", existing.id)
            put("completed", completed)
        }.toString()
    }

    private suspend fun handleUpdateTask(args: JSONObject): String {
        if (!args.has("id") || args.isNull("id")) {
            return errorJson("Task id is required")
        }

        val id = args.optLong("id", -1L)
        val existing = repository.getTaskById(id)
            ?: return errorJson("Task with id $id not found")

        val newTitle = if (args.has("title") && !args.isNull("title")) {
            val trimmed = args.getString("title").trim()
            if (trimmed.isEmpty()) return errorJson("Title must not be blank")
            trimmed
        } else {
            existing.title
        }

        val newDescription = if (args.has("description") && !args.isNull("description")) {
            args.getString("description")
        } else {
            existing.description
        }

        val newPriority = if (args.has("priority") && !args.isNull("priority")) {
            val pInt = args.optInt("priority", -1)
            priorityFromInt(pInt) ?: return errorJson("Priority must be between 0 and 2")
        } else {
            existing.priority
        }

        val newCompleted = if (args.has("isCompleted") && !args.isNull("isCompleted")) {
            args.getBoolean("isCompleted")
        } else if (args.has("completed") && !args.isNull("completed")) {
            args.getBoolean("completed")
        } else {
            existing.isCompleted
        }

        val updated = existing.copy(
            title = newTitle,
            description = newDescription,
            priority = newPriority,
            isCompleted = newCompleted
        )
        repository.updateTask(updated)

        return JSONObject().apply {
            put("ok", true)
            put("task", taskToJson(updated))
        }.toString()
    }

    private suspend fun handleDeleteTask(args: JSONObject): String {
        if (!args.has("id") || args.isNull("id")) {
            return errorJson("Task id is required")
        }

        val id = args.optLong("id", -1L)
        val existing = repository.getTaskById(id)
            ?: return errorJson("Task with id $id not found")

        repository.deleteTask(existing)

        return JSONObject().apply {
            put("ok", true)
            put("deletedId", existing.id)
        }.toString()
    }

    private fun priorityFromInt(value: Int): Priority? = when (value) {
        0 -> Priority.LOW
        1 -> Priority.MEDIUM
        2 -> Priority.HIGH
        else -> null
    }

    private fun priorityToInt(priority: Priority): Int = when (priority) {
        Priority.LOW -> 0
        Priority.MEDIUM -> 1
        Priority.HIGH -> 2
    }

    private fun taskToJson(task: Task): JSONObject = JSONObject().apply {
        put("id", task.id)
        put("title", task.title)
        put("description", task.description)
        put("priority", priorityToInt(task.priority))
        put("completed", task.isCompleted)
    }

    private fun tasksToJsonArray(tasks: List<Task>): JSONArray = JSONArray().apply {
        tasks.forEach { put(taskToJson(it)) }
    }

    private fun JSONObject.optNonNullString(key: String, fallback: String = ""): String =
        if (isNull(key)) fallback else optString(key, fallback)

    private fun errorJson(message: String): String = JSONObject().apply {
        put("ok", false)
        put("error", message)
    }.toString()
}
