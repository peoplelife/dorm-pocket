package com.dorm.modules.app.client.assistant;

import com.dorm.business.error.*;
import com.dorm.business.shared.BusinessIds;
import com.dorm.common.client.ai.AiHttpTransport;
import com.dorm.modules.app.dto.assistant.AppAssistantDtos;
import com.fasterxml.jackson.databind.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import java.io.*;
import java.nio.charset.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.*;
import java.util.*;

/** App-only Python protocol; never passes App Bearer or constructs backend identities. */
@Service
public class AppAssistantClient {
    private final String baseUrl;
    private final String serviceToken;
    private final HttpClient http;
    private final ObjectMapper json;
    public AppAssistantClient(@Value("${app.ai-rag.base-url:}") String baseUrl,
            @Value("${app.ai-rag.service-token:}") String serviceToken,
            @Value("${app.ai-rag.connect-timeout:3s}") Duration connectTimeout, ObjectMapper json) {
        this.baseUrl=baseUrl.replaceAll("/+$", ""); this.serviceToken=serviceToken;
        this.http=AiHttpTransport.httpClient(connectTimeout);
        this.json=json.copy().enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
                .enable(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
                .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
        for (var shape:List.of(com.fasterxml.jackson.databind.cfg.CoercionInputShape.Integer,
                com.fasterxml.jackson.databind.cfg.CoercionInputShape.Float,com.fasterxml.jackson.databind.cfg.CoercionInputShape.Boolean))
            this.json.coercionConfigFor(com.fasterxml.jackson.databind.type.LogicalType.Textual)
                    .setCoercion(shape,com.fasterxml.jackson.databind.cfg.CoercionAction.Fail);
    }
    public AppAssistantDtos.Message message(long customerId,String client,String trace,Instant deadline,AppAssistantDtos.MessageInput input) {
        var node = exchange("POST","/api/v1/shopping-assistant/messages",input,customerId,client,trace,deadline);
        try {
            var response = json.treeToValue(node,AppAssistantDtos.Message.class);
            validateResponse(response);
            return response;
        } catch (Exception e) { throw unavailable(); }
    }
    public void clear(long customerId,String client,String trace,Instant deadline,String conversationId) {
        var node = exchange("DELETE","/api/v1/shopping-assistant/conversations/"+conversationId,null,customerId,client,trace,deadline);
        if (node == null || !node.isNull()) throw unavailable();
    }
    public AppAssistantDtos.ConversationPage conversations(long customerId,String client,String trace,Instant deadline,int page,int pageSize) {
        var node=exchange("GET","/api/v1/shopping-assistant/conversations?page="+page+"&pageSize="+pageSize,null,customerId,client,trace,deadline);
        try {
            var response=json.treeToValue(node,AppAssistantDtos.ConversationPage.class);
            validatePage(response.items(),response.page(),response.pageSize(),response.total(),page,pageSize);
            var ids=new HashSet<String>(); Instant previous=null;
            for(var item:response.items()) {
                uuid(item.conversationId());
                if(!ids.add(item.conversationId()) || item.title()==null || item.title().isBlank() || item.title().codePointCount(0,item.title().length())>40
                        || item.createdAt()==null || item.updatedAt()==null || item.updatedAt().isBefore(item.createdAt())
                        || (previous!=null && item.updatedAt().isAfter(previous))) throw unavailable();
                previous=item.updatedAt();
            }
            return response;
        } catch(Exception e) { throw unavailable(); }
    }
    public AppAssistantDtos.MessagePage messages(long customerId,String client,String trace,Instant deadline,String conversationId,int page,int pageSize) {
        var node=exchange("GET","/api/v1/shopping-assistant/conversations/"+conversationId+"/messages?page="+page+"&pageSize="+pageSize,null,customerId,client,trace,deadline);
        try {
            var response=json.treeToValue(node,AppAssistantDtos.MessagePage.class);
            if(!conversationId.equalsIgnoreCase(response.conversationId())) throw unavailable();
            validatePage(response.items(),response.page(),response.pageSize(),response.total(),page,pageSize);
            var ids=new HashSet<String>(); AppAssistantDtos.HistoryMessage previous=null;
            for(var item:response.items()) {
                uuid(item.messageId());
                if(!ids.add(item.messageId()) || item.createdAt()==null || item.text()==null || item.text().isBlank()
                        || (previous!=null && (item.createdAt().isBefore(previous.createdAt())
                            || (item.createdAt().equals(previous.createdAt()) && item.messageId().compareTo(previous.messageId())<0)))) throw unavailable();
                if("user".equals(item.role())) {
                    if(item.text().length()>500 || item.replyType()!=null || item.recommendation()!=null) throw unavailable();
                } else if("assistant".equals(item.role())) {
                    validateResponse(new AppAssistantDtos.Message(conversationId,item.messageId(),item.createdAt(),item.replyType(),item.text(),item.recommendation()));
                } else throw unavailable();
                previous=item;
            }
            return response;
        } catch(Exception e) { throw unavailable(); }
    }
    /** Identity, trace and deadline are captured while the authenticated request is synchronous. */
    public StreamingResponseBody stream(long customerId,String client,String trace,Instant deadline,AppAssistantDtos.MessageInput input) {
        configured();
        AiHttpTransport.StreamResponse response;
        try {
            response=AiHttpTransport.streamRequest(http,URI.create(baseUrl+"/api/v1/shopping-assistant/messages/stream"),json.writeValueAsBytes(input),
                    headers(customerId,client,trace,deadline),Duration.between(Instant.now(),deadline));
        } catch(Exception e) { throw unavailable(); }
        try {
            if(response.status()!=200) {
                byte[] body=response.body().readNBytes(262145);
                if(body.length>262144) throw unavailable();
                decodeEnvelope(response.status(),body);
                throw unavailable();
            }
            var type=MediaType.parseMediaType(response.contentType());
            if(!type.getType().equalsIgnoreCase("text") || !type.getSubtype().equalsIgnoreCase("event-stream")) throw unavailable();
        } catch(Exception e) {
            try { response.close(); } catch(IOException ignored) { /* Preserve the safe pre-stream error. */ }
            if(e instanceof BusinessException business) throw business;
            throw unavailable();
        }
        return output->forwardStream(response,output,input.conversationId());
    }
    private void forwardStream(AiHttpTransport.StreamResponse response,OutputStream output,String expectedConversation) throws IOException {
        try(response;var reader=new BufferedReader(new InputStreamReader(response.body(),StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)))) {
            String conversationId=null,messageId=null;int textLength=0;
            while(true) {
                String event;Object value;boolean terminal=false;
                try {
                    var raw=readEvent(reader);
                    if(raw==null) throw unavailable();
                    event=raw.event();var data=json.readTree(raw.data());
                    if(data==null || !data.isObject()) throw unavailable();
                    switch(event) {
                        case "start" -> {
                            if(conversationId!=null) throw unavailable();
                            conversationId=requiredText(data,"conversationId");messageId=requiredText(data,"messageId");
                            uuid(conversationId);uuid(messageId);
                            if(expectedConversation!=null && !expectedConversation.equalsIgnoreCase(conversationId)) throw unavailable();
                            value=Map.of("conversationId",conversationId,"messageId",messageId);
                        }
                        case "status","delta" -> {
                            if(conversationId==null) throw unavailable();
                            String text=requiredText(data,"text");
                            if(text.isEmpty() || text.length()>2000) throw unavailable();
                            if(event.equals("delta") && (textLength+=text.length())>2000) throw unavailable();
                            value=Map.of("text",text);
                        }
                        case "done" -> {
                            var done=json.treeToValue(data,AppAssistantDtos.Message.class);validateResponse(done);
                            if(!done.conversationId().equals(conversationId) || !done.messageId().equals(messageId)) throw unavailable();
                            value=done;terminal=true;
                        }
                        case "error" -> { value=safeStreamError(data.path("code").isInt()?data.path("code").intValue():50301);terminal=true; }
                        default -> throw unavailable();
                    }
                } catch(Exception e) {
                    writeEvent(output,"error",safeStreamError(50301));return;
                }
                // Downstream IO errors propagate out of this scope and close the upstream immediately.
                writeEvent(output,event,value);
                if(terminal) return;
            }
        }
    }
    private record RawEvent(String event,String data) {}
    private static RawEvent readEvent(BufferedReader reader) throws IOException {
        String event="message";var data=new StringBuilder();int size=0;
        while(true) {
            String line=readLine(reader);
            if(line==null) return null;
            if((size+=line.length())>65536) throw new IOException("SSE event exceeds limit");
            if(line.isEmpty()) {
                if(!data.isEmpty()) return new RawEvent(event,data.substring(0,data.length()-1));
                event="message";size=0;continue;
            }
            if(line.startsWith(":")) continue;
            int separator=line.indexOf(':');String key=separator<0?line:line.substring(0,separator);
            String value=separator<0?"":line.substring(separator+1);if(value.startsWith(" ")) value=value.substring(1);
            if(key.equals("event")) event=value;
            if(key.equals("data")) data.append(value).append('\n');
        }
    }
    private static String readLine(BufferedReader reader) throws IOException {
        var line=new StringBuilder();int ch;
        while((ch=reader.read())!=-1 && ch!='\n') {
            if(line.length()>=65536) throw new IOException("SSE line exceeds limit");
            line.append((char)ch);
        }
        if(ch==-1 && line.isEmpty()) return null;
        if(!line.isEmpty() && line.charAt(line.length()-1)=='\r') line.setLength(line.length()-1);
        return line.toString();
    }
    private static String requiredText(JsonNode data,String field) {
        var value=data.get(field);if(value==null || !value.isTextual()) throw unavailable();return value.textValue();
    }
    private void writeEvent(OutputStream output,String event,Object data) throws IOException {
        output.write(("event: "+event+"\ndata: ").getBytes(StandardCharsets.UTF_8));
        output.write(json.writeValueAsBytes(data));output.write('\n');output.write('\n');output.flush();
    }
    private static Map<String,Object> safeStreamError(int code) {
        return switch(code) {
            case 40001 -> Map.of("code",40001,"message","提问内容不正确，请调整后再试");
            case 40401 -> Map.of("code",40401,"message","对话不存在，请开始新对话");
            case 40912 -> Map.of("code",40912,"message","助手正在回复，请稍后再试");
            case 50302 -> Map.of("code",50302,"message","助手暂未开放，请使用普通选购功能");
            default -> Map.of("code",50301,"message","助手暂不可用，请稍后再试");
        };
    }
    private static void validatePage(List<?> items,int page,int pageSize,long total,int expectedPage,int expectedSize) {
        if(items==null || page!=expectedPage || pageSize!=expectedSize || page<1 || pageSize<1 || pageSize>50
                || total<0 || items.size()>pageSize || items.size()>total) throw unavailable();
    }
    private void configured() {
        if(baseUrl.isBlank() || serviceToken.isBlank()) throw BusinessException.of(BusinessFailure.FEATURE_UNAVAILABLE);
    }
    private Map<String,String> headers(long customerId,String client,String trace,Instant deadline) {
        return Map.of("X-Service-Token",serviceToken,"X-Actor-Type","app_customer","X-Customer-Id",Long.toString(customerId),
                "X-Client-Type",client,"X-Trace-Id",trace,"X-Deadline-At",deadline.toString());
    }
    private JsonNode exchange(String method,String path,Object body,long customerId,String client,String trace,Instant deadline) {
        configured();
        AiHttpTransport.JsonResponse response;
        try {
            var remaining = Duration.between(Instant.now(),deadline);
            if (remaining.isNegative() || remaining.isZero()) throw unavailable();
            response=AiHttpTransport.jsonRequest(http,URI.create(baseUrl+path),method,body==null?null:json.writeValueAsBytes(body),
                    headers(customerId,client,trace,deadline),remaining);
        } catch (Exception e) { throw unavailable(); }
        return decodeEnvelope(response.status(),response.body());
    }
    private JsonNode decodeEnvelope(int status,byte[] body) {
        JsonNode envelope;
        try { envelope=json.readTree(body); } catch(Exception e) { throw unavailable(); }
        if (envelope == null || !envelope.isObject() || !envelope.path("code").isIntegralNumber()) throw unavailable();
        int code=envelope.path("code").intValue();
        if (status!=200 || code!=0) {
            var reason = switch(status) {
                case 400 -> code==40001?BusinessFailure.INVALID_INPUT:BusinessFailure.DEPENDENCY_UNAVAILABLE;
                case 404 -> code==40401?BusinessFailure.NOT_FOUND:BusinessFailure.DEPENDENCY_UNAVAILABLE;
                case 409 -> code==40912?BusinessFailure.CONFLICT:BusinessFailure.DEPENDENCY_UNAVAILABLE;
                default -> BusinessFailure.DEPENDENCY_UNAVAILABLE;
            };
            throw new BusinessException(reason,switch(reason) {
                case INVALID_INPUT -> "提问内容不正确，请调整后再试";
                case NOT_FOUND -> "对话不存在，请开始新对话";
                case CONFLICT -> "助手正在回复，请稍后再试";
                default -> "助手暂不可用，请稍后再试";
            });
        }
        if (!envelope.has("data")) throw unavailable();
        return envelope.get("data");
    }
    private static void validateResponse(AppAssistantDtos.Message r) {
        uuid(r.conversationId()); uuid(r.messageId());
        if (r.expiresAt()==null || r.replyType()==null || !Set.of("recommendation","clarification","no_match","information","unsupported").contains(r.replyType())
                || r.text()==null || r.text().isBlank() || r.text().length()>2000
                || r.replyType().equals("recommendation")!=(r.recommendation()!=null)) throw unavailable();
        if (r.recommendation()==null) return;
        var v=r.recommendation();
        if (!Set.of("recommend","top_up").contains(Objects.requireNonNullElse(v.mode(),""))
                || (v.budgetCents()==null)!=(v.budgetBasis()==null)
                || (v.budgetCents()!=null && (v.budgetCents()<0 || !Set.of("items","additional_items","estimated_total").contains(v.budgetBasis())))
                || v.items()==null || v.items().isEmpty() || v.items().size()>3 || v.baseCartItems()==null || v.baseCartItems().size()>100) throw unavailable();
        Set<String> ids=new HashSet<>(); long amount=0;
        for (var item:v.items()) {
            if(item==null) throw unavailable();
            BusinessIds.parse(item.productId()); BusinessIds.parse(item.variantId());
            if (!ids.add(item.variantId()) || item.productName()==null || item.variantName()==null || item.coverImageUrl()==null
                    || item.quantity()<1 || item.quantity()>10 || item.availableQuantity()<item.quantity() || item.unitPriceCents()<0
                    || item.reason()==null || item.reason().isBlank() || item.reason().length()>200
                    || item.lineAmountCents()!=(long)item.quantity()*item.unitPriceCents()) throw unavailable();
            amount+=item.lineAmountCents();
        }
        ids.clear();
        for (var item:v.baseCartItems()) {
            if(item==null) throw unavailable();
            BusinessIds.parse(item.variantId());
            if(!ids.add(item.variantId()) || item.quantity()<1 || item.quantity()>99) throw unavailable();
        }
        if(v.baseItemsAmountCents()<0 || v.addedItemsAmountCents()!=amount || v.estimatedDeliveryFeeCents()<0
                || (long)v.baseItemsAmountCents()+amount!=v.estimatedItemsAmountCents()
                || (long)v.estimatedItemsAmountCents()+v.estimatedDeliveryFeeCents()!=v.estimatedTotalCents()
                || (v.freeDeliveryThresholdCents()!=null && v.freeDeliveryThresholdCents()<0)
                || !Objects.equals(v.remainingForFreeDeliveryCents(),v.freeDeliveryThresholdCents()==null?null:Math.max(v.freeDeliveryThresholdCents()-v.estimatedItemsAmountCents(),0))
                || (v.mode().equals("recommend") && (v.baseItemsAmountCents()!=0 || !v.baseCartItems().isEmpty()))) throw unavailable();
        if(v.freeDeliveryThresholdCents()!=null && v.estimatedItemsAmountCents()>=v.freeDeliveryThresholdCents() && v.estimatedDeliveryFeeCents()!=0) throw unavailable();
        if(v.budgetCents()!=null) {
            int compared=switch(v.budgetBasis()) {case "additional_items" -> v.addedItemsAmountCents(); case "estimated_total" -> v.estimatedTotalCents(); default -> v.estimatedItemsAmountCents();};
            if(compared>v.budgetCents()) throw unavailable();
        }
    }
    public static void uuid(String value) {
        if(value==null || !UUID.fromString(value).toString().equalsIgnoreCase(value)) throw new IllegalArgumentException("UUID不正确");
    }
    private static BusinessException unavailable() { return new BusinessException(BusinessFailure.DEPENDENCY_UNAVAILABLE,"助手暂不可用，请稍后再试"); }
}
