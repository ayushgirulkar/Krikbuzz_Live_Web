package com.krikbuzz.prediction;

import java.util.Arrays;
import java.util.List;

public enum RunBucket {
    B_0_4("0-4", 0, 4),
    B_5_8("5-8", 5, 8),
    B_9_12("9-12", 9, 12),
    B_13_16("13-16", 13, 16),
    B_17_PLUS("17+", 17, Integer.MAX_VALUE);

    private final String label;
    private final int min;
    private final int max;

    RunBucket(String label, int min, int max) {
        this.label = label;
        this.min = min;
        this.max = max;
    }

    public String getLabel() {
        return label;
    }

    public boolean matches(int runs) {
        return runs >= min && runs <= max;
    }

    public static RunBucket fromLabel(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Bucket is required");
        }
        String trimmed = value.trim();
        return Arrays.stream(values())
                .filter(b -> b.label.equals(trimmed) || b.name().equalsIgnoreCase(trimmed))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid bucket '" + value + "'. Allowed: 0-4, 5-8, 9-12, 13-16, 17+"
                ));
    }

    public static RunBucket forRuns(int runs) {
        return Arrays.stream(values())
                .filter(b -> b.matches(runs))
                .findFirst()
                .orElse(B_17_PLUS);
    }

    public static List<String> labels() {
        return Arrays.stream(values()).map(RunBucket::getLabel).toList();
    }
}
