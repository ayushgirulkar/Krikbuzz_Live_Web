package com.krikbuzz.match;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "balls",
        uniqueConstraints = @UniqueConstraint(name = "uk_balls_match_seq", columnNames = {"match_id", "seq"}),
        indexes = {
                @Index(name = "idx_balls_match_cycle_innings", columnList = "match_id, cycle, innings, seq")
        }
)
public class Ball {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_id", nullable = false)
    private Long matchId;

    @Column(nullable = false)
    private long seq;

    @Column(nullable = false)
    private int cycle;

    @Column(nullable = false)
    private int innings;

    @Column(name = "over_num", nullable = false)
    private int overNum;

    @Column(name = "ball_num", nullable = false)
    private int ballNum;

    @Column(nullable = false, length = 80)
    private String batter;

    @Column(nullable = false, length = 80)
    private String bowler;

    @Column(name = "batter_runs", nullable = false)
    private int batterRuns;

    @Column(nullable = false)
    private int extras;

    @Enumerated(EnumType.STRING)
    @Column(name = "extra_type", nullable = false, length = 20)
    private ExtraType extraType = ExtraType.NONE;

    @Column(nullable = false)
    private boolean wicket;

    @Column(length = 500)
    private String commentary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Ball() {}

    public Ball(
            Long matchId,
            long seq,
            int cycle,
            int innings,
            int overNum,
            int ballNum,
            String batter,
            String bowler,
            int batterRuns,
            int extras,
            ExtraType extraType,
            boolean wicket,
            String commentary
    ) {
        this.matchId = matchId;
        this.seq = seq;
        this.cycle = cycle;
        this.innings = innings;
        this.overNum = overNum;
        this.ballNum = ballNum;
        this.batter = batter;
        this.bowler = bowler;
        this.batterRuns = batterRuns;
        this.extras = extras;
        this.extraType = extraType != null ? extraType : ExtraType.NONE;
        this.wicket = wicket;
        this.commentary = commentary;
        this.createdAt = Instant.now();
    }

    public int totalRuns() {
        return batterRuns + extras;
    }

    public boolean isLegal() {
        return extraType.isLegalDelivery();
    }

    public String badge() {
        if (wicket) return "W";
        if (extraType == ExtraType.WIDE) return extras > 1 ? extras + "wd" : "WD";
        if (extraType == ExtraType.NO_BALL) return batterRuns > 0 ? batterRuns + "nb" : "NB";
        if (extraType == ExtraType.BYE) return extras + "b";
        if (extraType == ExtraType.LEG_BYE) return extras + "lb";
        return String.valueOf(batterRuns);
    }

    public Long getId() { return id; }
    public Long getMatchId() { return matchId; }
    public long getSeq() { return seq; }
    public int getCycle() { return cycle; }
    public int getInnings() { return innings; }
    public int getOverNum() { return overNum; }
    public int getBallNum() { return ballNum; }
    public String getBatter() { return batter; }
    public String getBowler() { return bowler; }
    public int getBatterRuns() { return batterRuns; }
    public int getExtras() { return extras; }
    public ExtraType getExtraType() { return extraType; }
    public boolean isWicket() { return wicket; }
    public String getCommentary() { return commentary; }
    public Instant getCreatedAt() { return createdAt; }
}
