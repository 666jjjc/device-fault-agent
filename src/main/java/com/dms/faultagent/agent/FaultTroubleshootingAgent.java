package com.dms.faultagent.agent;

import com.dms.faultagent.config.AgentProperties;
import com.dms.faultagent.dto.ChatRequestDto;
import com.dms.faultagent.dto.ChatResponseDto;
import com.dms.faultagent.entity.AgentRepairProposal;
import com.dms.faultagent.entity.AgentSession;
import com.dms.faultagent.entity.Device;
import com.dms.faultagent.llm.ChatMessage;
import com.dms.faultagent.llm.ChatModel;
import com.dms.faultagent.llm.ChatResponse;
import com.dms.faultagent.llm.ModelCallException;
import com.dms.faultagent.llm.ToolCall;
import com.dms.faultagent.retrieval.Bm25Retriever;
import com.dms.faultagent.retrieval.ManualChunk;
import com.dms.faultagent.retrieval.RetrievedPassage;
import com.dms.faultagent.service.ConversationMemoryService;
import com.dms.faultagent.service.DeviceLedgerService;
import com.dms.faultagent.service.RepairProposalService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class FaultTroubleshootingAgent {

    private static final Pattern CITATION = Pattern.compile("\\[手册:([^]]+)]");

    private static final String SYSTEM_PROMPT = """
            你是设备故障排查助手，对接已有设备管理系统。
            工作顺序：
            1. 用 lookup_device 查询 device 台账，必要时结合 device_category；
            2. 用 list_repair_history 查询该设备在 device_repair 中的历史工单；
            3. 用 retrieve_manuals 检索维修手册，回答中必须引用手册来源，格式为 [手册:手册编号#章节]；
            4. 只有用户明确要求报修时，才调用 propose_repair_order。该工具只生成待确认提案，禁止声称已经写入正式工单。
            工具失败时根据返回的错误调整参数或改用其他工具，不要编造台账数据。
            使用简体中文，给出可执行的排查步骤。
            """;

    private final ChatModel chatModel;
    private final ToolRegistry toolRegistry;
    private final ToolExecutor toolExecutor;
    private final ConversationMemoryService memoryService;
    private final RepairProposalService proposalService;
    private final DeviceLedgerService ledgerService;
    private final Bm25Retriever retriever;
    private final AgentProperties properties;

    public FaultTroubleshootingAgent(ChatModel chatModel, ToolRegistry toolRegistry, ToolExecutor toolExecutor,
                                     ConversationMemoryService memoryService, RepairProposalService proposalService,
                                     DeviceLedgerService ledgerService, Bm25Retriever retriever,
                                     AgentProperties properties) {
        this.chatModel = chatModel;
        this.toolRegistry = toolRegistry;
        this.toolExecutor = toolExecutor;
        this.memoryService = memoryService;
        this.proposalService = proposalService;
        this.ledgerService = ledgerService;
        this.retriever = retriever;
        this.properties = properties;
    }

    public ChatResponseDto chat(ChatRequestDto request) {
        String sessionId = (request.getSessionId() == null || request.getSessionId().isBlank())
                ? UUID.randomUUID().toString()
                : request.getSessionId().trim();
        String userText = composeUserText(request);
        memoryService.append(sessionId, "user", userText);

        List<RetrievedPassage> fallbackPassages = retriever.search(buildRetrievalQuery(request, userText));
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(ChatMessage.system(SYSTEM_PROMPT));
        messages.addAll(memoryService.promptMessages(sessionId));

        int maxSteps = properties.getAgent().getMaxSteps();
        int steps = 0;
        String answer = null;
        boolean fallback = false;
        try {
            while (steps < maxSteps) {
                steps++;
                ChatResponse response = chatModel.complete(messages, toolRegistry.definitions());
                if (response.hasToolCalls()) {
                    messages.add(ChatMessage.assistantToolCalls(response.getToolCalls()));
                    int turnSeq = memoryService.currentSeq(sessionId);
                    for (ToolCall call : response.getToolCalls()) {
                        String result = toolExecutor.execute(sessionId, turnSeq, call.getName(), call.getArgumentsJson());
                        messages.add(ChatMessage.tool(call.getId(), result));
                    }
                    continue;
                }
                answer = response.getContent();
                break;
            }
            if (answer == null || answer.isBlank()) {
                fallback = true;
                answer = fallbackAnswer("已达到最大推理步数 " + maxSteps + "，改为返回检索到的手册原文。", fallbackPassages);
            }
        } catch (ModelCallException e) {
            fallback = true;
            answer = fallbackAnswer("模型调用失败（" + e.getMessage() + "），改为返回检索到的手册原文。", fallbackPassages);
        } catch (RuntimeException e) {
            fallback = true;
            answer = fallbackAnswer("模型调用异常（" + e.getMessage() + "），改为返回检索到的手册原文。", fallbackPassages);
        }

        memoryService.append(sessionId, "assistant", answer);
        AgentSession session = memoryService.session(sessionId);

        ChatResponseDto dto = new ChatResponseDto();
        dto.setSessionId(sessionId);
        dto.setAnswer(answer);
        dto.setFallback(fallback);
        dto.setDemoMode(chatModel.demoMode());
        dto.setSteps(steps);
        dto.setCitations(extractCitations(answer, fallbackPassages, fallback));
        dto.setPendingProposalId(latestPendingProposal(sessionId));
        dto.setMemorySummary(session == null ? null : session.getSummary());
        return dto;
    }

    private String composeUserText(ChatRequestDto request) {
        StringBuilder sb = new StringBuilder(request.getMessage().trim());
        if (request.getDeviceCode() != null && !request.getDeviceCode().isBlank()) {
            sb.append("\n设备编号：").append(request.getDeviceCode().trim());
        }
        if (request.getDeviceName() != null && !request.getDeviceName().isBlank()) {
            sb.append("\n设备名称：").append(request.getDeviceName().trim());
        }
        if (request.getReporter() != null && !request.getReporter().isBlank()) {
            sb.append("\n报修人：").append(request.getReporter().trim());
        }
        return sb.toString();
    }

    private String buildRetrievalQuery(ChatRequestDto request, String userText) {
        StringBuilder query = new StringBuilder(userText);
        if (request.getDeviceCode() != null && !request.getDeviceCode().isBlank()) {
            Device device = ledgerService.findByCode(request.getDeviceCode());
            if (device != null) {
                query.append(' ').append(device.getDeviceName())
                        .append(' ').append(device.getBrand())
                        .append(' ').append(device.getModel())
                        .append(' ').append(device.getCategoryName());
            }
        }
        return query.toString();
    }

    private String fallbackAnswer(String reason, List<RetrievedPassage> passages) {
        StringBuilder sb = new StringBuilder(reason).append('\n');
        if (passages == null || passages.isEmpty()) {
            sb.append("当前没有检索到可用的维修手册段落。");
            return sb.toString();
        }
        sb.append(RetrieveManualsTool.format(passages));
        return sb.toString();
    }

    private List<String> extractCitations(String answer, List<RetrievedPassage> passages, boolean fallback) {
        List<String> citations = new ArrayList<>();
        if (answer != null) {
            Matcher matcher = CITATION.matcher(answer);
            while (matcher.find()) {
                if (!citations.contains(matcher.group(1))) {
                    citations.add(matcher.group(1));
                }
            }
        }
        if (citations.isEmpty() && fallback && passages != null) {
            for (RetrievedPassage passage : passages) {
                ManualChunk chunk = passage.getChunk();
                citations.add(chunk.getSourceId());
            }
        }
        return citations;
    }

    private Long latestPendingProposal(String sessionId) {
        List<AgentRepairProposal> proposals = proposalService.listBySession(sessionId);
        for (AgentRepairProposal proposal : proposals) {
            if (proposal.getStatus() != null && proposal.getStatus() == 0) {
                return proposal.getId();
            }
        }
        return null;
    }
}
