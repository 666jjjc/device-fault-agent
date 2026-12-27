package com.dms.faultagent.llm;

import java.util.List;

public interface ChatModel {

    ChatResponse complete(List<ChatMessage> messages, List<ToolDefinition> tools);

    boolean demoMode();
}
