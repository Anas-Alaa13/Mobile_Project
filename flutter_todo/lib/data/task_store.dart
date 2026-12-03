import '../models/task.dart';

/// Abstraction over the storage so the provider (and the tests)
/// do not depend on sqflite directly.
abstract class TaskStore {
  Future<List<Task>> getAll();
  Future<void> insert(Task task);
  Future<void> update(Task task);
  Future<void> delete(int id);
}
