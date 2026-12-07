package com.dormpocket.modules.auth;

import static org.junit.jupiter.api.Assertions.*;

import com.dormpocket.modules.auth.service.AuthCookies;
import jakarta.servlet.http.Cookie;
import java.net.HttpCookie;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AuthCookieEnvironmentTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(AuthCookies.class);

    @Test
    void devAndTestIssueHttpCompatibleCookiesWhileProdAndDefaultRemainSecure() {
        for (String profile : new String[]{"dev", "test", "prod", "default"}) {
            runner.withPropertyValues("spring.profiles.active=" + profile).run(context -> {
                assertNull(context.getStartupFailure());
                AuthCookies cookies = context.getBean(AuthCookies.class);
                boolean secure = profile.equals("prod") || profile.equals("default");
                String prefix = secure ? "__Host-" : "";
                MockHttpServletRequest request = new MockHttpServletRequest();
                request.setServerName("10.92.132.2");
                request.setScheme("http");
                String session = AuthCookies.randomToken();
                MockHttpServletResponse login = new MockHttpServletResponse();
                cookies.startSession(login, session, Duration.ofHours(1));
                HttpCookie loginCookie = HttpCookie.parse(login.getHeaders("Set-Cookie").getFirst()).getFirst();
                assertEquals(prefix + "dorm-session", loginCookie.getName());
                assertEquals(secure, loginCookie.getSecure());
                assertTrue(loginCookie.isHttpOnly());
                assertEquals("/", loginCookie.getPath());
                assertTrue(login.getHeader("Set-Cookie").contains("SameSite=Lax"));
                assertEquals(1, login.getHeaders("Set-Cookie").size());
                request.setCookies(new Cookie(loginCookie.getName(), session));
                assertEquals(session, cookies.sessionCookie(request));

                MockHttpServletResponse logout = new MockHttpServletResponse();
                cookies.clearSession(logout);
                assertEquals(1, logout.getHeaders("Set-Cookie").size());
                logout.getHeaders("Set-Cookie").forEach(header -> {
                    HttpCookie cleared = HttpCookie.parse(header).getFirst();
                    assertEquals(prefix + "dorm-session", cleared.getName());
                    assertEquals(secure, cleared.getSecure());
                    assertEquals(0, cleared.getMaxAge());
                });
            });
        }
    }
}
