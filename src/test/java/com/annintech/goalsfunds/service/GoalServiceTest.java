package com.annintech.goalsfunds.service;

import com.annintech.goalsfunds.dto.GoalRequest;
import com.annintech.goalsfunds.dto.GoalResponse;
import com.annintech.goalsfunds.entity.Goal;
import com.annintech.goalsfunds.exception.ResourceNotFoundException;
import com.annintech.goalsfunds.repository.GoalRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit test: the repository is a Mockito mock, so no database and no Spring context. */
@ExtendWith(MockitoExtension.class)
class GoalServiceTest {

    @Mock
    private GoalRepository goalRepository;

    @InjectMocks
    private GoalService goalService;

    @Test
    void createSavesAndReturnsGoal() {
        when(goalRepository.save(any(Goal.class)))
                .thenReturn(new Goal(1L, "Laptop", new BigDecimal("1500.00")));

        GoalResponse result = goalService.create(new GoalRequest("Laptop", new BigDecimal("1500.00")));

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.goalName()).isEqualTo("Laptop");
    }

    @Test
    void findAllReturnsEveryGoal() {
        when(goalRepository.findAll()).thenReturn(List.of(
                new Goal(1L, "Laptop", new BigDecimal("1500")),
                new Goal(2L, "Trip", new BigDecimal("3000"))));

        assertThat(goalService.findAll()).hasSize(2);
    }

    @Test
    void updateChangesNameAndAmount() {
        Goal existing = new Goal(1L, "Laptop", new BigDecimal("1500"));
        when(goalRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(goalRepository.save(existing)).thenReturn(existing);

        GoalResponse result = goalService.update(1L, new GoalRequest("Gaming laptop", new BigDecimal("2000")));

        assertThat(result.goalName()).isEqualTo("Gaming laptop");
        assertThat(result.goalAmount()).isEqualByComparingTo("2000");
    }

    @Test
    void deleteRemovesExistingGoal() {
        Goal existing = new Goal(1L, "Laptop", new BigDecimal("1500"));
        when(goalRepository.findById(1L)).thenReturn(Optional.of(existing));

        goalService.delete(1L);

        verify(goalRepository).delete(existing);
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(goalRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> goalService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void findHighestReturnsTheLargestGoal() {
        when(goalRepository.findTopByOrderByGoalAmountDesc())
                .thenReturn(Optional.of(new Goal(2L, "Trip", new BigDecimal("3000"))));

        assertThat(goalService.findHighest().goalName()).isEqualTo("Trip");
    }

    @Test
    void findHighestWithNoGoalsThrows() {
        when(goalRepository.findTopByOrderByGoalAmountDesc()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> goalService.findHighest())
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("There are no goals yet");
    }
}
