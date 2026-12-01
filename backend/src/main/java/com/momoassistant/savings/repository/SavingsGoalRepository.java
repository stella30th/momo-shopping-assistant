package com.momoassistant.savings.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.momoassistant.savings.domain.SavingsGoal;

public interface SavingsGoalRepository extends JpaRepository<SavingsGoal, Long> {

    List<SavingsGoal> findByUserIdOrderByIdDesc(Long userId);

    List<SavingsGoal> findByUserIdAndStatus(Long userId, SavingsGoal.Status status);

    Optional<SavingsGoal> findByIdAndUserId(Long id, Long userId);
}
