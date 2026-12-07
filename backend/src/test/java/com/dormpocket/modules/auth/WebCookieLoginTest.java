package com.dormpocket.modules.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.dormpocket.common.web.ApiErrors;
import com.dormpocket.common.web.RequestIdFilter;
import com.dormpocket.config.SecurityConfig;
import com.dormpocket.modules.auth.controller.AuthController;
import com.dormpocket.modules.auth.controller.ProfileController;
import com.dormpocket.modules.auth.dto.AuthDtos;
import com.dormpocket.modules.auth.dto.SessionPrincipal;
import com.dormpocket.modules.auth.service.AuthCookies;
import com.dormpocket.modules.auth.service.AuthRateLimit;
import com.dormpocket.modules.auth.service.AuthService;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {AuthController.class, ProfileController.class}, properties = "dorm-pocket.auth.cookie-secure=false",
        excludeAutoConfiguration = UserDetailsServiceAutoConfiguration.class)
@Import({SecurityConfig.class, AuthCookies.class, ApiErrors.class, RequestIdFilter.class})
class WebCookieLoginTest {
    @Autowired MockMvc mvc;
    @MockitoBean AuthService auth;
    @MockitoBean AuthRateLimit rateLimit;

    @Test
    void httpLoginAndAuthenticatedWritesUseOnlyTheSessionCookie() throws Exception {
        String body = "{\"username\":\"room302\",\"password\":\"test-password\",\"clientType\":\"web\"}";
        String session = AuthCookies.randomToken();
        when(auth.login(any())).thenReturn(new AuthDtos.Session(
                new AuthDtos.User("11", "room302", "测试同学", "student"), Instant.now().plusSeconds(3600), session));
        var login = mvc.perform(post("/api/v1/auth/login").servletPath("/api/v1/auth/login").header("Origin", "http://10.92.132.2:5173")
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.sessionToken").doesNotExist())
                .andReturn().getResponse();
        Cookie sessionCookie = login.getCookie("dorm-session");
        assertNotNull(sessionCookie);
        assertFalse(sessionCookie.getSecure());
        assertTrue(sessionCookie.isHttpOnly());
        assertEquals(1, login.getHeaders("Set-Cookie").size());
        var principal = new SessionPrincipal(11L, "student", 101L);
        when(auth.authenticate(session)).thenReturn(principal);
        when(auth.updateProfile(11L, new AuthDtos.UpdateProfile("新昵称")))
                .thenReturn(new AuthDtos.Profile("11", "room302", "新昵称", "student", null));
        mvc.perform(patch("/api/v1/me").servletPath("/api/v1/me").cookie(sessionCookie)
                .contentType(MediaType.APPLICATION_JSON).content("{\"nickname\":\"新昵称\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.nickname").value("新昵称"));
        var logout = mvc.perform(post("/api/v1/auth/logout").servletPath("/api/v1/auth/logout").cookie(sessionCookie))
                .andExpect(status().isOk()).andReturn().getResponse();
        assertEquals(0, logout.getCookie("dorm-session").getMaxAge());
        assertEquals(1, logout.getHeaders("Set-Cookie").size());
        verify(auth).logout(principal);
    }

    @Test
    void anonymousAndExpiredSessionsStillCannotWritePrivateData() throws Exception {
        mvc.perform(patch("/api/v1/me").servletPath("/api/v1/me")
                .contentType(MediaType.APPLICATION_JSON).content("{\"nickname\":\"新昵称\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));
        mvc.perform(patch("/api/v1/me").servletPath("/api/v1/me")
                .cookie(new Cookie("dorm-session", AuthCookies.randomToken()))
                .contentType(MediaType.APPLICATION_JSON).content("{\"nickname\":\"新昵称\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("SESSION_EXPIRED"));
        verify(auth, never()).updateProfile(anyLong(), any());
    }

    @Test
    void browserRegistrationDoesNotRequireATokenPreflight() throws Exception {
        when(auth.register(any())).thenReturn(new AuthDtos.User("11", "room302", "测试同学", "student"));
        mvc.perform(post("/api/v1/auth/register").servletPath("/api/v1/auth/register")
                .header("Origin", "http://10.92.132.2:5173").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"room302\",\"password\":\"test-password\",\"nickname\":\"测试同学\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.id").value("11"));
    }

    @Test
    void passwordChangeUsesTheSessionCookieAndClearsItAfterRevocation() throws Exception {
        String session = AuthCookies.randomToken();
        var principal = new SessionPrincipal(11L, "student", 101L);
        when(auth.authenticate(session)).thenReturn(principal);
        var input = new AuthDtos.ChangePassword("old-password", "new-password");
        var response = mvc.perform(put("/api/v1/me/password").servletPath("/api/v1/me/password")
                .cookie(new Cookie("dorm-session", session)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"old-password\",\"newPassword\":\"new-password\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK"))
                .andReturn().getResponse();
        verify(auth).changePassword(principal, input);
        assertEquals(0, response.getCookie("dorm-session").getMaxAge());
    }

    @Test
    void removedOperatorEndpointsReturnNotFoundForEveryRole() throws Exception {
        for (String role : new String[] {"student", "operator"}) {
            String session = AuthCookies.randomToken();
            when(auth.authenticate(session)).thenReturn(new SessionPrincipal(11L, role, 101L));
            mvc.perform(post("/api/v1/admin/categories").servletPath("/api/v1/admin/categories")
                    .cookie(new Cookie("dorm-session", session)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
            mvc.perform(get("/api/v1/admin/orders").servletPath("/api/v1/admin/orders")
                    .cookie(new Cookie("dorm-session", session)))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
        }
    }

}
