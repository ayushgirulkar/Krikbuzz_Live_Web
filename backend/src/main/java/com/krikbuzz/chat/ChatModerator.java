package com.krikbuzz.chat;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class ChatModerator {

    private static final Set<String> BLOCKED_TERMS = Set.of(
            "idiot",
            "stupid",
            "moron",
            "loser",
            "scam",
            "cheater",
            "abuse",
            "bastard",
            "bitch",
            "damn",
            "shit",
            "fuck",
            "asshole",
            "kutta",
            "kamina",
            "harami",
            "chutiya",
            "madarchod",
            "behenchod",
            "gaandu"
    );

    private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9\\s]+");

    public ModerationResult check(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return new ModerationResult(false, "Message cannot be empty");
        }
        String normalized = normalize(rawText);
        String[] tokens = normalized.split("\\s+");
        for (String token : tokens) {
            if (BLOCKED_TERMS.contains(token)) {
                return new ModerationResult(false, "Message rejected by moderation policy");
            }
        }
        String squashed = normalized.replace(" ", "");
        for (String term : BLOCKED_TERMS) {
            if (term.length() >= 5 && squashed.contains(term)) {
                return new ModerationResult(false, "Message rejected by moderation policy");
            }
        }
        return new ModerationResult(true, null);
    }

    private String normalize(String input) {
        String lower = input.toLowerCase(Locale.ROOT)
                .replace('@', 'a')
                .replace('0', 'o')
                .replace('1', 'i')
                .replace('3', 'e')
                .replace('$', 's')
                .replace('!', 'i');
        return NON_ALNUM.matcher(lower).replaceAll(" ").trim();
    }

    public record ModerationResult(boolean allowed, String reason) {}
}
