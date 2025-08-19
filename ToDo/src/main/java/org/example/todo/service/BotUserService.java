package org.example.todo.service;

import org.example.todo.entity.BotUser;
import java.util.Optional;

public interface BotUserService {
    Optional<BotUser> findByChatId(Long chatId);
    void registerUser(BotUser user);
}