package com.krikbuzz.prediction;

import com.krikbuzz.auth.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches/{matchId}")
public class PredictionController {

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @PostMapping("/predictions")
    public ResponseEntity<PredictionDtos.PredictionDto> submit(
            @PathVariable Long matchId,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody PredictionDtos.CreatePredictionRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(predictionService.submitPrediction(user.id(), matchId, req));
    }

    @GetMapping("/predictions/me")
    public ResponseEntity<List<PredictionDtos.PredictionDto>> myPredictions(
            @PathVariable Long matchId,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(predictionService.getMyPredictions(user.id(), matchId));
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<List<PredictionDtos.LeaderboardEntry>> leaderboard(@PathVariable Long matchId) {
        return ResponseEntity.ok(predictionService.getLeaderboard(matchId));
    }
}
