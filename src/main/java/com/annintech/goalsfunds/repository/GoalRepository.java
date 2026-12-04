package com.annintech.goalsfunds.repository;

import com.annintech.goalsfunds.entity.Goal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** save, findById, findAll, deleteById ... all come from JpaRepository. */
public interface GoalRepository extends JpaRepository<Goal, Long> {

    /** Derived query, written from the method name: ORDER BY goal_amount DESC, keep the first row. */
    Optional<Goal> findTopByOrderByGoalAmountDesc();
}
