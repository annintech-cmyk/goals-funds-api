package com.annintech.goalsfunds.dto;

import com.annintech.goalsfunds.entity.Goal;

import java.math.BigDecimal;

/** What the API returns. Keeping DTOs separate from entities hides database details. */
public record GoalResponse(Long id, String goalName, BigDecimal goalAmount) {

    public static GoalResponse from(Goal goal) {
        return new GoalResponse(goal.getId(), goal.getGoalName(), goal.getGoalAmount());
    }
}
