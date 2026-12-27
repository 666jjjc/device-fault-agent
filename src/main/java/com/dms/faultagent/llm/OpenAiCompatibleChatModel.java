package com.dms.faultagent.llm;

import com.dms.faultagent.config.AgentProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class OpenAiCompatibleChatModel implements ChatModel {

    private final AgentProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public OpenAiCompatibleChatModel(AgentProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.getLlm().getTimeoutMs()))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofMillis(properties.getLlm().getTimeoutMs()));
        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(trimSlash(properties.getLlm().getBaseUrl()))
                .build();
    }

    @Override
    public boolean demoMode() {
        return false;
    }

    @Override
    public ChatResponse complete(List<ChatMessage> messages, List<ToolDefinition> tools) {
        try {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("model", properties.getLlm().getModel());
            body.put("temperature", properties.getLlm().getTemperature());
            ArrayNode messageNodes = body.putArray("messages");
            for (ChatMessage message : messages) {
                messageNodes.add(toJson(message));
            }
            if (tools != null && !tools.isEmpty()) {
                ArrayNode toolNodes = body.putArray("tools");
                for (ToolDefinition tool : tools) {
                    ObjectNode toolNode = toolNodes.addObject();
                    toolNode.put("type", "function");
                    ObjectNode function = toolNode.putObject("function");
                    function.put("name", tool.getName());
                    function.put("description", tool.getDescription());
                    function.set("parameters", objectMapper.readTree(tool.getParametersJsonSchema()));
                }
            }
            String raw = restClient.post()
                    .uri("/v1/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + properties.getLlm().getApiKey())
                    .body(body.toString())
                    .retrieve()
                    .body(String.class);
            return parse(raw);
        } catch (ModelCallException e) {
            throw e;
        } catch (Exception e) {
            throw new ModelCallException("模型调用失败: " + e.getMessage(), e);
        }
    }

    private ChatResponse parse(String raw) throws Exception {
        if (raw == null || raw.isBlank()) {
            throw new ModelCallException("模型返回空响应");
        }
        JsonNode root = objectMapper.readTree(raw);
        JsonNode choice = root.path("choices").path(0).path("message");
        JsonNode toolCalls = choice.path("tool_calls");
        if (toolCalls.isArray() && !toolCalls.isEmpty()) {
            List<ToolCall> calls = new ArrayList<>();
            for (JsonNode node : toolCalls) {
                String id = node.path("id").asText("call-" + calls.size());
                String name = node.path("function").path("name").asText();
                String args = node.path("function").path("arguments").asText("{}");
                calls.add(new ToolCall(id, name, args));
            }
            return ChatResponse.tools(calls);
        }
        String content = choice.path("content").asText("");
        return ChatResponse.text(content);
    }

    private ObjectNode toJson(ChatMessage message) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("role", message.getRole());
        if (message.getContent() != null) {
            node.put("content", message.getContent());
        }
        if (message.getToolCallId() != null) {
            node.put("tool_call_id", message.getToolCallId());
        }
        if (message.getToolCalls() != null && !message.getToolCalls().isEmpty()) {
            ArrayNode calls = node.putArray("tool_calls");
            for (ToolCall call : message.getToolCalls()) {
                ObjectNode callNode = calls.addObject();
                callNode.put("id", call.getId());
                callNode.put("type", "function");
                ObjectNode function = callNode.putObject("function");
                function.put("name", call.getName());
                function.put("arguments", call.getArgumentsJson());
            }
        }
        return node;
    }

    private static String trimSlash(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return "https://api.openai.com";
        }
        return baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }
}
