package com.annintech.goalsfunds.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A question for the AI assistant, e.g. {"question":"Which goal has the highest amount?"}. */
public record AskRequest(@NotBlank @Size(max = 500) String question) {
}
