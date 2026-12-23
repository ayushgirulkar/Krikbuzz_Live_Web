package com.krikbuzz.prediction;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {

    boolean existsByUserIdAndMatchIdAndCycleAndInningsAndOverNum(
            Long userId, Long matchId, int cycle, int innings, int overNum
    );

    List<Prediction> findByUserIdAndMatchIdAndCycleOrderByInningsAscOverNumAsc(
            Long userId, Long matchId, int cycle
    );

    List<Prediction> findByMatchIdAndCycleAndInningsAndOverNumAndScoredFalse(
            Long matchId, int cycle, int innings, int overNum
    );

    List<Prediction> findByMatchIdAndCycle(Long matchId, int cycle);
}
