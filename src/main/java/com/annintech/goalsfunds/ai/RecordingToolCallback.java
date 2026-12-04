package com.annintech.goalsfunds.ai;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

import java.util.List;

/**
 * Wraps a tool so we can SEE which tools the model called (the "decorator" pattern: same interface,
 * adds one small behaviour, then hands the real work to the wrapped object).
 * The names end up in the "toolsUsed" field of the /api/ai/ask answer, which proves the answer
 * came from real data and not from the model's imagination.
 */
class RecordingToolCallback implements ToolCallback {

    private final ToolCallback delegate;
    private final List<String> calledTools;

    RecordingToolCallback(ToolCallback delegate, List<String> calledTools) {
        this.delegate = delegate;
        this.calledTools = calledTools;
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return delegate.getToolDefinition();
    }

    @Override
    public ToolMetadata getToolMetadata() {
        return delegate.getToolMetadata();
    }

    @Override
    public String call(String toolInput) {
        calledTools.add(getToolDefinition().name());
        return delegate.call(toolInput);
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        calledTools.add(getToolDefinition().name());
        return delegate.call(toolInput, toolContext);
    }
}
