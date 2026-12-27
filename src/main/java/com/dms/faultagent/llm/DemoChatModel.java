package com.dms.faultagent.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 无付费 Key 时的离线模型：按固定策略发起真实工具调用，再根据工具结果组织带手册引用的回答。
 */
public class DemoChatModel implements ChatModel {

    private static final Pattern DEVICE_CODE = Pattern.compile("SB-\\d{4}-\\d{4}");
    private static final Pattern SOURCE_ID = Pattern.compile("\\[手册:([^]]+)]");

    private final ObjectMapper objectMapper;

    public DemoChatModel(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean demoMode() {
        return true;
    }

    @Override
    public ChatResponse complete(List<ChatMessage> messages, List<ToolDefinition> tools) {
        String conversation = joinConversation(messages);
        String latestUser = latestUser(messages);
        List<String> called = calledTools(messages);

        if (!called.contains("lookup_device")) {
            return ChatResponse.tools(List.of(new ToolCall("call-lookup", "lookup_device", lookupArgs(conversation, latestUser))));
        }
        if (!called.contains("list_repair_history") && extractDeviceId(messages) != null) {
            ObjectNode args = objectMapper.createObjectNode();
            args.put("deviceId", extractDeviceId(messages));
            return ChatResponse.tools(List.of(new ToolCall("call-repair", "list_repair_history", args.toString())));
        }
        if (!called.contains("retrieve_manuals")) {
            ObjectNode args = objectMapper.createObjectNode();
            args.put("query", buildManualQuery(messages, latestUser));
            return ChatResponse.tools(List.of(new ToolCall("call-manual", "retrieve_manuals", args.toString())));
        }
        if (wantsRepair(latestUser) && !called.contains("propose_repair_order") && extractDeviceId(messages) != null) {
            ObjectNode args = objectMapper.createObjectNode();
            args.put("deviceId", extractDeviceId(messages));
            args.put("faultDesc", latestUser);
            args.put("reporter", "现场报修人");
            return ChatResponse.tools(List.of(new ToolCall("call-propose", "propose_repair_order", args.toString())));
        }
        return ChatResponse.text(buildAnswer(messages, latestUser));
    }

    private String lookupArgs(String conversation, String latestUser) {
        ObjectNode args = objectMapper.createObjectNode();
        Matcher matcher = DEVICE_CODE.matcher(conversation);
        if (matcher.find()) {
            args.put("deviceCode", matcher.group());
        } else if (latestUser != null && !latestUser.isBlank()) {
            args.put("keyword", latestUser);
        } else {
            args.put("keyword", conversation);
        }
        return args.toString();
    }

    private String buildManualQuery(List<ChatMessage> messages, String latestUser) {
        StringBuilder query = new StringBuilder(latestUser == null ? "" : latestUser);
        for (ChatMessage message : messages) {
            if ("tool".equals(message.getRole()) && message.getContent() != null) {
                query.append(' ').append(message.getContent());
            }
        }
        return query.toString();
    }

    private String buildAnswer(List<ChatMessage> messages, String latestUser) {
        String lookup = lastToolResult(messages, "lookup_device");
        String repairs = lastToolResult(messages, "list_repair_history");
        String manuals = lastToolResult(messages, "retrieve_manuals");
        String proposal = lastToolResult(messages, "propose_repair_order");

        StringBuilder answer = new StringBuilder();
        answer.append("已根据设备台账、历史维修工单和维修手册完成排查。\n");
        if (lookup != null) {
            answer.append("\n【设备台账】\n").append(lookup).append('\n');
        }
        if (repairs != null) {
            answer.append("\n【历史工单】\n").append(repairs).append('\n');
        }
        answer.append("\n【排查步骤】\n");
        List<String> citations = extractCitations(manuals);
        if (manuals == null || manuals.isBlank() || manuals.contains("没有检索到")) {
            answer.append("手册中没有足够相关的段落，请补充设备编号或故障现象后再查。\n");
        } else {
            answer.append(summarizeManuals(manuals));
            if (!citations.isEmpty()) {
                answer.append("\n引用：");
                for (String citation : citations) {
                    answer.append("[手册:").append(citation).append("] ");
                }
                answer.append('\n');
            }
        }
        if (proposal != null) {
            answer.append("\n【报修提案】\n").append(proposal)
                    .append("\n该提案尚未写入 device_repair，需人工确认后才会生成正式工单。\n");
        } else if (wantsRepair(latestUser)) {
            answer.append("\n未能生成报修提案，请确认设备编号后重试。\n");
        } else {
            answer.append("\n如需报修，请明确说明“提交报修”，助手只会生成待确认提案。\n");
        }
        return answer.toString().trim();
    }

    private String summarizeManuals(String manuals) {
        String[] blocks = manuals.split("(?=来源: )");
        StringBuilder sb = new StringBuilder();
        int step = 1;
        for (String block : blocks) {
            String trimmed = block.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("检索到")) {
                continue;
            }
            String firstLine = trimmed.lines().findFirst().orElse(trimmed);
            sb.append(step++).append(". ").append(firstLine).append('\n');
            trimmed.lines().skip(1).limit(4).forEach(line -> sb.append("   ").append(line).append('\n'));
        }
        return sb.toString();
    }

