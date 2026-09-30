package com.selim.agent.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.selim.agent.config.AgentProperties;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.net.URI;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LmStudioClientTest {

    @Test
    void usesResponsesApiWithReasoningDisabledAndParsesToolCall() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        AgentProperties properties = new AgentProperties(
                "http://127.0.0.1:1234",
                "qwen_qwen3.5-9b",
                "http://127.0.0.1:8080"
        );
        LocalHttpTransport transport = mock(LocalHttpTransport.class);
        when(transport.postJson(
                any(URI.class),
                any(String.class),
                any(Map.class),
                any(Duration.class),
                eq(5_000_000)
        )).thenReturn(new LocalHttpTransport.Response(
                200,
                """
                        {
                          "id":"resp-1",
                          "status":"completed",
                          "output":[{
                            "type":"function_call",
                            "call_id":"call-1",
                            "name":"get_dashboard_stats",
                            "arguments":"{}"
                          }]
                        }
                        """
        ));

        ObjectNode function = objectMapper.createObjectNode();
        function.put("name", "get_dashboard_stats");
        function.put("description", "Dashboard istatistiklerini getirir.");
        ObjectNode parameters = function.putObject("parameters");
        parameters.put("type", "object");
        parameters.putObject("properties");
        ObjectNode tool = objectMapper.createObjectNode();
        tool.put("type", "function");
        tool.set("function", function);
        ArrayNode tools = objectMapper.createArrayNode().add(tool);

        LmStudioClient client = new LmStudioClient(objectMapper, properties, transport);
        ArrayNode input = objectMapper.createArrayNode();
        input.addObject().put("role", "user").put("content", "Durumu getir");
        LmStudioClient.Completion completion = client.complete(
                "Sistem talimatı",
                input,
                tools,
                null,
                true
        );

        ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
        verify(transport).postJson(
                uriCaptor.capture(),
                bodyCaptor.capture(),
                any(Map.class),
                any(Duration.class),
                eq(5_000_000)
        );

        ObjectNode payload = (ObjectNode) objectMapper.readTree(bodyCaptor.getValue());
        assertThat(uriCaptor.getValue().getPath()).isEqualTo("/v1/responses");
        assertThat(payload.path("reasoning").path("effort").asText()).isEqualTo("none");
        assertThat(payload.path("tool_choice").asText()).isEqualTo("required");
        assertThat(payload.path("temperature").asDouble()).isEqualTo(0.2);
        assertThat(payload.path("tools").path(0).path("name").asText())
                .isEqualTo("get_dashboard_stats");
        assertThat(completion.toolCalls()).containsExactly(
                new LmStudioClient.ToolCall("call-1", "get_dashboard_stats", "{}")
        );
    }
}
