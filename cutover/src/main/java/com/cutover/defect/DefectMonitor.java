package com.cutover.defect;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/** Polls {@link DefectSource} on a schedule and keeps the latest result in memory. */
@Component
public class DefectMonitor {

    private static final Logger log = LoggerFactory.getLogger(DefectMonitor.class);

    /** A defect plus when this server first saw it (0 = already there at the first poll). */
    public record Item(@JsonUnwrapped Defect defect, long firstSeen) {
    }

    public record Snapshot(boolean enabled, String source, long pollMs, Long fetchedAt, String error, long ver, List<Item> items) {
    }

    private final ObjectProvider<DefectSource> sources;
    private final long pollMs;
    private final Map<String, Long> firstSeen = new HashMap<>();
    private final AtomicLong ver = new AtomicLong();
    private boolean firstPoll = true;
    private volatile Snapshot snap;

    public DefectMonitor(ObjectProvider<DefectSource> sources, @Value("${defect.poll-ms:60000}") long pollMs) {
        this.sources = sources;
        this.pollMs = pollMs;
        DefectSource src = sources.orderedStream().findFirst().orElse(null);
        this.snap = new Snapshot(src != null, src == null ? null : src.getClass().getSimpleName(), pollMs, null, null, 0, List.of());
    }

    public Snapshot snapshot() {
        return snap;
    }

    public long version() {
        return snap.ver();
    }

    @Scheduled(initialDelay = 2000, fixedDelayString = "${defect.poll-ms:60000}")
    public synchronized void poll() {
        DefectSource src = sources.orderedStream().findFirst().orElse(null);
        if (src == null) {
            if (snap.enabled()) snap = new Snapshot(false, null, pollMs, null, null, ver.incrementAndGet(), List.of());
            return;
        }
        String name = src.getClass().getSimpleName();
        long now = System.currentTimeMillis();
        try {
            List<Defect> list = Optional.ofNullable(src.fetch()).orElse(List.of());
            List<Item> items = new ArrayList<>();
            for (Defect d : list) {
                if (d == null || d.id == null) continue;
                long seen = firstSeen.computeIfAbsent(d.id, k -> firstPoll ? 0L : now);
                items.add(new Item(d, seen));
            }
            firstPoll = false;
            snap = new Snapshot(true, name, pollMs, now, null, ver.incrementAndGet(), items);
        } catch (Exception e) {
            log.warn("Defect tracker fetch failed: {}", e.toString());
            snap = new Snapshot(true, name, pollMs, now, String.valueOf(e.getMessage() != null ? e.getMessage() : e),
                    ver.incrementAndGet(), snap.items());
        }
    }
}
