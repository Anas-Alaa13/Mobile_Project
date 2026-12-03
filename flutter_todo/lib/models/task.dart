const List<String> priorityLabels = ['Low', 'Medium', 'High'];

class Task {
  final int? id;
  final String title;
  final String description;
  final int priority; // 0 = Low, 1 = Medium, 2 = High
  final bool isCompleted;
  final int createdAt;

  const Task({
    this.id,
    required this.title,
    this.description = '',
    this.priority = 1,
    this.isCompleted = false,
    required this.createdAt,
  });

  Task copyWith({
    String? title,
    String? description,
    int? priority,
    bool? isCompleted,
  }) {
    return Task(
      id: id,
      title: title ?? this.title,
      description: description ?? this.description,
      priority: priority ?? this.priority,
      isCompleted: isCompleted ?? this.isCompleted,
      createdAt: createdAt,
    );
  }

  Map<String, Object?> toMap() => {
        'id': id,
        'title': title,
        'description': description,
        'priority': priority,
        'isCompleted': isCompleted ? 1 : 0,
        'createdAt': createdAt,
      };

  factory Task.fromMap(Map<String, Object?> map) => Task(
        id: map['id'] as int?,
        title: map['title'] as String,
        description: (map['description'] as String?) ?? '',
        priority: (map['priority'] as int?) ?? 1,
        isCompleted: ((map['isCompleted'] as int?) ?? 0) == 1,
        createdAt: map['createdAt'] as int,
      );
}
