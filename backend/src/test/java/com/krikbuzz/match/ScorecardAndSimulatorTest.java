package com.krikbuzz.match;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class ScorecardAndSimulatorTest {

    @Autowired
    private ScorecardService scorecardService;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private BallRepository ballRepository;

    @Test
    void dryRunMatchesExactManualMath() {
        // Dry run: 4, wide, 1, W
        // Runs = 4 + 1 + 1 = 6
        // Wickets = 1
        // Legal balls = 3 (wide not counted) -> overs 0.3
        // Run rate = 6 / 3 * 6 = 12.00
        List<Ball> balls = List.of(
                new Ball(1L, 1, 1, 1, 0, 1, "R. Sharma", "M. Starc", 4, 0, ExtraType.NONE, false, "FOUR!"),
                new Ball(1L, 2, 1, 1, 0, 2, "R. Sharma", "M. Starc", 0, 1, ExtraType.WIDE, false, "Wide"),
                new Ball(1L, 3, 1, 1, 0, 2, "R. Sharma", "M. Starc", 1, 0, ExtraType.NONE, false, "Single"),
                new Ball(1L, 4, 1, 1, 0, 3, "Y. Jaiswal", "M. Starc", 0, 0, ExtraType.NONE, true, "OUT!")
        );

        MatchDtos.InningsScorecard sc = scorecardService.computeInnings(1, "IND", "AUS", balls);

        assertEquals(6, sc.runs());
        assertEquals(1, sc.wickets());
        assertEquals(3, sc.legalBalls());
        assertEquals("0.3", sc.overs());
        assertEquals("12.00", sc.runRate());
        assertEquals(1, sc.extras());
    }

    @Test
    void uniqueMatchIdAndSeqConstraintEnforced() {
        Match match = matchRepository.save(new Match("ENG", "SA", "Lord's", 5, MatchStatus.LIVE));
        ballRepository.saveAndFlush(new Ball(
                match.getId(), 1L, 1, 1, 0, 1, "J. Root", "K. Rabada", 4, 0, ExtraType.NONE, false, "Four"
        ));

        Ball duplicate = new Ball(
                match.getId(), 1L, 1, 1, 0, 1, "J. Root", "K. Rabada", 1, 0, ExtraType.NONE, false, "Dup"
        );
        assertThrows(DataIntegrityViolationException.class, () -> ballRepository.saveAndFlush(duplicate));
    }
}
