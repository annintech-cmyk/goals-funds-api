package com.annintech.goalsfunds.dto;

import java.util.List;

/** The assistant's answer, plus the MCP tools the model called to find it (empty if none). */
public record AskResponse(String answer, List<String> toolsUsed) {
}
