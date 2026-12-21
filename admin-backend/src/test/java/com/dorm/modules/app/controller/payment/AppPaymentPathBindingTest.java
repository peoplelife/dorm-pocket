package com.dorm.modules.app.controller.payment;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.dorm.modules.app.dto.payment.AppPaymentDtos;
import com.dorm.modules.app.error.AppExceptionAdvice;
import com.dorm.modules.app.security.AppPrincipal;
import com.dorm.modules.app.service.payment.AppPaymentService;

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

class AppPaymentPathBindingTest {
    private final AppPaymentService payments = mock(AppPaymentService.class);
    private MockMvc mvc;

    @BeforeEach
    void withoutCompilerParameterNames() {
        mvc = MockMvcBuilders.standaloneSetup(new AppPaymentController(payments))
                .setControllerAdvice(new AppExceptionAdvice())
                .build();
        var adapter = mvc.getDispatcherServlet().getWebApplicationContext()
                .getBean(RequestMappingHandlerAdapter.class);
        // IDEA incremental compilation can omit -parameters; HTTP binding must still work.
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
                new UsernamePasswordAuthenticationToken(new AppPrincipal(7, new byte[32]), null, List.of()));
    }

    @AfterEach
    void clearIdentity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createPaymentReturnsPasswordAuthorizationWithoutCompilerParameterNames() throws Exception {
        var launch = new AppPaymentDtos.Launch("password", null, null, null, null, null, null, null, null, null);
        var response = new AppPaymentDtos.PaymentResponse(
                "9", "3", "processing", "wechat_h5", 890, Instant.now().plusSeconds(900), launch);
        when(payments.create(7, 3, "h5", "wechat_h5"))
                .thenReturn(new AppPaymentDtos.PreparedPayment(response, true));

        mvc.perform(post("/v1/app/orders/3/payments")
                        .header("X-Client-Type", "h5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scene\":\"wechat_h5\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.paymentId").value("9"))
                .andExpect(jsonPath("$.data.launch.type").value("password"));
        verify(payments).create(7, 3, "h5", "wechat_h5");
    }

    @Test
    void confirmPaymentBindsPaymentIdWithoutCompilerParameterNames() throws Exception {
        when(payments.confirm(7, 9, "123456")).thenReturn(paymentStatus());

        mvc.perform(post("/v1/app/payments/9/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isAcceptedForOrder").value(true));
        verify(payments).confirm(7, 9, "123456");
    }

    @Test
    void readPaymentBindsPaymentIdWithoutCompilerParameterNames() throws Exception {
        when(payments.status(7, 9)).thenReturn(paymentStatus());

        mvc.perform(get("/v1/app/payments/9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("9"));
        verify(payments).status(7, 9);
    }

    private AppPaymentDtos.PaymentStatusResponse paymentStatus() {
        return new AppPaymentDtos.PaymentStatusResponse(
                "9", "3", "wechat_h5", "succeeded", 890, 890, Instant.now(),
                Instant.now().plusSeconds(900), true, false);
    }
}
