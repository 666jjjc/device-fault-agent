package com.dms.faultagent;

import com.dms.faultagent.retrieval.Bm25Retriever;
import com.dms.faultagent.retrieval.RetrievedPassage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class Bm25RetrieverTest {

    @Autowired
    private Bm25Retriever retriever;

    @Test
    void retrievesLenovoNoDisplaySection() {
        List<RetrievedPassage> passages = retriever.search("联想 启天M450 教学台式计算机 开机后显示器无信号");
        assertFalse(passages.isEmpty());
        assertTrue(passages.stream().anyMatch(p -> "lenovo-qitian-m450#no-display".equals(p.getChunk().getSourceId())));
    }
}
