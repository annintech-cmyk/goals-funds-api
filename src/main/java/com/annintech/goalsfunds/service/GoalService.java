package com.annintech.goalsfunds.service;

import com.annintech.goalsfunds.dto.GoalRequest;
import com.annintech.goalsfunds.dto.GoalResponse;
import com.annintech.goalsfunds.entity.Goal;
import com.annintech.goalsfunds.exception.ResourceNotFoundException;
import com.annintech.goalsfunds.repository.GoalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Business logic for goals. Controllers call this; this calls the repository. */
@Service
public class GoalService {

    private final GoalRepository goalRepository;

    public GoalService(GoalRepository goalRepository) {
        this.goalRepository = goalRepository;
    }

    @Transactional
    public GoalResponse create(GoalRequest request) {
        Goal saved = goalRepository.save(new Goal(null, request.goalName(), request.goalAmount()));
        return GoalResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<GoalResponse> findAll() {
        return goalRepository.findAll().stream().map(GoalResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public GoalResponse findById(Long id) {
        return GoalResponse.from(getOrThrow(id));
    }

    /** The goal with the largest amount. Used by the AI assistant's "getHighestGoal" tool. */
    @Transactional(readOnly = true)
    public GoalResponse findHighest() {
        return goalRepository.findTopByOrderByGoalAmountDesc()
                .map(GoalResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("There are no goals yet"));
    }

    @Transactional
    public GoalResponse update(Long id, GoalRequest request) {
        Goal goal = getOrThrow(id);
        goal.setGoalName(request.goalName());
        goal.setGoalAmount(request.goalAmount());
        return GoalResponse.from(goalRepository.save(goal));
    }

    @Transactional
    public void delete(Long id) {
        goalRepository.delete(getOrThrow(id));
    }

    private Goal getOrThrow(Long id) {
        return goalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Goal " + id + " not found"));
    }
}
