package lu.ckbot.watch;

import java.time.LocalDate;
import java.time.LocalTime;

import java.time.YearMonth;



public class WatchDraft {
    public String sport;
    public LocalDate date;
    public LocalTime from;
    public LocalTime to;
    public Step step = Step.SPORT;
    public YearMonth calendarMonth = YearMonth.now();

    public enum Step { SPORT, DATE, FROM, CONFIRM }
}

