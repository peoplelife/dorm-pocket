package com.dorm.modules.app.client.assistant;

import static org.assertj.core.api.Assertions.*;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.modules.app.dto.assistant.AppAssistantDtos;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import java.net.InetSocketAddress;
import java.time.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

class AppAssistantClientTest {
    private HttpServer server;
    private AppAssistantClient client;
    private final AtomicReference<String> requestActor = new AtomicReference<>();
    private final AtomicReference<String> requestCustomer = new AtomicReference<>();
    private final AtomicReference<String> reply = new AtomicReference<>();
    private int status;
    @BeforeEach void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1",0), 0);
        server.createContext("/api/v1/shopping-assistant", exchange -> {
            requestActor.set(exchange.getRequestHeaders().getFirst("X-Actor-Type"));
            requestCustomer.set(exchange.getRequestHeaders().getFirst("X-Customer-Id"));
            byte[] body = reply.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type","application/json");
            exchange.sendResponseHeaders(status,body.length);
            try (var output = exchange.getResponseBody()) { output.write(body); }
        });
        server.start();
        client = new AppAssistantClient("http://127.0.0.1:" + server.getAddress().getPort(), "service-test", Duration.ofSeconds(1), new ObjectMapper().findAndRegisterModules());
    }
    @AfterEach void stop() { server.stop(0); }
    @Test void mapsInternalAuthenticationFailureToDependencyWithoutCustomerLogout() {
        status=401; reply.set("{\"code\":40101,\"message\":\"internal secret\",\"data\":null}");
        assertThatThrownBy(() -> client.message(7,"h5","trace",Instant.now().plusSeconds(2),new AppAssistantDtos.MessageInput(null,"你好")))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.reason()).isEqualTo(BusinessFailure.DEPENDENCY_UNAVAILABLE);
                    assertThat(e.getMessage()).doesNotContain("secret");
                });
        assertThat(requestActor).hasValue("app_customer");
        assertThat(requestCustomer).hasValue("7");
    }
    @Test void mapsConflictAndAcceptsPythonNullDeleteSuccess() {
        status=409; reply.set("{\"code\":40912,\"message\":\"busy\",\"data\":null}");
        assertThatThrownBy(() -> client.clear(7,"h5","trace",Instant.now().plusSeconds(2),"10d9161e-b674-46aa-ac1b-c1c1f9618715"))
                .isInstanceOfSatisfying(BusinessException.class,e -> assertThat(e.reason()).isEqualTo(BusinessFailure.CONFLICT));
        status=200; reply.set("{\"code\":0,\"message\":\"成功\",\"data\":null,\"trace_id\":\"trace\"}");
        assertThatCode(() -> client.clear(7,"h5","trace",Instant.now().plusSeconds(2),"10d9161e-b674-46aa-ac1b-c1c1f9618715")).doesNotThrowAnyException();
    }
    @Test void acceptsCamelCaseMessageDataAndRejectsMalformedResult() {
        status=200; reply.set("{\"code\":0,\"data\":{\"conversationId\":\"10d9161e-b674-46aa-ac1b-c1c1f9618715\",\"messageId\":\"b0c5855c-24e6-4bc3-87be-16ef1bb3b840\",\"expiresAt\":\"2026-12-25T01:00:00Z\",\"replyType\":\"clarification\",\"text\":\"请问预算是多少？\",\"recommendation\":null},\"trace_id\":\"trace\"}");
        var response = client.message(7,"h5","trace",Instant.now().plusSeconds(2),new AppAssistantDtos.MessageInput(null,"你好"));
        assertThat(response.replyType()).isEqualTo("clarification");
        reply.set("{\"code\":0,\"data\":{\"replyType\":\"recommendation\",\"text\":\"假商品\"}}");
        assertThatThrownBy(() -> client.message(7,"h5","trace",Instant.now().plusSeconds(2),new AppAssistantDtos.MessageInput(null,"你好")))
                .isInstanceOfSatisfying(BusinessException.class,e -> assertThat(e.reason()).isEqualTo(BusinessFailure.DEPENDENCY_UNAVAILABLE));
    }
}
