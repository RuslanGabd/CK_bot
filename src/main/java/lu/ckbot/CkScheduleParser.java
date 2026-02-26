package lu.ckbot;

import lombok.extern.log4j.Log4j2;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Log4j2
@Component
public class CkScheduleParser {

    public enum SlotStatus {FREE, BOOKED}

    public record Slot(String court, String timeRange, SlotStatus status) {
    }

    public List<Slot> parse(String html) {
        Document doc = Jsoup.parse(html);
        List<Slot> result = new ArrayList<>();

        // Root container for the schedule
        Element root = doc.selectFirst("table.allarea");
        if (root == null) {
            log.warn("Schedule root (table.allarea) not found");
            return result;
        }

        // Only the real schedule table(s)
        // Use > tbody to avoid catching nested tbodys accidentally
        Elements courtBodies = root.select("table.areaPeriods > tbody");

        log.debug("Found court tbodys: {}", courtBodies.size());

        for (Element tbody : courtBodies) {
            Element th = tbody.selectFirst("tr > th");  // direct-ish
            if (th == null) continue;

            String court = clean(th.text());

            for (Element td : tbody.select("tr td")) {
                SlotStatus status = statusFrom(td);
                if (status == null) continue;

                String time = clean(td.text());
                if (!isTimeRangeLike(time)) continue;

                String norm = normalizeTimeRange(time);
                log.debug("COURT {} STATUS {} TIME {}", court, status, norm);
                result.add(new Slot(court, norm, status));
            }
        }

        log.debug("Parsed slots count: {}", result.size());
        return result;
    }


    private SlotStatus statusFrom(Element td) {
        if (td.hasClass("avaliable")) return SlotStatus.FREE;
        if (td.hasClass("ordered")) return SlotStatus.BOOKED;
        return null;
    }

    private String clean(String s) {
        if (s == null) return "";
        return s.replace('\u00A0', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }

    private boolean isTimeRangeLike(String s) {
        return s.matches("\\d{2}:\\d{2}\\s*-\\s*\\d{2}:\\d{2}");
    }

    private String normalizeTimeRange(String s) {
        return s.replaceAll("\\s*", "")
                .replace("–", "-");
    }
}
