package com.dms.faultagent.retrieval;

public class RetrievedPassage {

    private final ManualChunk chunk;
    private final double score;

    public RetrievedPassage(ManualChunk chunk, double score) {
        this.chunk = chunk;
        this.score = score;
    }

    public ManualChunk getChunk() {
        return chunk;
    }

    public double getScore() {
        return score;
    }
}
