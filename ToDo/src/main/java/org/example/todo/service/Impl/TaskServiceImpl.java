package org.example.todo.service.Impl;

import lombok.RequiredArgsConstructor;
import org.example.todo.dto.TaskCreateDto;
import org.example.todo.entity.BotUser;
import org.example.todo.entity.Task;
import org.example.todo.enums.TaskStatus;
import org.example.todo.repository.TaskRepository;
import org.example.todo.service.TaskService;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;

    @Override
    public Task createTask(BotUser user, TaskCreateDto dto) {
        Task task = new Task();
        task.setUser(user);
        task.setName(dto.getName());
        task.setNotificationTime(dto.getNotificationTime());
        task.setPriority(dto.getPriority());
        task.setStatus(TaskStatus.ACTIVE);
        return taskRepository.save(task);
    }

    @Override
    public List<Task> findTasksByUser(BotUser user) {
        return taskRepository.findByUser(user);
    }

    @Override
    public Optional<Task> findTaskById(Long taskId) {
        return taskRepository.findById(taskId);
    }

    @Override
    public void completeTask(Long taskId) {
        taskRepository.findById(taskId).ifPresent(task -> {
            task.setStatus(TaskStatus.COMPLETED);
            taskRepository.save(task);
        });
    }

    @Override
    public void deleteTask(Long taskId) {
        taskRepository.deleteById(taskId);
    }
}