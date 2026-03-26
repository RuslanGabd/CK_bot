package lc.ckbot;

import lu.ckbot.CkHttpClient;
import lu.ckbot.CkScheduleParser;
import lu.ckbot.SeenSlot;
import lu.ckbot.TelegramSender;
import lu.ckbot.repo.SeenSlotRepository;
import lu.ckbot.repo.SubscriptionRepository;
import lu.ckbot.subscriptions.Subscription;
import lu.ckbot.watch.WatchCheckService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WatchCheckServiceTest {

    @Mock
    private CkHttpClient ckHttpClient;

    @Mock
    private CkScheduleParser parser;

    @Mock
    private SeenSlotRepository seenRepo;

    @Mock
    private TelegramSender tg;

    @Mock
    private SubscriptionRepository subRepo;

    @InjectMocks
    private WatchCheckService service;

    private Subscription sub;

    @BeforeEach
    void setUp() {
        sub = mock(Subscription.class);

        when(sub.getId()).thenReturn(10L);
        when(sub.getChatId()).thenReturn(12345L);
        when(sub.getSport()).thenReturn("tennis");
        when(sub.getDate()).thenReturn(LocalDate.of(2026, 3, 10));
        when(sub.getTimeFrom()).thenReturn(LocalTime.of(10, 0));
        when(sub.getTimeTo()).thenReturn(LocalTime.of(12, 0));
    }

    @Test
    void checkNow_shouldSendMessageAndSaveSeenSlot_whenFreeMatchingSlotIsNew() {
        String html = "avaliable";
        var slot = new CkScheduleParser.Slot(
                "Court 1",
                "10:30-11:30",
                CkScheduleParser.SlotStatus.FREE
        );

        when(ckHttpClient.fetchScheduleHtml("tennis", "2026-03-10", 1)).thenReturn(html);
        when(ckHttpClient.fetchScheduleHtml("tennis", "2026-03-10", 2)).thenReturn("no slots");
        when(parser.parse(html)).thenReturn(List.of(slot));
        when(seenRepo.findByChatIdAndSlotKey(
                eq(12345L),
                eq("tennis|2026-03-10|Court 1|10:30-11:30"))
        ).thenReturn(Optional.empty());

        service.checkNow(sub);

        verify(seenRepo).save(argThat(saved ->
                saved.getChatId() == 12345L &&
                        "tennis|2026-03-10|Court 1|10:30-11:30".equals(saved.getSlotKey()) &&
                        "FREE".equals(saved.getLastStatus())
        ));

        verify(tg).send(
                eq(12345L),
                eq("✅ Free slot: tennis 2026-03-10 Court 1 10:30-11:30")
        );
    }

    @Test
    void checkNow_shouldNotSend_whenSlotIsNotFree() {
        String html = "avaliable";
        var slot = new CkScheduleParser.Slot(
                "Court 1",
                "10:30-11:30",
                CkScheduleParser.SlotStatus.BOOKED
        );

        when(ckHttpClient.fetchScheduleHtml("tennis", "2026-03-10", 1)).thenReturn(html);
        when(parser.parse(html)).thenReturn(List.of(slot));

        service.checkNow(sub);

        verify(seenRepo, never()).save(any());
        verify(tg, never()).send(anyLong(), anyString());
    }

    @Test
    void checkNow_shouldNotSend_whenSlotDoesNotIntersectSubscriptionTime() {
        String html = "avaliable";
        var slot = new CkScheduleParser.Slot(
                "Court 1",
                "13:00-14:00",
                CkScheduleParser.SlotStatus.FREE
        );

        when(ckHttpClient.fetchScheduleHtml("tennis", "2026-03-10", 1)).thenReturn(html);
        when(parser.parse(html)).thenReturn(List.of(slot));

        service.checkNow(sub);

        verify(seenRepo, never()).save(any());
        verify(tg, never()).send(anyLong(), anyString());
    }

    @Test
    void checkNow_shouldNotSend_whenSameSlotAlreadySeenAsFree() {
        String html = "avaliable";
        var slot = new CkScheduleParser.Slot(
                "Court 1",
                "10:30-11:30",
                CkScheduleParser.SlotStatus.FREE
        );

        SeenSlot existing = new SeenSlot();
        existing.setChatId(12345L);
        existing.setSlotKey("tennis|2026-03-10|Court 1|10:30-11:30");
        existing.setLastStatus("FREE");

        when(ckHttpClient.fetchScheduleHtml("tennis", "2026-03-10", 1)).thenReturn(html);
        when(parser.parse(html)).thenReturn(List.of(slot));
        when(seenRepo.findByChatIdAndSlotKey(
                eq(12345L),
                eq("tennis|2026-03-10|Court 1|10:30-11:30"))
        ).thenReturn(Optional.of(existing));

        service.checkNow(sub);

        verify(seenRepo, never()).save(any());
        verify(tg, never()).send(anyLong(), anyString());
    }

    @Test
    void checkGroup_shouldFetchPagesOnlyOnceAndNotifyEachMatchingSubscriber() {
        Subscription sub2 = mock(Subscription.class);
        when(sub2.getId()).thenReturn(20L);
        when(sub2.getChatId()).thenReturn(999L);
        when(sub2.getSport()).thenReturn("tennis");
        when(sub2.getDate()).thenReturn(LocalDate.of(2026, 3, 10));
        when(sub2.getTimeFrom()).thenReturn(LocalTime.of(10, 0));
        when(sub2.getTimeTo()).thenReturn(LocalTime.of(12, 0));

        String html1 = "avaliable";
        String html2 = "ordered";

        var slot1 = new CkScheduleParser.Slot(
                "Court 1",
                "10:30-11:30",
                CkScheduleParser.SlotStatus.FREE
        );
        var slot2 = new CkScheduleParser.Slot(
                "Court 2",
                "11:00-12:00",
                CkScheduleParser.SlotStatus.FREE
        );

        when(ckHttpClient.fetchScheduleHtml("tennis", "2026-03-10", 1)).thenReturn(html1);
        when(ckHttpClient.fetchScheduleHtml("tennis", "2026-03-10", 2)).thenReturn(html2);

        when(parser.parse(html1)).thenReturn(List.of(slot1));
        when(parser.parse(html2)).thenReturn(List.of(slot2));

        when(seenRepo.findByChatId(12345L)).thenReturn(List.of());
        when(seenRepo.findByChatId(999L)).thenReturn(List.of());

        when(subRepo.existsByIdAndActiveTrue(10L)).thenReturn(true);
        when(subRepo.existsByIdAndActiveTrue(20L)).thenReturn(true);

        when(seenRepo.save(any(SeenSlot.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.checkGroup("tennis", "2026-03-10", List.of(sub, sub2));

        verify(ckHttpClient, times(1)).fetchScheduleHtml("tennis", "2026-03-10", 1);
        verify(ckHttpClient, times(1)).fetchScheduleHtml("tennis", "2026-03-10", 2);

        verify(tg).send(eq(12345L), contains("Court 1"));
        verify(tg).send(eq(12345L), contains("Court 2"));
        verify(tg).send(eq(999L), contains("Court 1"));
        verify(tg).send(eq(999L), contains("Court 2"));
    }

    @Test
    void checkGroup_shouldStopProcessingUser_whenSubscriptionIsInactive() {
        String html = "avaliable";

        var slot1 = new CkScheduleParser.Slot(
                "Court 1",
                "10:30-11:30",
                CkScheduleParser.SlotStatus.FREE
        );
        var slot2 = new CkScheduleParser.Slot(
                "Court 2",
                "11:00-12:00",
                CkScheduleParser.SlotStatus.FREE
        );

        when(ckHttpClient.fetchScheduleHtml("tennis", "2026-03-10", 1)).thenReturn(html);
        when(ckHttpClient.fetchScheduleHtml("tennis", "2026-03-10", 2)).thenReturn("no slots");
        when(parser.parse(html)).thenReturn(List.of(slot1, slot2));

        when(seenRepo.findByChatId(12345L)).thenReturn(List.of());
        when(subRepo.existsByIdAndActiveTrue(10L)).thenReturn(false);

        when(seenRepo.save(any(SeenSlot.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.checkGroup("tennis", "2026-03-10", List.of(sub));

        verify(seenRepo, times(1)).save(any(SeenSlot.class));
        verify(tg, never()).send(anyLong(), anyString());
    }

    @Test
    void checkGroup_shouldNotSendForAlreadyKnownFreeSlot() {
        String html = "avaliable";

        var slot = new CkScheduleParser.Slot(
                "Court 1",
                "10:30-11:30",
                CkScheduleParser.SlotStatus.FREE
        );

        SeenSlot existing = new SeenSlot();
        existing.setChatId(12345L);
        existing.setSlotKey("tennis|2026-03-10|Court 1|10:30-11:30");
        existing.setLastStatus("FREE");

        when(ckHttpClient.fetchScheduleHtml("tennis", "2026-03-10", 1)).thenReturn(html);
        when(ckHttpClient.fetchScheduleHtml("tennis", "2026-03-10", 2)).thenReturn("no slots");
        when(parser.parse(html)).thenReturn(List.of(slot));
        when(seenRepo.findByChatId(12345L)).thenReturn(List.of(existing));

        service.checkGroup("tennis", "2026-03-10", List.of(sub));

        verify(seenRepo, never()).save(any());
        verify(tg, never()).send(anyLong(), anyString());
    }

    @Test
    void checkGroup_shouldBreakWhenHtmlHasNoSlotsMarker() {
        when(ckHttpClient.fetchScheduleHtml("tennis", "2026-03-10", 1)).thenReturn("empty page");

        service.checkGroup("tennis", "2026-03-10", List.of(sub));

        verify(parser, never()).parse(anyString());
        verify(seenRepo).findByChatId(12345L);
        verify(tg, never()).send(anyLong(), anyString());
    }

    @Test
    void checkGroup_shouldBreakWhenParserReturnsEmptyList() {
        String html = "avaliable";

        when(ckHttpClient.fetchScheduleHtml("tennis", "2026-03-10", 1)).thenReturn(html);
        when(parser.parse(html)).thenReturn(List.of());
        when(seenRepo.findByChatId(12345L)).thenReturn(List.of());

        service.checkGroup("tennis", "2026-03-10", List.of(sub));

        verify(ckHttpClient, times(1)).fetchScheduleHtml("tennis", "2026-03-10", 1);
        verify(ckHttpClient, never()).fetchScheduleHtml("tennis", "2026-03-10", 2);
        verify(tg, never()).send(anyLong(), anyString());
    }
}