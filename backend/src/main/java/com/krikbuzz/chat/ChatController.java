package com.krikbuzz.chat;

import com.krikbuzz.auth.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches/{matchId}/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping
    public ResponseEntity<List<ChatService.ChatMessageDto>> list(@PathVariable Long matchId) {
        return ResponseEntity.ok(chatService.listMessages(matchId));
    }

    @PostMapping
    public ResponseEntity<ChatService.ChatMessageDto> post(
            @PathVariable Long matchId,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ChatService.PostChatRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(chatService.postMessage(matchId, user.id(), user.name(), req.text()));
    }
}
