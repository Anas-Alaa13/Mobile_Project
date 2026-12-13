package com.example.mobileproject.agent

object AgentTools {
    val specs: List<ToolSpec> = listOf(
        ToolSpec(
            name = "add_task",
            description = "Add a new task to the user's task list. Use when the user asks to create, add, or save a task.",
            params = listOf(
                ToolParam(
                    name = "title",
                    type = "string",
                    description = "Non-empty title of the task.",
                    required = true
                ),
                ToolParam(
                    name = "description",
                    type = "string",
                    description = "Optional details or notes for the task.",
                    required = false
                ),
                ToolParam(
                    name = "priority",
                    type = "integer",
                    description = "Priority level: 0 = LOW, 1 = MEDIUM, 2 = HIGH. Defaults to 1 (MEDIUM).",
                    required = false
                )
            )
        ),
        ToolSpec(
            name = "list_tasks",
            description = "List tasks from the database. Use when the user asks to show or list their tasks.",
            params = listOf(
                ToolParam(
                    name = "filter",
                    type = "string",
                    description = "Optional filter: 'all', 'active' (incomplete tasks), or 'completed'. Defaults to 'all'.",
                    required = false,
                    enumValues = listOf("all", "active", "completed")
                )
            )
        ),
        ToolSpec(
            name = "search_tasks",
            description = "Search tasks by matching text in their title. Use when the user looks for specific tasks by name or keyword.",
            params = listOf(
                ToolParam(
                    name = "query",
                    type = "string",
                    description = "Non-empty search text to match against task titles.",
                    required = true
                )
            )
        ),
        ToolSpec(
            name = "complete_task",
            description = "Mark an existing task as completed (or back to not completed) using its id.",
            params = listOf(
                ToolParam(
                    name = "id",
                    type = "integer",
                    description = "Existing task ID.",
                    required = true
                ),
                ToolParam(
                    name = "completed",
                    type = "boolean",
                    description = "true (default) marks the task completed, false marks it not completed.",
                    required = false
                )
            )
        ),
        ToolSpec(
            name = "update_task",
            description = "Update an existing task's fields by its id.",
            params = listOf(
                ToolParam(
                    name = "id",
                    type = "integer",
                    description = "Existing task ID.",
                    required = true
                ),
                ToolParam(
                    name = "title",
                    type = "string",
                    description = "Updated non-empty task title.",
                    required = false
                ),
                ToolParam(
                    name = "description",
                    type = "string",
                    description = "Updated task description.",
                    required = false
                ),
                ToolParam(
                    name = "priority",
                    type = "integer",
                    description = "Updated priority level: 0 = LOW, 1 = MEDIUM, 2 = HIGH.",
                    required = false
                ),
                ToolParam(
                    name = "isCompleted",
                    type = "boolean",
                    description = "Whether the task is completed.",
                    required = false
                )
            )
        ),
        ToolSpec(
            name = "delete_task",
            description = "Delete an existing task permanently using its id.",
            params = listOf(
                ToolParam(
                    name = "id",
                    type = "integer",
                    description = "Existing task ID.",
                    required = true
                )
            )
        )
    )
}
