package com.annintech.goalsfunds.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record FundRequest(
        @NotBlank String fundGoalName,
        @NotNull @Positive BigDecimal fundAmount) {
}
