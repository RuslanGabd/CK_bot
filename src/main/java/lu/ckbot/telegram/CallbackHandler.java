package lu.ckbot.telegram;

import lu.ckbot.TelegramSender;
import lu.ckbot.repo.SeenSlotRepository;
import lu.ckbot.subscriptions.Subscription;
import lu.ckbot.subscriptions.SubscriptionService;
import lu.ckbot.watch.WatchCheckService;
import lu.ckbot.watch.WatchDraft;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;

import java.time.LocalDate;
import java.time.LocalTime;

@Component
public class CallbackHandler {
    private final DraftStore store;
    private final TelegramSender tg;
    private final SubscriptionService subscriptionService;
    private final WatchCheckService watchCheckService;
    private final SeenSlotRepository seenSlotRepository;

    public CallbackHandler(DraftStore store, TelegramSender tg, SubscriptionService subscriptionService, WatchCheckService watchCheckService, SeenSlotRepository seenSlotRepository) {
        this.store = store;
        this.tg = tg;
        this.subscriptionService = subscriptionService;
        this.watchCheckService = watchCheckService;
        this.seenSlotRepository = seenSlotRepository;
    }

    public void handle(CallbackQuery cb) {
        long chatId = cb.getMessage().getChatId();
        String data = cb.getData();

        if (data == null || !data.startsWith("W|")) return;

        WatchDraft draft = store.getOrCreate(chatId);
        String[] p = data.split("\\|");
        String type = p[1];
        String val = p.length > 2 ? p[2] : "";

        switch (type) {
            case "S" -> { // sport
                draft.sport = val;
                draft.step = WatchDraft.Step.DATE;
                draft.calendarMonth = java.time.YearMonth.now();
                tg.edit(cb, "Choose date:", CalendarKeyboard.month(draft.calendarMonth));
            }
            case "D" -> { // date
                draft.date = LocalDate.parse(val);
                draft.step = WatchDraft.Step.FROM;
                tg.edit(cb, "Choose time:", Keyboards.timeFromKeyboard());
            }
            case "F" -> { // from
                draft.from = LocalTime.parse(val);
                draft.to = draft.from.plusHours(1);
                draft.step = WatchDraft.Step.CONFIRM;
                tg.edit(cb, summary(draft), Keyboards.confirmKeyboard());
            }
            case "CM" -> {
                draft.calendarMonth = java.time.YearMonth.parse(val); // "2026-02"
                tg.edit(cb, "Choose date:", CalendarKeyboard.month(draft.calendarMonth));
            }
            case "C" -> {
                if ("OK".equals(val)) {
                    Subscription sub = subscriptionService.createAndReturn(chatId, draft.sport, draft.date, draft.from, draft.to);
                    watchCheckService.checkNow(sub);
                    String msg = "✅ Subscriptions created!\n" + summaryLine(draft);
                    store.clear(chatId);
                    tg.edit(cb, msg, null);
                } else {
                    store.clear(chatId);
                    tg.edit(cb, "❌ Canceled.", null);
                }
            }
            case "CA" -> { // Cancel ALL
                subscriptionService.disableAll(chatId);
                store.clear(chatId);
                tg.edit(cb, "🗑 All subscriptions canceled.", null);
            }
        }
    }

    private String summary(WatchDraft d) {
        return "Check:\n" +
                "🏷️ Sport: " + d.sport + "\n" +
                "📅 Date: " + d.date + "\n" +
                "⏰ Time: " + d.from + " - " + d.to + "\n\n" +
                "Confirm?";
    }

    private String summaryLine(WatchDraft d) {
        return d.sport + " " + d.date + " " + d.from + "-" + d.to;
    }
}
