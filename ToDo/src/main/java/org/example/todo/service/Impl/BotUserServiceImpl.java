package org.example.todo.service.Impl;

import lombok.RequiredArgsConstructor;
import org.example.todo.entity.BotUser;
import org.example.todo.repository.BotUserRepository;
import org.example.todo.service.BotUserService;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class BotUserServiceImpl implements BotUserService {

    private final BotUserRepository botUserRepository;

    @Override
    public Optional<BotUser> findByChatId(Long chatId) {
        return botUserRepository.findByChatId(chatId);
    }

    @Override
    public void registerUser(BotUser user) {
        user.setRegisteredAt(LocalDateTime.now());
        botUserRepository.save(user);
    }
}