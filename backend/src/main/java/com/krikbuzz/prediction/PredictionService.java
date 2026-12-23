package com.krikbuzz.prediction;

import com.krikbuzz.auth.User;
import com.krikbuzz.auth.UserRepository;
import com.krikbuzz.common.ApiException;
import com.krikbuzz.match.Ball;
import com.krikbuzz.match.BallRepository;
import com.krikbuzz.match.Match;
import com.krikbuzz.match.MatchStatus;
import com.krikbuzz.match.MatchService;
import com.krikbuzz.realtime.MatchEventHub;
import com.krikbuzz.realtime.WsEvent;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class PredictionService {

    public static final int EXACT_BUCKET_POINTS = 10;

    private final PredictionRepository predictionRepository;
    private final MatchService matchService;
    private final BallRepository ballRepository;
    private final UserRepository userRepository;
    private final MatchEventHub eventHub;

    public PredictionService(
            PredictionRepository predictionRepository,
            MatchService matchService,
            BallRepository ballRepository,
            UserRepository userRepository,
            MatchEventHub eventHub
    ) {
        this.predictionRepository = predictionRepository;
        this.matchService = matchService;
        this.ballRepository = ballRepository;
        this.userRepository = userRepository;
        this.eventHub = eventHub;
    }

    @Transactional
    public PredictionDtos.PredictionDto submitPrediction(
            Long userId,
            Long matchId,
            PredictionDtos.CreatePredictionRequest req
    ) {
        Match match = matchService.getMatchOrThrow(matchId);
        RunBucket bucket = RunBucket.fromLabel(req.bucket());

        if (match.getStatus() == MatchStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "Match is completed — predictions are closed");
        }
        if (req.innings() < 1 || req.innings() > 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Innings must be 1 or 2");
        }
        if (req.overNum() < 0 || req.overNum() >= match.getOversLimit()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Over must be between 0 and " + (match.getOversLimit() - 1)
            );
        }

        // Lock check: past innings or over already started/completed
        if (req.innings() < match.getCurrentInnings()) {
            throw new ApiException(HttpStatus.CONFLICT, "Late prediction rejected: innings already finished");
        }

        int cycle = match.getCurrentCycle();
        List<Ball> existingBallsInOver = ballRepository.findByMatchIdAndCycleAndInningsAndOverNumOrderBySeqAsc(
                matchId, cycle, req.innings(), req.overNum()
        );
        if (!existingBallsInOver.isEmpty()) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Late prediction rejected: over " + (req.overNum() + 1) + " has already started"
            );
        }

        // Double prediction check
        if (predictionRepository.existsByUserIdAndMatchIdAndCycleAndInningsAndOverNum(
                userId, matchId, cycle, req.innings(), req.overNum()
        )) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Duplicate prediction rejected: you already predicted this over"
            );
        }

        Prediction prediction = new Prediction(
                userId, matchId, cycle, req.innings(), req.overNum(), bucket.getLabel()
        );
        prediction = predictionRepository.save(prediction);
        return PredictionDtos.PredictionDto.from(prediction);
    }

    @Transactional
    public void scoreCompletedOver(Long matchId, int cycle, int innings, int overNum) {
        List<Prediction> pending = predictionRepository
                .findByMatchIdAndCycleAndInningsAndOverNumAndScoredFalse(matchId, cycle, innings, overNum);
        if (pending.isEmpty()) {
            return;
        }
        List<Ball> overBalls = ballRepository.findByMatchIdAndCycleAndInningsAndOverNumOrderBySeqAsc(
                matchId, cycle, innings, overNum
        );
        int actualRuns = overBalls.stream().mapToInt(Ball::totalRuns).sum();
        RunBucket actualBucket = RunBucket.forRuns(actualRuns);

        for (Prediction p : pending) {
            int pts = p.getBucket().equals(actualBucket.getLabel()) ? EXACT_BUCKET_POINTS : 0;
            p.score(actualRuns, pts);
        }
        predictionRepository.saveAll(pending);

        List<PredictionDtos.LeaderboardEntry> leaderboard = getLeaderboard(matchId);
        eventHub.broadcast(matchId, WsEvent.of("leaderboard", matchId, null, leaderboard));
    }

    public List<PredictionDtos.PredictionDto> getMyPredictions(Long userId, Long matchId) {
        Match match = matchService.getMatchOrThrow(matchId);
        return predictionRepository
                .findByUserIdAndMatchIdAndCycleOrderByInningsAscOverNumAsc(userId, matchId, match.getCurrentCycle())
                .stream()
                .map(PredictionDtos.PredictionDto::from)
                .toList();
    }

    public List<PredictionDtos.LeaderboardEntry> getLeaderboard(Long matchId) {
        Match match = matchService.getMatchOrThrow(matchId);
        List<Prediction> all = predictionRepository.findByMatchIdAndCycle(matchId, match.getCurrentCycle());

        Map<Long, int[]> stats = new HashMap<>(); // [points, total, correct]
        for (Prediction p : all) {
            int[] arr = stats.computeIfAbsent(p.getUserId(), k -> new int[3]);
            arr[0] += p.getPoints();
            arr[1] += 1;
            if (p.isScored() && p.getPoints() > 0) {
                arr[2] += 1;
            }
        }

        Map<Long, String> names = new HashMap<>();
        for (User u : userRepository.findAllById(stats.keySet())) {
            names.put(u.getId(), u.getName());
        }

        List<Map.Entry<Long, int[]>> sorted = stats.entrySet().stream()
                .sorted((a, b) -> {
                    int byPoints = Integer.compare(b.getValue()[0], a.getValue()[0]);
                    if (byPoints != 0) return byPoints;
                    return Integer.compare(b.getValue()[2], a.getValue()[2]);
                })
                .toList();

        List<PredictionDtos.LeaderboardEntry> entries = new ArrayList<>();
        int rank = 1;
        for (Map.Entry<Long, int[]> e : sorted) {
            int[] v = e.getValue();
            entries.add(new PredictionDtos.LeaderboardEntry(
                    rank++,
                    e.getKey(),
                    names.getOrDefault(e.getKey(), "Fan #" + e.getKey()),
                    v[0],
                    v[1],
                    v[2]
            ));
        }
        return entries;
    }
}
