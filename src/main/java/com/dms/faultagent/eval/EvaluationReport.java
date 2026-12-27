package com.dms.faultagent.eval;

import java.util.ArrayList;
import java.util.List;

public class EvaluationReport {

    private int total;
    private int retrievalHits;
    private int citationHits;
    private double retrievalHitRate;
    private double citationHitRate;
    private List<String> details = new ArrayList<>();

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getRetrievalHits() {
        return retrievalHits;
    }

    public void setRetrievalHits(int retrievalHits) {
        this.retrievalHits = retrievalHits;
    }

    public int getCitationHits() {
        return citationHits;
    }

    public void setCitationHits(int citationHits) {
        this.citationHits = citationHits;
    }

    public double getRetrievalHitRate() {
        return retrievalHitRate;
    }

    public void setRetrievalHitRate(double retrievalHitRate) {
        this.retrievalHitRate = retrievalHitRate;
    }

    public double getCitationHitRate() {
        return citationHitRate;
    }

    public void setCitationHitRate(double citationHitRate) {
        this.citationHitRate = citationHitRate;
    }

    public List<String> getDetails() {
        return details;
    }

    public void setDetails(List<String> details) {
        this.details = details;
    }
}
