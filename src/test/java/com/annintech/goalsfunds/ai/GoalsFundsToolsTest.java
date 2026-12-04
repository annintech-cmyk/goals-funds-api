package com.annintech.goalsfunds.ai;

import com.annintech.goalsfunds.dto.FundRequest;
import com.annintech.goalsfunds.dto.FundResponse;
import com.annintech.goalsfunds.dto.GoalRequest;
import com.annintech.goalsfunds.dto.GoalResponse;
import com.annintech.goalsfunds.service.FundService;
import com.annintech.goalsfunds.service.GoalService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Unit test of the MCP tool methods: plain Java calls, services are Mockito mocks. */
@ExtendWith(MockitoExtension.class)
class GoalsFundsToolsTest {

    @Mock
    private GoalService goalService;

    @Mock
    private FundService fundService;

    @InjectMocks
    private GoalsFundsTools tools;

    @Test
    void listAndHighestToolsDelegateToTheServices() {
        GoalResponse trip = new GoalResponse(2L, "Trip", new BigDecimal("3000"));
        FundResponse bigFund = new FundResponse(5L, "Trip", new BigDecimal("900"));
        when(goalService.findAll()).thenReturn(List.of(trip));
        when(goalService.findHighest()).thenReturn(trip);
        when(fundService.findAll()).thenReturn(List.of(bigFund));
        when(fundService.findHighest()).thenReturn(bigFund);

        assertThat(tools.listGoals()).containsExactly(trip);
        assertThat(tools.getHighestGoal()).isEqualTo(trip);
        assertThat(tools.listFunds()).containsExactly(bigFund);
        assertThat(tools.getHighestFund()).isEqualTo(bigFund);
    }

    @Test
    void createGoalAndFundCallTheServices() {
        when(goalService.create(any(GoalRequest.class)))
                .thenReturn(new GoalResponse(1L, "Laptop", new BigDecimal("1500")));
        when(fundService.create(any(FundRequest.class)))
                .thenReturn(new FundResponse(1L, "Laptop", new BigDecimal("200")));

        assertThat(tools.createGoal("Laptop", new BigDecimal("1500")).id()).isEqualTo(1L);
        assertThat(tools.createFund("Laptop", new BigDecimal("200")).fundId()).isEqualTo(1L);
        verify(goalService).create(new GoalRequest("Laptop", new BigDecimal("1500")));
        verify(fundService).create(new FundRequest("Laptop", new BigDecimal("200")));
    }

    @Test
    void createToolsRejectBadInputBecauseToolCallsSkipValidation() {
        assertThatThrownBy(() -> tools.createGoal(" ", new BigDecimal("10")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("name");
        assertThatThrownBy(() -> tools.createGoal("Laptop", new BigDecimal("-1")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("positive");
        assertThatThrownBy(() -> tools.createFund(null, new BigDecimal("10")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> tools.createFund("Laptop", null))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(goalService, fundService);
    }
}
