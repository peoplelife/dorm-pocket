package com.dorm.modules.app.service.assistant;

import com.dorm.business.error.*;
import com.dorm.business.shared.BusinessIds;
import com.dorm.modules.app.client.assistant.AppAssistantClient;
import com.dorm.modules.app.dto.assistant.AppAssistantDtos;
import com.dorm.modules.app.dto.cart.AppCartDtos;
import org.slf4j.*;
import org.springframework.stereotype.Service;
import java.util.Set;
import java.util.function.Supplier;

/** Structured metadata only: no message text, descriptions, contact details or tokens. */
@Service
public class AssistantObservability {
    private static final Logger LOG=LoggerFactory.getLogger(AssistantObservability.class);
    private static final Set<String> EVENTS=Set.of("assistant_open","assistant_message_submit","assistant_product_open","assistant_cart_open","assistant_conversation_clear");
    public void event(long customerId,String client,String trace,AppAssistantDtos.EventInput input) {
        if(input==null || input.eventName()==null || !EVENTS.contains(input.eventName()) || input.occurredAt()==null) throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        AppAssistantClient.uuid(input.eventId());
        if(input.conversationId()!=null) AppAssistantClient.uuid(input.conversationId());
        if(input.messageId()!=null) AppAssistantClient.uuid(input.messageId());
        if(input.productId()!=null) BusinessIds.parse(input.productId());
        if(input.variantId()!=null) BusinessIds.parse(input.variantId());
        if(input.source()!=null && !Set.of("avatar","bubble","single","group").contains(input.source())) throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        LOG.info("assistant_event eventName={} eventId={} customerId={} clientType={} occurredAt={} conversationId={} messageId={} source={} productId={} variantId={} traceId={}",
                input.eventName(),input.eventId(),customerId,client,input.occurredAt(),input.conversationId(),input.messageId(),input.source(),input.productId(),input.variantId(),trace);
    }
    public static <T> T cart(String conversationId,String messageId,String action,String trace,AppCartDtos.AddRequest input,Supplier<T> operation) {
        boolean associated=validAssociation(conversationId,messageId,action);
        try {
            T result=operation.get();
            if(associated) cartResult(conversationId,messageId,action,trace,input,true,null);
            return result;
        } catch(RuntimeException e) {
            if(associated) cartResult(conversationId,messageId,action,trace,input,false,e instanceof BusinessException b?b.reason().name():"INTERNAL_ERROR");
            throw e;
        }
    }
    private static boolean validAssociation(String conversationId,String messageId,String action) {
        try {
            AppAssistantClient.uuid(conversationId); AppAssistantClient.uuid(messageId);
            return action!=null && Set.of("single","group").contains(action);
        } catch(IllegalArgumentException e) { return false; }
    }
    private static void cartResult(String conversation,String message,String action,String trace,AppCartDtos.AddRequest input,boolean success,String reason) {
        int kinds=input==null || input.items()==null?0:input.items().size();
        long quantity=input==null || input.items()==null?0:input.items().stream().filter(i -> i!=null && i.quantity()!=null).mapToLong(AppCartDtos.ItemInput::quantity).sum();
        LOG.info("assistant_add_result conversationId={} messageId={} action={} success={} variantCount={} quantity={} failure={} traceId={}",conversation,message,action,success,kinds,quantity,reason,trace);
    }
}
