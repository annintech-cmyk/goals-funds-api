package com.annintech.goalsfunds.ai;

import com.annintech.goalsfunds.dto.AskResponse;
import com.annintech.goalsfunds.exception.AssistantUnavailableException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Answers a question in plain English by letting the LLM call our MCP tools.
 *
 * The TOOL-CALLING LOOP, which Spring AI's ChatClient runs for us inside call():
 *   1. We send Ollama: the system prompt + the user's question + the tool list (names, descriptions, schemas).
 *   2. The model replies either with an answer, or with "please call getHighestGoal with {}".
 *   3. Spring AI runs that tool (here: an MCP tools/call over HTTP to /mcp) and sends the result back.
 *   4. Repeat 2-3 until the model replies with a normal text answer, which we return.
 * The model never touches the database. It can only ASK for a tool; our code decides to run it.
 */
@Service
public class AssistantService {

    // The "system prompt": standing instructions the model reads before every question.
    // Small models follow short, direct rules best.
    static final String SYSTEM_PROMPT = """
            You are the assistant of the Goals & Funds app.
            A goal is a savings target (goalName, goalAmount). A fund is money paid towards a goal
            (fundGoalName, fundAmount).
            Always use the tools to get data; never guess or invent numbers.
            "Highest", "biggest", "most expensive" or "highest paid" mean the largest amount.
            Answer in one or two short sentences and include names and amounts.
            """;

    private final ChatClient chatClient;
    private final GoalsMcpClient mcpClient;

    /** ChatClient.Builder is created by Spring AI's auto-configuration, already wired to Ollama. */
    public AssistantService(ChatClient.Builder chatClientBuilder, GoalsMcpClient mcpClient) {
        this.chatClient = chatClientBuilder.defaultSystem(SYSTEM_PROMPT).build();
        this.mcpClient = mcpClient;
    }

    public AskResponse ask(String question) {
        List<ToolCallback> tools;
        try {
            tools = mcpClient.toolCallbacks();
        } catch (RuntimeException ex) {
            throw new AssistantUnavailableException("Could not reach the MCP server: " + ex.getMessage(), ex);
        }

        // Thread-safe list: Spring AI may run tools on another thread.
        List<String> toolsUsed = new CopyOnWriteArrayList<>();
        List<ToolCallback> recordingTools = tools.stream()
                .map(tool -> (ToolCallback) new RecordingToolCallback(tool, toolsUsed))
                .toList();

        try {
            String answer = chatClient.prompt()
                    .user(question)
                    .toolCallbacks(recordingTools)
                    .call()
                    .content();
            return new AskResponse(answer, List.copyOf(toolsUsed));
        } catch (RuntimeException ex) {
            throw new AssistantUnavailableException(
                    "The AI model could not answer (is Ollama running?): " + ex.getMessage(), ex);
        }
    }
}