    private List<String> extractCitations(String manuals) {
        List<String> ids = new ArrayList<>();
        if (manuals == null) {
            return ids;
        }
        Matcher matcher = SOURCE_ID.matcher(manuals);
        while (matcher.find()) {
            if (!ids.contains(matcher.group(1))) {
                ids.add(matcher.group(1));
            }
        }
        return ids;
    }

    private boolean wantsRepair(String text) {
        if (text == null) {
            return false;
        }
        String value = text.toLowerCase(Locale.ROOT);
        return value.contains("报修") || value.contains("提交工单") || value.contains("创建工单") || value.contains("开维修单");
    }

    private List<String> calledTools(List<ChatMessage> messages) {
        List<String> names = new ArrayList<>();
        for (ChatMessage message : messages) {
            for (ToolCall call : message.getToolCalls()) {
                names.add(call.getName());
            }
        }
        return names;
    }

    private Long extractDeviceId(List<ChatMessage> messages) {
        String lookup = lastToolResult(messages, "lookup_device");
        if (lookup == null) {
            return null;
        }
        Matcher matcher = Pattern.compile("deviceId=(\\d+)").matcher(lookup);
        if (matcher.find()) {
            return Long.parseLong(matcher.group(1));
        }
        return null;
    }

    private String lastToolResult(List<ChatMessage> messages, String toolName) {
        String lastCallId = null;
        for (ChatMessage message : messages) {
            for (ToolCall call : message.getToolCalls()) {
                if (toolName.equals(call.getName())) {
                    lastCallId = call.getId();
                }
            }
        }
        if (lastCallId == null) {
            return null;
        }
        for (int i = messages.size() - 1; i >= 0; i--) {
            ChatMessage message = messages.get(i);
            if ("tool".equals(message.getRole()) && lastCallId.equals(message.getToolCallId())) {
                return message.getContent();
            }
        }
        return null;
    }

    private String latestUser(List<ChatMessage> messages) {
        for (int i = messages.size() - 1; i >= 0; i--) {
            if ("user".equals(messages.get(i).getRole())) {
                return messages.get(i).getContent();
            }
        }
        return "";
    }

    private String joinConversation(List<ChatMessage> messages) {
        StringBuilder sb = new StringBuilder();
        for (ChatMessage message : messages) {
            if (message.getContent() != null) {
                sb.append(message.getContent()).append('\n');
            }
        }
        return sb.toString();
    }

    @SuppressWarnings("unused")
    private JsonNode read(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            return objectMapper.createObjectNode();
        }
    }
}
