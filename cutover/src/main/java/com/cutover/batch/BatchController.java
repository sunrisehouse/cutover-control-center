package com.cutover.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/batches")
public class BatchController {

    private static final Logger log = LoggerFactory.getLogger(BatchController.class);
    private static final long CACHE_MS = 10_000; // many screens open → the job scheduler is queried at most every 10s

    public record Result(boolean enabled, String source, Long fetchedAt, String error, List<BatchJob> items) {
    }

    private final ObjectProvider<BatchSource> sources;
    private Result last = new Result(false, null, null, null, List.of());

    public BatchController(ObjectProvider<BatchSource> sources) {
        this.sources = sources;
    }

    /** refresh=true: query now (조회 button); otherwise reuse a result younger than 10s. */
    @GetMapping
    public synchronized Result list(@RequestParam(defaultValue = "false") boolean refresh) {
        BatchSource src = sources.orderedStream().findFirst().orElse(null);
        if (src == null) return last = new Result(false, null, null, null, List.of());
        long now = System.currentTimeMillis();
        if (!refresh && last.enabled() && last.fetchedAt() != null && now - last.fetchedAt() < CACHE_MS) return last;
        String name = src.getClass().getSimpleName();
        try {
            List<BatchJob> items = Optional.ofNullable(src.fetch()).orElse(List.of()).stream()
                    .filter(b -> b != null && b.id != null).toList();
            return last = new Result(true, name, now, null, items);
        } catch (Exception e) {
            log.warn("Job scheduler fetch failed: {}", e.toString());
            return last = new Result(true, name, now, e.getMessage() != null ? e.getMessage() : e.toString(), last.items());
        }
    }
}
