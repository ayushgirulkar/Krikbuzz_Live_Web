package com.krikbuzz.match;

import com.krikbuzz.simulator.SimulatorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;
    private final SimulatorService simulatorService;

    public MatchController(MatchService matchService, SimulatorService simulatorService) {
        this.matchService = matchService;
        this.simulatorService = simulatorService;
    }

    @GetMapping
    public ResponseEntity<List<MatchDtos.MatchDto>> listMatches() {
        return ResponseEntity.ok(matchService.listMatches(simulatorService::isRunning));
    }

    @GetMapping("/{matchId}")
    public ResponseEntity<MatchDtos.MatchDto> getMatch(@PathVariable Long matchId) {
        return ResponseEntity.ok(matchService.getMatchDto(matchId, simulatorService.isRunning(matchId)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MatchDtos.MatchDto> createMatch(@Valid @RequestBody MatchDtos.CreateMatchRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(matchService.createMatch(req));
    }

    @GetMapping("/{matchId}/balls")
    public ResponseEntity<List<MatchDtos.BallDto>> getBalls(
            @PathVariable Long matchId,
            @RequestParam(required = false) Integer cycle,
            @RequestParam(required = false) Long afterSeq
    ) {
        return ResponseEntity.ok(matchService.getBalls(matchId, cycle, afterSeq));
    }

    @GetMapping("/{matchId}/scorecard")
    public ResponseEntity<MatchDtos.ScorecardDto> getScorecard(@PathVariable Long matchId) {
        return ResponseEntity.ok(matchService.getScorecard(matchId));
    }
}
