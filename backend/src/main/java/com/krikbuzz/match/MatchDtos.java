package com.krikbuzz.match;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;

public final class MatchDtos {
    private MatchDtos() {}

    public record CreateMatchRequest(
            @NotBlank(message = "Team A is required") String teamA,
            @NotBlank(message = "Team B is required") String teamB,
            String venue,
            @Min(1) @Max(20) Integer oversLimit
    ) {}

    public record MatchDto(
            Long id,
            String teamA,
            String teamB,
            String venue,
            MatchStatus status,
            int currentCycle,
            int currentInnings,
            int oversLimit,
            Integer targetRuns,
            String resultText,
            boolean simulating,
            ScorecardSummary scorecard,
            Instant createdAt
    ) {}

    public record BallDto(
            Long id,
            Long matchId,
            long seq,
            int cycle,
            int innings,
            int overNum,
            int ballNum,
            String displayOver,
            String badge,
            String batter,
            String bowler,
            int batterRuns,
            int extras,
            ExtraType extraType,
            int totalRuns,
            boolean legal,
            boolean wicket,
            String commentary,
            Instant createdAt
    ) {
        public static BallDto from(Ball b) {
            return new BallDto(
                    b.getId(),
                    b.getMatchId(),
                    b.getSeq(),
                    b.getCycle(),
                    b.getInnings(),
                    b.getOverNum(),
                    b.getBallNum(),
                    b.getOverNum() + "." + b.getBallNum(),
                    b.badge(),
                    b.getBatter(),
                    b.getBowler(),
                    b.getBatterRuns(),
                    b.getExtras(),
                    b.getExtraType(),
                    b.totalRuns(),
                    b.isLegal(),
                    b.isWicket(),
                    b.getCommentary(),
                    b.getCreatedAt()
            );
        }
    }

    public record BatterStat(
            String name,
            int runs,
            int balls,
            int fours,
            int sixes,
            boolean out,
            String strikeRate
    ) {}

    public record BowlerStat(
            String name,
            String overs,
            int runs,
            int wickets,
            int wides,
            int noBalls,
            String economy
    ) {}

    public record InningsScorecard(
            int innings,
            String battingTeam,
            String bowlingTeam,
            int runs,
            int wickets,
            int legalBalls,
            String overs,
            String runRate,
            int extras,
            int fours,
            int sixes,
            List<BatterStat> batters,
            List<BowlerStat> bowlers,
            List<String> recentBalls
    ) {}

    public record ScorecardSummary(
            int innings,
            String battingTeam,
            int runs,
            int wickets,
            int legalBalls,
            String overs,
            String runRate,
            long lastSeq
    ) {}

    public record ScorecardDto(
            Long matchId,
            String teamA,
            String teamB,
            String venue,
            MatchStatus status,
            int currentCycle,
            int currentInnings,
            int oversLimit,
            Integer targetRuns,
            String resultText,
            long lastSeq,
            InningsScorecard current,
            List<InningsScorecard> innings
    ) {}
}
