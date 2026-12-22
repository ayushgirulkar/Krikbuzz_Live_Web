package com.krikbuzz.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches/{matchId}/ai")
public class AiController {

    private final AskMatchService askMatchService;

    public AiController(AskMatchService askMatchService) {
        this.askMatchService = askMatchService;
    }

    @PostMapping("/ask")
    public ResponseEntity<AskMatchService.AskResponse> ask(
            @PathVariable Long matchId,
            @Valid @RequestBody AskRequest req
    ) {
        return ResponseEntity.ok(askMatchService.ask(matchId, req.question()));
    }

    @GetMapping("/summary")
    public ResponseEntity<AskMatchService.SummaryResponse> summary(@PathVariable Long matchId) {
        return ResponseEntity.ok(askMatchService.summarize(matchId));
    }

    public record AskRequest(
            @NotBlank(message = "Question is required")
            @Size(max = 300, message = "Question must be 300 characters or fewer")
            String question
    ) {}
}
