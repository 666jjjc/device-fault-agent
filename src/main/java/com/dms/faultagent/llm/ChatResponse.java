package com.dms.faultagent.llm;

import java.util.List;

public class ChatResponse {

    private final String content;
    private final List<ToolCall> toolCalls;

    public ChatResponse(String content, List<ToolCall> toolCalls) {
        this.content = content;
        this.toolCalls = toolCalls == null ? List.of() : toolCalls;
    }

    public static ChatResponse text(String content) {
        return new ChatResponse(content, List.of());
    }

    public static ChatResponse tools(List<ToolCall> toolCalls) {
        return new ChatResponse(null, toolCalls);
    }

    public String getContent() {
        return content;
    }

    public List<ToolCall> getToolCalls() {
        return toolCalls;
    }

    public boolean hasToolCalls() {
        return toolCalls != null && !toolCalls.isEmpty();
    }
}
