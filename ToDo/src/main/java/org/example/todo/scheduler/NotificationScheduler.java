package org.example.todo.scheduler;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.todo.entity.Task;
import org.example.todo.enums.TaskStatus;
import org.example.todo.repository.TaskRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationScheduler {

    private final TaskRepository taskRepository;
    private final TelegramBot telegramBot;

    @Scheduled(cron = "0 * * * * *")
    @Transactional
    public void checkTasksAndSendNotifications() {
        log.info("Checking for task notifications...");

        List<Task> tasksToSend = taskRepository
                .findByStatusAndNotificationTimeBeforeAndNotifiedIsFalse(TaskStatus.ACTIVE, LocalDateTime.now());

        for (Task task : tasksToSend) {
            String message = String.format("⏰ Eslatma! \n\nVazifa: %s\nDarajasi: %s",
                    task.getName(), task.getPriority());

            telegramBot.execute(new SendMessage(task.getUser().getChatId(), message));

            task.setNotified(true);
            taskRepository.save(task);

            log.info("Sent notification for task ID: {} and marked as notified.", task.getId());
        }
    }
}