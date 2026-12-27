package com.dms.faultagent.agent;

import com.dms.faultagent.llm.ToolDefinition;
import com.dms.faultagent.retrieval.Bm25Retriever;
import com.dms.faultagent.retrieval.ManualChunk;
import com.dms.faultagent.retrieval.RetrievedPassage;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RetrieveManualsTool implements AgentTool {

    private final Bm25Retriever retriever;

    public RetrieveManualsTool(Bm25Retriever retriever) {
        this.retriever = retriever;
    }

    @Override
    public String name() {
        return "retrieve_manuals";
    }

    @Override
    public ToolDefinition definition() {
        return new ToolDefinition(
                name(),
                "按故障描述和设备品牌型号检索维修手册段落，返回带来源编号的原文。",
                """
                        {"type":"object","properties":{
                          "query":{"type":"string","description":"故障现象，最好包含品牌、型号和设备名称"}
                        },"required":["query"]}
                        """
        );
    }

    @Override
    public String execute(String sessionId, JsonNode arguments) {
        String query = arguments == null ? "" : arguments.path("query").asText("");
        if (query.isBlank()) {
            throw new IllegalArgumentException("retrieve_manuals 需要 query");
        }
        List<RetrievedPassage> passages = retriever.search(query);
        if (passages.isEmpty()) {
            return "没有检索到相关维修手册段落。";
        }
        return format(passages);
    }

    public static String format(List<RetrievedPassage> passages) {
        StringBuilder sb = new StringBuilder("检索到 " + passages.size() + " 段手册：");
        for (RetrievedPassage passage : passages) {
            ManualChunk chunk = passage.getChunk();
            sb.append("\n来源: ").append(chunk.citation())
                    .append(" 《").append(chunk.getManualTitle()).append("》 / ")
                    .append(chunk.getSectionTitle())
                    .append('\n')
                    .append(chunk.getContent())
                    .append('\n');
        }
        return sb.toString().trim();
    }
}
