package com.dormpocket.modules.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.dormpocket.common.web.ApiException;
import com.dormpocket.modules.auth.dto.AuthDtos;
import com.dormpocket.modules.auth.service.AuthCookies;
import com.dormpocket.modules.auth.service.AuthService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.authentication.password.CompromisedPasswordDecision;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@EnabledIfEnvironmentVariable(named = "SPRING_PROFILES_ACTIVE", matches = "test")
@EnabledIfEnvironmentVariable(named = "DORM_DB_URL",
        matches = "jdbc:mysql://(?:127\\.0\\.0\\.1|localhost):[0-9]+/dorm_pocket(?:\\?.*)?")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"springdoc.api-docs.enabled=true", "dorm-pocket.auth.cookie-secure=true"})
class AuthIntegrationTest {
    private static final String API = "/api/v1";
    private static final String PASSWORD = " 仅供测试的密码 auth fixture🙂 ";
    private static final String NEW_PASSWORD = "改密集成测试 new auth fixture🔒";
    private final String username = "test_auth_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    private final HttpClient http = HttpClient.newHttpClient();

    @LocalServerPort
    int port;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    AuthService auth;
    @MockitoBean
    CompromisedPasswordChecker breachCheck;

    @BeforeEach
    void mockExternalPasswordLookup() {
        when(breachCheck.check(anyString())).thenReturn(new CompromisedPasswordDecision(false));
    }

    @AfterEach
    void removeFixtures() {
        http.close();
        jdbc.update("DELETE FROM user_sessions WHERE user_id IN (SELECT id FROM users WHERE username = ?)", username);
        jdbc.update("DELETE FROM users WHERE username = ?", username);
    }

    @Test
    void webCookieAndAppBearerUseSeparateAuthFlowsAndRevocation() throws Exception {
        Map<String, String> browser = Map.of("Origin", "https://dorm.example.test");
        Map<String, String> register = Map.of("username", " " + username.toUpperCase(Locale.ROOT) + " ",
                "password", PASSWORD, "nickname", "集成测试用户");
        JsonNode registered = ok(request("POST", API + "/auth/register", register, browser), 201);
        assertTrue(registered.get("id").isTextual());
        assertEquals(username, registered.get("username").asText());
        assertEquals("student", registered.get("role").asText());
        assertFalse(registered.has("passwordHash"));
        assertError(request("POST", API + "/auth/register", register, browser), 409, "USERNAME_TAKEN");

        HttpResponse<String> web = request("POST", API + "/auth/login", login(PASSWORD, "web"), browser);
        assertFalse(ok(web, 200).has("sessionToken"));
        HttpCookie webCookie = cookie(web, AuthCookies.SESSION_COOKIE);
        assertTrue(webCookie.getSecure());
        assertTrue(webCookie.isHttpOnly());
        assertEquals("/", webCookie.getPath());
        assertTrue(web.headers().allValues("Set-Cookie").stream().anyMatch(value -> value.contains("SameSite=Lax")));
        Map<String, String> webHeaders = Map.of("Cookie", webCookie.toString());
        JsonNode updated = ok(request("PATCH", API + "/me", Map.of("nickname", "已经改名"), webHeaders), 200);
        assertEquals("已经改名", updated.get("nickname").asText());

        assertError(request("POST", API + "/auth/login", login(PASSWORD, "app"), browser), 400, "VALIDATION_ERROR");
        String appToken = appLogin(PASSWORD);
        assertEquals(AuthService.hashToken(appToken), jdbc.queryForObject(
                "SELECT token_hash FROM user_sessions WHERE token_hash = ?", String.class, AuthService.hashToken(appToken)));
        assertError(request("GET", API + "/me", null,
                Map.of("Cookie", webCookie.toString(), "Authorization", "Bearer " + appToken)), 400, "VALIDATION_ERROR");

        assertTrue(ok(request("POST", API + "/auth/logout", null, bearer(appToken)), 200).isNull());
        assertTrue(ok(request("POST", API + "/auth/logout", null, bearer(appToken)), 200).isNull());
        assertError(request("GET", API + "/me", null, bearer(appToken)), 401, "SESSION_EXPIRED");
        String otherSession = appLogin(PASSWORD);
        assertTrue(ok(request("PUT", API + "/me/password",
                Map.of("currentPassword", PASSWORD, "newPassword", NEW_PASSWORD), webHeaders), 200).isNull());
        assertError(request("GET", API + "/me", null, webHeaders), 401, "SESSION_EXPIRED");
        assertError(request("GET", API + "/me", null, bearer(otherSession)), 401, "SESSION_EXPIRED");
        assertError(request("POST", API + "/auth/login", login(PASSWORD, "app"), Map.of()), 401, "INVALID_CREDENTIALS");
        assertEquals("已经改名", ok(request("GET", API + "/me", null, bearer(appLogin(NEW_PASSWORD))),
                200).get("nickname").asText());
    }

