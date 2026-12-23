package com.krikbuzz.realtime;

import java.time.Instant;

public record WsEvent(
        String type,
        Long matchId,
        Long seq,
        Object payload,
        Instant timestamp
) {
    public static WsEvent of(String type, Long matchId, Long seq, Object payload) {
        return new WsEvent(type, matchId, seq, payload, Instant.now());
    }
}
