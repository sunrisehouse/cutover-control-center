package com.cutover.chat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * For trying the messenger link without the real API: run with --chat.sample-file=chat-sample.txt.
 * Each line of the file is "HH:mm|sender|text". One more line is "received" on every poll,
 * so the board fills up as if reports were coming in.
 */
@Component
@ConditionalOnProperty(name = "chat.sample-file")
public class SampleChatSource implements ChatSource {

    private final Path file;
    private int shown;

    public SampleChatSource(@Value("${chat.sample-file}") String file) {
        this.file = Path.of(file);
    }

    @Override
    public List<ChatMessage> fetch() throws Exception {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8).stream().filter(l -> l.contains("|")).toList();
        shown = Math.min(shown + 1, lines.size());
        List<ChatMessage> out = new ArrayList<>();
        for (int i = 0; i < shown; i++) {
            String[] p = lines.get(i).split("\\|", 3);
            out.add(new ChatMessage("sample-" + i, p[1].trim(), p[2].trim(), LocalDate.now().atTime(LocalTime.parse(p[0].trim()))));
        }
        return out;
    }
}
