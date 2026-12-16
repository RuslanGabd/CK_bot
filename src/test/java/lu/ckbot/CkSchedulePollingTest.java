package lu.ckbot;

import com.sun.net.httpserver.HttpServer;
import lu.ckbot.repo.SeenSlotRepository;
import lu.ckbot.repo.SubscriptionRepository;
import lu.ckbot.subscriptions.Subscription;
import lu.ckbot.watch.WatchCheckService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CkSchedulePollingTest {

    private final LocalDate date = LocalDate.now().plusDays(1);
    private final Map<String, String> responses = new ConcurrentHashMap<>();
    private final List<String> requests = new CopyOnWriteArrayList<>();
    private final TelegramSender telegram = mock(TelegramSender.class);
    private HttpServer server;
    private WatchCheckService service;

    @BeforeEach
    void startScheduleServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/reservations.php", exchange -> {
            try (exchange) {
                String query = exchange.getRequestURI().getQuery();
                requests.add(query);
                String html = responses.get(query);
                if (!"GET".equals(exchange.getRequestMethod()) || html == null) {
                    exchange.sendResponseHeaders(400, -1);
                    return;
                }
                byte[] body = html.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();

        var seenRepo = mock(SeenSlotRepository.class);
        when(seenRepo.save(any(SeenSlot.class))).thenAnswer(call -> call.getArgument(0));
        var subscriptionRepo = mock(SubscriptionRepository.class);
        when(subscriptionRepo.existsByIdAndActiveTrue(1L)).thenReturn(true);
        var client = new CkHttpClient("http://127.0.0.1:" + server.getAddress().getPort());
        service = new WatchCheckService(client, new CkScheduleParser(), seenRepo, telegram, subscriptionRepo);
    }

    @AfterEach
    void stopScheduleServer() {
        if (server != null) server.stop(0);
    }

    @Test
    void immediateBadmintonCheckNotifiesFromPageWithOnlyFreeSlots() {
        responses.put(query(2, 1), freeCourt("Court 1"));

        service.checkNow(subscription("badminton"));

        assertThat(requests).containsExactly(query(2, 1));
        verify(telegram).send(123L, "✅ Free slot: badminton " + date + " Court 1 10:00 - 11:00");
    }

    @Test
    void scheduledPadelCheckFindsCoveredCourtsAndFollowsIndoorCourtTabs() {
        responses.put(query(4, 1), freeCourt("Court 1 (90min)"));
        responses.put(query(9, 1), """
                <table><tr>
                  <td class="court-tab-item current-court-tab-item" data-page="1"></td>
                  <td class="court-tab-item" data-page="2"></td>
                  <td class="court-tab-item" data-page="3"></td>
                </tr></table>
                <table class="day-reservations-table"></table>
                """);
        responses.put(query(9, 2), "<table class=\"day-reservations-table\"></table>");
        responses.put(query(9, 3), freeCourt("Court 9 (90min)"));

        service.checkGroup("padel", date.toString(), List.of(subscription("padel")));

        assertThat(requests).containsExactly(query(4, 1), query(9, 1), query(9, 2), query(9, 3));
        verify(telegram).send(123L, "✅ Free: padel " + date + " Court 1 (90min) 10:00 - 11:00");
        verify(telegram).send(123L, "✅ Free: padel " + date + " Court 9 (90min) 10:00 - 11:00");
    }

    private String query(int sportId, int page) {
        return "action=showReservations&type_id=1&sport_id=" + sportId + "&date=" + date + "&page=" + page;
    }

    private Subscription subscription(String sport) {
        var sub = new Subscription();
        sub.setId(1L);
        sub.setChatId(123L);
        sub.setSport(sport);
        sub.setDate(date);
        sub.setTimeFrom(LocalTime.of(10, 0));
        sub.setTimeTo(LocalTime.of(11, 0));
        return sub;
    }

    private static String freeCourt(String court) {
        return """
                <table class="day-reservations-table"><tr><td>
                  <table class="day-reservations-table-area">
                    <tr><th>%s</th></tr>
                    <tr><td class="available"><span class="period-time-text">10:00 - 11:00</span></td></tr>
                  </table>
                </td></tr></table>
                """.formatted(court);
    }
}
