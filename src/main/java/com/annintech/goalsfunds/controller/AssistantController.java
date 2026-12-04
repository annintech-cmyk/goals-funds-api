package com.annintech.goalsfunds.controller;

import com.annintech.goalsfunds.ai.AssistantService;
import com.annintech.goalsfunds.dto.AskRequest;
import com.annintech.goalsfunds.dto.AskResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * POST /api/ai/ask   {"question":"Which goal has the highest amount?"}
 *   returns {"answer":"...","toolsUsed":["getHighestGoal"]}
 *
 * Needs a JWT like every /api endpoint. The page at /assistant.html calls it.
 */
@RestController
@RequestMapping("/api/ai")
public class AssistantController {

    private final AssistantService assistantService;

    public AssistantController(AssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @PostMapping("/ask")
    public AskResponse ask(@Valid @RequestBody AskRequest request) {
        return assistantService.ask(request.question());
    }
}
