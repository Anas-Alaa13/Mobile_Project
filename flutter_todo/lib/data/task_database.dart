import 'package:path/path.dart';
import 'package:sqflite/sqflite.dart';

import '../models/task.dart';
import 'task_store.dart';

class TaskDatabase implements TaskStore {
  TaskDatabase._();
  static final TaskDatabase instance = TaskDatabase._();

  Database? _db;

  Future<Database> get _database async => _db ??= await _open();

  Future<Database> _open() async {
    final path = join(await getDatabasesPath(), 'todo.db');
    return openDatabase(
      path,
      version: 1,
      onCreate: (db, version) async {
        await db.execute('''
          CREATE TABLE tasks(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            title TEXT NOT NULL,
            description TEXT NOT NULL DEFAULT '',
            priority INTEGER NOT NULL DEFAULT 1,
            isCompleted INTEGER NOT NULL DEFAULT 0,
            createdAt INTEGER NOT NULL
          )
        ''');
      },
    );
  }

  @override
  Future<List<Task>> getAll() async {
    final db = await _database;
    final rows = await db.query('tasks', orderBy: 'isCompleted ASC, createdAt DESC');
    return rows.map(Task.fromMap).toList();
  }

  @override
  Future<void> insert(Task task) async {
    final db = await _database;
    final map = task.toMap()..remove('id');
    await db.insert('tasks', map);
  }

  @override
  Future<void> update(Task task) async {
    final db = await _database;
    await db.update('tasks', task.toMap(), where: 'id = ?', whereArgs: [task.id]);
  }

  @override
  Future<void> delete(int id) async {
    final db = await _database;
    await db.delete('tasks', where: 'id = ?', whereArgs: [id]);
  }
}
