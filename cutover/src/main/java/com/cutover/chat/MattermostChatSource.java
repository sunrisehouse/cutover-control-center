package com.cutover.chat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads one Mattermost channel (REST API v4) where reports are relayed.
 * Enabled when mattermost.url is set (db.yml):
 * <pre>
 * mattermost:
 *   url: https://mattermost.example.com
 *   token: (personal access token or bot token)
 *   channel-id: abc123...          # or team + channel (the names in the channel URL)
 *   team: myteam
 *   channel: cutover-report
 *   use-post-time: false           # false: report time = time written in the message (relayed copies)
 * </pre>
 * Each poll asks only for posts changed since the last poll. One post may hold many copied messages;
 * the page parses it with the same rules as pasted chat, and duplicates are skipped.
 */
@Component
@ConditionalOnProperty(name = "mattermost.url")
public class MattermostChatSource implements ChatSource {

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper json = new ObjectMapper();
    private final String base, token, team, channel;
    private final boolean usePostTime;
    private final int lookbackHours;
    private String channelId;
    private long since;

    public MattermostChatSource(@Value("${mattermost.url}") String url,
                                @Value("${mattermost.token:}") String token,
                                @Value("${mattermost.channel-id:}") String channelId,
                                @Value("${mattermost.team:}") String team,
                                @Value("${mattermost.channel:}") String channel,
                                @Value("${mattermost.use-post-time:false}") boolean usePostTime,
                                @Value("${mattermost.lookback-hours:24}") int lookbackHours) {
        this.base = url.replaceAll("/+$", "");
        this.token = token;
        this.channelId = channelId.isBlank() ? null : channelId;
        this.team = team;
        this.channel = channel;
        this.usePostTime = usePostTime;
        this.lookbackHours = lookbackHours;
    }

    private JsonNode get(String path) throws Exception {
        HttpRequest.Builder rq = HttpRequest.newBuilder(URI.create(base + "/api/v4" + path)).timeout(Duration.ofSeconds(10)).GET();
        if (!token.isBlank()) rq.header("Authorization", "Bearer " + token);
        HttpResponse<String> r = http.send(rq.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (r.statusCode() != 200) throw new IllegalStateException("Mattermost " + r.statusCode() + " " + path + ": " + r.body().lines().findFirst().orElse(""));
        return json.readTree(r.body());
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    @Override
    public synchronized List<ChatMessage> fetch() throws Exception {
        if (channelId == null) {
            if (team.isBlank() || channel.isBlank()) throw new IllegalStateException("mattermost.channel-id 또는 mattermost.team + mattermost.channel 을 설정하세요");
            channelId = get("/teams/name/" + enc(team) + "/channels/name/" + enc(channel)).path("id").asText();
        }
        // Mattermost ID 는 영문 소문자·숫자 26자 (채널 URL 의 이름이나 다른 해시값이 아님)
        if (!channelId.matches("[a-z0-9]{26}"))
            throw new IllegalStateException("mattermost.channel-id '" + channelId + "' 는 Mattermost 채널 ID 형식(영문 소문자·숫자 26자)이 아닙니다. "
                    + "채널 이름 옆 ∨ > 채널 정보 보기(View Info)의 ID 를 넣거나, channel-id 를 지우고 team + channel(채널 URL 의 이름)을 쓰세요");
        if (since == 0) since = System.currentTimeMillis() - lookbackHours * 3_600_000L;
        JsonNode r = get("/channels/" + channelId + "/posts?since=" + since);
        List<ChatMessage> out = new ArrayList<>();
        long max = since;
        for (JsonNode p : r.path("posts")) {
            max = Math.max(max, Math.max(p.path("update_at").asLong(), p.path("create_at").asLong()));
            if (p.path("delete_at").asLong() != 0 || !p.path("type").asText().isEmpty()) continue; // deleted / system message
            String text = p.path("message").asText();
            if (text.isBlank()) continue;
            ChatMessage m = new ChatMessage();
            m.id = p.path("id").asText();
            m.room = channel.isBlank() ? channelId : channel;
            m.text = text;
            m.postedAt = LocalDateTime.ofInstant(Instant.ofEpochMilli(p.path("create_at").asLong()), ZoneId.systemDefault());
            if (usePostTime) m.sentAt = m.postedAt;
            out.add(m);
        }
        since = max;
        return out;
    }
}
