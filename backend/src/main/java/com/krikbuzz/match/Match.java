package com.krikbuzz.match;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "matches")
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "team_a", nullable = false, length = 60)
    private String teamA;

    @Column(name = "team_b", nullable = false, length = 60)
    private String teamB;

    @Column(nullable = false, length = 120)
    private String venue = "Wankhede Stadium, Mumbai";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MatchStatus status = MatchStatus.UPCOMING;

    @Column(name = "current_cycle", nullable = false)
    private int currentCycle = 1;

    @Column(name = "current_innings", nullable = false)
    private int currentInnings = 1;

    @Column(name = "overs_limit", nullable = false)
    private int oversLimit = 5;

    @Column(name = "target_runs")
    private Integer targetRuns;

    @Column(name = "result_text", length = 180)
    private String resultText;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Match() {}

    public Match(String teamA, String teamB, String venue, int oversLimit, MatchStatus status) {
        this.teamA = teamA.trim();
        this.teamB = teamB.trim();
        this.venue = venue != null && !venue.isBlank() ? venue.trim() : "Eden Gardens, Kolkata";
        this.oversLimit = Math.max(1, oversLimit);
        this.status = status != null ? status : MatchStatus.UPCOMING;
        this.currentCycle = 1;
        this.currentInnings = 1;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getTeamA() { return teamA; }
    public String getTeamB() { return teamB; }
    public String getVenue() { return venue; }
    public MatchStatus getStatus() { return status; }
    public int getCurrentCycle() { return currentCycle; }
    public int getCurrentInnings() { return currentInnings; }
    public int getOversLimit() { return oversLimit; }
    public Integer getTargetRuns() { return targetRuns; }
    public String getResultText() { return resultText; }
    public Instant getCreatedAt() { return createdAt; }

    public void setStatus(MatchStatus status) { this.status = status; }
    public void setCurrentCycle(int currentCycle) { this.currentCycle = currentCycle; }
    public void setCurrentInnings(int currentInnings) { this.currentInnings = currentInnings; }
    public void setTargetRuns(Integer targetRuns) { this.targetRuns = targetRuns; }
    public void setResultText(String resultText) { this.resultText = resultText; }
}
