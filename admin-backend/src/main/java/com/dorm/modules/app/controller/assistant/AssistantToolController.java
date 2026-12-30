package com.dorm.modules.app.controller.assistant;

import com.dorm.common.response.Result;
import com.dorm.modules.app.security.AssistantPrincipal;
import com.dorm.modules.app.service.assistant.AssistantToolService;
import com.dorm.modules.app.web.AppWeb;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Hidden
@RestController
@RequestMapping("/internal/ai/assistant/tools")
public class AssistantToolController {
    private final AssistantToolService service;
    public AssistantToolController(AssistantToolService service) { this.service=service; }
    @PostMapping("/{toolName}")
    public Result<?> execute(@PathVariable(name="toolName") String toolName,@RequestBody JsonNode input,
            @AuthenticationPrincipal AssistantPrincipal principal,HttpServletRequest request) {
        return Result.ok(service.execute(toolName,input,principal),AppWeb.trace(request));
    }
}
