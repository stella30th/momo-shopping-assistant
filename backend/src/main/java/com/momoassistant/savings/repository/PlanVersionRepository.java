package com.momoassistant.savings.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.momoassistant.savings.domain.PlanVersion;

public interface PlanVersionRepository extends JpaRepository<PlanVersion, Long> {

    List<PlanVersion> findByGoalIdOrderByVersionAsc(Long goalId);

    boolean existsByGoalIdAndReasonAndNoteStartingWith(Long goalId, PlanVersion.Reason reason, String notePrefix);
}
