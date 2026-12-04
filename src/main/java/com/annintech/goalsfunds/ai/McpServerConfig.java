package com.annintech.goalsfunds.ai;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The MCP SERVER side.
 *
 * The starter spring-ai-starter-mcp-server-webmvc does the protocol work for us: it opens the
 * endpoint POST /mcp (settings under spring.ai.mcp.server in application.yml) and answers the MCP
 * messages "initialize", "tools/list" and "tools/call". All it needs from us is the list of tools,
 * which it finds by looking for ToolCallbackProvider beans like the one below.
 *
 * /mcp is NOT public: it goes through the same Spring Security filter chain as /api/goals, so every
 * MCP client must send "Authorization: Bearer <jwt>" (see SecurityConfig and GoalsMcpClient).
 */
@Configuration
public class McpServerConfig {

    /** Turns every @Tool method of GoalsFundsTools into an MCP tool. */
    @Bean
    public ToolCallbackProvider goalsFundsToolProvider(GoalsFundsTools tools) {
        return MethodToolCallbackProvider.builder().toolObjects(tools).build();
    }
}
