# flutter_todo

Flutter version of the To-Do app: a standalone project (separate from the Android `app/` module).

## Features
- Task list with checkbox, delete (with confirmation), filters (All / Active / Completed) and an empty state
- Add / edit screen with title validation, priority and description
- Details screen with edit and delete
- Local storage with **sqflite** (data survives closing the app)
- State management with **Provider** (`ChangeNotifier`)
- Material 3, same indigo seed colour (`#4355B9`) as the Android app

## Run
```
flutter pub get
flutter run
```

## Test
```
flutter test
```

## Structure (`lib/`)
```
models/      Task (toMap / fromMap)
data/        TaskStore (interface) + TaskDatabase (sqflite)
providers/   TaskProvider (list, filter, add/update/delete, notifyListeners)
screens/     task_list_screen, add_edit_screen, details_screen
widgets/     task_card, confirm_delete
main.dart    app entry, theme, Provider setup
```
