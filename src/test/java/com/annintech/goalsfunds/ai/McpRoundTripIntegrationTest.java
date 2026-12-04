package com.annintech.goalsfunds.ai;

import com.annintech.goalsfunds.dto.FundRequest;
import com.annintech.goalsfunds.dto.GoalRequest;
import com.annintech.goalsfunds.service.FundService;
import com.annintech.goalsfunds.service.GoalService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * MCP end to end, without any AI model: the app starts on a real random port, and our real MCP
 * client (GoalsMcpClient) talks HTTP to our real MCP server at /mcp, sending its service JWT.
 * This proves the server, the client and the security all fit together; Ollama is not needed.
 *
 * Its own H2 database name ("mcpdb") keeps it apart from GoalsFundsIntegrationTest's data.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:mcpdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class McpRoundTripIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private GoalsMcpClient mcpClient;

    @Autowired
    private GoalService goalService;

    @Autowired
    private FundService fundService;

    @Test
    void clientListsAndCallsTheServersTools() {
        goalService.create(new GoalRequest("Laptop", new BigDecimal("1500")));
        goalService.create(new GoalRequest("Trip", new BigDecimal("3000")));
        fundService.create(new FundRequest("Trip", new BigDecimal("400")));

        List<ToolCallback> tools = mcpClient.toolCallbacks();

        assertThat(tools).extracting(t -> t.getToolDefinition().name()).containsExactlyInAnyOrder(
                "listGoals", "getHighestGoal", "createGoal", "listFunds", "getHighestFund", "createFund");

        // What the model would do: call a tool with JSON arguments, get JSON text back.
        assertThat(call(tools, "getHighestGoal", "{}")).contains("Trip").contains("3000");
        assertThat(call(tools, "createFund", "{\"fundGoalName\":\"Laptop\",\"fundAmount\":900}"))
                .contains("fundId");
        assertThat(call(tools, "getHighestFund", "{}")).contains("Laptop").contains("900");
    }

    @Test
    void mcpEndpointRejectsCallsWithoutAToken() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/mcp"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\",\"params\":{}}"))
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(401);
    }

    private static String call(List<ToolCallback> tools, String name, String jsonArguments) {
        return tools.stream()
                .filter(t -> t.getToolDefinition().name().equals(name))
                .findFirst().orElseThrow()
                .call(jsonArguments);
    }
}
