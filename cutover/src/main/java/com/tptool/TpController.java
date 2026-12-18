package com.tptool;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.Charset;
import java.util.*;
import java.util.concurrent.*;

/** 고정 길이 전문 조립·호출 화면의 서버 쪽. 레이아웃·호출 이력은 이 서비스 DB(tp_layout, tp_log)에 저장. */
@RestController
@RequestMapping("/api/tp")
public class TpController {

    private static final Logger log = LoggerFactory.getLogger(TpController.class);

    private final ObjectProvider<TpClient> clients;
    private final JdbcTemplate jdbc;
    private final Charset charset;
    private final String charsetName;
    private final long timeoutMs;
    private final ExecutorService pool = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "tp-call");
        t.setDaemon(true);
        return t;
    });
    private final Map<String, String[]> parts = new ConcurrentHashMap<>();

    public TpController(ObjectProvider<TpClient> clients, JdbcTemplate jdbc,
                        @Value("${tp.charset:MS949}") String charset,
                        @Value("${tp.timeout-ms:30000}") long timeoutMs) {
        this.clients = clients;
        this.jdbc = jdbc;
        this.charset = Charset.forName(charset);
        this.charsetName = charset;
        this.timeoutMs = timeoutMs;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        TpClient c = clients.orderedStream().findFirst().orElse(null);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("enabled", c != null);
        m.put("client", c == null ? null : c.getClass().getSimpleName());
        m.put("charset", charsetName);
        return m;
    }

    @GetMapping("/layouts")
    public List<Map<String, Object>> layouts() {
        return jdbc.queryForList("SELECT name, def, at FROM tp_layout ORDER BY name");
    }

    @PostMapping("/layouts")
    public List<Map<String, Object>> saveLayout(@RequestBody Map<String, String> body) {
        String name = Objects.toString(body.get("name"), "").trim();
        if (name.isEmpty()) throw new IllegalArgumentException("레이아웃 이름이 없습니다");
        jdbc.update("MERGE INTO tp_layout (name, def, at) KEY (name) VALUES (?, ?, ?)", name, body.get("def"), System.currentTimeMillis());
        return layouts();
    }

    /** 보안 프로그램이 큰 요청을 막으므로 큰 레이아웃은 조각으로: {id, i, n, data} — data 를 이으면 {name, def} JSON */
    @PostMapping("/layouts/part")
    public Map<String, Object> saveLayoutPart(@RequestBody Map<String, Object> body) throws Exception {
        String id = String.valueOf(body.get("id"));
        int i = ((Number) body.get("i")).intValue(), n = ((Number) body.get("n")).intValue();
        if (n < 1 || n > 1000 || i < 0 || i >= n) throw new IllegalArgumentException("bad part " + i + "/" + n);
        if (parts.size() > 20) parts.clear();
        String[] arr = parts.computeIfAbsent(id, k -> new String[n]);
        arr[i] = String.valueOf(body.get("data"));
        for (String x : arr) if (x == null) return Map.of("done", false);
        parts.remove(id);
        @SuppressWarnings("unchecked")
        Map<String, String> whole = new com.fasterxml.jackson.databind.ObjectMapper().readValue(String.join("", arr), Map.class);
        return Map.of("done", true, "layouts", saveLayout(whole));
    }

    @PostMapping("/layouts/delete")
    public List<Map<String, Object>> deleteLayout(@RequestBody Map<String, String> body) {
        jdbc.update("DELETE FROM tp_layout WHERE name = ?", body.get("name"));
        return layouts();
    }

    @PostMapping("/call")
    public Map<String, Object> call(@RequestBody Map<String, String> body) {
        String service = Objects.toString(body.get("service"), "").trim();
        String data = Objects.toString(body.get("data"), "");
        Map<String, Object> r = new LinkedHashMap<>();
        TpClient c = clients.orderedStream().findFirst().orElse(null);
        if (c == null) {
            r.put("error", "Tmax 연동이 설정되지 않았습니다 (TpClient 구현 필요)");
            return r;
        }
        if (service.isEmpty()) {
            r.put("error", "서비스명을 입력하세요");
            return r;
        }
        byte[] in = data.getBytes(charset);
        long t0 = System.currentTimeMillis();
        String res = null, err = null;
        Future<byte[]> f = pool.submit(() -> c.call(service, in));
        try {
            byte[] out = f.get(timeoutMs, TimeUnit.MILLISECONDS);
            res = out == null ? "" : new String(out, charset);
        } catch (TimeoutException e) {
            f.cancel(true);
            err = "응답 시간 초과 (" + timeoutMs + "ms)";
        } catch (ExecutionException e) {
            Throwable x = e.getCause() != null ? e.getCause() : e;
            err = x.getMessage() != null ? x.getClass().getSimpleName() + ": " + x.getMessage() : x.toString();
            log.warn("TP call {} failed: {}", service, x.toString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            err = "중단됨";
        }
        long ms = System.currentTimeMillis() - t0;
        jdbc.update("INSERT INTO tp_log (at, service, req, res, ms, err) VALUES (?, ?, ?, ?, ?, ?)",
                t0, service, data, res, ms, err == null ? null : err.substring(0, Math.min(err.length(), 2000)));
        jdbc.update("DELETE FROM tp_log WHERE id NOT IN (SELECT id FROM tp_log ORDER BY id DESC LIMIT 200)");
        r.put("service", service);
        r.put("ms", ms);
        r.put("reqLen", in.length);
        if (res != null) {
            r.put("res", res);
            r.put("resLen", res.getBytes(charset).length);
        }
        if (err != null) r.put("error", err);
        return r;
    }

    @GetMapping("/logs")
    public List<Map<String, Object>> logs() {
        return jdbc.queryForList("SELECT id, at, service, req, res, ms, err FROM tp_log ORDER BY id DESC LIMIT 30");
    }
}
