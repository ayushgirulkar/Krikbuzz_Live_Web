package com.krikbuzz.match;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BallRepository extends JpaRepository<Ball, Long> {

    List<Ball> findByMatchIdAndCycleAndInningsOrderBySeqAsc(Long matchId, int cycle, int innings);

    List<Ball> findByMatchIdAndCycleOrderBySeqAsc(Long matchId, int cycle);

    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(Long matchId, long seq);

    List<Ball> findByMatchIdOrderBySeqAsc(Long matchId);

    @Query("SELECT COALESCE(MAX(b.seq), 0) FROM Ball b WHERE b.matchId = :matchId")
    long findMaxSeqByMatchId(@Param("matchId") Long matchId);

    List<Ball> findByMatchIdAndCycleAndInningsAndOverNumOrderBySeqAsc(
            Long matchId, int cycle, int innings, int overNum
    );
}
