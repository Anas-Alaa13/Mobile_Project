# Mobile_Project — To-Do app (Android + Flutter)

Phase 1: Android To-Do app (Kotlin, Jetpack Compose, Room, MVVM).
Phase 2: **AI Assistant** (agentic, tool/function calling), a separate **Flutter** version, and tests.

## Features
- Add / edit / delete / complete tasks, filters (All / Active / Completed), priorities.
- **Assistant** screen (sparkle icon in the top bar): talk to an LLM that really operates on your tasks.
  It can add, list, search, update, complete and delete tasks. Example: *"Mark my study task as done"* →
  the LLM calls `search_tasks`, reads the id, then calls `complete_task`.

## How the agent works
```
AssistantScreen -> AssistantViewModel -> AgentLoop -> LlmClient (GeminiClient) -> Gemini API
                                            |
                                            v
                                      ToolExecutor -> TaskRepository -> Room
```
The loop: LLM decides -> app executes the tool -> result goes back to the LLM -> repeat (max 5 steps).
Tools: `add_task`, `list_tasks`, `search_tasks`, `update_task`, `complete_task`, `delete_task`.
Every tool returns JSON text: `{"ok":true,...}` or `{"ok":false,"error":"..."}`.

## Run the Android app + Assistant (API key)
1. Create a free Gemini API key in Google AI Studio.
2. Copy `local.properties.example` to `local.properties` (in the repo root, next to `settings.gradle.kts`) and set:
   ```
   LLM_API_KEY=your_key_here
   ```
   `local.properties` is git-ignored, the key is never committed. Android Studio adds `sdk.dir` to this file itself.
3. Sync Gradle and run on an emulator/device **with internet**. Without a key the Assistant shows a clear error message;
   the rest of the app still works.
4. The model name is the constant `GEMINI_MODEL` in `agent/GeminiClient.kt`.

## Tests
```
./gradlew test                    # JUnit + Mockito (ToolExecutor, AgentLoop, GeminiMapper)
./gradlew connectedAndroidTest    # Compose UI tests for the Assistant screen (needs emulator/device)
cd flutter_todo && flutter test   # Flutter widget tests
```

## Flutter version
Standalone project in `flutter_todo/` (its own `pubspec.yaml` and `.gitignore`, touches nothing in `app/`).
```
cd flutter_todo
flutter pub get
flutter run
```

## Project structure
```
app/src/main/java/com/example/mobileproject/
  agent/      Models, AgentTools, ToolExecutor, LlmClient impl (GeminiClient), AgentLoop,
              AssistantViewModel(+Factory)
  data/       Room: Task, TaskDao, TaskRepository, AppDatabase
  ui/         list, addedit, details, assistant, navigation, theme
  viewmodel/  TaskViewModel
flutter_todo/ Flutter To-Do app
```
