import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:flutter_todo/data/task_store.dart';
import 'package:flutter_todo/main.dart';
import 'package:flutter_todo/models/task.dart';

/// In-memory store so the tests do not need a real database.
class FakeStore implements TaskStore {
  FakeStore([List<Task> initial = const []]) : _items = [...initial];

  final List<Task> _items;
  int _nextId = 100;

  @override
  Future<List<Task>> getAll() async => List.of(_items);

  @override
  Future<void> insert(Task task) async {
    _items.add(Task(
      id: _nextId++,
      title: task.title,
      description: task.description,
      priority: task.priority,
      isCompleted: task.isCompleted,
      createdAt: task.createdAt,
    ));
  }

  @override
  Future<void> update(Task task) async {
    final index = _items.indexWhere((t) => t.id == task.id);
    if (index != -1) _items[index] = task;
  }

  @override
  Future<void> delete(int id) async => _items.removeWhere((t) => t.id == id);
}

void main() {
  testWidgets('shows the empty message when there are no tasks', (tester) async {
    await tester.pumpWidget(TodoApp(store: FakeStore()));
    await tester.pumpAndSettle();

    expect(find.text('No tasks yet. Tap + to add one!'), findsOneWidget);
  });

  testWidgets('shows existing tasks', (tester) async {
    final store = FakeStore([const Task(id: 1, title: 'Study Flutter', createdAt: 0)]);
    await tester.pumpWidget(TodoApp(store: store));
    await tester.pumpAndSettle();

    expect(find.text('Study Flutter'), findsOneWidget);
  });

  testWidgets('can add a task', (tester) async {
    await tester.pumpWidget(TodoApp(store: FakeStore()));
    await tester.pumpAndSettle();

    await tester.tap(find.byType(FloatingActionButton));
    await tester.pumpAndSettle();
    await tester.enterText(find.byType(TextFormField).first, 'Write report');
    await tester.tap(find.text('Save'));
    await tester.pumpAndSettle();

    expect(find.text('Write report'), findsOneWidget);
  });

  testWidgets('does not save a task without a title', (tester) async {
    await tester.pumpWidget(TodoApp(store: FakeStore()));
    await tester.pumpAndSettle();

    await tester.tap(find.byType(FloatingActionButton));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Save'));
    await tester.pumpAndSettle();

    expect(find.text('Title cannot be empty'), findsOneWidget);
  });
}