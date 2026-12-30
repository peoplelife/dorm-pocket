package com.dorm.modules.app;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.dorm.DormApplication;
import com.dorm.business.account.model.AccountModels;
import com.dorm.business.account.model.CustomerSession;
import com.dorm.business.account.security.AuthRateLimit;
import com.dorm.business.account.service.AccountService;
import com.dorm.business.cart.model.CartModels;
import com.dorm.business.cart.service.CartService;
import com.dorm.business.catalog.model.CatalogModels;
import com.dorm.business.catalog.service.CatalogService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.payment.service.PaymentService;
import com.dorm.business.payment.model.PaymentModels;
import com.dorm.common.exception.BizException;
import com.dorm.common.exception.BusinessError;
import com.dorm.modules.admin.service.auth.AdminAuthService;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.time.Instant;
import java.util.*;

@SpringBootTest(
        classes = DormApplication.class,
        properties = {"app.ai-rag.service-token=test-only-unused-token", "app.assistant.enabled=false"})
@ActiveProfiles({"test", "unit-test"})
@AutoConfigureMockMvc
class AppHttpContractTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired RequestMappingHandlerMapping routes;
    @MockBean AccountService accounts;
    @MockBean AuthRateLimit authRateLimit;
    @MockBean CatalogService catalog;
    @MockBean CartService carts;
    @MockBean AdminAuthService templateAccounts;
    @MockBean PaymentService payments;
    @MockBean com.dorm.business.group.service.GroupService groups;
    private static final String TOKEN = "a".repeat(43);

    @Test
    void cartRoutesRequireBearerAndBindTheCurrentCustomer() throws Exception {
        for (var request : List.of(
                get("/v1/app/cart"),
                post("/v1/app/cart/items"),
                put("/v1/app/cart/items/11"),
                put("/v1/app/cart/selection"),
                delete("/v1/app/cart/items"))) {
            mvc.perform(request).andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(carts);
        when(accounts.authenticate(TOKEN)).thenReturn(new CustomerSession(7, new byte[32]));
        var snapshot = new CartModels.Snapshot(List.of(new CartModels.Item(
                "11", "2", "薯片", "原味", null, 600, 500, 20, "available", 3, true)));
        var additions = List.of(new CartModels.ItemInput("11", 2));
        when(carts.list(7)).thenReturn(snapshot);
        when(carts.add(7, additions)).thenReturn(snapshot);
        when(carts.quantity(7, 11, 3)).thenReturn(snapshot);
        when(carts.selection(7, List.of("11"), false)).thenReturn(snapshot);
        when(carts.delete(7, List.of("11"))).thenReturn(new CartModels.Snapshot(List.of()));

        mvc.perform(get("/v1/app/cart").header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items[0].variantId").value("11"))
                .andExpect(jsonPath("$.data.items[0].quantity").value(3))
                .andExpect(jsonPath("$.data.items[0].selected").value(true));
        mvc.perform(post("/v1/app/cart/items")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"variantId\":\"11\",\"quantity\":2}]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        mvc.perform(put("/v1/app/cart/items/11")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":3}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        mvc.perform(put("/v1/app/cart/selection")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantIds\":[\"11\"],\"selected\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        mvc.perform(delete("/v1/app/cart/items")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"variantIds\":[\"11\"]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items").isEmpty());

        verify(carts).list(7);
        verify(carts).add(7, additions);
        verify(carts).quantity(7, 11, 3);
        verify(carts).selection(7, List.of("11"), false);
        verify(carts).delete(7, List.of("11"));
    }

    @Test
    void myGroupListRequiresBearerAndReturnsAPage() throws Exception {
        mvc.perform(get("/v1/app/groups")).andExpect(status().isUnauthorized());
        when(accounts.authenticate(TOKEN)).thenReturn(new CustomerSession(7, new byte[32]));
        when(groups.page(7, "current", 1, 20)).thenReturn(
                new com.dorm.business.group.model.GroupModels.Page(List.of(), 1, 20, 0));
        mvc.perform(get("/v1/app/groups")
                        .header("Authorization", "Bearer " + TOKEN)
                        .param("scope", "current"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items").isArray());
    }

    @Test
    void paymentConfirmationRequiresBearerAndValidPasswordAndReturnsTheResultEnvelope() throws Exception {
        mvc.perform(post("/v1/app/payments/9/confirm")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"123456\"}"))
                .andExpect(status().isUnauthorized());
        when(accounts.authenticate(TOKEN)).thenReturn(new CustomerSession(7, new byte[32]));
        mvc.perform(post("/v1/app/payments/9/confirm")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"12345\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(40001));
        verifyNoInteractions(payments);
        when(payments.confirm(7, 9, "123456")).thenReturn(new PaymentModels.PaymentStatusResponse(
                "9", "3", "wechat_h5", "succeeded", 890, 890, Instant.now(), Instant.now().plusSeconds(900), true, false));
        mvc.perform(post("/v1/app/payments/9/confirm")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"123456\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("succeeded"))
                .andExpect(jsonPath("$.data.isAcceptedForOrder").value(true));
    }

    @Test
    void passwordRegistrationSucceedsWhenRedisRateLimitIsUnavailable() throws Exception {
        doThrow(BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE))
                .when(authRateLimit).check(anyString(), anyString());
        when(accounts.register(any()))
                .thenReturn(new AccountModels.Registered(
                        "7", "student", "同学", null, true,
                        Instant.parse("2026-11-26T00:00:00Z")));

        mvc.perform(post("/v1/app/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"student","password":"correct dorm secret",
                                 "nickname":"同学","acceptedTerms":true}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.customerId").value("7"));
        verifyNoInteractions(authRateLimit);
    }

    @Test
    void passwordLoginSucceedsWhenRedisRateLimitIsUnavailable() throws Exception {
        doThrow(BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE))
                .when(authRateLimit).check(anyString(), anyString());
        var customer = new AccountModels.CustomerDetails(
                "7", "student", "同学", null, true, Instant.parse("2026-11-26T00:00:00Z"));
        when(accounts.login(any(), eq("h5")))
                .thenReturn(new AccountModels.LoginResult(
                        customer, TOKEN, Instant.parse("2026-12-26T00:00:00Z")));

        mvc.perform(post("/v1/app/auth/login")
                        .header("X-Client-Type", "h5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"student","password":"correct dorm secret"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.sessionToken").value(TOKEN))
                .andExpect(header().doesNotExist("Set-Cookie"));
        verifyNoInteractions(authRateLimit);
    }

    @Test
    void passwordAccountValidationStillAppliesWhenRedisIsUnavailable() throws Exception {
        doThrow(BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE))
                .when(authRateLimit).check(anyString(), anyString());
        when(accounts.register(any()))
                .thenThrow(BusinessException.of(BusinessFailure.USERNAME_TAKEN));
        when(accounts.login(any(), eq("h5")))
                .thenThrow(BusinessException.of(BusinessFailure.INVALID_CREDENTIALS));

        mvc.perform(post("/v1/app/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"student","password":"correct dorm secret",
                                 "nickname":"同学","acceptedTerms":true}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40909));
        mvc.perform(post("/v1/app/auth/login")
                        .header("X-Client-Type", "h5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"student","password":"wrong password"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40102));
        verifyNoInteractions(authRateLimit);
    }

    @Test
    void smsLoginStillRejectsAnUnavailableRedisRateLimit() throws Exception {
        doThrow(BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE))
                .when(authRateLimit).check(anyString(), anyString());

        mvc.perform(post("/v1/app/auth/sms-login")
                        .header("X-Client-Type", "h5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"13900000001","challengeId":"challenge",
                                 "code":"012345","acceptedTerms":true}
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value(50301));
        verifyNoInteractions(accounts);
    }

    @Test
    void appSessionRequiresBearerAndIgnoresCookieAndBackendJwt() throws Exception {
        for (var request :
                List.of(
                        patch("/v1/app/account"),
                        patch("/v1/app/account").cookie(new Cookie("dorm-session", TOKEN)),
                        patch("/v1/app/account")
                                .header("Authorization", "Bearer jwt.payload.signature"))) {
            mvc.perform(
                            request.contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"nickname\":\"同学\"}")
                                    .header("X-Trace-Id", "app-auth-contract"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(40101))
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.traceId").value("app-auth-contract"))
                    .andExpect(header().doesNotExist("Set-Cookie"));
        }
        mvc.perform(get("/v1/app/private-future-route")).andExpect(status().isUnauthorized());
        verifyNoInteractions(accounts);
    }

    @Test
    void loginAllPlatformsReturnBearerWithoutSetCookieAndPrivateRequestUsesCustomer()
            throws Exception {
        var customer =
                new AccountModels.CustomerDetails(
                        "7", "student", "同学", null, true, Instant.parse("2026-11-26T00:00:00Z"));
        for (String client : List.of("h5", "ios", "android")) {
            when(accounts.login(any(), eq(client)))
                    .thenReturn(
                            new AccountModels.LoginResult(
                                    customer, TOKEN, Instant.parse("2026-12-26T00:00:00Z")));
            mvc.perform(
                            post("/v1/app/auth/login")
                                    .header("X-Client-Type", client)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(
                                            "{\"username\":\"student\",\"password\":\"correct dorm secret\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(0))
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.sessionToken").value(TOKEN))
                    .andExpect(jsonPath("$.data.customer.id").value("7"))
                    .andExpect(header().doesNotExist("Set-Cookie"));
        }
        when(accounts.authenticate(TOKEN)).thenReturn(new CustomerSession(7, new byte[32]));
        when(accounts.nickname(eq(7L), any())).thenReturn(customer);
        mvc.perform(
                        patch("/v1/app/account")
                                .header("Authorization", "Bearer " + TOKEN)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"nickname\":\"同学\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("7"))
                .andExpect(header().doesNotExist("Set-Cookie"));
    }

    @Test
    void appValidationAndBusinessStatusesRemainSeparateFromTemplateContract() throws Exception {
        mvc.perform(
                        post("/v1/app/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"username\":\"student\",\"password\":\"secret\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));
        mvc.perform(
                        post("/v1/app/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.fields").isArray());
        mvc.perform(
                        post("/v1/app/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"username\":\"student\",\"password\":\"correct dorm secret\",\"nickname\":\"同学\",\"acceptedTerms\":true,\"role\":\"admin\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));
        mvc.perform(
                        post("/v1/app/variants/batch-query")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"variantIds\":[123]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));
        mvc.perform(get("/v1/app/products/not-a-decimal-id"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));
        when(accounts.login(any(), eq("h5")))
                .thenThrow(BusinessException.of(BusinessFailure.INVALID_CREDENTIALS));
        mvc.perform(
                        post("/v1/app/auth/login")
                                .header("X-Client-Type", "h5")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"username\":\"student\",\"password\":\"wrong password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40102));
        when(templateAccounts.login("alice", "wrong-password"))
                .thenThrow(new BizException(BusinessError.INVALID_CREDENTIALS));
        mvc.perform(
                        post("/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"username\":\"alice\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(110001));
        mvc.perform(get("/v1/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(110005));
    }

    @Test
    void publicCatalogAndIdempotentLogoutKeepUniformEnvelope() throws Exception {
        when(catalog.categories()).thenReturn(List.of(new CatalogModels.Category("1", "零食", null)));
        mvc.perform(get("/v1/app/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value("1"))
                .andExpect(jsonPath("$.data[0].name").value("零食"));
        mvc.perform(post("/v1/app/auth/logout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(header().doesNotExist("Set-Cookie"));
    }

    @Test
    void catalogSortQueryBindsLowercaseValuesAndDefaultsToDefault() throws Exception {
        var empty = new CatalogModels.ProductPage(List.of(), 1, 20, 0);
        when(catalog.products(null, null, CatalogModels.ProductSort.DEFAULT, 1, 20))
                .thenReturn(empty);
        when(catalog.products(null, null, CatalogModels.ProductSort.SALES, 1, 20))
                .thenReturn(empty);
        when(catalog.products(null, null, CatalogModels.ProductSort.GROUP_PRICE, 1, 20))
                .thenReturn(empty);

        mvc.perform(get("/v1/app/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isArray());
        mvc.perform(get("/v1/app/products").param("sortBy", "sales"))
                .andExpect(status().isOk());
        mvc.perform(get("/v1/app/products").param("sortBy", "group_price"))
                .andExpect(status().isOk());

        verify(catalog).products(null, null, CatalogModels.ProductSort.DEFAULT, 1, 20);
        verify(catalog).products(null, null, CatalogModels.ProductSort.SALES, 1, 20);
        verify(catalog).products(null, null, CatalogModels.ProductSort.GROUP_PRICE, 1, 20);
    }

    @Test
    void unsupportedContentTypeKeepsProtocolStatusAndUniformResult() throws Exception {
        mvc.perform(
                        post("/v1/app/auth/register")
                                .contentType(MediaType.TEXT_PLAIN)
                                .content("not-json"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value(415))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void unsupportedAcceptStillReturnsJsonErrorEnvelope() throws Exception {
        when(catalog.categories()).thenReturn(List.of());
        mvc.perform(get("/v1/app/categories").accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isNotAcceptable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(406))
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void assistantRoutesUseAppBearerAndUnavailableFeatureDoesNotCallPython() throws Exception {
        mvc.perform(post("/v1/app/assistant/messages").contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"你好\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(40101));
        mvc.perform(post("/internal/ai/assistant/tools/get_current_cart")
                        .header("Authorization", "Bearer " + TOKEN).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        when(accounts.authenticate(TOKEN)).thenReturn(new CustomerSession(7, new byte[32]));
        mvc.perform(post("/v1/app/assistant/messages").header("Authorization", "Bearer " + TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"你好\"}"))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value(50302));
        mvc.perform(post("/v1/app/assistant/messages").header("Authorization", "Bearer " + TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"你好\",\"customerId\":\"8\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(40001));
    }

    @Test
    void assistantHistoryAndStreamUseAppBearerAndPreStreamErrorsRemainJson() throws Exception {
        mvc.perform(get("/v1/app/assistant/conversations"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/v1/app/assistant/conversations/10d9161e-b674-46aa-ac1b-c1c1f9618715/messages"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/v1/app/assistant/messages/stream").accept(MediaType.TEXT_EVENT_STREAM)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"你好\"}"))
                .andExpect(status().isUnauthorized());
        when(accounts.authenticate(TOKEN)).thenReturn(new CustomerSession(7, new byte[32]));
        mvc.perform(post("/v1/app/assistant/messages/stream").header("Authorization", "Bearer " + TOKEN)
                        .accept(MediaType.TEXT_EVENT_STREAM).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"你好\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(50302));
    }

    @Test
    void appRoutesMatchTheApprovedContract() {
        Set<String> actual = new TreeSet<>();
        routes.getHandlerMethods()
                .forEach(
                        (mapping, handler) -> {
                            if (handler.getBeanType()
                                    .getPackageName()
                                    .startsWith("com.dorm.modules.app.controller"))
                                for (String path : mapping.getPatternValues())
                                    for (var method : mapping.getMethodsCondition().getMethods())
                                        if (path.startsWith("/v1/app/")) actual.add(method + " " + path);
                        });
        assertThat(actual)
                .containsExactlyInAnyOrder(
                        "POST /v1/app/assistant/messages",
                        "POST /v1/app/assistant/messages/stream",
                        "GET /v1/app/assistant/conversations",
                        "GET /v1/app/assistant/conversations/{conversationId}/messages",
                        "DELETE /v1/app/assistant/conversations/{conversationId}",
                        "POST /v1/app/assistant/events",
                        "POST /v1/app/auth/register",
                        "POST /v1/app/auth/login",
                        "POST /v1/app/auth/logout",
                        "PATCH /v1/app/account",
                        "PUT /v1/app/account/password",
                        "POST /v1/app/auth/sms-codes",
                        "POST /v1/app/auth/sms-login",
                        "PUT /v1/app/account/phone",
                        "PATCH /v1/app/account/phone",
                        "POST /v1/app/auth/password-reset",
                        "GET /v1/app/shop",
                        "GET /v1/app/account/addresses",
                        "POST /v1/app/account/addresses",
                        "PATCH /v1/app/account/addresses/{addressId}",
                        "DELETE /v1/app/account/addresses/{addressId}",
                        "GET /v1/app/categories",
                        "GET /v1/app/products",
                        "GET /v1/app/products/{productId}",
                        "POST /v1/app/variants/batch-query",
                        "GET /v1/app/cart",
                        "POST /v1/app/cart/items",
                        "PUT /v1/app/cart/items/{variantId}",
                        "PUT /v1/app/cart/selection",
                        "DELETE /v1/app/cart/items",
                        "POST /v1/app/groups",
                        "GET /v1/app/groups",
                        "GET /v1/app/groups/{groupId}",
                        "GET /v1/app/group-invitations/{invitationCode}",
                        "POST /v1/app/group-invitations/{invitationCode}/join",
                        "PUT /v1/app/groups/{groupId}/items/{variantId}",
                        "DELETE /v1/app/groups/{groupId}/membership",
                        "POST /v1/app/groups/{groupId}/cancel",
                        "POST /v1/app/checkout/quote",
                        "POST /v1/app/orders",
                        "GET /v1/app/orders/submissions/{submissionKey}",
                        "GET /v1/app/orders",
                        "GET /v1/app/orders/{orderId}",
                        "POST /v1/app/orders/{orderId}/cancel",
                        "POST /v1/app/orders/{orderId}/payments",
                        "GET /v1/app/payments/{paymentId}",
                        "POST /v1/app/payments/{paymentId}/confirm",
                        "POST /v1/app/orders/{orderId}/refund-requests",
                        "GET /v1/app/refund-requests/{refundRequestId}");
    }

    @Test
    void appOpenApiScopesAuthAndErrorsAndPreservesEveryFieldDescription() throws Exception {
        var app =
                json.readTree(
                        mvc.perform(get("/v3/api-docs/app"))
                                .andExpect(status().isOk())
                                .andReturn()
                                .getResponse()
                                .getContentAsString());
        assertThat(app.at("/components/securitySchemes/appSession/scheme").asText())
                .isEqualTo("bearer");
        assertThat(app.at("/paths/~1v1~1app~1account/patch/security/0/appSession").isArray())
                .isTrue();
        assertThat(
                        app.at(
                                        "/paths/~1v1~1app~1account/patch/responses/401/content/application~1json/schema/$ref")
                                .asText())
                .endsWith("AppErrorResult");
        for (String path : List.of("~1v1~1app~1orders", "~1v1~1app~1orders~1{orderId}~1payments")) {
            assertThat(
                            app.at(
                                            "/paths/"
                                                    + path
                                                    + "/post/responses/201/content/application~1json/schema/$ref")
                                    .asText())
                    .isNotBlank();
            assertThat(
                            app.at(
                                            "/paths/"
                                                    + path
                                                    + "/post/responses/200/content/application~1json/schema/$ref")
                                    .asText())
                    .isNotBlank();
        }
        assertThat(
                        app.at(
                                        "/components/schemas/AppRegisterRequest/properties/acceptedTerms/type")
                                .asText())
                .isEqualTo("boolean");
        assertThat(app.at("/paths/~1v1~1app~1auth~1password-reset/post/security").isMissingNode()).isTrue();
        assertThat(app.at("/paths/~1v1~1app~1account~1phone/patch/security/0/appSession").isArray()).isTrue();
        assertThat(app.at("/components/schemas/AppCustomer/properties/id/type").asText())
                .isEqualTo("string");
        assertThat(
                        app.at("/paths/~1v1~1app~1products/get/parameters").toString())
                .contains(
                        "\"name\":\"sortBy\"",
                        "\"default\":\"default\"",
                        "\"enum\":[\"default\",\"sales\",\"group_price\"]");
        assertThat(app.at("/components/schemas/AppOrderQuoteRequest/required").toString())
                .contains("mode");
        assertThat(app.at("/components/schemas/AppOrderCreateRequest/required").toString())
                .contains("mode", "confirmation");
        assertThat(
                        app.at("/components/schemas/AppCategory/properties/iconUrl/description")
                                .asText())
                .contains("分类图标");
        var schemas = app.at("/components/schemas");
        for (String model :
                List.of(
                        "AppAssistantMessageInput",
                        "AppAssistantMessage",
                        "AppAssistantConversation",
                        "AppAssistantConversationPage",
                        "AppAssistantHistoryMessage",
                        "AppAssistantMessagePage",
                        "AppAssistantRecommendation",
                        "AppAssistantRecommendationItem",
                        "AppAssistantBaseCartItem",
                        "AppAssistantEventInput",
                        "AppRegisterRequest",
                        "AppPasswordLoginResponse",
                        "AppPhoneChangeRequest",
                        "AppPasswordResetRequest",
                        "AppCustomer",
                        "AppCategory",
                        "AppGroupDetail",
                          "AppGroupSummary",
                          "AppGroupPage",
                        "AppOrderQuote",
                        "AppPaymentCreated",
                        "AppPaymentConfirmRequest",
                        "AppRefundDetail")) {
            assertThat(schemas.has(model)).as(model).isTrue();
            var fields = schemas.path(model).path("properties");
            assertThat(fields.isObject()).as(model).isTrue();
            fields.fields()
                    .forEachRemaining(
                            f ->
                                    assertThat(f.getValue().path("description").asText())
                                            .as(model + "." + f.getKey())
                                            .isNotBlank());
        }
        var all =
                json.readTree(
                        mvc.perform(get("/v3/api-docs"))
                                .andExpect(status().isOk())
                                .andReturn()
                                .getResponse()
                                .getContentAsString());
        assertThat(all.at("/components/securitySchemes").isMissingNode()).isTrue();
        assertThat(all.at("/paths/~1v1~1users/get/security").isMissingNode()).isTrue();
        assertThat(all.at("/paths/~1v1~1users/get").isMissingNode()).isFalse();
    }
}
