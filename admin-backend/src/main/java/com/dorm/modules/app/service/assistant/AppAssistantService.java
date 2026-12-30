package com.dorm.modules.app.service.assistant;

import com.dorm.business.error.*;
import com.dorm.business.shop.service.ShopService;
import com.dorm.modules.app.client.assistant.AppAssistantClient;
import com.dorm.modules.app.dto.assistant.AppAssistantDtos;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import java.time.Instant;

@Service
public class AppAssistantService {
    private static final Logger LOG=LoggerFactory.getLogger(AppAssistantService.class);
    private final AppAssistantClient client;
    private final boolean enabled;
    public AppAssistantService(AppAssistantClient client,@Value("${app.assistant.enabled:true}") boolean enabled) {
        this.client=client;this.enabled=enabled;
    }
    public AppAssistantDtos.Message message(long customerId,String clientType,String trace,AppAssistantDtos.MessageInput input) {
        long started=System.nanoTime(); Instant deadline=Instant.now().plusSeconds(29);
        var normalized=messageInput(clientType,input);
        try {
            var response=client.message(customerId,clientType,trace,deadline,normalized);
            LOG.info("assistant_reply_result success=true customerId={} conversationId={} messageId={} replyType={} durationMs={} traceId={}",customerId,response.conversationId(),response.messageId(),response.replyType(),(System.nanoTime()-started)/1000000,trace);
            return response;
        } catch(RuntimeException e) {
            LOG.info("assistant_reply_result success=false customerId={} conversationId={} messageId=null replyType=null failure={} durationMs={} traceId={}",customerId,input.conversationId(),e instanceof BusinessException b?b.reason().name():"DEPENDENCY_UNAVAILABLE",(System.nanoTime()-started)/1000000,trace);
            throw e;
        }
    }
    public AppAssistantDtos.ConversationPage conversations(long customerId,String clientType,String trace,int page,int pageSize) {
        requireEnabled();ShopService.client(clientType);page(page,pageSize);
        return client.conversations(customerId,clientType,trace,Instant.now().plusSeconds(29),page,pageSize);
    }
    public AppAssistantDtos.MessagePage messages(long customerId,String clientType,String trace,String conversationId,int page,int pageSize) {
        requireEnabled();ShopService.client(clientType);AppAssistantClient.uuid(conversationId);page(page,pageSize);
        return client.messages(customerId,clientType,trace,Instant.now().plusSeconds(29),conversationId,page,pageSize);
    }
    public StreamingResponseBody stream(long customerId,String clientType,String trace,AppAssistantDtos.MessageInput input) {
        Instant deadline=Instant.now().plusSeconds(29);
        var normalized=messageInput(clientType,input);
        return client.stream(customerId,clientType,trace,deadline,normalized);
    }
    public void clear(long customerId,String clientType,String trace,String conversationId) {
        requireEnabled(); ShopService.client(clientType); AppAssistantClient.uuid(conversationId);
        client.clear(customerId,clientType,trace,Instant.now().plusSeconds(29),conversationId);
    }
    private AppAssistantDtos.MessageInput messageInput(String clientType,AppAssistantDtos.MessageInput input) {
        requireEnabled();ShopService.client(clientType);
        if(input.conversationId()!=null) AppAssistantClient.uuid(input.conversationId());
        String text=input.text()==null?null:input.text().strip();
        if(text==null || text.isEmpty() || text.length()>500) throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        return new AppAssistantDtos.MessageInput(input.conversationId(),text);
    }
    private static void page(int page,int pageSize) {
        if(page<1 || pageSize<1 || pageSize>50) throw BusinessException.of(BusinessFailure.INVALID_INPUT);
    }
    private void requireEnabled() {
        if(!enabled) throw new BusinessException(BusinessFailure.FEATURE_UNAVAILABLE,"助手暂未开放，请使用普通选购功能");
    }
}
