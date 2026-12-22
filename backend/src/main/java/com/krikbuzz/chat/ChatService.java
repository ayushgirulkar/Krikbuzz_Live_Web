package com.krikbuzz.chat;

import com.krikbuzz.auth.User;
import com.krikbuzz.auth.UserRepository;
import com.krikbuzz.common.ApiException;
import com.krikbuzz.match.MatchService;
import com.krikbuzz.realtime.MatchEventHub;
import com.krikbuzz.realtime.WsEvent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ChatService {

    private final ChatMessageRepository chatRepository;
    private final UserRepository userRepository;
    private final MatchService matchService;
    private final ChatModerator moderator;
    private final ChatRateLimiter rateLimiter;
    private final MatchEventHub eventHub;

    public ChatService(
            ChatMessageRepository chatRepository,
            UserRepository userRepository,
            MatchService matchService,
            ChatModerator moderator,
            ChatRateLimiter rateLimiter,
            MatchEventHub eventHub
    ) {
        this.chatRepository = chatRepository;
        this.userRepository = userRepository;
        this.matchService = matchService;
        this.moderator = moderator;
        this.rateLimiter = rateLimiter;
        this.eventHub = eventHub;
    }

    @Transactional
    public ChatMessageDto postMessage(Long matchId, Long userId, String userName, String rawText) {
        matchService.getMatchOrThrow(matchId);

        // Moderation first -> HTTP 422 Unprocessable Entity
        ChatModerator.ModerationResult mod = moderator.check(rawText);
        if (!mod.allowed()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, mod.reason());
        }

        // Sliding-window rate limit (5 messages / 60s) -> HTTP 429 Too Many Requests
        if (!rateLimiter.tryAcquire(userId)) {
            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Rate limit exceeded: max 5 messages per minute. Please wait a moment."
            );
        }

        ChatMessage saved = chatRepository.save(new ChatMessage(matchId, userId, rawText.trim()));
        ChatMessageDto dto = new ChatMessageDto(
                saved.getId(),
                saved.getMatchId(),
                saved.getUserId(),
                userName,
                saved.getText(),
                saved.getCreatedAt()
        );
        eventHub.broadcast(matchId, WsEvent.of("chat", matchId, null, dto));
        return dto;
    }

    public List<ChatMessageDto> listMessages(Long matchId) {
        matchService.getMatchOrThrow(matchId);
        List<ChatMessage> messages = chatRepository.findTop100ByMatchIdOrderByCreatedAtAsc(matchId);
        Map<Long, String> names = new HashMap<>();
        userRepository.findAllById(messages.stream().map(ChatMessage::getUserId).distinct().toList())
                .forEach(u -> names.put(u.getId(), u.getName()));

        return messages.stream()
                .map(m -> new ChatMessageDto(
                        m.getId(),
                        m.getMatchId(),
                        m.getUserId(),
                        names.getOrDefault(m.getUserId(), "Fan #" + m.getUserId()),
                        m.getText(),
                        m.getCreatedAt()
                ))
                .toList();
    }

    public record PostChatRequest(
            @NotBlank(message = "Message text is required")
            @Size(max = 500, message = "Message must be 500 characters or fewer")
            String text
    ) {}

    public record ChatMessageDto(
            Long id,
            Long matchId,
            Long userId,
            String userName,
            String text,
            Instant createdAt
    ) {}
}
