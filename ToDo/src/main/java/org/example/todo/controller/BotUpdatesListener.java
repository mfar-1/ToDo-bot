package org.example.todo.controller;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Contact;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.model.request.*;
import com.pengrad.telegrambot.request.DeleteMessage;
import com.pengrad.telegrambot.request.EditMessageText;
import com.pengrad.telegrambot.request.SendMessage;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.example.todo.dto.TaskCreateDto;
import org.example.todo.entity.BotUser;
import org.example.todo.entity.Task;
import org.example.todo.enums.ConversationState;
import org.example.todo.enums.TaskPriority;
import org.example.todo.enums.TaskStatus;
import org.example.todo.service.BotUserService;
import org.example.todo.service.ConversationService;
import org.example.todo.service.TaskService;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class BotUpdatesListener implements UpdatesListener {

    private final TelegramBot telegramBot;
    private final TaskService taskService;
    private final ConversationService conversationService;
    private final BotUserService botUserService;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yy HH:mm");

    @PostConstruct
    public void init() {
        telegramBot.setUpdatesListener(this);
    }

    @Override
    public int process(List<Update> updates) {
        for (Update update : updates) {
            if (update.message() != null) {
                handleMessage(update);
            } else if (update.callbackQuery() != null) {
                handleCallbackQuery(update);
            }
        }
        return UpdatesListener.CONFIRMED_UPDATES_ALL;
    }

    private void handleMessage(Update update) {
        long chatId = update.message().chat().id();
        Optional<ConversationState> userState = conversationService.getConversationState(chatId);

        if (update.message().contact() != null && userState.isPresent() && userState.get() == ConversationState.AWAITING_PHONE_NUMBER) {
            processPhoneNumber(chatId, update.message().contact());
            return;
        }

        if (update.message().text() != null) {
            String text = update.message().text();

            if (userState.isPresent() && (text.equals("/cancel") || text.equals("❌ Bekor qilish"))) {
                cancelConversation(chatId);
                return;
            }

            if (userState.isPresent()) {
                processConversation(chatId, text, userState.get());
            } else {
                processCommand(chatId, text);
            }
        }
    }

    private void processCommand(long chatId, String command) {
        Optional<BotUser> userOptional = botUserService.findByChatId(chatId);
        if (userOptional.isEmpty() && !command.equals("/start")) {
            startRegistration(chatId);
            return;
        }

        switch (command) {
            case "/start" -> {
                if (userOptional.isPresent()) {
                    sendWelcomeMessage(chatId, userOptional.get().getFirstName());
                } else {
                    startRegistration(chatId);
                }
            }
            case "/add", "➕ Yangi vazifa" -> startAddTaskConversation(chatId);
            case "/tasks", "📋 Vazifalar ro'yxati" -> showTasks(chatId);
            default -> sendMessage(chatId, "Noto'g'ri buyruq. Iltimos, pastdagi tugmalardan foydalaning.");
        }
    }


    private void processConversation(long chatId, String text, ConversationState state) {
        switch (state) {
            case AWAITING_NAME -> processRegistrationName(chatId, text);
            case AWAITING_TASK_NAME -> processTaskName(chatId, text);
            case AWAITING_TASK_TIME -> processTaskTime(chatId, text);
        }
    }

    private void processTaskTime(long chatId, String timeText) {
        try {
            TaskCreateDto taskDto = conversationService.getIncompleteTask(chatId).orElseThrow();
            LocalDateTime time = LocalDateTime.parse(timeText, DATE_TIME_FORMATTER);
            taskDto.setNotificationTime(time);
            conversationService.saveIncompleteTask(chatId, taskDto);
            conversationService.setConversationState(chatId, ConversationState.AWAITING_TASK_PRIORITY);

            InlineKeyboardMarkup priorityKeyboard = new InlineKeyboardMarkup(
                    new InlineKeyboardButton("Past (Low)").callbackData("priority_LOW"),
                    new InlineKeyboardButton("O'rta (Medium)").callbackData("priority_MEDIUM"),
                    new InlineKeyboardButton("Yuqori (High)").callbackData("priority_HIGH")
            );
            SendMessage message = new SendMessage(chatId, "📊 Darajani tanlang:").replyMarkup(priorityKeyboard);
            telegramBot.execute(message);

        } catch (DateTimeParseException e) {
            sendMessage(chatId, "❌ Noto'g'ri format! Iltimos, vaqtni `kk.oo.yy ss:dd` formatida kiriting (masalan: 21.07.25 14:30).");
        }
    }

    private void handleCallbackQuery(Update update) {
        long chatId = update.callbackQuery().message().chat().id();
        int messageId = update.callbackQuery().message().messageId();
        String data = update.callbackQuery().data();

        if (data.startsWith("priority_")) {
            processPrioritySelection(chatId, messageId, data);
        } else if ("add_new_task".equals(data)) {
            telegramBot.execute(new DeleteMessage(chatId, messageId));
            startAddTaskConversation(chatId);
        } else {
            processTaskAction(chatId, messageId, data);
        }
    }

    private void processPrioritySelection(long chatId, int messageId, String data) {
        try {
            TaskCreateDto taskDto = conversationService.getIncompleteTask(chatId).orElseThrow();
            TaskPriority priority = TaskPriority.valueOf(data.substring("priority_".length()));
            taskDto.setPriority(priority);

            botUserService.findByChatId(chatId).ifPresent(user -> {
                taskService.createTask(user, taskDto);
            });

            conversationService.clearConversationState(chatId);

            EditMessageText editMessage = new EditMessageText(chatId, messageId, "✅ Yangi vazifa muvaffaqiyatli qo'shildi!");
            telegramBot.execute(editMessage);

            showMainMenu(chatId);

        } catch (Exception e) {
            telegramBot.execute(new EditMessageText(chatId, messageId, "❌ Xatolik yuz berdi."));
            cancelConversation(chatId);
        }
    }

    private void processTaskAction(long chatId, int messageId, String data) {
        String[] parts = data.split("_");
        String action = parts[0];
        Long taskId = Long.parseLong(parts[1]);

        if ("complete".equals(action)) {
            taskService.completeTask(taskId);
            taskService.findTaskById(taskId).ifPresent(task -> {
                String updatedText = String.format(
                        "✅ *BAJARILDI*\n\n🔹 *Nomi:* %s\n   *Vaqti:* %s\n   *Darajasi:* %s",
                        task.getName(), task.getNotificationTime().format(DATE_TIME_FORMATTER), task.getPriority()
                );
                EditMessageText editMessage = new EditMessageText(chatId, messageId, updatedText)
                        .parseMode(ParseMode.Markdown)
                        .replyMarkup(new InlineKeyboardMarkup());
                telegramBot.execute(editMessage);
                showMainMenu(chatId);
            });
        } else if ("delete".equals(action)) {
            taskService.deleteTask(taskId);
            telegramBot.execute(new DeleteMessage(chatId, messageId));
            sendMessage(chatId, "🗑️ Vazifa o'chirildi!");
        }
    }


    private void showTasks(long chatId) {
        Optional<BotUser> userOptional = botUserService.findByChatId(chatId);
        if (userOptional.isEmpty()) {
            sendMessage(chatId, "Xatolik: Foydalanuvchi topilmadi. Iltimos, /start buyrug'ini bering.");
            return;
        }

        BotUser user = userOptional.get();
        List<Task> activeTasks = taskService.findTasksByUser(user).stream()
                .filter(t -> t.getStatus() == TaskStatus.ACTIVE)
                .collect(Collectors.toList());

        if (activeTasks.isEmpty()) {
            sendMessage(chatId, "Sizda hozircha faol vazifalar mavjud emas.\n\nYangi vazifa qo'shish uchun pastdagi '➕ Yangi vazifa' tugmasini bosing.");
        } else {
            sendMessage(chatId, "📋 Sizning faol vazifalaringiz:");
            for (Task task : activeTasks) {
                String messageText = String.format(
                        "🔹 *Nomi:* %s\n   *Vaqti:* %s\n   *Darajasi:* %s",
                        task.getName(), task.getNotificationTime().format(DATE_TIME_FORMATTER), task.getPriority()
                );
                InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup(
                        new InlineKeyboardButton("✅ Bajarildi").callbackData("complete_" + task.getId()),
                        new InlineKeyboardButton("🗑️ O'chirish").callbackData("delete_" + task.getId())
                );
                SendMessage message = new SendMessage(chatId, messageText).parseMode(ParseMode.Markdown).replyMarkup(keyboard);
                telegramBot.execute(message);
            }
        }
    }

    private void startAddTaskConversation(long chatId) {
        conversationService.setConversationState(chatId, ConversationState.AWAITING_TASK_NAME);
        conversationService.saveIncompleteTask(chatId, new TaskCreateDto());

        KeyboardButton cancelBtn = new KeyboardButton("❌ Bekor qilish");
        ReplyKeyboardMarkup cancelMenu = new ReplyKeyboardMarkup(cancelBtn).resizeKeyboard(true);

        SendMessage message = new SendMessage(chatId, "📝 Vazifa nomini kiriting...")
                .replyMarkup(cancelMenu);
        telegramBot.execute(message);
    }

    private void cancelConversation(long chatId) {
        conversationService.clearConversationState(chatId);
        showMainMenu(chatId, "Amal bekor qilindi. Kerakli bo'limni tanlang:");
    }

    private void sendWelcomeMessage(long chatId, String name) {
        String welcomeText = String.format("Xush kelibsiz, %s!\n\nIltimos, kerakli bo'limni tanlang:", name);
        showMainMenu(chatId, welcomeText);
    }

    private void showMainMenu(long chatId) {
        showMainMenu(chatId, "Bosh menyu. Kerakli bo'limni tanlang:");
    }

    private void showMainMenu(long chatId, String text) {
        KeyboardButton addTaskBtn = new KeyboardButton("➕ Yangi vazifa");
        KeyboardButton viewTasksBtn = new KeyboardButton("📋 Vazifalar ro'yxati");
        ReplyKeyboardMarkup mainMenu = new ReplyKeyboardMarkup(new KeyboardButton[]{addTaskBtn, viewTasksBtn}).resizeKeyboard(true);
        SendMessage message = new SendMessage(chatId, text).replyMarkup(mainMenu);
        telegramBot.execute(message);
    }

    private void processPhoneNumber(long chatId, Contact contact) {
        TaskCreateDto tempDto = new TaskCreateDto();
        tempDto.setName(contact.phoneNumber());
        conversationService.saveIncompleteTask(chatId, tempDto);
        conversationService.setConversationState(chatId, ConversationState.AWAITING_NAME);
        SendMessage message = new SendMessage(chatId, "Raqamingiz qabul qilindi. Endi ismingizni kiriting:").replyMarkup(new ReplyKeyboardRemove());
        telegramBot.execute(message);
    }

    private void processRegistrationName(long chatId, String name) {
        Optional<BotUser> existingUser = botUserService.findByChatId(chatId);
        if (existingUser.isPresent()) {
            conversationService.clearConversationState(chatId);
            sendWelcomeMessage(chatId, existingUser.get().getFirstName());
            return;
        }

        String phoneNumber = conversationService.getIncompleteTask(chatId).map(TaskCreateDto::getName).orElse("Noma'lum");
        BotUser newUser = new BotUser();
        newUser.setChatId(chatId);
        newUser.setPhoneNumber(phoneNumber);
        newUser.setFirstName(name);
        botUserService.registerUser(newUser);

        conversationService.clearConversationState(chatId);
        sendWelcomeMessage(chatId, name);
    }

    private void processTaskName(long chatId, String taskName) {
        TaskCreateDto taskDto = conversationService.getIncompleteTask(chatId).orElseThrow();
        taskDto.setName(taskName);
        conversationService.saveIncompleteTask(chatId, taskDto);
        conversationService.setConversationState(chatId, ConversationState.AWAITING_TASK_TIME);
        sendMessage(chatId, "⏰ Vazifa vaqtini kiriting (format: 21.07.25 14:30):");
    }

    private void startRegistration(long chatId) {
        conversationService.setConversationState(chatId, ConversationState.AWAITING_PHONE_NUMBER);
        KeyboardButton contactButton = new KeyboardButton("📱 Telefon raqamni yuborish").requestContact(true);
        ReplyKeyboardMarkup keyboard = new ReplyKeyboardMarkup(contactButton).resizeKeyboard(true).oneTimeKeyboard(true);
        SendMessage request = new SendMessage(chatId, "Assalomu alaykum! To-Do botiga xush kelibsiz.\nBotdan foydalanish uchun, iltimos, ro'yxatdan o'ting.").replyMarkup(keyboard);
        telegramBot.execute(request);
    }

    private void sendMessage(long chatId, String text) {
        telegramBot.execute(new SendMessage(chatId, text));
    }
}