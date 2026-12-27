package com.dms.faultagent.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fault-agent")
public class AgentProperties {

    private final Llm llm = new Llm();
    private final Agent agent = new Agent();
    private final Retrieval retrieval = new Retrieval();

    public Llm getLlm() {
        return llm;
    }

    public Agent getAgent() {
        return agent;
    }

    public Retrieval getRetrieval() {
        return retrieval;
    }

    public static class Llm {
        private String apiKey = "";
        private String baseUrl = "https://api.deepseek.com";
        private String model = "deepseek-chat";
        private int timeoutMs = 15000;
        private double temperature = 0.2;

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public int getTimeoutMs() {
            return timeoutMs;
        }

        public void setTimeoutMs(int timeoutMs) {
            this.timeoutMs = timeoutMs;
        }

        public double getTemperature() {
            return temperature;
        }

        public void setTemperature(double temperature) {
            this.temperature = temperature;
        }

        public boolean keyConfigured() {
            if (apiKey == null) {
                return false;
            }
            String key = apiKey.trim();
            return key.length() >= 20 && !key.contains("your-") && !key.contains("替换");
        }
    }

    public static class Agent {
        private int maxSteps = 8;
        private int toolMaxRetries = 2;
        private int memoryCompressThreshold = 8;
        private int memoryKeepMessages = 4;

        public int getMaxSteps() {
            return maxSteps;
        }

        public void setMaxSteps(int maxSteps) {
            this.maxSteps = maxSteps;
        }

        public int getToolMaxRetries() {
            return toolMaxRetries;
        }

        public void setToolMaxRetries(int toolMaxRetries) {
            this.toolMaxRetries = toolMaxRetries;
        }

        public int getMemoryCompressThreshold() {
            return memoryCompressThreshold;
        }

        public void setMemoryCompressThreshold(int memoryCompressThreshold) {
            this.memoryCompressThreshold = memoryCompressThreshold;
        }

        public int getMemoryKeepMessages() {
            return memoryKeepMessages;
        }

        public void setMemoryKeepMessages(int memoryKeepMessages) {
            this.memoryKeepMessages = memoryKeepMessages;
        }
    }

    public static class Retrieval {
        private int topK = 4;

        public int getTopK() {
            return topK;
        }

        public void setTopK(int topK) {
            this.topK = topK;
        }
    }
}
