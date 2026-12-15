package com.cutover.chat;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

/**
 * Polls {@link ChatSource} and queues new messages. The page parses them with the same rules as
 * pasted chat (so there is one parser) and reports back up to which message it applied.
 */
@Component
public class ChatMonitor {

    private static final Logger log = LoggerFactory.getLogger(ChatMonitor.class);
    private static final int KEEP = 5000, KEEP_BAD = 300;

    public record Item(long seq, @JsonUnwrapped ChatMessage msg) {
    }

    public record Snapshot(boolean enabled, String source, long pollMs, Long fetchedAt, String error,
                           long lastSeq, long appliedSeq, List<Item> items, List<String> unmatched) {
    }

    private final ObjectProvider<ChatSource> sources;
    private final JdbcTemplate jdbc;
    private final long pollMs;
    /** Messages sent before the last progress reset are ignored (kept in DB, survives restarts). */
    private LocalDateTime resetAt;
    private boolean resetLoaded;
    private final Set<String> seen = new HashSet<>();
    private final Deque<Item> items = new ArrayDeque<>();
    private final LinkedHashSet<String> unmatched = new LinkedHashSet<>();
    private long seq, applied;
    private Long fetchedAt;
    private String error;

    public ChatMonitor(ObjectProvider<ChatSource> sources, JdbcTemplate jdbc, @Value("${chat.poll-ms:10000}") long pollMs) {
        this.sources = sources;
        this.jdbc = jdbc;
        this.pollMs = pollMs;
    }

    private ChatSource source() {
        return sources.orderedStream().findFirst().orElse(null);
    }

    /** Messages after {@code after} (seq), plus status. */
    public synchronized Snapshot snapshot(long after) {
        ChatSource src = source();
        List<Item> list = items.stream().filter(i -> i.seq() > after).toList();
        return new Snapshot(src != null, src == null ? null : src.getClass().getSimpleName(), pollMs, fetchedAt, error,
                seq, applied, list, new ArrayList<>(unmatched));
    }

    /** Last received seq (0 = none). */
    public synchronized long version() {
        return seq;
    }

    public synchronized long appliedSeq() {
        return applied;
    }

    /** The page applied messages up to {@code upTo}; {@code bad} are lines it could not match. */
    public synchronized void applied(long upTo, List<String> bad) {
        applied = Math.max(applied, Math.min(upTo, seq));
        if (bad != null) bad.forEach(unmatched::add);
        while (unmatched.size() > KEEP_BAD) unmatched.remove(unmatched.iterator().next());
    }

    /** After the progress reset: messages received so far are not applied again. */
    public synchronized void reset() {
        applied = seq;
        unmatched.clear();
        resetAt = LocalDateTime.now();
        resetLoaded = true;
        jdbc.update("MERGE INTO kv (k, v) KEY (k) VALUES ('chatResetAt', ?)", String.valueOf(resetAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()));
    }

    private void loadResetAt() {
        if (resetLoaded) return;
        resetLoaded = true;
        List<String> v = jdbc.queryForList("SELECT v FROM kv WHERE k = 'chatResetAt'", String.class);
        if (!v.isEmpty()) resetAt = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(Long.parseLong(v.get(0))), ZoneId.systemDefault());
    }

    @Scheduled(initialDelay = 3000, fixedDelayString = "${chat.poll-ms:10000}")
    public void poll() {
        ChatSource src = source();
        if (src == null) return;
        List<ChatMessage> got;
        try {
            got = Optional.ofNullable(src.fetch()).orElse(List.of());
        } catch (Exception e) {
            log.warn("Messenger fetch failed: {}", e.toString());
            synchronized (this) {
                fetchedAt = System.currentTimeMillis();
                error = String.valueOf(e.getMessage() != null ? e.getMessage() : e);
            }
            return;
        }
        List<ChatMessage> sorted = new ArrayList<>(got);
        sorted.removeIf(m -> m == null || m.text == null || m.text.isBlank());
        sorted.sort(Comparator.comparing((ChatMessage m) -> m.sentAt, Comparator.nullsLast(Comparator.naturalOrder())));
        synchronized (this) {
            loadResetAt();
            for (ChatMessage m : sorted) {
                if (!seen.add(m.key())) continue;
                LocalDateTime t = m.sentAt != null ? m.sentAt : m.postedAt;
                if (resetAt != null && t != null && t.isBefore(resetAt)) continue;
                items.addLast(new Item(++seq, m));
                if (items.size() > KEEP) items.removeFirst();
            }
            fetchedAt = System.currentTimeMillis();
            error = null;
        }
    }
}
