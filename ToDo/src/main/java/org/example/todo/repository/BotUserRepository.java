package org.example.todo.repository;

import org.example.todo.entity.BotUser;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BotUserRepository extends JpaRepository<BotUser, Long> {
    Optional<BotUser> findByChatId(Long chatId);
}