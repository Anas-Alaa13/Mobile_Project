import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../providers/task_provider.dart';
import '../widgets/confirm_delete.dart';
import '../widgets/task_card.dart';
import 'add_edit_screen.dart';
import 'details_screen.dart';

class TaskListScreen extends StatelessWidget {
  const TaskListScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final provider = context.watch<TaskProvider>();
    final tasks = provider.tasks;

    return Scaffold(
      appBar: AppBar(title: const Text('My Tasks')),
      floatingActionButton: FloatingActionButton(
        tooltip: 'Add task',
        onPressed: () => Navigator.push(
          context,
          MaterialPageRoute(builder: (_) => const AddEditScreen()),
        ),
        child: const Icon(Icons.add),
      ),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
            child: Wrap(
              spacing: 8,
              children: TaskFilter.values.map((f) {
                final label = f.name[0].toUpperCase() + f.name.substring(1);
                return ChoiceChip(
                  label: Text(label),
                  selected: provider.filter == f,
                  onSelected: (_) => provider.setFilter(f),
                );
              }).toList(),
            ),
          ),
          Expanded(
            child: provider.isLoading
                ? const Center(child: CircularProgressIndicator())
                : tasks.isEmpty
                    ? const Center(child: Text('No tasks yet. Tap + to add one!'))
                    : GridView.builder(
                        padding: const EdgeInsets.all(12),
                        // Responsive: one column on phones, more on tablets.
                        gridDelegate:
                            const SliverGridDelegateWithMaxCrossAxisExtent(
                          maxCrossAxisExtent: 420,
                          mainAxisExtent: 100,
                          crossAxisSpacing: 8,
                          mainAxisSpacing: 8,
                        ),
                        itemCount: tasks.length,
                        itemBuilder: (context, index) {
                          final task = tasks[index];
                          return TaskCard(
                            task: task,
                            onToggle: () => provider.toggleCompleted(task),
                            onTap: () => Navigator.push(
                              context,
                              MaterialPageRoute(
                                builder: (_) => DetailsScreen(taskId: task.id!),
                              ),
                            ),
                            onDelete: () async {
                              if (await confirmDelete(context)) {
                                await provider.delete(task);
                              }
                            },
                          );
                        },
                      ),
          ),
        ],
      ),
    );
  }
}
