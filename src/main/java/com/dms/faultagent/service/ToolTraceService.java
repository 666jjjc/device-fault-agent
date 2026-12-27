package com.dms.faultagent.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.dms.faultagent.entity.AgentToolTrace;
import com.dms.faultagent.mapper.AgentToolTraceMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ToolTraceService {

    private final AgentToolTraceMapper traceMapper;

    public ToolTraceService(AgentToolTraceMapper traceMapper) {
        this.traceMapper = traceMapper;
    }

    public void record(String sessionId, Integer turnSeq, String toolName, String arguments,
                       boolean success, String errorMessage, long durationMs, int attempt) {
        AgentToolTrace trace = new AgentToolTrace();
        trace.setSessionId(sessionId);
        trace.setTurnSeq(turnSeq);
        trace.setToolName(toolName);
        trace.setArguments(arguments);
        trace.setSuccess(success ? 1 : 0);
        trace.setErrorMessage(errorMessage);
        trace.setDurationMs(durationMs);
        trace.setAttempt(attempt);
        trace.setCreateTime(LocalDateTime.now());
        traceMapper.insert(trace);
    }

    public List<AgentToolTrace> listBySession(String sessionId) {
        return traceMapper.selectList(Wrappers.<AgentToolTrace>lambdaQuery()
                .eq(AgentToolTrace::getSessionId, sessionId)
                .orderByAsc(AgentToolTrace::getId));
    }
}
