package com.dorm.modules.app.client.assistant;

import static org.assertj.core.api.Assertions.*;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.modules.app.dto.assistant.AppAssistantDtos;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.*;
import org.junit.jupiter.api.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

class AppAssistantHistoryStreamTest {
    private static final String CONVERSATION="10d9161e-b674-46aa-ac1b-c1c1f9618715";
    private static final String MESSAGE="b0c5855c-24e6-4bc3-87be-16ef1bb3b840";
    private static final String START="event: start\ndata: {\"conversationId\":\""+CONVERSATION+"\",\"messageId\":\""+MESSAGE+"\"}\n\n";
    private static final String MESSAGE_JSON="{\"conversationId\":\""+CONVERSATION+"\",\"messageId\":\""+MESSAGE+"\",\"expiresAt\":\"2026-12-29T12:00:00Z\",\"replyType\":\"information\",\"text\":\"你好同学\",\"recommendation\":null}";
    private HttpServer server;
    private ExecutorService executor;
    private AppAssistantClient client;
    private final AtomicReference<Responder> responder=new AtomicReference<>();
    private final AtomicReference<HttpExchange> request=new AtomicReference<>();
    @FunctionalInterface private interface Responder { void respond(HttpExchange exchange) throws IOException; }
    @BeforeEach void start() throws Exception {
        server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        executor=Executors.newVirtualThreadPerTaskExecutor(); server.setExecutor(executor);
        server.createContext("/api/v1/shopping-assistant",exchange->{request.set(exchange);responder.get().respond(exchange);});
        server.start();
        client=new AppAssistantClient("http://127.0.0.1:"+server.getAddress().getPort(),"fixture-service-token",Duration.ofSeconds(1),new ObjectMapper().findAndRegisterModules());
    }
    @AfterEach void stop() { server.stop(0); executor.shutdownNow(); }
    @Test void forwardsConversationPaginationAndTrustedIdentityHeaders() {
        respond(200,"application/json","{\"code\":0,\"data\":{\"items\":[{\"conversationId\":\""+CONVERSATION+"\",\"title\":\"想买零食\",\"createdAt\":\"2026-12-29T00:00:00Z\",\"updatedAt\":\"2026-12-29T01:00:00Z\"}],\"page\":2,\"pageSize\":10,\"total\":11}}");
        var deadline=Instant.now().plusSeconds(3);
        var result=client.conversations(7,"android","trace-history",deadline,2,10);
        assertThat(result.items()).extracting(AppAssistantDtos.Conversation::title).containsExactly("想买零食");
        assertThat(result.page()).isEqualTo(2); assertThat(result.total()).isEqualTo(11);
        assertThat(request.get().getRequestURI().toString()).isEqualTo("/api/v1/shopping-assistant/conversations?page=2&pageSize=10");
        var headers=request.get().getRequestHeaders();
        assertThat(headers.getFirst("X-Service-Token")).isEqualTo("fixture-service-token");
        assertThat(headers.getFirst("X-Actor-Type")).isEqualTo("app_customer");
        assertThat(headers.getFirst("X-Customer-Id")).isEqualTo("7");
        assertThat(headers.getFirst("X-Client-Type")).isEqualTo("android");
        assertThat(headers.getFirst("X-Trace-Id")).isEqualTo("trace-history");
        assertThat(headers.getFirst("X-Deadline-At")).isEqualTo(deadline.toString());
        assertThat(headers.getFirst("Authorization")).isNull();
    }
    @Test void acceptsUserHistoryWithNullReplyFieldsAndChecksConversationOwnershipResponse() {
        String body="{\"code\":0,\"data\":{\"conversationId\":\""+CONVERSATION+"\",\"items\":[{\"messageId\":\""+MESSAGE+"\",\"role\":\"user\",\"text\":\"你好\",\"createdAt\":\"2026-12-29T00:00:00Z\",\"replyType\":null,\"recommendation\":null}],\"page\":1,\"pageSize\":30,\"total\":1}}";
        respond(200,"application/json",body);
        var result=client.messages(7,"h5","trace",deadline(),CONVERSATION,1,30);
        assertThat(result.items().getFirst().role()).isEqualTo("user");
        assertThat(result.items().getFirst().replyType()).isNull();
        assertThat(request.get().getRequestURI().toString()).isEqualTo("/api/v1/shopping-assistant/conversations/"+CONVERSATION+"/messages?page=1&pageSize=30");
        respond(200,"application/json",body.replace(CONVERSATION,"e3f8a5ae-2633-450c-bda0-1ff805f3dfda"));
        assertUnavailable(()->client.messages(7,"h5","trace",deadline(),CONVERSATION,1,30));
    }
    @Test void flushesPublicEventsBeforeTheFinalReplyArrives() throws Exception {
        var flushed=new CountDownLatch(1); var arrived=new AtomicBoolean();
        responder.set(exchange->{
            exchange.getResponseHeaders().set("Content-Type","text/event-stream; charset=utf-8");exchange.sendResponseHeaders(200,0);
            try(var out=exchange.getResponseBody()) {
                out.write((START+"event: status\ndata: {\"text\":\"正在查询\"}\n\nevent: delta\ndata: {\"text\":\"你好\"}\n\n").getBytes(StandardCharsets.UTF_8));out.flush();
                try { arrived.set(flushed.await(2,TimeUnit.SECONDS)); } catch(InterruptedException e) { Thread.currentThread().interrupt(); }
                out.write(("event: done\ndata: "+MESSAGE_JSON+"\n\n").getBytes(StandardCharsets.UTF_8));out.flush();
            }
        });
        var output=new ByteArrayOutputStream() { @Override public void flush() { if(toString(StandardCharsets.UTF_8).contains("event: delta")) flushed.countDown(); } };
        client.stream(7,"h5","trace",deadline(),new AppAssistantDtos.MessageInput(null,"你好")).writeTo(output);
        assertThat(arrived).isTrue();
        assertThat(output.toString(StandardCharsets.UTF_8)).contains("event: start","event: status","event: delta","你好","event: done","recommendation").doesNotContain("event: error");
    }
    @Test void rejectsInternalAuthenticationFailureBeforeStartingSse() {
        respond(401,"application/json","{\"code\":40101,\"message\":\"secret\",\"data\":null}");
        assertUnavailable(()->client.stream(7,"h5","trace",deadline(),new AppAssistantDtos.MessageInput(null,"你好")));
    }
    @Test void rejectsNonSseSuccessBeforeStartingDownstream() {
        respond(200,"application/json","{\"code\":0,\"data\":null}");
        assertUnavailable(()->client.stream(7,"h5","trace",deadline(),new AppAssistantDtos.MessageInput(null,"你好")));
    }
    @Test void rejectsMalformedDoneInsteadOfForwardingUnvalidatedRecommendation() throws Exception {
        respond(200,"text/event-stream",START+"event: done\ndata: "+MESSAGE_JSON.replace("\"information\"","\"recommendation\"")+"\n\n");
        var output=stream();
        assertThat(output).contains("event: error","50301").doesNotContain("event: done","secret");
    }
    @Test void treatsEofWithoutTerminalEventAsAnInterruption() throws Exception {
        respond(200,"text/event-stream",START+"event: delta\ndata: {\"text\":\"你好\"}\n\n");
        assertThat(stream()).contains("event: delta","event: error","50301").doesNotContain("event: done");
    }
    @Test void sanitizesUpstreamErrorAndDoesNotTurnItIntoCustomerLogout() throws Exception {
        respond(200,"text/event-stream",START+"event: error\ndata: {\"code\":40101,\"message\":\"secret stack\"}\n\n");
        assertThat(stream()).contains("event: error","50301").doesNotContain("40101","secret","stack");
    }
    @Test void terminatesAnUnfinishedUpstreamAtTheCapturedDeadline() throws Exception {
        responder.set(exchange->{
            exchange.getResponseHeaders().set("Content-Type","text/event-stream");exchange.sendResponseHeaders(200,0);
            try(var out=exchange.getResponseBody()) {
                out.write(START.getBytes(StandardCharsets.UTF_8));out.flush();
                try { Thread.sleep(2000); } catch(InterruptedException e) { Thread.currentThread().interrupt(); }
            }
        });
        var output=new ByteArrayOutputStream();long started=System.nanoTime();
        client.stream(7,"h5","trace",Instant.now().plusMillis(350),new AppAssistantDtos.MessageInput(null,"你好")).writeTo(output);
        assertThat(Duration.ofNanos(System.nanoTime()-started)).isLessThan(Duration.ofMillis(1500));
        assertThat(output.toString(StandardCharsets.UTF_8)).contains("event: error","50301");
    }
    @Test void propagatesClientDisconnectSoTheUpstreamCanBeClosed() {
        respond(200,"text/event-stream",START+"event: done\ndata: "+MESSAGE_JSON+"\n\n");
        assertThatThrownBy(()->client.stream(7,"h5","trace",deadline(),new AppAssistantDtos.MessageInput(null,"你好"))
                .writeTo(new OutputStream() { @Override public void write(int value) throws IOException { throw new IOException("disconnected"); } }))
                .isInstanceOf(IOException.class);
    }
    private String stream() throws IOException {
        var output=new ByteArrayOutputStream();
        client.stream(7,"h5","trace",deadline(),new AppAssistantDtos.MessageInput(null,"你好")).writeTo(output);
        return output.toString(StandardCharsets.UTF_8);
    }
    private void respond(int status,String contentType,String body) {
        responder.set(exchange->{
            byte[] bytes=body.getBytes(StandardCharsets.UTF_8);exchange.getResponseHeaders().set("Content-Type",contentType);exchange.sendResponseHeaders(status,bytes.length);
            try(var out=exchange.getResponseBody()) { out.write(bytes); }
        });
    }
    private static Instant deadline() { return Instant.now().plusSeconds(4); }
    private static void assertUnavailable(org.assertj.core.api.ThrowableAssert.ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOfSatisfying(BusinessException.class,e->assertThat(e.reason()).isEqualTo(BusinessFailure.DEPENDENCY_UNAVAILABLE));
    }
}
