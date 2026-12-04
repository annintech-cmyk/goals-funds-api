package com.annintech.goalsfunds.dto;

import com.annintech.goalsfunds.entity.Fund;

import java.math.BigDecimal;

public record FundResponse(Long fundId, String fundGoalName, BigDecimal fundAmount) {

    public static FundResponse from(Fund fund) {
        return new FundResponse(fund.getFundId(), fund.getFundGoalName(), fund.getFundAmount());
    }
}
