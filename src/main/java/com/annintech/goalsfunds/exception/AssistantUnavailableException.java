package com.annintech.goalsfunds.exception;

/** The AI assistant could not answer because Ollama or the MCP server is down. Becomes HTTP 503. */
public class AssistantUnavailableException extends RuntimeException {

    public AssistantUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
