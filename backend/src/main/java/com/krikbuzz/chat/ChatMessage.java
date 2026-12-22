package com.krikbuzz.chat;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "chat_messages",
        indexes = @Index(name = "idx_chat_match_created", columnList = "match_id, created_at")
)
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_id", nullable = false)
    private Long matchId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 500)
    private String text;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected ChatMessage() {}

    public ChatMessage(Long matchId, Long userId, String text) {
        this.matchId = matchId;
        this.userId = userId;
        this.text = text.trim();
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getMatchId() { return matchId; }
    public Long getUserId() { return userId; }
    public String getText() { return text; }
    public Instant getCreatedAt() { return createdAt; }
}
