package com.dms.faultagent.eval;

import com.dms.faultagent.FaultAgentApplication;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 实际跑评测集，打印本次测得的检索命中率与引用命中率。
 */
public class EvaluationMain {

    public static void main(String[] args) throws Exception {
        SpringApplication application = new SpringApplication(FaultAgentApplication.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        try (ConfigurableApplicationContext context = application.run("--spring.profiles.active=eval")) {
            EvaluationService evaluationService = context.getBean(EvaluationService.class);
            EvaluationReport report = evaluationService.run();
            String text = evaluationService.format(report);
            System.out.print(text);
            report.getDetails().forEach(System.out::println);
            Path out = Path.of("eval/last-run.json");
            Files.createDirectories(out.getParent());
            ObjectMapper mapper = context.getBean(ObjectMapper.class);
            Files.writeString(out, mapper.writerWithDefaultPrettyPrinter().writeValueAsString(report), StandardCharsets.UTF_8);
        }
    }
}
