import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.concurrent.Executors;

/**
 * Cutover scenario board server (target: JDK 17, needs the H2 jar)
 *
 * Run:  java -cp h2-2.3.232.jar Server.java [port]   (default 8080)
 * Open: http://<this PC address>:8080
 * DB file: cutover.mv.db in the folder it runs from (keep this file source ASCII-only:
 * JDK 17 on Korean Windows reads sources as MS949)
 */
public class Server {
    static Connection db;

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        db = DriverManager.getConnection("jdbc:h2:./cutover", "sa", "");
        try (Statement st = db.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS kv (k VARCHAR(50) PRIMARY KEY, v CLOB)");
            st.execute("CREATE TABLE IF NOT EXISTS events (id BIGINT AUTO_INCREMENT PRIMARY KEY, k VARCHAR(1000), s VARCHAR(10), t BIGINT, txt VARCHAR(4000), src VARCHAR(20), UNIQUE (k, s, t))");
        }
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", Server::handle);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("Cutover board: http://localhost:" + port + "  (DB: " + Path.of("cutover.mv.db").toAbsolutePath() + ")");
    }

    static void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        try {
            if (ex.getRequestMethod().equals("GET")) {
                if (path.equals("/") || path.equals("/index.html")) send(ex, 200, "text/html", Files.readAllBytes(Path.of("index.html")));
                else if (path.equals("/api/ver")) json(ex, "{\"ver\":" + ver() + "}");
                else if (path.equals("/api/state")) json(ex, state(-1));
                else send(ex, 404, "text/plain", "not found".getBytes());
                return;
            }
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            int added = 0;
            synchronized (db) {
                switch (path) {
                    case "/api/events": // one per line: key \t status \t time(ms) \t source \t text (duplicates ignored)
                        for (String line : body.split("\n")) {
                            String[] f = line.split("\t", 5);
                            if (f.length < 5) continue;
                            try (PreparedStatement ps = db.prepareStatement("INSERT INTO events (k, s, t, src, txt) VALUES (?, ?, ?, ?, ?)")) {
                                ps.setString(1, f[0]); ps.setString(2, f[1]); ps.setLong(3, Long.parseLong(f[2])); ps.setString(4, f[3]); ps.setString(5, f[4]);
                                added += ps.executeUpdate();
                            } catch (SQLIntegrityConstraintViolationException dup) { /* already stored */ }
                        }
                        break;
                    case "/api/events/delete": // comma-separated ids
                        for (String id : body.split(",")) if (!id.isBlank()) update("DELETE FROM events WHERE id = ?", Long.parseLong(id.trim()));
                        break;
                    case "/api/events/reset":
                        update("DELETE FROM events");
                        break;
                    case "/api/scenario": // stores {"scenario":[...],"meta":{...}} as is
                        update("MERGE INTO kv (k, v) KEY (k) VALUES ('data', ?)", body);
                        break;
                    default:
                        send(ex, 404, "text/plain", "not found".getBytes());
                        return;
                }
                update("MERGE INTO kv (k, v) KEY (k) VALUES ('ver', ?)", String.valueOf(ver() + 1));
            }
            json(ex, state(added));
        } catch (Exception e) {
            e.printStackTrace();
            send(ex, 500, "text/plain", String.valueOf(e.getMessage()).getBytes(StandardCharsets.UTF_8));
        }
    }

    static void update(String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = db.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        }
    }

    static String kv(String k) throws SQLException {
        try (PreparedStatement ps = db.prepareStatement("SELECT v FROM kv WHERE k = ?")) {
            ps.setString(1, k);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getString(1) : null;
        }
    }

    static long ver() throws SQLException {
        String v = kv("ver");
        return v == null ? 0 : Long.parseLong(v);
    }

    static String state(int added) throws SQLException {
        synchronized (db) {
            StringBuilder sb = new StringBuilder("{\"ver\":").append(ver()).append(",\"added\":").append(added);
            String data = kv("data");
            sb.append(",\"data\":").append(data == null ? "null" : data).append(",\"events\":[");
            try (Statement st = db.createStatement(); ResultSet rs = st.executeQuery("SELECT id, k, s, t, txt, src FROM events ORDER BY id")) {
                boolean first = true;
                while (rs.next()) {
                    if (!first) sb.append(',');
                    first = false;
                    sb.append("{\"id\":").append(rs.getLong(1)).append(",\"k\":").append(q(rs.getString(2))).append(",\"s\":").append(q(rs.getString(3)))
                      .append(",\"t\":").append(rs.getLong(4)).append(",\"txt\":").append(q(rs.getString(5))).append(",\"src\":").append(q(rs.getString(6))).append('}');
                }
            }
            return sb.append("]}").toString();
        }
    }

    static String q(String s) {
        if (s == null) return "null";
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') sb.append('\\').append(c);
            else if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
            else sb.append(c);
        }
        return sb.append('"').toString();
    }

    static void json(HttpExchange ex, String s) throws IOException {
        send(ex, 200, "application/json", s.getBytes(StandardCharsets.UTF_8));
    }

    static void send(HttpExchange ex, int code, String type, byte[] body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        ex.sendResponseHeaders(code, body.length);
        ex.getResponseBody().write(body);
        ex.close();
    }
}
