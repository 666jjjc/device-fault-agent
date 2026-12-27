package com.dms.faultagent.dto;

import java.util.ArrayList;
import java.util.List;

public class ChatResponseDto {

    private String sessionId;
    private String answer;
    private boolean fallback;
    private boolean demoMode;
    private int steps;
    private List<String> citations = new ArrayList<>();
    private Long pendingProposalId;
    private String memorySummary;

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public boolean isFallback() {
        return fallback;
    }

    public void setFallback(boolean fallback) {
        this.fallback = fallback;
    }

    public boolean isDemoMode() {
        return demoMode;
    }

    public void setDemoMode(boolean demoMode) {
        this.demoMode = demoMode;
    }

    public int getSteps() {
        return steps;
    }

    public void setSteps(int steps) {
        this.steps = steps;
    }

    public List<String> getCitations() {
        return citations;
    }

    public void setCitations(List<String> citations) {
        this.citations = citations;
    }

    public Long getPendingProposalId() {
        return pendingProposalId;
    }

    public void setPendingProposalId(Long pendingProposalId) {
        this.pendingProposalId = pendingProposalId;
    }

    public String getMemorySummary() {
        return memorySummary;
    }

    public void setMemorySummary(String memorySummary) {
        this.memorySummary = memorySummary;
    }
}
