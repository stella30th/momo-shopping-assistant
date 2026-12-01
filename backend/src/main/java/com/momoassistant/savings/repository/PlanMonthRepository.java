package com.momoassistant.savings.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.momoassistant.savings.domain.PlanMonth;

public interface PlanMonthRepository extends JpaRepository<PlanMonth, Long> {

    List<PlanMonth> findByGoalIdAndVersionOrderByMonthAsc(Long goalId, int version);
}
