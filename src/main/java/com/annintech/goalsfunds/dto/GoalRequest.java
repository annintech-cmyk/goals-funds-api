package com.annintech.goalsfunds.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/** What the client sends to create or update a goal (no id: the database assigns it). */
public record GoalRequest(
        @NotBlank String goalName,
        @NotNull @Positive BigDecimal goalAmount) {
}
