package lu.ckbot.watch;


import lu.ckbot.repo.SubscriptionRepository;
import lu.ckbot.subscriptions.Subscription;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(name = "ck.watcher-enabled", havingValue = "true", matchIfMissing = true)
public class WatcherJob {

    private final SubscriptionRepository subsRepo;
    private final WatchCheckService watchCheckService;

    private final Random rnd = new Random();

    public WatcherJob(
            SubscriptionRepository subsRepo,
            WatchCheckService watchCheckService
    ) {
        this.subsRepo = subsRepo;
        this.watchCheckService = watchCheckService;
    }

    @Scheduled(fixedDelayString = "${ck.poll-interval-ms}")
    public void tick() {
        var subs = subsRepo.findByActiveTrue();
        if (subs.isEmpty()) return;

        Map<String, List<Subscription>> grouped =
                subs.stream().collect(Collectors.groupingBy(
                        s -> s.getSport() + "|" + s.getDate()
                ));

        for (var entry : grouped.entrySet()) {
            String[] key = entry.getKey().split("\\|");
            String sport = key[0];
            String dateIso = key[1];

            watchCheckService.checkGroup(sport, dateIso, entry.getValue());
        }
    }

}

