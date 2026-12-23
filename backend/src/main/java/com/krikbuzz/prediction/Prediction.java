package com.krikbuzz.prediction;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "predictions",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_predictions_user_match_cycle_innings_over",
                columnNames = {"user_id", "match_id", "cycle", "innings", "over_num"}
        )
)
public class Prediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "match_id", nullable = false)
    private Long matchId;

    @Column(nullable = false)
    private int cycle;

    @Column(nullable = false)
    private int innings;

    @Column(name = "over_num", nullable = false)
    private int overNum;

    @Column(nullable = false, length = 16)
    private String bucket;

    @Column(nullable = false)
    private int points = 0;

    @Column(nullable = false)
    private boolean scored = false;

    @Column(name = "actual_runs")
    private Integer actualRuns;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Prediction() {}

    public Prediction(Long userId, Long matchId, int cycle, int innings, int overNum, String bucket) {
        this.userId = userId;
        this.matchId = matchId;
        this.cycle = cycle;
        this.innings = innings;
        this.overNum = overNum;
        this.bucket = bucket;
        this.points = 0;
        this.scored = false;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getMatchId() { return matchId; }
    public int getCycle() { return cycle; }
    public int getInnings() { return innings; }
    public int getOverNum() { return overNum; }
    public String getBucket() { return bucket; }
    public int getPoints() { return points; }
    public boolean isScored() { return scored; }
    public Integer getActualRuns() { return actualRuns; }
    public Instant getCreatedAt() { return createdAt; }

    public void score(int actualRuns, int awardedPoints) {
        this.actualRuns = actualRuns;
        this.points = awardedPoints;
        this.scored = true;
    }
}
