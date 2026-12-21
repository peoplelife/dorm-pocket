package com.dorm.modules.app.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.dorm.modules.app.controller.address.AppAddressController;
import com.dorm.modules.app.controller.order.AppOrderController;
import com.dorm.modules.app.controller.refund.AppRefundController;
import com.dorm.modules.app.dto.address.AppAddressDtos;
import com.dorm.modules.app.dto.order.AppOrderDtos;
import com.dorm.modules.app.dto.refund.AppRefundDtos;
import com.dorm.modules.app.error.AppExceptionAdvice;
import com.dorm.modules.app.security.AppPrincipal;
import com.dorm.modules.app.service.address.AppAddressService;
import com.dorm.modules.app.service.order.AppOrderService;
import com.dorm.modules.app.service.refund.AppRefundService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.List;
import java.util.Set;

class AppResourceParameterBindingTest {
    private final AppAddressService addresses = mock(AppAddressService.class);
    private final AppOrderService orders = mock(AppOrderService.class);
    private final AppRefundService refunds = mock(AppRefundService.class);
    private MockMvc mvc;

    @BeforeEach
    void withoutCompilerParameterNames() {
        mvc = MockMvcBuilders.standaloneSetup(
                        new AppAddressController(addresses),
                        new AppOrderController(orders),
                        new AppRefundController(refunds))
                .setControllerAdvice(new AppExceptionAdvice())
                .build();
        var adapter = mvc.getDispatcherServlet().getWebApplicationContext()
                .getBean(RequestMappingHandlerAdapter.class);
        adapter.setParameterNameDiscoverer(new ParameterNameDiscoverer() {
            @Override
            public String[] getParameterNames(Method method) {
                return null;
            }

            @Override
            public String[] getParameterNames(Constructor<?> constructor) {
                return null;
            }
        });
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        new AppPrincipal(7, new byte[32]), null, List.of()));
    }

    @AfterEach
    void clearIdentity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void addressPatchBindsAddressIdWithoutCompilerParameterNames() throws Exception {
        var update = new AppAddressDtos.PatchRequest(null, "415", null, null, null, Set.of("room"));
        var now = Instant.parse("2026-12-11T00:00:00Z");
        when(addresses.patch(7, 23, update)).thenReturn(new AppAddressDtos.AddressResponse(
                "23", "南苑6栋", "415", "同学", "13800000000", false, now, now));

        mvc.perform(patch("/v1/app/account/addresses/23")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"room\":\"415\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").value("23"))
                .andExpect(jsonPath("$.data.room").value("415"));

        verify(addresses).patch(7, 23, update);
    }

    @Test
    void addressDeleteBindsAddressIdWithoutCompilerParameterNames() throws Exception {
        mvc.perform(delete("/v1/app/account/addresses/23"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").isEmpty());

        verify(addresses).delete(7, 23);
    }

    @Test
    void orderPageDefaultsBindWithoutCompilerParameterNames() throws Exception {
        when(orders.page(7, "all", 1, 20))
                .thenReturn(new AppOrderDtos.Page(List.of(), 1, 20, 0));

        mvc.perform(get("/v1/app/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.pageSize").value(20));

        verify(orders).page(7, "all", 1, 20);
    }

    @Test
    void orderPageBindsRequestedTabAndPaginationWithoutCompilerParameterNames() throws Exception {
        when(orders.page(7, "completed", 2, 6))
                .thenReturn(new AppOrderDtos.Page(List.of(), 2, 6, 0));

        mvc.perform(get("/v1/app/orders")
                        .param("tab", "completed").param("page", "2").param("pageSize", "6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.page").value(2))
                .andExpect(jsonPath("$.data.pageSize").value(6));

        verify(orders).page(7, "completed", 2, 6);
    }

    @Test
    void orderDetailBindsOrderIdWithoutCompilerParameterNames() throws Exception {
        mvc.perform(get("/v1/app/orders/31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        verify(orders).detail(7, 31);
    }

    @Test
    void orderCancelBindsOrderIdAndReasonWithoutCompilerParameterNames() throws Exception {
        when(orders.cancel(7, 31, "暂时不买了")).thenReturn(new AppOrderDtos.Cancelled(
                "31", "closed", Instant.parse("2026-12-11T00:00:00Z"), "暂时不买了"));

        mvc.perform(post("/v1/app/orders/31/cancel")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"暂时不买了\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.orderId").value("31"))
                .andExpect(jsonPath("$.data.lifecycleStatus").value("closed"));

        verify(orders).cancel(7, 31, "暂时不买了");
    }

    @Test
    void orderSubmissionBindsOriginalKeyWithoutCompilerParameterNames() throws Exception {
        String key = "400bffab-9769-48e8-aab4-7e78f04766a4";
        when(orders.submission(7, key))
                .thenReturn(new AppOrderDtos.Submission("not_found", null, null, null, null, null));

        mvc.perform(get("/v1/app/orders/submissions/" + key))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.state").value("not_found"));

        verify(orders).submission(7, key);
    }

    @Test
    void refundCreateBindsOrderIdWithoutCompilerParameterNames() throws Exception {
        when(refunds.create(7, 31, "少了一件商品")).thenReturn(new AppRefundDtos.RefundCreated(
                "41", "pending_review", 690, Instant.parse("2026-12-11T00:00:00Z")));

        mvc.perform(post("/v1/app/orders/31/refund-requests")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"少了一件商品\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.refundRequestId").value("41"));

        verify(refunds).create(7, 31, "少了一件商品");
    }

    @Test
    void refundDetailBindsRefundRequestIdWithoutCompilerParameterNames() throws Exception {
        when(refunds.detail(7, 41)).thenReturn(new AppRefundDtos.RefundDetail(
                "41", "31", "customer", "少了一件商品", 690, 0, "pending_review", "审核中", null,
                Instant.parse("2026-12-11T00:00:00Z"), null, List.of()));

        mvc.perform(get("/v1/app/refund-requests/41"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").value("41"));

        verify(refunds).detail(7, 41);
    }
}
