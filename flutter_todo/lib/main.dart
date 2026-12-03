import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import 'data/task_database.dart';
import 'data/task_store.dart';
import 'providers/task_provider.dart';
import 'screens/task_list_screen.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const TodoApp());
}

class TodoApp extends StatelessWidget {
  /// [store] is only passed in tests; the app uses the sqflite database.
  const TodoApp({super.key, this.store});

  final TaskStore? store;

  @override
  Widget build(BuildContext context) {
    return ChangeNotifierProvider(
      create: (_) => TaskProvider(store ?? TaskDatabase.instance)..load(),
      child: MaterialApp(
        title: 'To-Do',
        debugShowCheckedModeBanner: false,
        theme: ThemeData(
          useMaterial3: true,
          colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xFF4355B9)),
        ),
        home: const TaskListScreen(),
      ),
    );
  }
}