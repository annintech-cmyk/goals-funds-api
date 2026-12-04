package com.annintech.goalsfunds.service;

import com.annintech.goalsfunds.dto.FundRequest;
import com.annintech.goalsfunds.dto.FundResponse;
import com.annintech.goalsfunds.entity.Fund;
import com.annintech.goalsfunds.event.FundCreatedEvent;
import com.annintech.goalsfunds.exception.ResourceNotFoundException;
import com.annintech.goalsfunds.repository.FundRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FundServiceTest {

    @Mock
    private FundRepository fundRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private FundService fundService;

    @Test
    void createSavesFundAndPublishesEvent() {
        when(fundRepository.save(any(Fund.class)))
                .thenReturn(new Fund(5L, "Laptop", new BigDecimal("200.00")));

        FundResponse result = fundService.create(new FundRequest("Laptop", new BigDecimal("200.00")));

        assertThat(result.fundId()).isEqualTo(5L);
        ArgumentCaptor<FundCreatedEvent> captor = ArgumentCaptor.forClass(FundCreatedEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertThat(captor.getValue().fundId()).isEqualTo(5L);
    }

    @Test
    void updateChangesFund() {
        Fund existing = new Fund(5L, "Laptop", new BigDecimal("200"));
        when(fundRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(fundRepository.save(existing)).thenReturn(existing);

        FundResponse result = fundService.update(5L, new FundRequest("Trip", new BigDecimal("350")));

        assertThat(result.fundGoalName()).isEqualTo("Trip");
        assertThat(result.fundAmount()).isEqualByComparingTo("350");
    }

    @Test
    void deleteMissingFundThrows() {
        when(fundRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> fundService.delete(42L)).isInstanceOf(ResourceNotFoundException.class);
        verify(fundRepository, never()).delete(any());
    }

    @Test
    void findHighestReturnsTheLargestFund() {
        when(fundRepository.findTopByOrderByFundAmountDesc())
                .thenReturn(Optional.of(new Fund(3L, "Trip", new BigDecimal("900"))));

        assertThat(fundService.findHighest().fundAmount()).isEqualByComparingTo("900");
    }

    @Test
    void findHighestWithNoFundsThrows() {
        when(fundRepository.findTopByOrderByFundAmountDesc()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> fundService.findHighest())
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("There are no funds yet");
    }
}
