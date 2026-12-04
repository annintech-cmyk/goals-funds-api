package com.annintech.goalsfunds.ai;

import com.annintech.goalsfunds.dto.AskResponse;
import com.annintech.goalsfunds.exception.AssistantUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test of AssistantService with NO Ollama and NO MCP server: both are Mockito mocks.
 * ChatClient has a "fluent" API (prompt().user(..).toolCallbacks(..).call().content()), so we use
 * RETURNS_DEEP_STUBS, which lets us stub the whole chain in one line.
 */
class AssistantServiceTest {

    private final ChatClient chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
    private final GoalsMcpClient mcpClient = mock(GoalsMcpClient.class);
    private AssistantService service;

    @BeforeEach
    void setUp() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        when(builder.defaultSystem(anyString())).thenReturn(builder);
        when(builder.build()).thenReturn(chatClient);
        service = new AssistantService(builder, mcpClient);
        verify(builder).defaultSystem(AssistantService.SYSTEM_PROMPT);
    }

    @Test
    void returnsTheModelsAnswer() {
        ToolCallback tool = mock(ToolCallback.class);
        when(mcpClient.toolCallbacks()).thenReturn(List.of(tool));
        when(chatClient.prompt().user(anyString()).toolCallbacks(anyList()).call().content())
                .thenReturn("Trip is the highest goal (3000.00).");

        AskResponse response = service.ask("Which goal is the highest?");

        assertThat(response.answer()).isEqualTo("Trip is the highest goal (3000.00).");
        assertThat(response.toolsUsed()).isEmpty();   // the mock model called no tool
    }

    @Test
    void mcpServerDownBecomesAssistantUnavailable() {
        when(mcpClient.toolCallbacks()).thenThrow(new IllegalStateException("Connection refused"));

        assertThatThrownBy(() -> service.ask("hi"))
                .isInstanceOf(AssistantUnavailableException.class)
                .hasMessageContaining("MCP server");
    }

    @Test
    void ollamaDownBecomesAssistantUnavailable() {
        when(mcpClient.toolCallbacks()).thenReturn(List.of());
        when(chatClient.prompt().user(anyString()).toolCallbacks(anyList()).call().content())
                .thenThrow(new IllegalStateException("I/O error on POST http://localhost:11434/api/chat"));

        assertThatThrownBy(() -> service.ask("hi"))
                .isInstanceOf(AssistantUnavailableException.class)
                .hasMessageContaining("Ollama");
    }

    @Test
    void recordingToolCallbackRemembersWhichToolRan() {
        ToolCallback real = mock(ToolCallback.class);
        when(real.getToolDefinition()).thenReturn(
                ToolDefinition.builder().name("getHighestGoal").description("d").inputSchema("{}").build());
        when(real.call("{}")).thenReturn("{\"goalName\":\"Trip\"}");
        List<String> called = new java.util.ArrayList<>();

        RecordingToolCallback recording = new RecordingToolCallback(real, called);

        assertThat(recording.call("{}")).contains("Trip");
        assertThat(recording.call("{}", null)).isNull();   // the 2-argument call is not stubbed
        assertThat(called).containsExactly("getHighestGoal", "getHighestGoal");
        assertThat(recording.getToolDefinition().name()).isEqualTo("getHighestGoal");
        assertThat(recording.getToolMetadata()).isNull();  // mocks return null for unstubbed calls
    }
}
