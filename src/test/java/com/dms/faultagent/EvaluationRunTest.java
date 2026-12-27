package com.dms.faultagent;

import com.dms.faultagent.eval.EvaluationReport;
import com.dms.faultagent.eval.EvaluationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class EvaluationRunTest {

    @Autowired
    private EvaluationService evaluationService;

    @Test
    void evaluationActuallyRunsAndReportsMeasuredRates() throws Exception {
        EvaluationReport report = evaluationService.run();
        assertEquals(10, report.getTotal());
        assertTrue(report.getRetrievalHitRate() >= 0 && report.getRetrievalHitRate() <= 1);
        assertTrue(report.getCitationHitRate() >= 0 && report.getCitationHitRate() <= 1);
        System.out.println(evaluationService.format(report));
        report.getDetails().forEach(System.out::println);
    }
}
