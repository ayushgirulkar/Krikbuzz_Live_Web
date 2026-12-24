package com.krikbuzz.simulator;

import com.krikbuzz.match.Ball;
import com.krikbuzz.match.Match;
import com.krikbuzz.match.MatchDtos;
import com.krikbuzz.match.MatchService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/matches/{matchId}/simulate")
public class SimulateController {

    private final SimulatorService simulatorService;
    private final MatchService matchService;

    public SimulateController(SimulatorService simulatorService, MatchService matchService) {
        this.simulatorService = simulatorService;
        this.matchService = matchService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> simulate(
            @PathVariable Long matchId,
            @RequestParam(defaultValue = "step") String action
    ) {
        matchService.getMatchOrThrow(matchId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("matchId", matchId);
        body.put("action", action.toLowerCase());

        switch (action.toLowerCase()) {
            case "start" -> {
                simulatorService.start(matchId);
                body.put("simulating", true);
                body.put("message", "Live simulator started (1 ball every 2s)");
            }
            case "stop" -> {
                simulatorService.stop(matchId);
                body.put("simulating", false);
                body.put("message", "Live simulator stopped");
            }
            case "reset" -> {
                Match match = simulatorService.reset(matchId);
                body.put("simulating", false);
                body.put("cycle", match.getCurrentCycle());
                body.put("message", "Match reset to new cycle " + match.getCurrentCycle());
            }
            default -> {
                Optional<Ball> ball = simulatorService.generateNextBall(matchId);
                body.put("simulating", simulatorService.isRunning(matchId));
                body.put("ball", ball.map(MatchDtos.BallDto::from).orElse(null));
                body.put("message", ball.isPresent() ? "Generated 1 ball" : "Match already completed");
            }
        }
        return ResponseEntity.ok(body);
    }
}
