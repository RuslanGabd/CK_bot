package lu.ckbot;

import java.time.LocalTime;

public class TimeRangeUtil {
    public static boolean intersects(String slotRange, LocalTime from, LocalTime to) {
        // slotRange: "08:00-09:00"
        String[] p = slotRange.split("-");
        if (p.length != 2) return false;

        LocalTime sFrom = LocalTime.parse(p[0].trim());
        LocalTime sTo   = LocalTime.parse(p[1].trim());

        return sFrom.isBefore(to) && sTo.isAfter(from);
    }
}

