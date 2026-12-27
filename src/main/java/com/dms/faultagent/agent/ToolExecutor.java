package com.dms.faultagent.agent;

import com.dms.faultagent.config.AgentProperties;
import com.dms.faultagent.service.ToolTraceService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

/**
 * 执行工具：失败会重试有限次数，并把错误文本返回给模型；每次尝试都写入轨迹。
 */
@Component
public class ToolExecutor {

    private final ToolRegistry registry;
    private final ToolTraceService traceService;
    private final AgentProperties properties;
    private final ObjectMapper objectMapper;

    public ToolExecutor(ToolRegistry registry, ToolTraceService traceService,
                        AgentProperties properties, ObjectMapper objectMapper) {
        this.registry = registry;
        this.traceService = traceService;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public String execute(String sessionId, Integer turnSeq, String toolName, String argumentsJson) {
        AgentTool tool = registry.get(toolName);
        if (tool == null) {
            String error = "未知工具: " + toolName;
            traceService.record(sessionId, turnSeq, toolName, argumentsJson, false, error, 0, 1);
            return "工具执行失败: " + error;
        }
        int maxAttempts = Math.max(1, properties.getAgent().getToolMaxRetries() + 1);
        String lastError = "未知错误";
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            long start = System.currentTimeMillis();
            try {
                JsonNode arguments = parseArgs(argumentsJson);
                String result = tool.execute(sessionId, arguments);
                long duration = System.currentTimeMillis() - start;
                traceService.record(sessionId, turnSeq, toolName, argumentsJson, true, null, duration, attempt);
                return result;
            } catch (Exception e) {
                long duration = System.currentTimeMillis() - start;
                lastError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                traceService.record(sessionId, turnSeq, toolName, argumentsJson, false, lastError, duration, attempt);
            }
        }
        return "工具执行失败: " + lastError;
    }

    private JsonNode parseArgs(String argumentsJson) throws Exception {
        if (argumentsJson == null || argumentsJson.isBlank()) {
            return objectMapper.createObjectNode();
        }
        return objectMapper.readTree(argumentsJson);
    }
}
