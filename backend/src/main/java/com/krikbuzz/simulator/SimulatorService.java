package com.krikbuzz.simulator;

import com.krikbuzz.ai.CommentaryService;
import com.krikbuzz.match.*;
import com.krikbuzz.prediction.PredictionService;
import com.krikbuzz.realtime.MatchEventHub;
import com.krikbuzz.realtime.WsEvent;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SimulatorService {

    private static final List<String> TEAM_A_BATTERS = List.of(
            "R. Sharma", "Y. Jaiswal", "V. Kohli", "S. Yadav", "H. Pandya",
            "R. Jadeja", "R. Pant", "A. Patel", "J. Bumrah", "M. Siraj", "A. Singh"
    );
    private static final List<String> TEAM_B_BATTERS = List.of(
            "T. Head", "D. Warner", "M. Marsh", "S. Smith", "G. Maxwell",
            "M. Stoinis", "J. Inglis", "P. Cummins", "M. Starc", "A. Zampa", "J. Hazlewood"
    );
    private static final List<String> BOWLERS_A = List.of(
            "J. Bumrah", "M. Siraj", "A. Singh", "H. Pandya", "R. Jadeja", "A. Patel"
    );
    private static final List<String> BOWLERS_B = List.of(
            "M. Starc", "P. Cummins", "J. Hazlewood", "A. Zampa", "G. Maxwell", "M. Stoinis"
    );

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final ScorecardService scorecardService;
    private final MatchEventHub eventHub;
    private final PredictionService predictionService;
    private final CommentaryService commentaryService;
    private final Set<Long> runningMatches = ConcurrentHashMap.newKeySet();
    private final Random random = new Random();

    public SimulatorService(
            MatchRepository matchRepository,
            BallRepository ballRepository,
            ScorecardService scorecardService,
            MatchEventHub eventHub,
            PredictionService predictionService,
            CommentaryService commentaryService
    ) {
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.scorecardService = scorecardService;
        this.eventHub = eventHub;
        this.predictionService = predictionService;
        this.commentaryService = commentaryService;
    }

    public boolean isRunning(Long matchId) {
        return runningMatches.contains(matchId);
    }

    public void start(Long matchId) {
        Match match = matchRepository.findById(matchId).orElseThrow();
        if (match.getStatus() == MatchStatus.COMPLETED) {
            reset(matchId);
        } else if (match.getStatus() == MatchStatus.UPCOMING) {
            match.setStatus(MatchStatus.LIVE);
            matchRepository.save(match);
        }
        runningMatches.add(matchId);
    }

    public void stop(Long matchId) {
        runningMatches.remove(matchId);
    }

    @Transactional
    public Match reset(Long matchId) {
        runningMatches.remove(matchId);
        Match match = matchRepository.findById(matchId).orElseThrow();
        match.setCurrentCycle(match.getCurrentCycle() + 1);
        match.setCurrentInnings(1);
        match.setTargetRuns(null);
        match.setResultText(null);
        match.setStatus(MatchStatus.LIVE);
        Match saved = matchRepository.save(match);
        List<Ball> cycleBalls = ballRepository.findByMatchIdAndCycleOrderBySeqAsc(matchId, saved.getCurrentCycle());
        MatchDtos.ScorecardDto sc = scorecardService.buildScorecard(saved, cycleBalls);
        eventHub.broadcast(matchId, WsEvent.of("cycle_reset", matchId, sc.lastSeq(), sc));
        return saved;
    }

    @Scheduled(fixedDelayString = "${app.simulator.interval-ms:2000}")
    public void tick() {
        for (Long matchId : List.copyOf(runningMatches)) {
            try {
                Optional<Ball> produced = generateNextBall(matchId);
                if (produced.isEmpty()) {
                    runningMatches.remove(matchId);
                }
            } catch (Exception ex) {
                runningMatches.remove(matchId);
            }
        }
    }

    @Transactional
    public synchronized Optional<Ball> generateNextBall(Long matchId) {
        Match match = matchRepository.findById(matchId).orElseThrow();
        if (match.getStatus() == MatchStatus.COMPLETED) {
            runningMatches.remove(matchId);
            return Optional.empty();
        }
        if (match.getStatus() == MatchStatus.UPCOMING) {
            match.setStatus(MatchStatus.LIVE);
        }

        int cycle = match.getCurrentCycle();
        int innings = match.getCurrentInnings();
        List<Ball> inningsBalls = ballRepository.findByMatchIdAndCycleAndInningsOrderBySeqAsc(matchId, cycle, innings);

        int legalSoFar = (int) inningsBalls.stream().filter(Ball::isLegal).count();
        int wicketsSoFar = (int) inningsBalls.stream().filter(Ball::isWicket).count();
        int runsSoFar = inningsBalls.stream().mapToInt(Ball::totalRuns).sum();

        int overNum = legalSoFar / 6;
        int ballInOver = (legalSoFar % 6) + 1;

        List<String> battingLineup = innings == 1 ? TEAM_A_BATTERS : TEAM_B_BATTERS;
        List<String> bowlingLineup = innings == 1 ? BOWLERS_B : BOWLERS_A;
        String batter = battingLineup.get(Math.min(wicketsSoFar, battingLineup.size() - 1));
        String bowler = bowlingLineup.get(overNum % bowlingLineup.size());

        BallOutcome outcome = pickOutcome();
        long nextSeq = ballRepository.findMaxSeqByMatchId(matchId) + 1;
        String scoreSnapshot = (runsSoFar + outcome.batterRuns + outcome.extras) + "/"
                + (wicketsSoFar + (outcome.wicket ? 1 : 0))
                + " (" + overNum + "." + ballInOver + ")";
        String commentary = commentaryService.generateBallCommentary(
                batter, bowler, outcome.batterRuns, outcome.extras, outcome.extraType, outcome.wicket, scoreSnapshot
        );

        Ball ball = new Ball(
                matchId,
                nextSeq,
                cycle,
                innings,
                overNum,
                ballInOver,
                batter,
                bowler,
                outcome.batterRuns,
                outcome.extras,
                outcome.extraType,
                outcome.wicket,
                commentary
        );
        ball = ballRepository.save(ball);

        int updatedLegal = legalSoFar + (outcome.extraType.isLegalDelivery() ? 1 : 0);
        int updatedWickets = wicketsSoFar + (outcome.wicket ? 1 : 0);
        int updatedRuns = runsSoFar + ball.totalRuns();
        int maxLegalBalls = match.getOversLimit() * 6;

        boolean overJustCompleted = outcome.extraType.isLegalDelivery() && updatedLegal % 6 == 0;
        boolean inningsEnded = updatedLegal >= maxLegalBalls || updatedWickets >= 10;
        if (overJustCompleted || inningsEnded) {
            predictionService.scoreCompletedOver(matchId, cycle, innings, overNum);
        }

        if (innings == 1 && inningsEnded) {
            match.setTargetRuns(updatedRuns + 1);
            match.setCurrentInnings(2);
            matchRepository.save(match);
        } else if (innings == 2) {
            int target = match.getTargetRuns() != null ? match.getTargetRuns() : Integer.MAX_VALUE;
            if (updatedRuns >= target) {
                int wicketsLeft = Math.max(1, 10 - updatedWickets);
                match.setStatus(MatchStatus.COMPLETED);
                match.setResultText(match.getTeamB() + " won by " + wicketsLeft + " wickets");
                matchRepository.save(match);
                predictionService.scoreCompletedOver(matchId, cycle, innings, overNum);
                runningMatches.remove(matchId);
            } else if (updatedLegal >= maxLegalBalls || updatedWickets >= 10) {
                match.setStatus(MatchStatus.COMPLETED);
                if (updatedRuns == target - 1) {
                    match.setResultText("Match Tied!");
                } else {
                    int diff = (target - 1) - updatedRuns;
                    match.setResultText(match.getTeamA() + " won by " + diff + " runs");
                }
                matchRepository.save(match);
                runningMatches.remove(matchId);
            }
        } else {
            matchRepository.save(match);
        }

        List<Ball> cycleBalls = ballRepository.findByMatchIdAndCycleOrderBySeqAsc(matchId, cycle);
        MatchDtos.ScorecardDto scorecard = scorecardService.buildScorecard(match, cycleBalls);
        eventHub.broadcastBall(matchId, MatchDtos.BallDto.from(ball), scorecard);

        return Optional.of(ball);
    }

    private BallOutcome pickOutcome() {
        int roll = random.nextInt(100);
        if (roll < 24) return new BallOutcome(0, 0, ExtraType.NONE, false);
        if (roll < 52) return new BallOutcome(1, 0, ExtraType.NONE, false);
        if (roll < 64) return new BallOutcome(2, 0, ExtraType.NONE, false);
        if (roll < 77) return new BallOutcome(4, 0, ExtraType.NONE, false);
        if (roll < 84) return new BallOutcome(6, 0, ExtraType.NONE, false);
        if (roll < 90) return new BallOutcome(0, 0, ExtraType.NONE, true);
        if (roll < 95) return new BallOutcome(0, 1, ExtraType.WIDE, false);
        if (roll < 98) return new BallOutcome(1, 1, ExtraType.NO_BALL, false);
        return new BallOutcome(0, 1, ExtraType.LEG_BYE, false);
    }

    private record BallOutcome(int batterRuns, int extras, ExtraType extraType, boolean wicket) {}
}
