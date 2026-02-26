package lu.ckbot.telegram;



import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class Keyboards {

    public static InlineKeyboardMarkup sportKeyboard() {
        return inline(List.of(
                row(btn("🎾 Tennis", "W|S|tennis"), btn("🏸 Badminton", "W|S|badminton")),
                row(btn("🥎 Squash", "W|S|squash"), btn("🟩 Padel", "W|S|padel"))
        ));
    }


    public static InlineKeyboardMarkup timeFromKeyboard() {
        return timeKeyboard("W|F|", null);
    }

    public static InlineKeyboardMarkup timeToKeyboard(LocalTime from) {
        return timeKeyboard("W|T|", from);
    }

    public static InlineKeyboardMarkup confirmKeyboard() {
        return inline(List.of(
                row(btn("✅ Confirm", "W|C|OK"), btn("❌ Cancel", "W|C|X"))
        ));
    }

    private static InlineKeyboardMarkup timeKeyboard(String prefix, LocalTime minExclusive) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();
        List<InlineKeyboardButton> row = new ArrayList<>();

        for (int h = 8; h <= 22; h++) {
            LocalTime t = LocalTime.of(h, 0);
            if (minExclusive != null && !t.isAfter(minExclusive)) continue;

            row.add(btn(String.format("%02d:00", h), prefix + String.format("%02d:00", h)));
            if (row.size() == 4) { rows.add(row); row = new ArrayList<>(); }
        }
        if (!row.isEmpty()) rows.add(row);

        return inline(rows);
    }

    private static InlineKeyboardButton btn(String text, String data) {
        InlineKeyboardButton b = new InlineKeyboardButton();
        b.setText(text);
        b.setCallbackData(data);
        return b;
    }

    private static List<InlineKeyboardButton> row(InlineKeyboardButton... b) {
        return List.of(b);
    }

    private static InlineKeyboardMarkup inline(List<List<InlineKeyboardButton>> rows) {
        InlineKeyboardMarkup kb = new InlineKeyboardMarkup();
        kb.setKeyboard(rows);
        return kb;
    }
}
