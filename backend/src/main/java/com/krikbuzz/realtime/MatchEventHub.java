package com.krikbuzz.realtime;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.match.Ball;
import com.krikbuzz.match.BallRepository;
import com.krikbuzz.match.MatchDtos;
import com.krikbuzz.match.MatchService;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Component
public class MatchEventHub {

    private final Map<Long, Set<WebSocketSession>> rooms = new ConcurrentHashMap<>();
    private final BallRepository ballRepository;
    private final MatchService matchService;
    private final ObjectMapper objectMapper;

    public MatchEventHub(
            BallRepository ballRepository,
            MatchService matchService,
            ObjectMapper objectMapper
    ) {
        this.ballRepository = ballRepository;
        this.matchService = matchService;
        this.objectMapper = objectMapper;
    }

    public void register(Long matchId, WebSocketSession session, long lastSeq) {
        rooms.computeIfAbsent(matchId, k -> new CopyOnWriteArraySet<>()).add(session);
        replayMissedEvents(matchId, session, lastSeq);
    }

    public void unregister(Long matchId, WebSocketSession session) {
        Set<WebSocketSession> set = rooms.get(matchId);
        if (set != null) {
            set.remove(session);
            if (set.isEmpty()) {
                rooms.remove(matchId);
            }
        }
    }

    public int connectedClients(Long matchId) {
        Set<WebSocketSession> set = rooms.get(matchId);
        return set == null ? 0 : set.size();
    }

    public void replayMissedEvents(Long matchId, WebSocketSession session, long lastSeq) {
        try {
            MatchDtos.ScorecardDto scorecard = matchService.getScorecard(matchId);
            send(session, WsEvent.of("snapshot", matchId, scorecard.lastSeq(), scorecard));

            List<Ball> missed = ballRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, lastSeq);
            for (Ball ball : missed) {
                send(session, WsEvent.of("ball", matchId, ball.getSeq(), MatchDtos.BallDto.from(ball)));
            }
        } catch (Exception ignored) {
            // Match might not exist or session closed during handshake
        }
    }

    public void broadcastBall(Long matchId, MatchDtos.BallDto ball, MatchDtos.ScorecardDto scorecard) {
        broadcast(matchId, WsEvent.of("ball", matchId, ball.seq(), ball));
        broadcast(matchId, WsEvent.of("scorecard", matchId, scorecard.lastSeq(), scorecard));
    }

    public void broadcast(Long matchId, WsEvent event) {
        Set<WebSocketSession> set = rooms.get(matchId);
        if (set == null || set.isEmpty()) {
            return;
        }
        String json;
        try {
            json = objectMapper.writeValueAsString(event);
        } catch (Exception ex) {
            return;
        }
        TextMessage message = new TextMessage(json);
        for (WebSocketSession session : set) {
            if (!session.isOpen()) {
                set.remove(session);
                continue;
            }
            sendRaw(session, message, set);
        }
    }

    private void send(WebSocketSession session, WsEvent event) throws IOException {
        if (!session.isOpen()) {
            return;
        }
        String json = objectMapper.writeValueAsString(event);
        synchronized (session) {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(json));
            }
        }
    }

    private void sendRaw(WebSocketSession session, TextMessage message, Set<WebSocketSession> set) {
        try {
            synchronized (session) {
                if (session.isOpen()) {
                    session.sendMessage(message);
                }
            }
        } catch (IOException ex) {
            set.remove(session);
        }
    }
}
