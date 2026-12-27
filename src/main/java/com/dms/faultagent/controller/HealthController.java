package com.dms.faultagent.controller;

import com.dms.faultagent.common.ApiResult;
import com.dms.faultagent.llm.ChatModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {

    private final ChatModel chatModel;

    public HealthController(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @GetMapping("/api/health")
    public ApiResult<Map<String, Object>> health() {
        return ApiResult.ok(Map.of(
                "status", "UP",
                "demoMode", chatModel.demoMode()
        ));
    }
}
