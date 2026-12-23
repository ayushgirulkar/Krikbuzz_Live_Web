package com.krikbuzz.prediction;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

public final class PredictionDtos {
    private PredictionDtos() {}

    public record CreatePredictionRequest(
            @Min(1) int innings,
            @Min(0) int overNum,
            @NotBlank(message = "Bucket is required") String bucket
    ) {}

    public record PredictionDto(
            Long id,
            Long matchId,
            int cycle,
            int innings,
            int overNum,
            String bucket,
            int points,
            boolean scored,
            Integer actualRuns,
            Instant createdAt
    ) {
        public static PredictionDto from(Prediction p) {
            return new PredictionDto(
                    p.getId(),
                    p.getMatchId(),
                    p.getCycle(),
                    p.getInnings(),
                    p.getOverNum(),
                    p.getBucket(),
                    p.getPoints(),
                    p.isScored(),
                    p.getActualRuns(),
                    p.getCreatedAt()
            );
        }
    }

    public record LeaderboardEntry(
            int rank,
            Long userId,
            String userName,
            int points,
            int totalPredictions,
            int correctPredictions
    ) {}
}
