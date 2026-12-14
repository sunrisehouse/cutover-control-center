package com.cutover;

import com.cutover.BoardRepository.Event;
import com.cutover.BoardRepository.State;
import com.cutover.chat.ChatMonitor;
import com.cutover.defect.DefectMonitor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class BoardController {

    private final BoardRepository repo;
    private final DefectMonitor defects;
    private final ChatMonitor chat;

    public BoardController(BoardRepository repo, DefectMonitor defects, ChatMonitor chat) {
        this.repo = repo;
        this.defects = defects;
        this.chat = chat;
    }

    @GetMapping("/ver")
    public Map<String, Long> ver() {
        return Map.of("ver", repo.version(), "dver", defects.version(), "cver", chat.version(), "capplied", chat.appliedSeq());
    }

    @GetMapping("/state")
    public State state() {
        return repo.state(0);
    }

    @PostMapping("/events")
    public State addEvents(@RequestBody List<Event> events) {
        return repo.state(repo.addEvents(events));
    }

    @PostMapping("/events/delete")
    public State deleteEvents(@RequestBody List<Long> ids) {
        repo.deleteEvents(ids);
        return repo.state(0);
    }

    @PostMapping("/events/reset")
    public State resetEvents() {
        repo.resetEvents();
        chat.reset();
        return repo.state(0);
    }

    /** Body: {"scenario":[...],"meta":{...}} stored as is. */
    @PostMapping(value = "/scenario", consumes = "application/json")
    public State saveScenario(@RequestBody String json) {
        repo.saveScenario(json);
        return repo.state(0);
    }
}
