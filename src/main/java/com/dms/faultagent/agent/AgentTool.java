package com.dms.faultagent.agent;

import com.dms.faultagent.llm.ToolDefinition;
import com.fasterxml.jackson.databind.JsonNode;

public interface AgentTool {

    String name();

    ToolDefinition definition();

    String execute(String sessionId, JsonNode arguments) throws Exception;
}
