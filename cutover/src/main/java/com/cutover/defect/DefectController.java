package com.cutover.defect;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/defects")
public class DefectController {

    private final DefectMonitor monitor;

    public DefectController(DefectMonitor monitor) {
        this.monitor = monitor;
    }

    @GetMapping
    public DefectMonitor.Snapshot list() {
        return monitor.snapshot();
    }

    /** 지금 조회 button: poll now instead of waiting for the next minute. */
    @PostMapping("/refresh")
    public DefectMonitor.Snapshot refresh() {
        monitor.poll();
        return monitor.snapshot();
    }
}
