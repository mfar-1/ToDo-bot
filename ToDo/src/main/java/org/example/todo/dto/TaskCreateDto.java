package org.example.todo.dto;

import lombok.Data;
import org.example.todo.enums.TaskPriority;
import java.time.LocalDateTime;

@Data
public class TaskCreateDto {

    private String name;
    private LocalDateTime notificationTime;
    private TaskPriority priority;

}