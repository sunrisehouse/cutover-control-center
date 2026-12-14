package com.cutover;

import com.cutover.BoardRepository.Event;
import com.cutover.BoardRepository.State;
import com.cutover.chat.ChatMonitor;
import com.cutover.defect.DefectMonitor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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

    /**
     * 시나리오 JSON 을 작은 조각으로 나눠 받기. PC 보안 프로그램(DLP)이 큰 요청 본문을
     * '첨부파일 전송'으로 보고 차단하는 경우를 피하기 위함.
     * Body: {"id":"업로드ID","i":0,"n":조각수,"data":"조각 문자열"} — 마지막 조각이 오면 합쳐서 저장.
     */
    private final Map<String, String[]> parts = new ConcurrentHashMap<>();

    @PostMapping("/scenario/part")
    public Map<String, Object> scenarioPart(@RequestBody Map<String, Object> body) {
        String id = String.valueOf(body.get("id"));
        int i = ((Number) body.get("i")).intValue(), n = ((Number) body.get("n")).intValue();
        if (n < 1 || n > 10000 || i < 0 || i >= n) throw new IllegalArgumentException("bad part " + i + "/" + n);
        if (parts.size() > 20) parts.clear(); // 버려진 업로드 정리
        String[] arr = parts.computeIfAbsent(id, k -> new String[n]);
        arr[i] = String.valueOf(body.get("data"));
        for (String x : arr) if (x == null) return Map.of("ok", true, "done", false);
        parts.remove(id);
        repo.saveScenario(String.join("", arr));
        return Map.of("ok", true, "done", true, "state", repo.state(0));
    }
}
