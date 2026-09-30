package com.selim.agent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.selim.agent.config.AgentProperties;
import com.selim.agent.exception.AgentException;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class LmStudioClient {

    private static final int MAX_RESPONSE_CHARACTERS = 5_000_000;
    private static final Duration COMPLETION_TIMEOUT = Duration.ofSeconds(60);

    private final LocalHttpTransport httpTransport;
    private final ObjectMapper objectMapper;
    private final AgentProperties properties;

    public LmStudioClient(
            ObjectMapper objectMapper,
            AgentProperties properties,
            LocalHttpTransport httpTransport
    ) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.httpTransport = httpTransport;
    }

    public Completion complete(
            String instructions,
            ArrayNode input,
            ArrayNode tools,
            String previousResponseId,
            boolean requireTool
    ) {
        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("model", properties.lmStudioModel());
        payload.set("input", input);
        payload.set("tools", responsesTools(tools));
        payload.put("tool_choice", requireTool ? "required" : "auto");
        payload.put("parallel_tool_calls", false);
        payload.put("temperature", 0.2);
        payload.put("top_p", 0.9);
        payload.put("max_output_tokens", 768);
        payload.put("stream", false);
        payload.put("store", true);
        payload.putObject("reasoning").put("effort", "none");

        if (previousResponseId == null || previousResponseId.isBlank()) {
            payload.put("instructions", instructions);
        } else {
            payload.put("previous_response_id", previousResponseId);
        }

        JsonNode root = sendJsonPost(
                endpoint("/v1/responses"),
                payload.toString(),
                "LM Studio yanıt üretemedi."
        );

        if (!"completed".equalsIgnoreCase(root.path("status").asText(""))) {
            String detail = root.path("error").path("message").asText("");
            if (detail.isBlank()) {
                detail = root.path("incomplete_details").toString();
            }
            throw new AgentException(
                    detail.isBlank()
                            ? "LM Studio yanıtını tamamlayamadı."
                            : "LM Studio yanıtını tamamlayamadı: " + detail
            );
        }

        String responseId = root.path("id").asText("");
        if (responseId.isBlank()) {
            throw new AgentException("LM Studio yanıt kimliği döndürmedi.");
        }

        StringBuilder answer = new StringBuilder();
        List<ToolCall> toolCalls = new ArrayList<>();

        for (JsonNode output : root.path("output")) {
            String type = output.path("type").asText("");
            if ("function_call".equals(type)) {
                String callId = output.path("call_id").asText("");
                String name = output.path("name").asText("");
                String arguments = output.path("arguments").asText("{}");
                if (callId.isBlank() || name.isBlank()) {
                    throw new AgentException("Model geçersiz bir araç çağrısı üretti.");
                }
                toolCalls.add(new ToolCall(callId, name, arguments));
                continue;
            }

            if ("message".equals(type)) {
                appendMessageText(answer, output.path("content"));
            }
        }

        return new Completion(responseId, answer.toString().trim(), List.copyOf(toolCalls));
    }

    public boolean isReachable() {
        try {
            LocalHttpTransport.Response response = httpTransport.get(
                    endpoint("/v1/models"),
                    Map.of("Accept", "application/json"),
                    Duration.ofSeconds(5),
                    MAX_RESPONSE_CHARACTERS
            );
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return false;
            }
            JsonNode root = objectMapper.readTree(response.body());
            for (JsonNode model : root.path("data")) {
                if (properties.lmStudioModel().equals(model.path("id").asText())) {
                    return true;
                }
            }
            return false;
        } catch (Exception exception) {
            return false;
        }
    }

    private ArrayNode responsesTools(ArrayNode tools) {
        ArrayNode result = objectMapper.createArrayNode();
        for (JsonNode tool : tools) {
            JsonNode function = tool.path("function");
            ObjectNode converted = result.addObject();
            converted.put("type", "function");
            converted.put("name", function.path("name").asText(""));
            converted.put("description", function.path("description").asText(""));
            converted.set("parameters", function.path("parameters").deepCopy());
            converted.put("strict", false);
        }
        return result;
    }

    private void appendMessageText(StringBuilder answer, JsonNode content) {
        if (content.isTextual()) {
            appendText(answer, content.asText());
            return;
        }
        for (JsonNode part : content) {
            if ("output_text".equals(part.path("type").asText(""))) {
                appendText(answer, part.path("text").asText(""));
            }
        }
    }

    private void appendText(StringBuilder answer, String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        if (!answer.isEmpty()) {
            answer.append('\n');
        }
        answer.append(text.trim());
    }

    private JsonNode sendJsonPost(URI uri, String body, String failureMessage) {
        try {
            LocalHttpTransport.Response response = httpTransport.postJson(
                    uri,
                    body,
                    Map.of(
                            "Content-Type", "application/json",
                            "Accept", "application/json"
                    ),
                    COMPLETION_TIMEOUT,
                    MAX_RESPONSE_CHARACTERS
            );
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new AgentException(failureMessage + " HTTP " + response.statusCode());
            }
            return objectMapper.readTree(response.body());
        } catch (AgentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new AgentException(
                    "LM Studio'ya ulaşılamadı. Yerel sunucunun 1234 portunda çalıştığını kontrol edin.",
                    exception
            );
        }
    }

    private URI endpoint(String path) {
        return properties.lmStudioBaseUrl().resolve(path);
    }

    public record Completion(String responseId, String answer, List<ToolCall> toolCalls) {
    }

    public record ToolCall(String callId, String name, String arguments) {
    }
}
