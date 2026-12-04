package com.annintech.goalsfunds.ai;

import com.annintech.goalsfunds.security.TokenService;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/**
 * The MCP CLIENT side: connects to an MCP server over HTTP, asks it which tools it has, and turns
 * them into Spring AI ToolCallbacks that the chat model can call.
 *
 * Here the server happens to be this same application (http://localhost:8080/mcp), which keeps the
 * demo to one process. In a real system the server is usually another service; only the URL in
 * app.ai.mcp-server-url would change, nothing in this class.
 *
 * Two details worth knowing:
 *  1. LAZY CONNECT. We connect on the first question, not at startup, because at startup our own
 *     web server is not listening yet, so connecting to ourselves would fail.
 *  2. AUTH. /mcp needs a JWT. The client signs a short-lived "service token" for itself (subject
 *     ai-assistant@goals-funds-api) with the app's own TokenService, and sends it on every request
 *     through the httpRequestCustomizer. Only someone who already passed the JWT check on
 *     /api/ai/ask can make the assistant ask anything, so this adds no new way in.
 */
@Component
public class GoalsMcpClient implements DisposableBean {

    static final String SERVICE_EMAIL = "ai-assistant@goals-funds-api";

    private static final Logger log = LoggerFactory.getLogger(GoalsMcpClient.class);

    private final Environment environment;
    private final TokenService tokenService;

    private McpSyncClient client;                    // null until the first question
    private SyncMcpToolCallbackProvider toolProvider; // caches the tool list from tools/list

    public GoalsMcpClient(Environment environment, TokenService tokenService) {
        this.environment = environment;
        this.tokenService = tokenService;
    }

    /** The server's tools as ToolCallbacks. Connects first if needed. synchronized: one connect only. */
    public synchronized List<ToolCallback> toolCallbacks() {
        if (client == null) {
            connect();
        }
        return List.of(toolProvider.getToolCallbacks());
    }

    private void connect() {
        // Read the URL now, not in the constructor: ${local.server.port} only exists once the server runs.
        String baseUrl = environment.getRequiredProperty("app.ai.mcp-server-url");
        log.info("Connecting MCP client to {}/mcp", baseUrl);

        HttpClientStreamableHttpTransport transport = HttpClientStreamableHttpTransport.builder(baseUrl)
                .endpoint("/mcp")
                // Called before EVERY HTTP request the client sends: a fresh token each time, so it never expires.
                .httpRequestCustomizer((request, method, uri, body, context) -> request.header(
                        "Authorization", "Bearer " + tokenService.issueToken(SERVICE_EMAIL, "AI assistant")))
                .build();

        McpSyncClient newClient = McpClient.sync(transport)
                .clientInfo(new McpSchema.Implementation("goals-funds-assistant", "1.0"))
                .requestTimeout(Duration.ofSeconds(30))
                .build();
        try {
            newClient.initialize();   // MCP handshake: "hello, which protocol version and features?"
        } catch (RuntimeException ex) {
            newClient.close();        // leave client null so the next question tries again
            throw ex;
        }
        client = newClient;
        toolProvider = new SyncMcpToolCallbackProvider(client);
    }

    @Override
    public synchronized void destroy() {
        if (client != null) {
            client.close();
        }
    }
}
