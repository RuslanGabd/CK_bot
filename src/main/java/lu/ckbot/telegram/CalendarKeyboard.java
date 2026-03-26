package lu.ckbot.telegram;

import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CalendarKeyboard {



    public static InlineKeyboardMarkup month(YearMonth ym) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        // Header with month navigation
        String title = ym.getMonth().getDisplayName(TextStyle.FULL, new Locale("eng")) + " " + ym.getYear();
        rows.add(List.of(
                btn("⬅️", "W|CM|" + ym.minusMonths(1)),
                btn(title, "W|X|NA"), // no-op
                btn("➡️", "W|CM|" + ym.plusMonths(1))
        ));

        // Weekday header (Mon..Sun)
        rows.add(List.of(
                btn("Mo", "W|X|NA"),
                btn("Tu", "W|X|NA"),
                btn("We", "W|X|NA"),
                btn("Th", "W|X|NA"),
                btn("Fr", "W|X|NA"),
                btn("Sa", "W|X|NA"),
                btn("Su", "W|X|NA")
        ));

        LocalDate first = ym.atDay(1);
        int daysInMonth = ym.lengthOfMonth();

        // We want Monday as first column
        int shift = dayOfWeekToMon0(first.getDayOfWeek()); // 0..6
        int cell = 0;

        List<InlineKeyboardButton> week = new ArrayList<>(7);

        // leading blanks
        for (int i = 0; i < shift; i++) {
            week.add(btn(" ", "W|X|NA"));
            cell++;
        }

        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate d = ym.atDay(day);

            // optional highlight today
            String label = String.valueOf(day);
            if (d.equals(LocalDate.now())) label = "•" + day;

            week.add(btn(label, "W|D|" + d));
            cell++;

            if (cell % 7 == 0) {
                rows.add(week);
                week = new ArrayList<>(7);
            }
        }

        // trailing blanks
        if (!week.isEmpty()) {
            while (week.size() < 7) week.add(btn(" ", "W|X|NA"));
            rows.add(week);
        }

        // Quick actions row
        rows.add(List.of(
                btn("Today", "W|D|" + LocalDate.now()),
                btn("Tomorrow", "W|D|" + LocalDate.now().plusDays(1)),
                btn("❌ Cancel", "W|C|X")
        ));

        InlineKeyboardMarkup kb = new InlineKeyboardMarkup();
        kb.setKeyboard(rows);
        return kb;
    }

    private static int dayOfWeekToMon0(DayOfWeek dow) {
        // MON=0 .. SUN=6
        return (dow.getValue() + 6) % 7;
    }

    private static InlineKeyboardButton btn(String text, String data) {
        InlineKeyboardButton b = new InlineKeyboardButton();
        b.setText(text);
        b.setCallbackData(data);
        return b;
    }
}
