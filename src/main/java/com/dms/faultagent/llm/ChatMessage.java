package com.dms.faultagent.llm;

import java.util.List;

public class ChatMessage {

    private final String role;
    private final String content;
    private final String toolCallId;
    private final List<ToolCall> toolCalls;

    public ChatMessage(String role, String content) {
        this(role, content, null, List.of());
    }

    public ChatMessage(String role, String content, String toolCallId, List<ToolCall> toolCalls) {
        this.role = role;
        this.content = content;
        this.toolCallId = toolCallId;
        this.toolCalls = toolCalls == null ? List.of() : toolCalls;
    }

    public static ChatMessage system(String content) {
        return new ChatMessage("system", content);
    }

    public static ChatMessage user(String content) {
        return new ChatMessage("user", content);
    }

    public static ChatMessage assistant(String content) {
        return new ChatMessage("assistant", content);
    }

    public static ChatMessage assistantToolCalls(List<ToolCall> toolCalls) {
        return new ChatMessage("assistant", null, null, toolCalls);
    }

    public static ChatMessage tool(String toolCallId, String content) {
        return new ChatMessage("tool", content, toolCallId, List.of());
    }

    public String getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }

    public String getToolCallId() {
        return toolCallId;
    }

    public List<ToolCall> getToolCalls() {
        return toolCalls;
    }
}
