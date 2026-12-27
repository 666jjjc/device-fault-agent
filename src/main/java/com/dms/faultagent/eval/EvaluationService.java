package com.dms.faultagent.eval;

import com.dms.faultagent.agent.FaultTroubleshootingAgent;
import com.dms.faultagent.dto.ChatRequestDto;
import com.dms.faultagent.dto.ChatResponseDto;
import com.dms.faultagent.entity.Device;
import com.dms.faultagent.retrieval.Bm25Retriever;
import com.dms.faultagent.retrieval.RetrievedPassage;
import com.dms.faultagent.service.DeviceLedgerService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class EvaluationService {

    private final ObjectMapper objectMapper;
    private final Bm25Retriever retriever;
    private final DeviceLedgerService ledgerService;
    private final FaultTroubleshootingAgent agent;

    public EvaluationService(ObjectMapper objectMapper, Bm25Retriever retriever,
                             DeviceLedgerService ledgerService, FaultTroubleshootingAgent agent) {
        this.objectMapper = objectMapper;
        this.retriever = retriever;
        this.ledgerService = ledgerService;
        this.agent = agent;
    }

    public EvaluationReport run() throws Exception {
        List<EvalCase> cases;
        try (InputStream in = new ClassPathResource("eval/eval-set.json").getInputStream()) {
            cases = objectMapper.readValue(in, new TypeReference<>() {
            });
        }
        int retrievalHits = 0;
        int citationHits = 0;
        EvaluationReport report = new EvaluationReport();
        for (EvalCase evalCase : cases) {
            String retrievalQuery = buildQuery(evalCase);
            List<RetrievedPassage> passages = retriever.search(retrievalQuery);
            boolean retrievalHit = passages.stream()
                    .map(passage -> passage.getChunk().getSourceId())
                    .anyMatch(evalCase.getExpectedSourceIds()::contains);
            if (retrievalHit) {
                retrievalHits++;
            }

            ChatRequestDto request = new ChatRequestDto();
            request.setSessionId("eval-" + evalCase.getId() + "-" + UUID.randomUUID());
            request.setDeviceCode(evalCase.getDeviceCode());
            request.setMessage(evalCase.getQuery());
            ChatResponseDto response = agent.chat(request);
            boolean citationHit = evalCase.getExpectedSourceIds().stream()
                    .anyMatch(sourceId -> response.getAnswer() != null && response.getAnswer().contains(sourceId)
                            || response.getCitations().contains(sourceId));
            if (citationHit) {
                citationHits++;
            }
            report.getDetails().add(evalCase.getId()
                    + " retrieval=" + retrievalHit
                    + " citation=" + citationHit
                    + " sources=" + passages.stream().map(p -> p.getChunk().getSourceId()).toList());
        }
        report.setTotal(cases.size());
        report.setRetrievalHits(retrievalHits);
        report.setCitationHits(citationHits);
        report.setRetrievalHitRate(cases.isEmpty() ? 0 : (double) retrievalHits / cases.size());
        report.setCitationHitRate(cases.isEmpty() ? 0 : (double) citationHits / cases.size());
        return report;
    }

    public String format(EvaluationReport report) {
        return String.format(Locale.ROOT,
                "cases=%d%nretrieval_hits=%d%nretrieval_hit_rate=%.4f%ncitation_hits=%d%ncitation_hit_rate=%.4f%n",
                report.getTotal(),
                report.getRetrievalHits(),
                report.getRetrievalHitRate(),
                report.getCitationHits(),
                report.getCitationHitRate());
    }

    private String buildQuery(EvalCase evalCase) {
        StringBuilder query = new StringBuilder(evalCase.getQuery());
        if (evalCase.getDeviceCode() != null) {
            Device device = ledgerService.findByCode(evalCase.getDeviceCode());
            if (device != null) {
                query.append(' ').append(device.getDeviceName())
                        .append(' ').append(device.getBrand())
                        .append(' ').append(device.getModel())
                        .append(' ').append(device.getCategoryName());
            }
        }
        return query.toString();
    }
}
