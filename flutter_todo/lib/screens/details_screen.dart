import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../models/task.dart';
import '../providers/task_provider.dart';
import '../widgets/confirm_delete.dart';
import 'add_edit_screen.dart';

class DetailsScreen extends StatelessWidget {
  const DetailsScreen({super.key, required this.taskId});

  final int taskId;

  @override
  Widget build(BuildContext context) {
    // watch: the screen refreshes after the task is edited.
    final provider = context.watch<TaskProvider>();
    final task = provider.byId(taskId);

    return Scaffold(
      appBar: AppBar(title: const Text('Task Details')),
      body: task == null
          ? const Center(child: Text('Task not found'))
          : Padding(
              padding: const EdgeInsets.all(20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(task.title,
                      style: Theme.of(context).textTheme.headlineSmall),
                  const SizedBox(height: 12),
                  Text(task.description.isEmpty
                      ? 'No description'
                      : task.description),
                  const SizedBox(height: 16),
                  Text('Priority: ${priorityLabels[task.priority.clamp(0, 2)]}'),
                  Text('Status: ${task.isCompleted ? 'Completed' : 'Pending'}'),
                  const SizedBox(height: 24),
                  Row(
                    children: [
                      FilledButton(
                        onPressed: () => Navigator.push(
                          context,
                          MaterialPageRoute(
                            builder: (_) => AddEditScreen(task: task),
                          ),
                        ),
                        child: const Text('Edit'),
                      ),
                      const SizedBox(width: 12),
                      OutlinedButton(
                        onPressed: () async {
                          final nav = Navigator.of(context);
                          if (await confirmDelete(context)) {
                            await provider.delete(task);
                            nav.pop();
                          }
                        },
                        child: const Text('Delete'),
                      ),
                    ],
                  ),
                ],
              ),
            ),
    );
  }
}
