package org.example.todo.service.Impl;

import org.example.todo.dto.TaskCreateDto;
import org.example.todo.enums.ConversationState;
import org.example.todo.service.ConversationService;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ConversationServiceImpl implements ConversationService {

    private final Map<Long, ConversationState> userStates = new ConcurrentHashMap<>();
    private final Map<Long, TaskCreateDto> incompleteTasks = new ConcurrentHashMap<>();

    @Override
    public void setConversationState(Long chatId, ConversationState state) {
        userStates.put(chatId, state);
    }

    @Override
    public Optional<ConversationState> getConversationState(Long chatId) {
        return Optional.ofNullable(userStates.get(chatId));
    }

    @Override
    public void clearConversationState(Long chatId) {
        userStates.remove(chatId);
        incompleteTasks.remove(chatId);
    }

    @Override
    public void saveIncompleteTask(Long chatId, TaskCreateDto dto) {
        incompleteTasks.put(chatId, dto);
    }

    @Override
    public Optional<TaskCreateDto> getIncompleteTask(Long chatId) {
        return Optional.ofNullable(incompleteTasks.get(chatId));
    }
}