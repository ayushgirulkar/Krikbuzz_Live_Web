package com.krikbuzz.ai;

import com.krikbuzz.match.ExtraType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class CommentaryService {

    private final LlmClient llmClient;
    private final boolean enabled;

    public CommentaryService(
            LlmClient llmClient,
            @Value("${app.ai.commentary-enabled:true}") boolean enabled
    ) {
        this.llmClient = llmClient;
        this.enabled = enabled;
    }

    public String generateBallCommentary(
            String batter,
            String bowler,
            int batterRuns,
            int extras,
            ExtraType extraType,
            boolean wicket,
            String scoreSnapshot
    ) {
        String fallback = templateCommentary(batter, bowler, batterRuns, extras, extraType, wicket);
        if (!enabled || !llmClient.hasAnyProvider()) {
            return fallback;
        }
        String system = "You are a crisp T20 cricket commentator. Reply in 1 punchy sentence (max 20 words). Use ONLY the facts provided.";
        String prompt = String.format(
                "Bowler: %s, Batter: %s, BatterRuns: %d, Extras: %d, ExtraType: %s, Wicket: %s, Score: %s",
                bowler, batter, batterRuns, extras, extraType.name(), wicket, scoreSnapshot
        );
        return llmClient.generate(system, prompt)
                .map(LlmClient.LlmResult::text)
                .orElse(fallback);
    }

    private String templateCommentary(
            String batter,
            String bowler,
            int batterRuns,
            int extras,
            ExtraType extraType,
            boolean wicket
    ) {
        if (wicket) return "OUT! " + bowler + " strikes — " + batter + " has to walk back!";
        if (extraType == ExtraType.WIDE) return "Wide ball down leg by " + bowler + ", extra run added.";
        if (extraType == ExtraType.NO_BALL) return "NO BALL! Overstepped by " + bowler + ", free hit incoming!";
        if (extraType == ExtraType.LEG_BYE) return "Deflected off the pads for a quick leg bye.";
        return switch (batterRuns) {
            case 0 -> "Dot ball. Tight line from " + bowler + " to " + batter + ".";
            case 1 -> batter + " nudges it into the gap for a single.";
            case 2 -> "Well placed by " + batter + ", comfortable two runs.";
            case 4 -> "FOUR! Crisp drive from " + batter + " races to the fence!";
            case 6 -> "SIX! " + batter + " launches " + bowler + " high into the stands!";
            default -> batter + " picks up " + (batterRuns + extras) + " runs.";
        };
    }
}
