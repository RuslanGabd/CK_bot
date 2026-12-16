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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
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

        forEachSlot(sub.getSport(), dateIso, slot -> {
            if (slot.status() != CkScheduleParser.SlotStatus.FREE) return;
            if (!TimeRangeUtil.intersects(slot.timeRange(), sub.getTimeFrom(), sub.getTimeTo())) return;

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
        });
    }

    public void checkGroup(String sport, String dateIso, List<Subscription> subs) {
        List<CkScheduleParser.Slot> allSlots = new ArrayList<>();
        forEachSlot(sport, dateIso, allSlots::add);

        for (var sub : subs) {
            processUserSubscription(sub, allSlots);
        }
    }

    private void forEachSlot(String sport, String dateIso, Consumer<CkScheduleParser.Slot> action) {
        for (int sportId : SportTypeMapper.sportIds(sport)) {
            var firstPage = parser.parse(ckHttpClient.fetchScheduleHtml(sportId, dateIso, 1));
            firstPage.slots().forEach(action);
            for (int page : firstPage.additionalPages()) {
                var schedulePage = parser.parse(ckHttpClient.fetchScheduleHtml(sportId, dateIso, page));
                schedulePage.slots().forEach(action);
            }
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
