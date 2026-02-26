package lu.ckbot.telegram;


import org.springframework.beans.factory.ObjectProvider;
import lu.ckbot.subscriptions.SubscriptionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;

import java.util.List;

@Component
public class CkTelegramBot extends TelegramLongPollingBot {

    private final String username;
    private final SubscriptionService subscriptionService;
    private final ObjectProvider<CallbackHandler> callbackHandlerProvider;

    public CkTelegramBot(
            @Value("${telegram.bot.token}") String token,
            @Value("${telegram.bot.username}") String username,
            SubscriptionService subscriptionService,
            ObjectProvider<CallbackHandler> callbackHandlerProvider
    ) {
        super(token);
        this.username = username;
        this.subscriptionService = subscriptionService;
        this.callbackHandlerProvider = callbackHandlerProvider;
    }

    @Override
    public String getBotUsername() {
        return username;
    }

    @Override
    public void onUpdateReceived(Update update) {

        if (update.hasCallbackQuery()) {
            callbackHandlerProvider.getObject().handle(update.getCallbackQuery());
            return;
        }
        if (!update.hasMessage() || !update.getMessage().hasText()) return;
        var msg = update.getMessage();
        long chatId = msg.getChatId();
        String text = msg.getText().trim();
        try {
            if (text.equals("/start")) {
                sendWithMenu(chatId, "Hi! choose actions:");
                return;
            }
            if (text.equals("✅ Create subscriptions")) {
                sendInline(chatId, "Choose sport:", Keyboards.sportKeyboard());
                return;
            }

            if (text.equals("📌 My subscriptions") || text.equals("/my")) {
                sendWithMenu(chatId, subscriptionService.listActive(chatId));
                return;
            }

            if (text.equals("❌ Cancelled all") || text.equals("/unwatch")) {
                subscriptionService.disableAll(chatId);
                sendWithMenu(chatId, "Ok, all subscriptions cancelled.");
                return;
            }

            if (text.equals("❓ Help") || text.equals("help")) {
                sendWithMenu(chatId, "\uD83E\uDD16 CK Sportcenter Slot Bot\n" +
                        "\n" +
                        "This bot monitors available slots and notifies you when they become available.\n" +
                        "\n" +
                        "How it works:\n" +
                        "1. You select the court type and date\n" +
                        "2. The bot checks for available slots\n" +
                        "3. If a slot becomes available, you receive a notification\n" +
                        "\n" +
                        "You can unsubscribe at any time using /unsubscribe");
                return;
            }

            if (text.startsWith("/watch")) {
                subscriptionService.createFromCommand(chatId, text);
                sendWithMenu(chatId, "Ok, subscriptions added. I will notify you about new free slots.");
                return;
            }

            sendWithMenu(chatId, "Wrong command. Push /start  or command /watch tennis 2026-02-20 18:00-22:00\" ");

        } catch (Exception e) {
            sendWithMenu(chatId, "Error: " + e.getMessage());
            e.printStackTrace();
        }
    }


    private ReplyKeyboardMarkup mainMenu() {
        KeyboardRow row1 = new KeyboardRow();
        row1.add("✅ Create subscriptions");
        row1.add("📌 My subscriptions");

        KeyboardRow row2 = new KeyboardRow();
        row2.add("❌ Cancelled all");
        row2.add("❓ Help");
        ReplyKeyboardMarkup kb = new ReplyKeyboardMarkup(List.of(row1, row2));
        kb.setResizeKeyboard(true);
        kb.setOneTimeKeyboard(false);
        return kb;
    }

    public void sendWithMenu(long chatId, String text) {
        try {
            execute(SendMessage.builder()
                    .chatId(chatId)
                    .text(text)
                    .replyMarkup(mainMenu())
                    .build());
        } catch (Exception ignored) {
        }
    }

    public void sendInline(long chatId, String text, InlineKeyboardMarkup kb) {
        try {
            execute(SendMessage.builder()
                    .chatId(chatId)
                    .text(text)
                    .replyMarkup(kb)
                    .build());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
