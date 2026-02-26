package lu.ckbot;



import lu.ckbot.telegram.CkTelegramBot;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

@Component
public class TelegramSender {

    private final CkTelegramBot bot;

    public TelegramSender(CkTelegramBot bot) {
        this.bot = bot;
    }

    public void send(long chatId, String text) {
        try {
            bot.execute(SendMessage.builder()
                    .chatId(chatId)
                    .text(text)
                    .build());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void edit(CallbackQuery cb, String text, InlineKeyboardMarkup kb) {
        try {
            EditMessageText edit = EditMessageText.builder()
                    .chatId(cb.getMessage().getChatId().toString())
                    .messageId(cb.getMessage().getMessageId())
                    .text(text)
                    .replyMarkup(kb)
                    .build();
            bot.execute(edit);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
