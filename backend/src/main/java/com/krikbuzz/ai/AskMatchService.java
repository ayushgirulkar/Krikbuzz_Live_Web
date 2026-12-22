package com.krikbuzz.ai;

import com.krikbuzz.match.Ball;
import com.krikbuzz.match.BallRepository;
import com.krikbuzz.match.Match;
import com.krikbuzz.match.MatchDtos;
import com.krikbuzz.match.MatchService;
import com.krikbuzz.match.ScorecardService;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class AskMatchService {

    private static final String REFUSE_TOKEN = "REFUSE_NO_DATA";

    private static final List<String> UNSUPPORTED_TOPICS = List.of(
            "toss", "weather", "rain", "temperature", "umpire", "referee",
            "ticket", "salary", "prize", "capacity", "who will win", "predict",
            "next ball", "next over", "future", "forecast", "pitch report",
            "injury", "world cup history", "head to head", "captain"
    );

    private final MatchService matchService;
    private final BallRepository ballRepository;
    private final ScorecardService scorecardService;
    private final LlmClient llmClient;

    public AskMatchService(
            MatchService matchService,
            BallRepository ballRepository,
            ScorecardService scorecardService,
            LlmClient llmClient
    ) {
        this.matchService = matchService;
        this.ballRepository = ballRepository;
        this.scorecardService = scorecardService;
        this.llmClient = llmClient;
    }

    public AskResponse ask(Long matchId, String rawQuestion) {
        Match match = matchService.getMatchOrThrow(matchId);
        List<Ball> balls = ballRepository.findByMatchIdAndCycleOrderBySeqAsc(matchId, match.getCurrentCycle());

        String question = rawQuestion == null ? "" : rawQuestion.trim();
        if (question.isEmpty()) {
            return AskResponse.refuse("Please enter a question about this match.", "guardrail");
        }

        // Strict refusal #1: no ball data recorded yet
        if (balls.isEmpty()) {
            return AskResponse.refuse(
                    "I cannot answer that yet because no match data (balls/score) has been recorded for this match cycle.",
                    "guardrail"
            );
        }

        // Strict refusal #2: question asks about information not tracked in our database
        String qLower = question.toLowerCase(Locale.ROOT);
        for (String topic : UNSUPPORTED_TOPICS) {
            if (qLower.contains(topic)) {
                return AskResponse.refuse(
                        "I don't have data on '" + topic + "' in the recorded match feed, so I can't answer that.",
                        "guardrail"
                );
            }
        }

        MatchDtos.ScorecardDto sc = scorecardService.buildScorecard(match, balls);
        String context = buildContext(match, sc, balls);

        // Try Gemini -> Groq when API keys are configured
        if (llmClient.hasAnyProvider()) {
            String system = "You are Krikbuzz's strict match analyst. Answer the user question using ONLY MATCH_DATA. "
                    + "Never invent facts or speculate. If MATCH_DATA does not contain the answer, respond with EXACTLY: "
                    + REFUSE_TOKEN;
            String userPrompt = "MATCH_DATA:\n" + context + "\n\nQUESTION: " + question;
            Optional<LlmClient.LlmResult> result = llmClient.generate(system, userPrompt);
            if (result.isPresent()) {
                String text = result.get().text();
                if (text.contains(REFUSE_TOKEN)) {
                    return AskResponse.refuse(
                            "I don't have enough data in the current match feed to answer that.",
                            result.get().provider()
                    );
                }
                return AskResponse.answered(text, result.get().provider());
            }
        }

        // Grounded deterministic fallback when no LLM API key is configured
        return answerFromDbFacts(qLower, sc, balls);
    }

    public SummaryResponse summarize(Long matchId) {
        Match match = matchService.getMatchOrThrow(matchId);
        List<Ball> balls = ballRepository.findByMatchIdAndCycleOrderBySeqAsc(matchId, match.getCurrentCycle());
        if (balls.isEmpty()) {
            return new SummaryResponse(
                    false,
                    "No balls bowled yet — summary will be available once play starts.",
                    "guardrail"
            );
        }
        MatchDtos.ScorecardDto sc = scorecardService.buildScorecard(match, balls);
        String context = buildContext(match, sc, balls);
        if (llmClient.hasAnyProvider()) {
            String system = "Summarize this cricket match state in 3 crisp sentences using ONLY MATCH_DATA.";
            Optional<LlmClient.LlmResult> res = llmClient.generate(system, context);
            if (res.isPresent()) {
                return new SummaryResponse(true, res.get().text(), res.get().provider());
            }
        }

        MatchDtos.InningsScorecard curr = sc.current();
        String topBatter = curr.batters().stream()
                .max(Comparator.comparingInt(MatchDtos.BatterStat::runs))
                .map(b -> b.name() + " (" + b.runs() + " off " + b.balls() + ")")
                .orElse("no batters yet");
        String topBowler = curr.bowlers().stream()
                .max(Comparator.comparingInt(MatchDtos.BowlerStat::wickets))
                .map(b -> b.name() + " (" + b.wickets() + "/" + b.runs() + ")")
                .orElse("no bowlers yet");
        String summary = String.format(
                "%s vs %s at %s: %s are %d/%d in %s overs (RR %s). Top batter: %s. Leading bowler: %s.%s",
                sc.teamA(), sc.teamB(), sc.venue(),
                curr.battingTeam(), curr.runs(), curr.wickets(), curr.overs(), curr.runRate(),
                topBatter, topBowler,
                sc.resultText() != null ? " Result: " + sc.resultText() : ""
        );
        return new SummaryResponse(true, summary, "local-facts");
    }

    private AskResponse answerFromDbFacts(String q, MatchDtos.ScorecardDto sc, List<Ball> balls) {
        MatchDtos.InningsScorecard curr = sc.current();
        if (q.contains("score") || q.contains("run rate") || q.contains("crr") || q.contains("over") || q.contains("wicket") || q.contains("runs")) {
            return AskResponse.answered(
                    String.format("%s are %d/%d in %s overs (Run Rate: %s, Extras: %d).",
                            curr.battingTeam(), curr.runs(), curr.wickets(), curr.overs(), curr.runRate(), curr.extras()),
                    "local-facts"
            );
        }
        if (q.contains("top batter") || q.contains("best batter") || q.contains("highest scorer") || q.contains("batter") || q.contains("batting")) {
            return curr.batters().stream()
                    .max(Comparator.comparingInt(MatchDtos.BatterStat::runs))
                    .map(b -> AskResponse.answered(
                            String.format("Top batter so far is %s with %d runs off %d balls (%d fours, %d sixes, SR %s).",
                                    b.name(), b.runs(), b.balls(), b.fours(), b.sixes(), b.strikeRate()),
                            "local-facts"
                    ))
                    .orElseGet(() -> AskResponse.refuse("No batting data available yet.", "guardrail"));
        }
        if (q.contains("bowler") || q.contains("bowling") || q.contains("most wickets")) {
            return curr.bowlers().stream()
                    .max(Comparator.comparingInt(MatchDtos.BowlerStat::wickets))
                    .map(b -> AskResponse.answered(
                            String.format("Leading bowler so far is %s with %d wicket(s) for %d runs in %s overs (Eco %s).",
                                    b.name(), b.wickets(), b.runs(), b.overs(), b.economy()),
                            "local-facts"
                    ))
                    .orElseGet(() -> AskResponse.refuse("No bowling data available yet.", "guardrail"));
        }
        if (q.contains("last ball") || q.contains("latest") || q.contains("recent")) {
            Ball last = balls.get(balls.size() - 1);
            return AskResponse.answered(
                    String.format("Latest delivery (%d.%d): %s to %s — %s (%s).",
                            last.getOverNum(), last.getBallNum(), last.getBowler(), last.getBatter(),
                            last.badge(), last.getCommentary()),
                    "local-facts"
            );
        }
        if (q.contains("result") || q.contains("status") || q.contains("who won") || q.contains("target")) {
            if (sc.resultText() != null) {
                return AskResponse.answered("Match result: " + sc.resultText(), "local-facts");
            }
            String targetPart = sc.targetRuns() != null ? " Target: " + sc.targetRuns() + "." : "";
            return AskResponse.answered(
                    "Match status is " + sc.status() + " (" + curr.battingTeam() + " " + curr.runs() + "/" + curr.wickets() + " in " + curr.overs() + ")." + targetPart,
                    "local-facts"
            );
        }

        // Default strict refusal when question isn't covered by verified facts
        return AskResponse.refuse(
                "I don't have enough data in the match feed to answer that accurately. Try asking about the score, run rate, wickets, top batter, bowler, or last ball.",
                "guardrail"
        );
    }

    private String buildContext(Match match, MatchDtos.ScorecardDto sc, List<Ball> balls) {
        MatchDtos.InningsScorecard curr = sc.current();
        StringBuilder sb = new StringBuilder();
        sb.append("Match: ").append(match.getTeamA()).append(" vs ").append(match.getTeamB())
                .append(" at ").append(match.getVenue())
                .append(" | Status: ").append(match.getStatus())
                .append(" | OversLimit: ").append(match.getOversLimit()).append("\n");
        sb.append("Current Innings ").append(curr.innings()).append(": ")
                .append(curr.battingTeam()).append(" ").append(curr.runs()).append("/").append(curr.wickets())
                .append(" in ").append(curr.overs()).append(" overs, RR=").append(curr.runRate())
                .append(", Extras=").append(curr.extras()).append("\n");
        if (sc.targetRuns() != null) sb.append("Target: ").append(sc.targetRuns()).append("\n");
        if (sc.resultText() != null) sb.append("Result: ").append(sc.resultText()).append("\n");
        sb.append("Batters: ").append(curr.batters()).append("\n");
        sb.append("Bowlers: ").append(curr.bowlers()).append("\n");
        int from = Math.max(0, balls.size() - 10);
        sb.append("Recent balls:\n");
        for (Ball b : balls.subList(from, balls.size())) {
            sb.append("- ").append(b.getOverNum()).append(".").append(b.getBallNum())
                    .append(" ").append(b.getBowler()).append(" to ").append(b.getBatter())
                    .append(": ").append(b.badge()).append(" (").append(b.getCommentary()).append(")\n");
        }
        return sb.toString();
    }

    public record AskResponse(boolean answered, boolean refusal, String answer, String provider) {
        static AskResponse answered(String answer, String provider) {
            return new AskResponse(true, false, answer, provider);
        }

        static AskResponse refuse(String reason, String provider) {
            return new AskResponse(false, true, reason, provider);
        }
    }

    public record SummaryResponse(boolean available, String summary, String provider) {}
}
