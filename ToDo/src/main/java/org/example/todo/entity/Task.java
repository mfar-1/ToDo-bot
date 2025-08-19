package org.example.todo.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.example.todo.enums.TaskPriority;
import org.example.todo.enums.TaskStatus;
import java.time.LocalDateTime;

@Entity
@Table(name = "tasks")
@Data
public class Task {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private BotUser user;

    private String name;
    private LocalDateTime notificationTime;
    @Enumerated(EnumType.STRING)
    private TaskPriority priority;
    @Enumerated(EnumType.STRING)
    private TaskStatus status;

    private boolean notified = false;
}