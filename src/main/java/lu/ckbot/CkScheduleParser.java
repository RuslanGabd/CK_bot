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

    public record SchedulePage(List<Slot> slots, List<Integer> additionalPages) {
    }

    public SchedulePage parse(String html) {
        Document doc = Jsoup.parse(html == null ? "" : html);
        List<Integer> additionalPages = doc.select(".court-tab-item[data-page]").eachAttr("data-page").stream()
                .filter(page -> page.matches("[1-9][0-9]{0,8}"))
                .map(Integer::parseInt)
                .filter(page -> page > 1)
                .distinct()
                .sorted()
                .toList();
        return new SchedulePage(parseSlots(doc), additionalPages);
    }

    private List<Slot> parseSlots(Document doc) {
        List<Slot> result = new ArrayList<>();

        Element root = doc.selectFirst("table.day-reservations-table");
        if (root == null) {
            log.warn("Schedule root (table.day-reservations-table) not found");
            return result;
        }

        Elements courtTables = root.select("table.day-reservations-table-area");
        log.debug("Found court tables: {}", courtTables.size());

        for (Element courtTable : courtTables) {
            Element th = courtTable.selectFirst("th");
            if (th == null) {
                continue;
            }

            String court = clean(th.text());

            Elements slotCells = courtTable.select("td.available, td.ordered");
            for (Element td : slotCells) {
                SlotStatus status = statusFrom(td);
                if (status == null) {
                    continue;
                }

                Element timeElement = td.selectFirst(".period-time-text");
                if (timeElement == null) {
                    continue;
                }

                String time = clean(timeElement.text());
                if (!isTimeRangeLike(time)) {
                    continue;
                }

                String norm = normalizeTimeRange(time);
                log.debug("COURT {} STATUS {} TIME {}", court, status, norm);
                result.add(new Slot(court, norm, status));
            }
        }

        log.debug("Parsed slots count: {}", result.size());
        return result;
    }

    private SlotStatus statusFrom(Element td) {
        if (td.hasClass("available")) return SlotStatus.FREE;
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
        return s.replaceAll("\\s*-\\s*", " - ");
    }
}
