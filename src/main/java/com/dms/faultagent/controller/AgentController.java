package com.dms.faultagent.controller;

import com.dms.faultagent.agent.FaultTroubleshootingAgent;
import com.dms.faultagent.common.ApiResult;
import com.dms.faultagent.dto.ChatRequestDto;
import com.dms.faultagent.dto.ChatResponseDto;
import com.dms.faultagent.entity.AgentMessage;
import com.dms.faultagent.entity.AgentSession;
import com.dms.faultagent.entity.AgentToolTrace;
import com.dms.faultagent.service.ConversationMemoryService;
import com.dms.faultagent.service.ToolTraceService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final FaultTroubleshootingAgent agent;
    private final ConversationMemoryService memoryService;
    private final ToolTraceService traceService;

    public AgentController(FaultTroubleshootingAgent agent, ConversationMemoryService memoryService,
                           ToolTraceService traceService) {
        this.agent = agent;
        this.memoryService = memoryService;
        this.traceService = traceService;
    }

    @PostMapping("/chat")
    public ApiResult<ChatResponseDto> chat(@Valid @RequestBody ChatRequestDto request) {
        return ApiResult.ok(agent.chat(request));
    }

    @GetMapping("/sessions/{sessionId}")
    public ApiResult<Map<String, Object>> session(@PathVariable String sessionId) {
        AgentSession session = memoryService.session(sessionId);
        List<AgentMessage> messages = memoryService.allMessages(sessionId);
        Map<String, Object> data = new HashMap<>();
        data.put("session", session);
        data.put("messages", messages);
        return ApiResult.ok(data);
    }

    @GetMapping("/sessions/{sessionId}/traces")
    public ApiResult<List<AgentToolTrace>> traces(@PathVariable String sessionId) {
        return ApiResult.ok(traceService.listBySession(sessionId));
    }
}
