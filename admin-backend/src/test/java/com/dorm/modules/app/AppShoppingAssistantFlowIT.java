package com.dorm.modules.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.dorm.DormApplication;
import com.dorm.business.account.model.CustomerSession;
import com.dorm.business.account.service.AccountService;
import com.dorm.business.cart.model.CartModels;
import com.dorm.business.cart.service.CartService;
import com.dorm.business.catalog.model.AssistantCatalogModels.*;
import com.dorm.business.catalog.model.CatalogModels;
import com.dorm.business.catalog.service.AssistantCatalogService;
import com.dorm.business.catalog.service.CatalogService;
import com.dorm.business.shop.entity.ShopSettings;
import com.dorm.business.shop.service.ShopService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Explicit opt-in HTTP flow: real Java/Python/Agent/tools, in-memory model and business facts. */
@SpringBootTest(classes = DormApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles({"test", "unit-test"})
class AppShoppingAssistantFlowIT {
    private static final String TOKEN = "a".repeat(43);
    private static final String SERVICE_TOKEN = "shopping-http-test-only";
    private static int pythonPort;
    private static Process python;
    @LocalServerPort int port;
    @Autowired ObjectMapper json;
    @MockBean AccountService accounts;
    @MockBean AssistantCatalogService assistantCatalog;
    @MockBean CatalogService catalog;
    @MockBean CartService cart;
    @MockBean ShopService shop;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) throws Exception {
        try (var socket = new ServerSocket(0)) { pythonPort = socket.getLocalPort(); }
        registry.add("app.ai-rag.base-url", () -> "http://127.0.0.1:" + pythonPort);
        registry.add("app.ai-rag.service-token", () -> SERVICE_TOKEN);
        registry.add("app.assistant.enabled", () -> true);
    }

    @AfterAll static void stopPython() throws Exception {
        if (python != null) {
            python.destroy();
            if (!python.waitFor(5, java.util.concurrent.TimeUnit.SECONDS)) python.destroyForcibly();
        }
    }

    @Test void authenticatedAppReceivesCalculatedRecommendationAndExplicitlyAddsIt() throws Exception {
        when(accounts.authenticate(TOKEN)).thenReturn(new CustomerSession(7, new byte[32]));
        when(assistantCatalog.search(any())).thenReturn(new SearchResult(List.of(
                new CandidateVariant("1", "101", "饼干", "海盐味", "香脆的海盐饼干", false, 200, 20)), false));
        when(assistantCatalog.facts(List.of("101"))).thenReturn(List.of(
                new VariantFact("101", "available", "1", "饼干", "海盐味", "香脆的海盐饼干", "/biscuit.png", 200, 20)));
        when(shop.settings()).thenReturn(new ShopSettings(1, "测试店铺", 100, 2000,
                10, 20, 15, 2, 10, 30, "", "", "", ""));
        when(cart.list(7)).thenReturn(new CartModels.Snapshot(List.of()));
        when(catalog.batch(new CatalogModels.BatchRequest(List.of("101")))).thenReturn(List.of(
                new CatalogModels.VariantStatus("101", "1", "饼干", "海盐味", "/biscuit.png", 200, 150, 20, "available")));
        var additions = List.of(new CartModels.ItemInput("101", 1));
        when(cart.add(7, additions)).thenReturn(new CartModels.Snapshot(List.of(
                new CartModels.Item("101", "1", "饼干", "海盐味", "/biscuit.png", 200, 150, 20, "available", 1, true))));
        startPython();

        var message = send("POST", "/assistant/messages", "{\"text\":\"五块钱以内的海盐饼干\"}");
        assertThat(message.statusCode()).isEqualTo(200);
        var data = json.readTree(message.body()).path("data");
        assertThat(data.path("replyType").asText()).isEqualTo("recommendation");
        assertThat(data.path("recommendation").path("items").get(0).path("variantId").asText()).isEqualTo("101");
        assertThat(data.path("recommendation").path("estimatedTotalCents").asInt()).isEqualTo(300);
        assertThat(data.path("recommendation").path("items").get(0).path("unitPriceCents").asInt()).isEqualTo(200);
        verify(assistantCatalog).search(any());
        verify(assistantCatalog).facts(List.of("101"));
        verifyNoInteractions(cart);

        assertThat(send("GET", "/cart", null).statusCode()).isEqualTo(200);
        assertThat(send("POST", "/variants/batch-query", "{\"variantIds\":[\"101\"]}").statusCode()).isEqualTo(200);
        var added = send("POST", "/cart/items", "{\"items\":[{\"variantId\":\"101\",\"quantity\":1}]}");
        assertThat(added.statusCode()).isEqualTo(200);
        assertThat(json.readTree(added.body()).at("/data/items/0/quantity").asInt()).isEqualTo(1);
        verify(cart).add(7, additions);

        String conversation = data.path("conversationId").asText();
        var continued = send("POST", "/assistant/messages", "{\"conversationId\":\"" + conversation + "\",\"text\":\"继续推荐\"}");
        assertThat(continued.statusCode()).isEqualTo(200);
        assertThat(json.readTree(continued.body()).at("/data/conversationId").asText()).isEqualTo(conversation);
        assertThat(send("DELETE", "/assistant/conversations/" + conversation, null).statusCode()).isEqualTo(200);
        var expired = send("POST", "/assistant/messages", "{\"conversationId\":\"" + conversation + "\",\"text\":\"继续\"}");
        assertThat(expired.statusCode()).isEqualTo(404);
        assertThat(json.readTree(expired.body()).path("code").asInt()).isEqualTo(40401);
    }

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/v1/app" + path))
                .header("Authorization", "Bearer " + TOKEN).header("X-Client-Type", "h5")
                .header("X-Customer-Id", "999").header("X-Service-Token", "untrusted-app-value")
                .timeout(Duration.ofSeconds(35));
        if (body != null) request.header("Content-Type", "application/json");
        return http.send(request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private void startPython() throws Exception {
        Path aiRoot = Path.of("..").resolve("ai-chat").toAbsolutePath().normalize();
        Path executable = Path.of(System.getProperty("assistant.python"));
        var builder = new ProcessBuilder(executable.toString(), "tests/shopping_assistant_fixture_server.py",
                Integer.toString(pythonPort), "http://127.0.0.1:" + port, SERVICE_TOKEN);
        builder.directory(aiRoot.toFile()).inheritIO();
        builder.environment().put("PYTHONPATH", aiRoot.toString());
        builder.environment().put("PYTHONUTF8", "1");
        python = builder.start();
        for (int attempt = 0; attempt < 300; attempt++) {
            if (!python.isAlive()) throw new IllegalStateException("Python联调进程启动失败");
            try {
                var result = http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + pythonPort + "/ready"))
                        .timeout(Duration.ofMillis(300)).GET().build(), HttpResponse.BodyHandlers.discarding());
                if (result.statusCode() == 200) return;
            } catch (java.io.IOException ignored) { /* 等待本次测试启动的HTTP服务就绪。 */ }
            Thread.sleep(100);
        }
        throw new IllegalStateException("Python联调进程未就绪");
    }
}
