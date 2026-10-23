package lu.ckbot;

import lu.ckbot.repo.SeenSlotRepository;
import lu.ckbot.repo.SubscriptionRepository;
import lu.ckbot.subscriptions.Subscription;
import lu.ckbot.watch.WatcherJob;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.telegram.telegrambots.meta.TelegramBotsApi;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.main.keep-alive=false")
@ActiveProfiles("offline")
class ApplicationStartupTest {
    @TempDir static Path directory;
    @Autowired ApplicationContext context;
    @Autowired SubscriptionRepository subscriptions;
    @Autowired SeenSlotRepository seenSlots;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", () -> "jdbc:sqlite:" + directory.resolve("startup.db"));
    }

    @Test
    void offlineStartupDoesNotRegisterTelegramOrScheduleWebsitePolling() {
        assertThat(context.getBeansOfType(TelegramBotsApi.class)).isEmpty();
        assertThat(context.getBeansOfType(WatcherJob.class)).isEmpty();
        assertThat(context.containsBean("org.springframework.context.annotation.internalScheduledAnnotationProcessor")).isFalse();
    }

    @Test
    void sqliteCreatesSchemaAndPersistsSubscriptionDatesAndSeenSlots() {
        Subscription subscription = new Subscription();
        subscription.setChatId(123L);
        subscription.setSport("tennis");
        subscription.setDate(LocalDate.of(2030, 5, 20));
        subscription.setTimeFrom(LocalTime.of(10, 0));
        subscription.setTimeTo(LocalTime.of(11, 0));
        subscription = subscriptions.saveAndFlush(subscription);

        Subscription reloaded = subscriptions.findById(subscription.getId()).orElseThrow();
        assertThat(reloaded.getDate()).isEqualTo(LocalDate.of(2030, 5, 20));
        assertThat(reloaded.getTimeFrom()).isEqualTo(LocalTime.of(10, 0));
        assertThat(subscriptions.findByDateBeforeAndActiveTrue(LocalDate.of(2030, 5, 21)))
                .extracting(Subscription::getId).contains(subscription.getId());

        SeenSlot slot = new SeenSlot();
        slot.setChatId(123L);
        slot.setSlotKey("tennis|2030-05-20|Court 1|10:00-11:00");
        slot.setLastStatus("FREE");
        seenSlots.saveAndFlush(slot);
        assertThat(seenSlots.findByChatIdAndSlotKey(123L, slot.getSlotKey())).isPresent();
    }
}
