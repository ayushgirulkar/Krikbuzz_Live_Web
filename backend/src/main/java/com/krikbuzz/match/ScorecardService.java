package com.krikbuzz.match;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ScorecardService {

    public static String formatOvers(int legalBalls) {
        return (legalBalls / 6) + "." + (legalBalls % 6);
    }

    public static String formatRunRate(int runs, int legalBalls) {
        if (legalBalls <= 0) {
            return "0.00";
        }
        double rr = ((double) runs / legalBalls) * 6.0;
        return String.format(Locale.US, "%.2f", rr);
    }

    public MatchDtos.InningsScorecard computeInnings(
            int innings,
            String battingTeam,
            String bowlingTeam,
            List<Ball> balls
    ) {
        int runs = 0;
        int wickets = 0;
        int legalBalls = 0;
        int extras = 0;
        int fours = 0;
        int sixes = 0;

        Map<String, BatterAcc> batters = new LinkedHashMap<>();
        Map<String, BowlerAcc> bowlers = new LinkedHashMap<>();

        for (Ball b : balls) {
            int total = b.totalRuns();
            runs += total;
            extras += b.getExtras();

            boolean legal = b.isLegal();
            if (legal) {
                legalBalls++;
            }
            if (b.isWicket()) {
                wickets++;
            }
            if (b.getBatterRuns() == 4) {
                fours++;
            } else if (b.getBatterRuns() == 6) {
                sixes++;
            }

            BatterAcc bat = batters.computeIfAbsent(b.getBatter(), BatterAcc::new);
            bat.runs += b.getBatterRuns();
            if (b.getExtraType() != ExtraType.WIDE) {
                bat.balls++;
            }
            if (b.getBatterRuns() == 4) bat.fours++;
            if (b.getBatterRuns() == 6) bat.sixes++;
            if (b.isWicket()) bat.out = true;

            BowlerAcc bowl = bowlers.computeIfAbsent(b.getBowler(), BowlerAcc::new);
            if (legal) {
                bowl.legalBalls++;
            }
            if (b.getExtraType() != ExtraType.BYE && b.getExtraType() != ExtraType.LEG_BYE) {
                bowl.runs += total;
            }
            if (b.isWicket()) bowl.wickets++;
            if (b.getExtraType() == ExtraType.WIDE) bowl.wides++;
            if (b.getExtraType() == ExtraType.NO_BALL) bowl.noBalls++;
        }

        List<MatchDtos.BatterStat> batterStats = batters.values().stream()
                .map(a -> new MatchDtos.BatterStat(
                        a.name,
                        a.runs,
                        a.balls,
                        a.fours,
                        a.sixes,
                        a.out,
                        a.balls == 0 ? "0.0" : String.format(Locale.US, "%.1f", (a.runs * 100.0) / a.balls)
                ))
                .toList();

        List<MatchDtos.BowlerStat> bowlerStats = bowlers.values().stream()
                .map(a -> new MatchDtos.BowlerStat(
                        a.name,
                        formatOvers(a.legalBalls),
                        a.runs,
                        a.wickets,
                        a.wides,
                        a.noBalls,
                        formatRunRate(a.runs, a.legalBalls)
                ))
                .toList();

        int recentFrom = Math.max(0, balls.size() - 12);
        List<String> recent = balls.subList(recentFrom, balls.size()).stream()
                .map(Ball::badge)
                .toList();

        return new MatchDtos.InningsScorecard(
                innings,
                battingTeam,
                bowlingTeam,
                runs,
                wickets,
                legalBalls,
                formatOvers(legalBalls),
                formatRunRate(runs, legalBalls),
                extras,
                fours,
                sixes,
                batterStats,
                bowlerStats,
                recent
        );
    }

    public MatchDtos.ScorecardDto buildScorecard(Match match, List<Ball> cycleBalls) {
        List<Ball> inn1Balls = cycleBalls.stream().filter(b -> b.getInnings() == 1).toList();
        List<Ball> inn2Balls = cycleBalls.stream().filter(b -> b.getInnings() == 2).toList();

        MatchDtos.InningsScorecard inn1 = computeInnings(1, match.getTeamA(), match.getTeamB(), inn1Balls);
        List<MatchDtos.InningsScorecard> allInnings = new ArrayList<>();
        allInnings.add(inn1);

        MatchDtos.InningsScorecard current = inn1;
        if (match.getCurrentInnings() == 2 || !inn2Balls.isEmpty()) {
            MatchDtos.InningsScorecard inn2 = computeInnings(2, match.getTeamB(), match.getTeamA(), inn2Balls);
            allInnings.add(inn2);
            if (match.getCurrentInnings() == 2) {
                current = inn2;
            }
        }

        long lastSeq = cycleBalls.isEmpty() ? 0L : cycleBalls.get(cycleBalls.size() - 1).getSeq();
        return new MatchDtos.ScorecardDto(
                match.getId(),
                match.getTeamA(),
                match.getTeamB(),
                match.getVenue(),
                match.getStatus(),
                match.getCurrentCycle(),
                match.getCurrentInnings(),
                match.getOversLimit(),
                match.getTargetRuns(),
                match.getResultText(),
                lastSeq,
                current,
                allInnings
        );
    }

    private static class BatterAcc {
        final String name;
        int runs;
        int balls;
        int fours;
        int sixes;
        boolean out;

        BatterAcc(String name) {
            this.name = name;
        }
    }

    private static class BowlerAcc {
        final String name;
        int legalBalls;
        int runs;
        int wickets;
        int wides;
        int noBalls;

        BowlerAcc(String name) {
            this.name = name;
        }
    }
}
