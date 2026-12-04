package com.annintech.goalsfunds.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** Money put towards a goal: fundId, the goal's name, and the amount. */
@Entity
@Table(name = "funds")
public class Fund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "fund_id")
    private Long fundId;

    @Column(name = "fund_goal_name", nullable = false)
    private String fundGoalName;

    @Column(name = "fund_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal fundAmount;

    public Fund() {
    }

    public Fund(Long fundId, String fundGoalName, BigDecimal fundAmount) {
        this.fundId = fundId;
        this.fundGoalName = fundGoalName;
        this.fundAmount = fundAmount;
    }

    public Long getFundId() { return fundId; }
    public void setFundId(Long fundId) { this.fundId = fundId; }
    public String getFundGoalName() { return fundGoalName; }
    public void setFundGoalName(String fundGoalName) { this.fundGoalName = fundGoalName; }
    public BigDecimal getFundAmount() { return fundAmount; }
    public void setFundAmount(BigDecimal fundAmount) { this.fundAmount = fundAmount; }
}
