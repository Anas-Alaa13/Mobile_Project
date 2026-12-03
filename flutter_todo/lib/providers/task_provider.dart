import 'package:flutter/foundation.dart';

import '../data/task_store.dart';
import '../models/task.dart';

enum TaskFilter { all, active, completed }

class TaskProvider extends ChangeNotifier {
  TaskProvider(this._store);

  final TaskStore _store;

  List<Task> _tasks = [];
  TaskFilter _filter = TaskFilter.all;
  bool _isLoading = false;

  bool get isLoading => _isLoading;
  TaskFilter get filter => _filter;

  List<Task> get tasks {
    switch (_filter) {
      case TaskFilter.all:
        return List.unmodifiable(_tasks);
      case TaskFilter.active:
        return _tasks.where((t) => !t.isCompleted).toList();
      case TaskFilter.completed:
        return _tasks.where((t) => t.isCompleted).toList();
    }
  }

  Task? byId(int id) {
    for (final task in _tasks) {
      if (task.id == id) return task;
    }
    return null;
  }

  Future<void> load() async {
    _isLoading = true;
    notifyListeners();
    await _refresh();
    _isLoading = false;
    notifyListeners();
  }

  void setFilter(TaskFilter filter) {
    _filter = filter;
    notifyListeners();
  }

  Future<void> add(Task task) async {
    await _store.insert(task);
    await _refresh();
    notifyListeners();
  }

  Future<void> update(Task task) async {
    await _store.update(task);
    await _refresh();
    notifyListeners();
  }

  Future<void> toggleCompleted(Task task) =>
      update(task.copyWith(isCompleted: !task.isCompleted));

  Future<void> delete(Task task) async {
    if (task.id == null) return;
    await _store.delete(task.id!);
    await _refresh();
    notifyListeners();
  }

  Future<void> _refresh() async {
    _tasks = await _store.getAll();
  }
}
