package com.dms.faultagent;

import com.dms.faultagent.agent.FaultTroubleshootingAgent;
import com.dms.faultagent.dto.ChatRequestDto;
import com.dms.faultagent.dto.ChatResponseDto;
import com.dms.faultagent.entity.AgentToolTrace;
import com.dms.faultagent.llm.ChatModel;
import com.dms.faultagent.llm.ChatResponse;
import com.dms.faultagent.llm.ModelCallException;
import com.dms.faultagent.llm.ToolCall;
import com.dms.faultagent.service.ToolTraceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class AgentGuardrailTest {

    @MockBean
    private ChatModel chatModel;

    @Autowired
    private FaultTroubleshootingAgent agent;
    @Autowired
    private ToolTraceService traceService;

    @Test
    void toolFailureIsReturnedToModelAndRetried() {
        when(chatModel.demoMode()).thenReturn(true);
        when(chatModel.complete(any(), any()))
                .thenReturn(ChatResponse.tools(List.of(new ToolCall("c1", "lookup_device", "{}"))))
                .thenAnswer(invocation -> {
                    List<?> messages = invocation.getArgument(0);
                    boolean sawError = messages.stream().anyMatch(item -> item.toString().contains("工具执行失败")
                            || (item instanceof com.dms.faultagent.llm.ChatMessage message
                            && message.getContent() != null
                            && message.getContent().contains("工具执行失败")));
                    if (!sawError) {
                        throw new AssertionError("模型没有收到工具失败信息");
                    }
                    return ChatResponse.text("已收到工具错误，改为根据手册继续说明。[手册:lenovo-qitian-m450#no-display]");
                });

        ChatRequestDto request = new ChatRequestDto();
        request.setSessionId("tool-fail-session");
        request.setMessage("SB-2024-0003 显示器无信号");
        ChatResponseDto response = agent.chat(request);

        assertTrue(response.getAnswer().contains("工具错误"));
        List<AgentToolTrace> traces = traceService.listBySession("tool-fail-session");
        assertFalse(traces.isEmpty());
        assertTrue(traces.stream().allMatch(trace -> trace.getSuccess() == 0));
        assertTrue(traces.size() >= 3);
        assertTrue(traces.stream().anyMatch(trace -> trace.getErrorMessage() != null && trace.getErrorMessage().contains("lookup_device")));
    }

    @Test
    void stopsAtMaxSteps() {
        when(chatModel.demoMode()).thenReturn(true);
        when(chatModel.complete(any(), any()))
                .thenReturn(ChatResponse.tools(List.of(
                        new ToolCall("loop", "lookup_device", "{\"deviceCode\":\"SB-2024-0003\"}"))));

        ChatRequestDto request = new ChatRequestDto();
        request.setSessionId("max-step-session");
        request.setDeviceCode("SB-2024-0003");
        request.setMessage("显示器无信号");
        ChatResponseDto response = agent.chat(request);

        assertTrue(response.isFallback());
        assertTrue(response.getAnswer().contains("最大推理步数"));
        assertTrue(response.getSteps() <= 6);
        assertTrue(traceService.listBySession("max-step-session").size() <= 6);
    }

    @Test
    void fallsBackToManualPassagesWhenModelFails() {
        when(chatModel.demoMode()).thenReturn(false);
        when(chatModel.complete(any(), any())).thenThrow(new ModelCallException("timeout"));

        ChatRequestDto request = new ChatRequestDto();
        request.setSessionId("fallback-session");
        request.setDeviceCode("SB-2024-0003");
        request.setMessage("开机后显示器无信号");
        ChatResponseDto response = agent.chat(request);

        assertTrue(response.isFallback());
        assertTrue(response.getAnswer().contains("手册"));
        assertTrue(response.getAnswer().contains("lenovo-qitian-m450")
                || response.getCitations().stream().anyMatch(id -> id.contains("lenovo-qitian-m450")));
    }
}
