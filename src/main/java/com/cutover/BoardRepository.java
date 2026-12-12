package com.cutover;

import com.fasterxml.jackson.annotation.JsonRawValue;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Scenario (stored as one JSON document) and progress events in H2. */
@Repository
public class BoardRepository {

    public record Event(Long id, String k, String s, long t, String txt, String src) {}

    /** ver increases on every change so clients can poll cheaply. data is the raw scenario JSON. */
    public record State(long ver, int added, @JsonRawValue String data, List<Event> events) {}

    private final JdbcTemplate jdbc;

    public BoardRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long version() {
        List<String> v = jdbc.queryForList("SELECT v FROM kv WHERE k = 'ver'", String.class);
        return v.isEmpty() ? 0 : Long.parseLong(v.get(0));
    }

    public State state(int added) {
        List<String> data = jdbc.queryForList("SELECT v FROM kv WHERE k = 'data'", String.class);
        List<Event> events = jdbc.query("SELECT id, k, s, t, txt, src FROM events ORDER BY id",
                (rs, i) -> new Event(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getLong(4), rs.getString(5), rs.getString(6)));
        return new State(version(), added, data.isEmpty() ? null : data.get(0), events);
    }

    /** Adds events; ones already stored (same key, status, time) are skipped. Returns how many were added. */
    @Transactional
    public synchronized int addEvents(List<Event> events) {
        int added = 0;
        for (Event e : events) {
            try {
                added += jdbc.update("INSERT INTO events (k, s, t, txt, src) VALUES (?, ?, ?, ?, ?)", e.k(), e.s(), e.t(), e.txt(), e.src());
            } catch (DuplicateKeyException dup) {
                // already reported
            }
        }
        bump();
        return added;
    }

    @Transactional
    public synchronized void deleteEvents(List<Long> ids) {
        ids.forEach(id -> jdbc.update("DELETE FROM events WHERE id = ?", id));
        bump();
    }

    @Transactional
    public synchronized void resetEvents() {
        jdbc.update("DELETE FROM events");
        bump();
    }

    @Transactional
    public synchronized void saveScenario(String json) {
        jdbc.update("MERGE INTO kv (k, v) KEY (k) VALUES ('data', ?)", json);
        bump();
    }

    private void bump() {
        jdbc.update("MERGE INTO kv (k, v) KEY (k) VALUES ('ver', ?)", String.valueOf(version() + 1));
    }
}
