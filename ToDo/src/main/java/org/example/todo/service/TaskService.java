package org.example.todo.service;

import org.example.todo.dto.TaskCreateDto;
import org.example.todo.entity.BotUser;
import org.example.todo.entity.Task;
import java.util.List;
import java.util.Optional;

public interface TaskService {

    Task createTask(BotUser user, TaskCreateDto dto);
    List<Task> findTasksByUser(BotUser user);
    Optional<Task> findTaskById(Long taskId);
    void completeTask(Long taskId);
    void deleteTask(Long taskId);
}