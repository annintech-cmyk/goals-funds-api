package com.annintech.goalsfunds.event;

import java.math.BigDecimal;

/**
 * ASYNC EXAMPLE, part 2: a simple event object.
 * FundService publishes it after a fund is saved.
 */
public record FundCreatedEvent(Long fundId, String fundGoalName, BigDecimal fundAmount) {
}
