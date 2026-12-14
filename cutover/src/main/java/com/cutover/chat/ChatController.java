package com.cutover.chat;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatMonitor monitor;

    public ChatController(ChatMonitor monitor) {
        this.monitor = monitor;
    }

    /** Messages received after seq {@code after} (default: after the last applied one). */
    @GetMapping
    public ChatMonitor.Snapshot get(@RequestParam(required = false) Long after) {
        return monitor.snapshot(after != null ? after : monitor.appliedSeq());
    }

    public record Applied(long upTo, List<String> bad) {
    }

    @PostMapping("/applied")
    public void applied(@RequestBody Applied a) {
        monitor.applied(a.upTo(), a.bad());
    }

    /** Fetch now instead of waiting for the next poll. */
    @PostMapping("/refresh")
    public void refresh() {
        monitor.poll();
    }
}
