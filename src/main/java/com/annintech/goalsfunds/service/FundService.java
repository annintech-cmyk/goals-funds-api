package com.annintech.goalsfunds.service;

import com.annintech.goalsfunds.dto.FundRequest;
import com.annintech.goalsfunds.dto.FundResponse;
import com.annintech.goalsfunds.entity.Fund;
import com.annintech.goalsfunds.event.FundCreatedEvent;
import com.annintech.goalsfunds.exception.ResourceNotFoundException;
import com.annintech.goalsfunds.repository.FundRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FundService {

    private final FundRepository fundRepository;
    private final ApplicationEventPublisher eventPublisher;

    public FundService(FundRepository fundRepository, ApplicationEventPublisher eventPublisher) {
        this.fundRepository = fundRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public FundResponse create(FundRequest request) {
        Fund saved = fundRepository.save(new Fund(null, request.fundGoalName(), request.fundAmount()));
        // Fire-and-forget: FundNotificationListener handles this on a background thread.
        eventPublisher.publishEvent(
                new FundCreatedEvent(saved.getFundId(), saved.getFundGoalName(), saved.getFundAmount()));
        return FundResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<FundResponse> findAll() {
        return fundRepository.findAll().stream().map(FundResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public FundResponse findById(Long fundId) {
        return FundResponse.from(getOrThrow(fundId));
    }

    /** The fund with the largest amount. Used by the AI assistant's "getHighestFund" tool. */
    @Transactional(readOnly = true)
    public FundResponse findHighest() {
        return fundRepository.findTopByOrderByFundAmountDesc()
                .map(FundResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("There are no funds yet"));
    }

    @Transactional
    public FundResponse update(Long fundId, FundRequest request) {
        Fund fund = getOrThrow(fundId);
        fund.setFundGoalName(request.fundGoalName());
        fund.setFundAmount(request.fundAmount());
        return FundResponse.from(fundRepository.save(fund));
    }

    @Transactional
    public void delete(Long fundId) {
        fundRepository.delete(getOrThrow(fundId));
    }

    private Fund getOrThrow(Long fundId) {
        return fundRepository.findById(fundId)
                .orElseThrow(() -> new ResourceNotFoundException("Fund " + fundId + " not found"));
    }
}
