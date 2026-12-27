package com.dms.faultagent;

import com.dms.faultagent.agent.FaultTroubleshootingAgent;
import com.dms.faultagent.dto.ChatRequestDto;
import com.dms.faultagent.dto.ChatResponseDto;
import com.dms.faultagent.entity.AgentSession;
import com.dms.faultagent.entity.AgentToolTrace;
import com.dms.faultagent.service.ConversationMemoryService;
import com.dms.faultagent.service.ToolTraceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class FaultAgentFlowTest {

    @Autowired
    private FaultTroubleshootingAgent agent;
    @Autowired
    private ToolTraceService traceService;
    @Autowired
    private ConversationMemoryService memoryService;

    @Test
    void troubleshootsWithLedgerHistoryManualsAndCitations() {
        ChatRequestDto request = new ChatRequestDto();
        request.setSessionId("flow-session");
        request.setDeviceCode("SB-2024-0003");
        request.setMessage("开机后显示器无信号");
        ChatResponseDto response = agent.chat(request);

        assertTrue(response.isDemoMode());
        assertFalse(response.isFallback());
        assertTrue(response.getAnswer().contains("SB-2024-0003"));
        assertTrue(response.getAnswer().contains("开机后显示器无信号"));
        assertTrue(response.getAnswer().contains("[手册:"));
        assertTrue(response.getCitations().stream().anyMatch(id -> id.startsWith("lenovo-qitian-m450")));

        List<AgentToolTrace> traces = traceService.listBySession("flow-session");
        assertFalse(traces.isEmpty());
        assertTrue(traces.stream().anyMatch(trace -> "lookup_device".equals(trace.getToolName()) && trace.getSuccess() == 1));
        assertTrue(traces.stream().anyMatch(trace -> "list_repair_history".equals(trace.getToolName())));
        assertTrue(traces.stream().anyMatch(trace -> "retrieve_manuals".equals(trace.getToolName())));
        assertTrue(traces.stream().allMatch(trace -> trace.getDurationMs() != null && trace.getDurationMs() >= 0));
    }

    @Test
    void compressesEarlierTurnsAndPersistsSummary() {
        String sessionId = "memory-session";
        for (int i = 1; i <= 4; i++) {
            ChatRequestDto request = new ChatRequestDto();
            request.setSessionId(sessionId);
            request.setDeviceCode("SB-2024-0003");
            request.setMessage("第" + i + "轮：显示器无信号，请继续排查");
            agent.chat(request);
        }
        AgentSession session = memoryService.session(sessionId);
        assertNotNull(session);
        assertNotNull(session.getSummary());
        assertFalse(session.getSummary().isBlank());
        assertTrue(session.getCompressedUntilSeq() > 0);
        assertTrue(memoryService.allMessages(sessionId).size() > 4);
        assertTrue(memoryService.promptMessages(sessionId).stream()
                .anyMatch(message -> "system".equals(message.getRole()) && message.getContent().contains("摘要")));
    }
}
