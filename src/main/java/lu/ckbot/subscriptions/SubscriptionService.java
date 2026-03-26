package lu.ckbot.subscriptions;

import lu.ckbot.repo.SeenSlotRepository;
import lu.ckbot.repo.SubscriptionRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.stream.Collectors;

@Service
public class SubscriptionService {

    private final SubscriptionRepository repo;
    private final SeenSlotRepository repoSeen;

    public SubscriptionService(SubscriptionRepository repo, SeenSlotRepository repoSeen) {
        this.repo = repo;
        this.repoSeen = repoSeen;
    }

    public void createFromCommand(long chatId, String cmd) {
        // формат: /watch tennis 2026-02-20 18:00-22:00
        var parts = cmd.split("\\s+");
        if (parts.length != 4) throw new IllegalArgumentException("Format: /watch tennis 2026-02-20 18:00-22:00");

        String sport = parts[1].toLowerCase();
        LocalDate date = LocalDate.parse(parts[2]);

        var timeRange = parts[3].split("-");
        if (timeRange.length != 2) throw new IllegalArgumentException("Time: 18:00-22:00");
        LocalTime from = LocalTime.parse(timeRange[0].trim());
        LocalTime to = LocalTime.parse(timeRange[1].trim());

        var s = new Subscription();
        s.setChatId(chatId);
        s.setSport(sport);
        s.setDate(date);
        s.setTimeFrom(from);
        s.setTimeTo(to);
        s.setActive(true);
        repo.save(s);
    }

    @Transactional
    public void disableAll(long chatId) {
        var list = repo.findByChatIdAndActiveTrue(chatId);
        for (var s : list) s.setActive(false);
        repo.saveAll(list);
        repoSeen.deleteByChatId(chatId);
    }

    public String listActive(long chatId) {
        var list = repo.findByChatIdAndActiveTrue(chatId);
        if (list.isEmpty()) return "There are no active subscriptions.";

        return list.stream()
                .map(s -> "%s %s %s-%s".formatted(s.getSport(), s.getDate(), s.getTimeFrom(), s.getTimeTo()))
                .collect(Collectors.joining("\n"));
    }

    @Scheduled(cron = "0 0 3 * * *")
    public void deactivateExpiredSubscriptions() {
        LocalDate today = LocalDate.now();

        var expiredSubscriptions = repo.findByDateBeforeAndActiveTrue(today);

        for (Subscription sub : expiredSubscriptions) {
            sub.setActive(false);
            repo.save(sub);
        }

        System.out.println("Expired subscriptions have been deactivated.: " + expiredSubscriptions.size());
    }

    public Subscription createAndReturn(long chatId, String sport, LocalDate date, LocalTime from, LocalTime to) {
        var s = new Subscription();
        s.setChatId(chatId);
        s.setSport(sport);
        s.setDate(date);
        s.setTimeFrom(from);
        s.setTimeTo(to);
        s.setActive(true);
        return repo.save(s);
    }
}