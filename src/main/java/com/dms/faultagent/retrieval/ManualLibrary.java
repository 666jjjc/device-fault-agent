package com.dms.faultagent.retrieval;

import jakarta.annotation.PostConstruct;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ManualLibrary {

    private static final Pattern SECTION = Pattern.compile("^## \\[([a-z0-9\\-]+)]\\s*(.+)$");

    private final List<ManualChunk> chunks = new ArrayList<>();

    @PostConstruct
    public void load() throws IOException {
        chunks.clear();
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources("classpath:manuals/*.md");
        for (Resource resource : resources) {
            String markdown = resource.getContentAsString(StandardCharsets.UTF_8);
            chunks.addAll(parse(markdown));
        }
        if (chunks.isEmpty()) {
            throw new IllegalStateException("未加载到任何维修手册段落");
        }
    }

    public List<ManualChunk> chunks() {
        return List.copyOf(chunks);
    }

    static List<ManualChunk> parse(String markdown) {
        String[] lines = markdown.split("\\R");
        String title = "";
        String manualId = "";
        String appliesTo = "";
        String sectionId = null;
        String sectionTitle = null;
        StringBuilder body = new StringBuilder();
        List<ManualChunk> parsed = new ArrayList<>();

        for (String line : lines) {
            if (line.startsWith("# ")) {
                title = line.substring(2).trim();
                continue;
            }
            if (line.startsWith("manual-id:")) {
                manualId = line.substring("manual-id:".length()).trim();
                continue;
            }
            if (line.startsWith("applies-to:")) {
                appliesTo = line.substring("applies-to:".length()).trim();
                continue;
            }
            Matcher matcher = SECTION.matcher(line);
            if (matcher.matches()) {
                flush(parsed, manualId, title, sectionId, sectionTitle, appliesTo, body);
                sectionId = matcher.group(1);
                sectionTitle = matcher.group(2).trim();
                body.setLength(0);
                continue;
            }
            if (sectionId != null) {
                body.append(line).append('\n');
            }
        }
        flush(parsed, manualId, title, sectionId, sectionTitle, appliesTo, body);
        return parsed;
    }

    private static void flush(List<ManualChunk> parsed, String manualId, String title, String sectionId,
                              String sectionTitle, String appliesTo, StringBuilder body) {
        if (sectionId == null || manualId.isBlank()) {
            return;
        }
        String content = body.toString().trim();
        parsed.add(new ManualChunk(
                manualId + "#" + sectionId,
                manualId,
                title,
                sectionId,
                sectionTitle,
                appliesTo,
                content
        ));
    }
}
