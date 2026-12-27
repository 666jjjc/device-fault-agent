package com.dms.faultagent.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.dms.faultagent.config.AgentProperties;
import com.dms.faultagent.entity.AgentMessage;
import com.dms.faultagent.entity.AgentSession;
import com.dms.faultagent.llm.ChatMessage;
import com.dms.faultagent.mapper.AgentMessageMapper;
import com.dms.faultagent.mapper.AgentSessionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 多轮记忆：超过阈值后把早期对话压缩成摘要，最近若干条原文保留。摘要和原文都落库。
 */
@Service
public class ConversationMemoryService {

    private final AgentSessionMapper sessionMapper;
    private final AgentMessageMapper messageMapper;
    private final AgentProperties properties;

    public ConversationMemoryService(AgentSessionMapper sessionMapper, AgentMessageMapper messageMapper,
                                     AgentProperties properties) {
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.properties = properties;
    }

    @Transactional
    public AgentSession getOrCreate(String sessionId) {
        AgentSession session = sessionMapper.selectById(sessionId);
        if (session != null) {
            return session;
        }
        session = new AgentSession();
        session.setId(sessionId);
        session.setSummary(null);
        session.setCompressedUntilSeq(0);
        session.setCreateTime(LocalDateTime.now());
        session.setUpdateTime(LocalDateTime.now());
        sessionMapper.insert(session);
        return session;
    }

    @Transactional
    public AgentMessage append(String sessionId, String role, String content) {
        getOrCreate(sessionId);
        int nextSeq = nextSeq(sessionId);
        AgentMessage message = new AgentMessage();
        message.setSessionId(sessionId);
        message.setSeq(nextSeq);
        message.setRole(role);
        message.setContent(content);
        message.setCreateTime(LocalDateTime.now());
        messageMapper.insert(message);
        compressIfNeeded(sessionId);
        return message;
    }

    public List<ChatMessage> promptMessages(String sessionId) {
        AgentSession session = getOrCreate(sessionId);
        List<ChatMessage> messages = new ArrayList<>();
        if (session.getSummary() != null && !session.getSummary().isBlank()) {
            messages.add(ChatMessage.system("以下是更早对话的摘要，请据此理解上下文：\n" + session.getSummary()));
        }
        int compressedUntil = session.getCompressedUntilSeq() == null ? 0 : session.getCompressedUntilSeq();
        List<AgentMessage> recent = messageMapper.selectList(Wrappers.<AgentMessage>lambdaQuery()
                .eq(AgentMessage::getSessionId, sessionId)
                .gt(AgentMessage::getSeq, compressedUntil)
                .orderByAsc(AgentMessage::getSeq));
        for (AgentMessage message : recent) {
            messages.add(new ChatMessage(message.getRole(), message.getContent()));
        }
        return messages;
    }

    public List<AgentMessage> allMessages(String sessionId) {
        return messageMapper.selectList(Wrappers.<AgentMessage>lambdaQuery()
                .eq(AgentMessage::getSessionId, sessionId)
                .orderByAsc(AgentMessage::getSeq));
    }

    public AgentSession session(String sessionId) {
        return sessionMapper.selectById(sessionId);
    }

    public int currentSeq(String sessionId) {
        return nextSeq(sessionId) - 1;
    }

    private void compressIfNeeded(String sessionId) {
        List<AgentMessage> all = allMessages(sessionId);
        int threshold = properties.getAgent().getMemoryCompressThreshold();
        int keep = properties.getAgent().getMemoryKeepMessages();
        if (all.size() <= threshold) {
            return;
        }
        int compressCount = all.size() - keep;
        if (compressCount <= 0) {
            return;
        }
        AgentSession session = sessionMapper.selectById(sessionId);
        int already = session.getCompressedUntilSeq() == null ? 0 : session.getCompressedUntilSeq();
        StringBuilder summary = new StringBuilder();
        if (session.getSummary() != null && !session.getSummary().isBlank()) {
            summary.append(session.getSummary()).append('\n');
        }
        int newUntil = already;
        for (AgentMessage message : all) {
            if (message.getSeq() <= already) {
                continue;
            }
            if (message.getSeq() > compressCount) {
                break;
            }
            summary.append(roleLabel(message.getRole())).append("：")
                    .append(abbreviate(message.getContent(), 180))
                    .append('\n');
            newUntil = message.getSeq();
        }
        session.setSummary(summary.toString().trim());
        session.setCompressedUntilSeq(newUntil);
        session.setUpdateTime(LocalDateTime.now());
        sessionMapper.updateById(session);
    }

    private int nextSeq(String sessionId) {
        List<AgentMessage> last = messageMapper.selectList(Wrappers.<AgentMessage>lambdaQuery()
                .eq(AgentMessage::getSessionId, sessionId)
                .orderByDesc(AgentMessage::getSeq)
                .last("LIMIT 1"));
        if (last.isEmpty()) {
            return 1;
        }
        return last.getFirst().getSeq() + 1;
    }

    private static String roleLabel(String role) {
        return "user".equals(role) ? "用户" : "助手";
    }

    private static String abbreviate(String content, int max) {
        if (content == null) {
            return "";
        }
        String compact = content.replace('\n', ' ').trim();
        return compact.length() <= max ? compact : compact.substring(0, max) + "…";
    }
}
