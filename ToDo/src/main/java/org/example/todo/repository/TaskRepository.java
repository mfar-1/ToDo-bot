package org.example.todo.repository;

import org.example.todo.entity.BotUser;
import org.example.todo.entity.Task;
import org.example.todo.enums.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByUser(BotUser user);

    List<Task> findByStatusAndNotificationTimeBeforeAndNotifiedIsFalse(TaskStatus status, LocalDateTime time);
}