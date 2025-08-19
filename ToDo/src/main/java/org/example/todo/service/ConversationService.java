package org.example.todo.service;

import org.example.todo.dto.TaskCreateDto;
import org.example.todo.enums.ConversationState;
import java.util.Optional;

public interface ConversationService {

    void setConversationState(Long chatId, ConversationState state);

    Optional<ConversationState> getConversationState(Long chatId);

    void clearConversationState(Long chatId);

    void saveIncompleteTask(Long chatId, TaskCreateDto dto);

    Optional<TaskCreateDto> getIncompleteTask(Long chatId);
}