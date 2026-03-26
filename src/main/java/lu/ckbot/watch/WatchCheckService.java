package lu.ckbot.watch;

import lombok.extern.log4j.Log4j2;
import lu.ckbot.*;
import lu.ckbot.repo.SeenSlotRepository;
import lu.ckbot.repo.SubscriptionRepository;
import lu.ckbot.subscriptions.Subscription;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Log4j2
@Service
public class WatchCheckService {

    private final CkHttpClient ckHttpClient;
    private final CkScheduleParser parser;
    private final SeenSlotRepository seenRepo;
    private final TelegramSender tg;
    private final SubscriptionRepository subRepo;

    public WatchCheckService(CkHttpClient ckHttpClient,
                             CkScheduleParser parser,
                             SeenSlotRepository seenRepo,
                             TelegramSender tg, SubscriptionRepository subRepo) {
        this.ckHttpClient = ckHttpClient;
        this.parser = parser;
        this.seenRepo = seenRepo;
        this.tg = tg;
        this.subRepo = subRepo;
    }

    public void checkNow(Subscription sub) {
        String dateIso = sub.getDate().toString();

        for (int page = 1; page <= 2; page++) {
            String html = ckHttpClient.fetchScheduleHtml(sub.getSport(), dateIso, page);

            boolean hasSlots = html.contains("avaliable") || html.contains("ordered");
            if (!hasSlots) break;


            var slots = parser.parse(html);
            if (slots.isEmpty()) break;

            for (var slot : slots) {
                if (slot.status() != CkScheduleParser.SlotStatus.FREE) continue;
                if (!TimeRangeUtil.intersects(slot.timeRange(), sub.getTimeFrom(), sub.getTimeTo())) continue;

                String slotKey = sub.getSport() + "|" + sub.getDate() + "|" + slot.court() + "|" + slot.timeRange();
                var prev = seenRepo.findByChatIdAndSlotKey(sub.getChatId(), slotKey);

                if (prev.isEmpty() || !"FREE".equals(prev.get().getLastStatus())) {
                    SeenSlot st = prev.orElseGet(SeenSlot::new);
                    st.setChatId(sub.getChatId());
                    st.setSlotKey(slotKey);
                    st.setLastStatus("FREE");
                    seenRepo.save(st);
                    System.out.println(LocalDate.now()+ " time: " + LocalTime.now() + " id:" + sub.getChatId() + " Free: " + sub.getSport() + " " + sub.getDate() + " " + slot.court() + " " + slot.timeRange());
                    log.info("chatID:" + sub.getChatId(),
                            "✅ Free slot: " + sub.getSport() + " " + dateIso + " " + slot.court() + " " + slot.timeRange());
                    tg.send(sub.getChatId(),
                            "✅ Free slot: " + sub.getSport() + " " + dateIso + " " + slot.court() + " " + slot.timeRange());
                }
            }
        }
    }

    public void checkGroup(String sport, String dateIso, java.util.List<Subscription> subs) {
        // 1) fetch + parse ONE time
        java.util.List<CkScheduleParser.Slot> allSlots = new java.util.ArrayList<>();

        for (int page = 1; page <= 2; page++) {
            String html = ckHttpClient.fetchScheduleHtml(sport, dateIso, page);

            boolean hasSlots = html.contains("avaliable") || html.contains("ordered");
            if (!hasSlots) break;

            var slots = parser.parse(html);
            if (slots.isEmpty()) break;

            allSlots.addAll(slots);
        }

        // 2) for every user
        for (var sub : subs) {
            processUserSubscription(sub, allSlots);
        }
    }

    private void processUserSubscription(Subscription sub, List<CkScheduleParser.Slot> slots) {

        long chatId = sub.getChatId();


        var existing = seenRepo.findByChatId(chatId);


        Map<String, SeenSlot> byKey = existing.stream()
                .collect(Collectors.toMap(SeenSlot::getSlotKey, s -> s));

        for (var slot : slots) {
            if (slot.status() != CkScheduleParser.SlotStatus.FREE) {
                log.debug("SKIPPED SLOT (not free): " + slot.court() + " " + slot.timeRange());
                continue;
            }
            if (!TimeRangeUtil.intersects(slot.timeRange(), sub.getTimeFrom(), sub.getTimeTo())) {
                log.debug("SKIPPED SLOT (time mismatch): " + slot.court() + " " + slot.timeRange());
                continue;
            }
            String slotKey = sub.getSport() + "|" + sub.getDate() + "|" + slot.court() + "|" + slot.timeRange();
            SeenSlot prev = byKey.get(slotKey);

            if (prev == null || !"FREE".equals(prev.getLastStatus())) {
                SeenSlot st = (prev != null) ? prev : new SeenSlot();
                st.setChatId(chatId);
                st.setSlotKey(slotKey);
                st.setLastStatus("FREE");

                st = seenRepo.save(st);
                byKey.put(slotKey, st);
                if (!stillActive(sub)) {
                    return;
                }
                if (LocalDateTime.now().isAfter(LocalDateTime.of(sub.getDate(), sub.getTimeFrom())))
                {
                   return;
                    // System.out.println("WRONG! " + LocalDate.now() + " " + LocalTime.now ()+ " " + sub.getDate() + " " + sub.getTimeFrom());
                }

                System.out.println(LocalDate.now()+ " time: " + LocalTime.now() + " id:" + chatId + " Free: " + sub.getSport() + " " + sub.getDate() + " " + slot.court() + " " + slot.timeRange());
                log.info("chatID" + chatId,
                        "✅ Free: " + sub.getSport() + " " + sub.getDate() + " " + slot.court() + " " + slot.timeRange());
                tg.send(chatId,
                        "✅ Free: " + sub.getSport() + " " + sub.getDate() + " " + slot.court() + " " + slot.timeRange());
            }
        }
    }

    private boolean stillActive(Subscription sub) {
        return subRepo.existsByIdAndActiveTrue(sub.getId());
    }
}
