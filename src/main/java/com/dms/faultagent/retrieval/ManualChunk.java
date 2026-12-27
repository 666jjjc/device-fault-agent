package com.dms.faultagent.retrieval;

public class ManualChunk {

    private final String sourceId;
    private final String manualId;
    private final String manualTitle;
    private final String sectionId;
    private final String sectionTitle;
    private final String appliesTo;
    private final String content;

    public ManualChunk(String sourceId, String manualId, String manualTitle, String sectionId,
                       String sectionTitle, String appliesTo, String content) {
        this.sourceId = sourceId;
        this.manualId = manualId;
        this.manualTitle = manualTitle;
        this.sectionId = sectionId;
        this.sectionTitle = sectionTitle;
        this.appliesTo = appliesTo;
        this.content = content;
    }

    public String getSourceId() {
        return sourceId;
    }

    public String getManualId() {
        return manualId;
    }

    public String getManualTitle() {
        return manualTitle;
    }

    public String getSectionId() {
        return sectionId;
    }

    public String getSectionTitle() {
        return sectionTitle;
    }

    public String getAppliesTo() {
        return appliesTo;
    }

    public String getContent() {
        return content;
    }

    public String citation() {
        return "[手册:" + sourceId + "]";
    }
}
