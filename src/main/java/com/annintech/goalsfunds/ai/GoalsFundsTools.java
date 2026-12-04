package com.annintech.goalsfunds.ai;

import com.annintech.goalsfunds.dto.FundRequest;
import com.annintech.goalsfunds.dto.FundResponse;
import com.annintech.goalsfunds.dto.GoalRequest;
import com.annintech.goalsfunds.dto.GoalResponse;
import com.annintech.goalsfunds.service.FundService;
import com.annintech.goalsfunds.service.GoalService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * The MCP TOOLS this application offers. Each @Tool method becomes one tool on our MCP server
 * (see McpServerConfig), published at POST /mcp.
 *
 * What a tool is: a function with a NAME, a DESCRIPTION in plain English and a JSON SCHEMA for its
 * parameters. Spring AI builds all three from the method below: the name is the method name, the
 * description is the text in @Tool, and the schema comes from the parameter types and @ToolParam.
 * The LLM never sees this Java code; it only sees name + description + schema, and decides from the
 * DESCRIPTION when a tool is useful. So descriptions are written for the model, like documentation.
 *
 * This class is a thin adapter, like a controller: it only calls the existing services, so the
 * business rules stay in one place (the service layer) whether a request comes from REST or from AI.
 */
@Component
public class GoalsFundsTools {

    private final GoalService goalService;
    private final FundService fundService;

    public GoalsFundsTools(GoalService goalService, FundService fundService) {
        this.goalService = goalService;
        this.fundService = fundService;
    }

    @Tool(description = "List every savings goal. Each goal has an id, a goalName and a goalAmount "
            + "(the target amount of money for that goal).")
    public List<GoalResponse> listGoals() {
        return goalService.findAll();
    }

    @Tool(description = "Get the single goal with the HIGHEST goalAmount (the biggest, most expensive "
            + "or highest paid goal). Use this instead of listGoals when asked which goal is the largest.")
    public GoalResponse getHighestGoal() {
        return goalService.findHighest();
    }

    @Tool(description = "Create a new savings goal and return it with its new id.")
    public GoalResponse createGoal(
            @ToolParam(description = "Name of the goal, for example 'New laptop'") String goalName,
            @ToolParam(description = "Target amount, a positive number such as 1500") BigDecimal goalAmount) {
        // REST requests are checked by @Valid; tool calls skip the controller, so we check here.
        requireName(goalName);
        requirePositive(goalAmount);
        return goalService.create(new GoalRequest(goalName, goalAmount));
    }

    @Tool(description = "List every fund. A fund is money put towards a goal: it has a fundId, a "
            + "fundGoalName (the goal it pays for) and a fundAmount.")
    public List<FundResponse> listFunds() {
        return fundService.findAll();
    }

    @Tool(description = "Get the single fund with the HIGHEST fundAmount (the biggest payment). "
            + "Use this instead of listFunds when asked which fund is the largest.")
    public FundResponse getHighestFund() {
        return fundService.findHighest();
    }

    @Tool(description = "Add money to a goal by creating a fund. Returns the new fund with its id.")
    public FundResponse createFund(
            @ToolParam(description = "Name of the goal this money is for, for example 'New laptop'")
            String fundGoalName,
            @ToolParam(description = "Amount of money, a positive number such as 250") BigDecimal fundAmount) {
        requireName(fundGoalName);
        requirePositive(fundAmount);
        return fundService.create(new FundRequest(fundGoalName, fundAmount));
    }

    // The exception message goes back to the model as the tool's result, so it can explain the problem.
    private static void requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("The name must not be empty");
        }
    }

    private static void requirePositive(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("The amount must be a positive number");
        }
    }
}
