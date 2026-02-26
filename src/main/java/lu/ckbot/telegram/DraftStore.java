package lu.ckbot.telegram;


import lu.ckbot.watch.WatchDraft;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class DraftStore {
    private final ConcurrentHashMap<Long, WatchDraft> drafts = new ConcurrentHashMap<>();

    public WatchDraft getOrCreate(long chatId) {
        return drafts.computeIfAbsent(chatId, id -> new WatchDraft());
    }

    public void clear(long chatId) {
        drafts.remove(chatId);
    }
}