    @Test
    void openApiPublishesChineseNamesForRequestAndResponseFields() throws Exception {
        HttpResponse<String> response = request("GET", "/v3/api-docs", null, Map.of());
        assertEquals(200, response.statusCode());
        assertFalse(json.readTree(response.body()).path("paths").has("/api/v1/auth/csrf"));
        JsonNode schemas = json.readTree(response.body()).at("/components/schemas");
        assertEquals("登录账号", schemas.at("/Register/properties/username/title").asText());
        assertEquals("新密码", schemas.at("/ChangePassword/properties/newPassword/title").asText());
        assertTrue(schemas.at("/ChangePassword/properties/newPassword/writeOnly").asBoolean());
        assertEquals("App 会话令牌", schemas.at("/Session/properties/sessionToken/title").asText());
        assertEquals("联系电话", schemas.at("/Profile/properties/phone/title").asText());
    }

    @Test
    void concurrentOldPasswordLoginCannotSurviveCompletedPasswordChange() throws Exception {
        auth.register(new AuthDtos.Register(username, PASSWORD, "并发认证测试"));
        AuthDtos.Session original = auth.login(new AuthDtos.Login(username, PASSWORD, "app"));
        var principal = auth.authenticate(original.sessionToken());
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var change = executor.submit(() -> {
                start.await();
                auth.changePassword(principal, new AuthDtos.ChangePassword(PASSWORD, NEW_PASSWORD));
                return true;
            });
            var competingLogin = executor.submit(() -> {
                start.await();
                return auth.login(new AuthDtos.Login(username, PASSWORD, "app"));
            });
            start.countDown();
            assertTrue(change.get(15, TimeUnit.SECONDS));
            try {
                AuthDtos.Session issued = competingLogin.get(15, TimeUnit.SECONDS);
                assertNull(auth.authenticate(issued.sessionToken()));
            } catch (ExecutionException ex) {
                assertInstanceOf(ApiException.class, ex.getCause());
                assertEquals("INVALID_CREDENTIALS", ((ApiException) ex.getCause()).code());
            }
        }
        assertNull(auth.authenticate(original.sessionToken()));
        assertNotNull(auth.authenticate(auth.login(new AuthDtos.Login(username, NEW_PASSWORD, "app")).sessionToken()));
    }

    private Map<String, String> login(String password, String type) {
        return Map.of("username", username, "password", password, "clientType", type);
    }

    private String appLogin(String password) throws Exception {
        return ok(request("POST", API + "/auth/login", login(password, "app"), Map.of()), 200)
                .get("sessionToken").asText();
    }

    private static Map<String, String> bearer(String token) {
        return Map.of("Authorization", "Bearer " + token);
    }

    private static HttpCookie cookie(HttpResponse<String> response, String name) {
        return response.headers().allValues("Set-Cookie").stream().flatMap(value -> HttpCookie.parse(value).stream())
                .filter(value -> name.equals(value.getName())).findFirst().orElseThrow();
    }

    private HttpResponse<String> request(String method, String path, Map<String, String> body,
                                         Map<String, String> headers) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(15)).header("Accept", "application/json");
        headers.forEach(request::header);
        if (body == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            request.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        }
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode ok(HttpResponse<String> response, int status) throws Exception {
        assertEquals(status, response.statusCode());
        JsonNode body = json.readTree(response.body());
        assertEquals("OK", body.get("code").asText());
        assertFalse(body.get("requestId").asText().isBlank());
        assertTrue(body.has("data"));
        return body.get("data");
    }

    private void assertError(HttpResponse<String> response, int status, String code) throws Exception {
        assertEquals(status, response.statusCode());
        assertEquals(code, json.readTree(response.body()).get("code").asText());
    }
}
