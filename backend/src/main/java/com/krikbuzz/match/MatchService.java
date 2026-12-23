package com.krikbuzz.match;

import com.krikbuzz.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.LongPredicate;

@Service
public class MatchService {

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final ScorecardService scorecardService;

    public MatchService(
            MatchRepository matchRepository,
            BallRepository ballRepository,
            ScorecardService scorecardService
    ) {
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.scorecardService = scorecardService;
    }

    public Match getMatchOrThrow(Long id) {
        return matchRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + id));
    }

    public List<MatchDtos.MatchDto> listMatches(LongPredicate isSimulating) {
        return matchRepository.findAllByOrderByIdAsc().stream()
                .map(m -> toMatchDto(m, isSimulating.test(m.getId())))
                .toList();
    }

    public MatchDtos.MatchDto getMatchDto(Long id, boolean simulating) {
        return toMatchDto(getMatchOrThrow(id), simulating);
    }

    @Transactional
    public MatchDtos.MatchDto createMatch(MatchDtos.CreateMatchRequest req) {
        int overs = req.oversLimit() != null ? req.oversLimit() : 5;
        Match match = new Match(req.teamA(), req.teamB(), req.venue(), overs, MatchStatus.UPCOMING);
        match = matchRepository.save(match);
        return toMatchDto(match, false);
    }

    public List<MatchDtos.BallDto> getBalls(Long matchId, Integer cycle, Long afterSeq) {
        Match match = getMatchOrThrow(matchId);
        List<Ball> balls;
        if (afterSeq != null) {
            balls = ballRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, afterSeq);
        } else {
            int targetCycle = cycle != null ? cycle : match.getCurrentCycle();
            balls = ballRepository.findByMatchIdAndCycleOrderBySeqAsc(matchId, targetCycle);
        }
        return balls.stream().map(MatchDtos.BallDto::from).toList();
    }

    public MatchDtos.ScorecardDto getScorecard(Long matchId) {
        Match match = getMatchOrThrow(matchId);
        List<Ball> cycleBalls = ballRepository.findByMatchIdAndCycleOrderBySeqAsc(matchId, match.getCurrentCycle());
        return scorecardService.buildScorecard(match, cycleBalls);
    }

    private MatchDtos.MatchDto toMatchDto(Match m, boolean simulating) {
        List<Ball> cycleBalls = ballRepository.findByMatchIdAndCycleOrderBySeqAsc(m.getId(), m.getCurrentCycle());
        MatchDtos.ScorecardDto sc = scorecardService.buildScorecard(m, cycleBalls);
        MatchDtos.InningsScorecard curr = sc.current();
        MatchDtos.ScorecardSummary summary = new MatchDtos.ScorecardSummary(
                curr.innings(),
                curr.battingTeam(),
                curr.runs(),
                curr.wickets(),
                curr.legalBalls(),
                curr.overs(),
                curr.runRate(),
                sc.lastSeq()
        );
        return new MatchDtos.MatchDto(
                m.getId(),
                m.getTeamA(),
                m.getTeamB(),
                m.getVenue(),
                m.getStatus(),
                m.getCurrentCycle(),
                m.getCurrentInnings(),
                m.getOversLimit(),
                m.getTargetRuns(),
                m.getResultText(),
                simulating,
                summary,
                m.getCreatedAt()
        );
    }
}
