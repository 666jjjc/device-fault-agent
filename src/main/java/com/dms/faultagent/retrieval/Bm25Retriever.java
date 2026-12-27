package com.dms.faultagent.retrieval;

import com.dms.faultagent.config.AgentProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 对维修手册段落做 BM25 检索。查询会拼接设备品牌、型号和故障描述，避免只靠关键词撞库。
 */
@Component
public class Bm25Retriever {

    private static final double K1 = 1.2;
    private static final double B = 0.75;

    private final ManualLibrary library;
    private final AgentProperties properties;

    public Bm25Retriever(ManualLibrary library, AgentProperties properties) {
        this.library = library;
        this.properties = properties;
    }

    public List<RetrievedPassage> search(String query) {
        return search(query, properties.getRetrieval().getTopK());
    }

    public List<RetrievedPassage> search(String query, int topK) {
        List<ManualChunk> chunks = library.chunks();
        List<List<String>> docs = new ArrayList<>();
        double avgLen = 0;
        Map<String, Integer> df = new HashMap<>();
        for (ManualChunk chunk : chunks) {
            List<String> tokens = TextTokenizer.tokenize(documentText(chunk));
            docs.add(tokens);
            avgLen += tokens.size();
            tokens.stream().distinct().forEach(token -> df.merge(token, 1, Integer::sum));
        }
        avgLen = chunks.isEmpty() ? 1 : avgLen / chunks.size();
        List<String> queryTokens = TextTokenizer.tokenize(query);
        int n = chunks.size();
        List<RetrievedPassage> scored = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            double score = score(queryTokens, docs.get(i), df, n, avgLen);
            if (score > 0) {
                scored.add(new RetrievedPassage(chunks.get(i), score));
            }
        }
        scored.sort(Comparator.comparingDouble(RetrievedPassage::getScore).reversed());
        if (scored.size() > topK) {
            return new ArrayList<>(scored.subList(0, topK));
        }
        return scored;
    }

    private static String documentText(ManualChunk chunk) {
        return chunk.getManualTitle() + " " + chunk.getAppliesTo() + " " + chunk.getSectionTitle() + " " + chunk.getContent();
    }

    private static double score(List<String> queryTokens, List<String> docTokens,
                                Map<String, Integer> df, int n, double avgLen) {
        Map<String, Integer> tf = new HashMap<>();
        for (String token : docTokens) {
            tf.merge(token, 1, Integer::sum);
        }
        double score = 0;
        int docLen = Math.max(docTokens.size(), 1);
        for (String token : queryTokens) {
            int freq = tf.getOrDefault(token, 0);
            if (freq == 0) {
                continue;
            }
            int docFreq = df.getOrDefault(token, 0);
            double idf = Math.log(1 + (n - docFreq + 0.5) / (docFreq + 0.5));
            double denom = freq + K1 * (1 - B + B * docLen / avgLen);
            score += idf * (freq * (K1 + 1) / denom);
        }
        return score;
    }
}
