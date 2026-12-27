package com.dms.faultagent.config;

import com.dms.faultagent.llm.ChatModel;
import com.dms.faultagent.llm.DemoChatModel;
import com.dms.faultagent.llm.OpenAiCompatibleChatModel;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatModelConfig {

    @Bean
    public ChatModel chatModel(AgentProperties properties, ObjectMapper objectMapper) {
        if (properties.getLlm().keyConfigured()) {
            return new OpenAiCompatibleChatModel(properties, objectMapper);
        }
        return new DemoChatModel(objectMapper);
    }
}
