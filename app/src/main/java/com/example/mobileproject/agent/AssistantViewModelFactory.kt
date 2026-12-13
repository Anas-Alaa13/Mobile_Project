package com.example.mobileproject.agent

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.mobileproject.BuildConfig
import com.example.mobileproject.data.AppDatabase
import com.example.mobileproject.data.TaskRepository

/**
 * Builds the whole agent chain: Room -> TaskRepository -> ToolExecutor -> GeminiClient -> AgentLoop.
 * AssistantViewModel only receives the finished AgentLoop (easy to fake in tests).
 */
class AssistantViewModelFactory(private val application: Application) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(AssistantViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        val repository = TaskRepository(AppDatabase.getDatabase(application).taskDao())
        val loop = AgentLoop(
            llm = GeminiClient(BuildConfig.LLM_API_KEY),
            executor = ToolExecutor(repository)
        )
        return AssistantViewModel(loop) as T
    }
}
