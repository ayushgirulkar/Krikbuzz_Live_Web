package com.krikbuzz.realtime;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.match.Match;
import com.krikbuzz.match.MatchRepository;
import com.krikbuzz.match.MatchStatus;
import com.krikbuzz.simulator.SimulatorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class WebSocketReplayIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private SimulatorService simulatorService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void replayFromLastSeqDeliversMissedBallsWithZeroGap() throws Exception {
        Match match = matchRepository.save(new Match("NZ", "PAK", "Eden Park", 5, MatchStatus.LIVE));
        simulatorService.generateNextBall(match.getId()); // seq 1
        simulatorService.generateNextBall(match.getId()); // seq 2
        simulatorService.generateNextBall(match.getId()); // seq 3

        List<Long> receivedSeqs = new CopyOnWriteArrayList<>();
        CompletableFuture<Void> gotReplay = new CompletableFuture<>();

        String wsUrl = "ws://localhost:" + port + "/ws/matches/" + match.getId() + "?lastSeq=1";
        HttpClient client = HttpClient.newHttpClient();
        WebSocket ws = client.newWebSocketBuilder()
                .buildAsync(URI.create(wsUrl), new WebSocket.Listener() {
                    final StringBuilder buffer = new StringBuilder();

                    @Override
                    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                        buffer.append(data);
                        if (last) {
                            try {
                                JsonNode node = objectMapper.readTree(buffer.toString());
                                if ("ball".equals(node.path("type").asText())) {
                                    receivedSeqs.add(node.path("seq").asLong());
                                    if (receivedSeqs.size() >= 3) {
                                        gotReplay.complete(null);
                                    }
                                }
                            } catch (Exception ignored) {
                            } finally {
                                buffer.setLength(0);
                            }
                        }
                        return WebSocket.Listener.super.onText(webSocket, data, last);
                    }
                }).get(5, TimeUnit.SECONDS);

        // Give replay a moment, then push live ball seq 4
        Thread.sleep(300);
        simulatorService.generateNextBall(match.getId()); // seq 4

        gotReplay.get(5, TimeUnit.SECONDS);
        ws.sendClose(WebSocket.NORMAL_CLOSURE, "done");

        assertTrue(receivedSeqs.containsAll(List.of(2L, 3L, 4L)), "Expected seq 2,3,4 but got " + receivedSeqs);
        assertEquals(List.of(2L, 3L, 4L), receivedSeqs.stream().distinct().sorted().toList());
    }
}
