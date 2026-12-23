package com.krikbuzz.realtime;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;
import java.util.Map;

@Component
public class MatchWebSocketHandler extends TextWebSocketHandler {

    private final MatchEventHub hub;

    public MatchWebSocketHandler(MatchEventHub hub) {
        this.hub = hub;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Long matchId = extractMatchId(session.getUri());
        if (matchId == null) {
            session.close(CloseStatus.BAD_DATA.withReason("Invalid matchId in path"));
            return;
        }
        long lastSeq = extractLastSeq(session.getUri());
        session.getAttributes().put("matchId", matchId);
        hub.register(matchId, session, lastSeq);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        // Lightweight heartbeat / ping-pong support
        if ("ping".equalsIgnoreCase(message.getPayload())) {
            try {
                synchronized (session) {
                    if (session.isOpen()) {
                        session.sendMessage(new TextMessage("{\"type\":\"pong\"}"));
                    }
                }
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Map<String, Object> attrs = session.getAttributes();
        Object matchId = attrs.get("matchId");
        if (matchId instanceof Long id) {
            hub.unregister(id, session);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        Object matchId = session.getAttributes().get("matchId");
        if (matchId instanceof Long id) {
            hub.unregister(id, session);
        }
    }

    private Long extractMatchId(URI uri) {
        if (uri == null || uri.getPath() == null) {
            return null;
        }
        String[] parts = uri.getPath().split("/");
        // Expected: /ws/matches/{matchId}
        if (parts.length < 4) {
            return null;
        }
        try {
            return Long.parseLong(parts[3]);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private long extractLastSeq(URI uri) {
        if (uri == null || uri.getQuery() == null) {
            return 0L;
        }
        for (String param : uri.getQuery().split("&")) {
            String[] kv = param.split("=", 2);
            if (kv.length == 2 && "lastSeq".equals(kv[0])) {
                try {
                    return Math.max(0L, Long.parseLong(kv[1]));
                } catch (NumberFormatException ex) {
                    return 0L;
                }
            }
        }
        return 0L;
    }
}
