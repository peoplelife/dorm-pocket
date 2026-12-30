package com.dorm.modules.app.controller.assistant;

import com.dorm.common.response.Result;
import com.dorm.modules.app.dto.assistant.AppAssistantDtos;
import com.dorm.modules.app.security.AppIdentity;
import com.dorm.modules.app.service.assistant.*;
import com.dorm.modules.app.web.AppWeb;
import com.dorm.business.shop.service.ShopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
@RequestMapping("/v1/app/assistant")
@Tag(name="App导购助手")
public class AppAssistantController {
    private final AppAssistantService service;
    private final AssistantObservability observations;
    public AppAssistantController(AppAssistantService service,AssistantObservability observations) { this.service=service;this.observations=observations; }
    @PostMapping("/messages")
    @Operation(summary="AIG01 发送本人导购消息，返回完整回复")
    public Result<AppAssistantDtos.Message> message(@Valid @RequestBody AppAssistantDtos.MessageInput input,
            @RequestHeader(name="X-Client-Type",defaultValue="h5") String clientType,HttpServletRequest request) {
        return Result.ok(service.message(AppIdentity.customerId(),clientType,AppWeb.trace(request),input),AppWeb.trace(request));
    }
    @GetMapping("/conversations")
    @Operation(summary="分页读取本人导购会话，最近更新优先")
    public Result<AppAssistantDtos.ConversationPage> conversations(
            @RequestParam(name="page",defaultValue="1") int page,@RequestParam(name="pageSize",defaultValue="20") int pageSize,
            @RequestHeader(name="X-Client-Type",defaultValue="h5") String clientType,HttpServletRequest request) {
        return Result.ok(service.conversations(AppIdentity.customerId(),clientType,AppWeb.trace(request),page,pageSize),AppWeb.trace(request));
    }
    @GetMapping("/conversations/{conversationId}/messages")
    @Operation(summary="分页读取本人会话历史，第1页最新，页内按时间正序")
    public Result<AppAssistantDtos.MessagePage> messages(@PathVariable(name="conversationId") String conversationId,
            @RequestParam(name="page",defaultValue="1") int page,@RequestParam(name="pageSize",defaultValue="30") int pageSize,
            @RequestHeader(name="X-Client-Type",defaultValue="h5") String clientType,HttpServletRequest request) {
        return Result.ok(service.messages(AppIdentity.customerId(),clientType,AppWeb.trace(request),conversationId,page,pageSize),AppWeb.trace(request));
    }
    @PostMapping(value="/messages/stream",produces=MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary="流式发送本人导购消息",description="SSE事件为start、status、delta、done、error；仅公开文字增量。done为已持久化的完整回复，收到前不可加购。开流前失败仍返回App错误JSON。")
    @ApiResponse(responseCode="200",description="公开文字和最终回复的SSE流",
            content=@Content(mediaType=MediaType.TEXT_EVENT_STREAM_VALUE,schema=@Schema(type="string")))
    public ResponseEntity<StreamingResponseBody> stream(@Valid @RequestBody AppAssistantDtos.MessageInput input,
            @RequestHeader(name="X-Client-Type",defaultValue="h5") String clientType,HttpServletRequest request) {
        var body=service.stream(AppIdentity.customerId(),clientType,AppWeb.trace(request),input);
        var headers=new HttpHeaders();headers.setContentType(MediaType.TEXT_EVENT_STREAM);
        headers.setCacheControl(CacheControl.noCache());headers.set("X-Accel-Buffering","no");
        return ResponseEntity.ok().headers(headers).body(body);
    }
    @DeleteMapping("/conversations/{conversationId}")
    @Operation(summary="AIG02 明确删除本人会话历史和缓存，不删除购物袋")
    public Result<Void> clear(@PathVariable(name="conversationId") String conversationId,
            @RequestHeader(name="X-Client-Type",defaultValue="h5") String clientType,HttpServletRequest request) {
        service.clear(AppIdentity.customerId(),clientType,AppWeb.trace(request),conversationId);
        return Result.ok(null,AppWeb.trace(request));
    }
    @PostMapping("/events")
    @Operation(summary="OBS01 记录已登录客户的导购行为元数据")
    public Result<Void> event(@RequestBody AppAssistantDtos.EventInput input,
            @RequestHeader(name="X-Client-Type",defaultValue="h5") String clientType,HttpServletRequest request) {
        observations.event(AppIdentity.customerId(),ShopService.client(clientType),AppWeb.trace(request),input);
        return Result.ok(null,AppWeb.trace(request));
    }
}
