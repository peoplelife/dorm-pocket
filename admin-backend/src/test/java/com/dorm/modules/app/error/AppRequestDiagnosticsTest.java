package com.dorm.modules.app.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.dorm.common.response.Result;
import com.dorm.common.web.TraceIdFilter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

@ExtendWith(OutputCaptureExtension.class)
class AppRequestDiagnosticsTest {
    private MockMvc mvc;

    @BeforeEach
    void open() {
        mvc = MockMvcBuilders.standaloneSetup(new ProbeController())
                .setControllerAdvice(new AppExceptionAdvice())
                .addFilters(new TraceIdFilter()).build();
    }

    @Test
    void bindingFailureLogsRouteTypeAndTraceWithoutRejectedValues(CapturedOutput output) throws Exception {
        mvc.perform(get("/v1/app/probes/private-invitation-code")
                        .param("page", "private-invalid-value").param("password", "private-password")
                        .header("Authorization", "Bearer private-token")
                        .header("X-Trace-Id", "parameter-diagnostic-trace"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.details").isEmpty());

        assertThat(output.getAll()).contains("App request rejected", "method=GET",
                "route=/v1/app/probes/{invitationCode}", "type=MethodArgumentTypeMismatchException",
                "traceId=parameter-diagnostic-trace");
        assertThat(output.getAll()).doesNotContain("private-invitation-code", "private-invalid-value",
                "private-password", "private-token");
    }

    @Test
    void malformedJsonLogsItsTypeWithoutRequestBody(CapturedOutput output) throws Exception {
        mvc.perform(post("/v1/app/probes")
                        .header("X-Trace-Id", "json-diagnostic-trace")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"private-body-password\","))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(40001));

        assertThat(output.getAll()).contains("App request rejected", "method=POST",
                "route=/v1/app/probes", "type=HttpMessageNotReadableException",
                "traceId=json-diagnostic-trace");
        assertThat(output.getAll()).doesNotContain("private-body-password");
    }

    @RestController
    static class ProbeController {
        @GetMapping("/v1/app/probes/{invitationCode}")
        Result<Void> query(@RequestParam("page") int page) {
            return Result.ok(null, "");
        }

        @PostMapping("/v1/app/probes")
        Result<Void> body(@RequestBody ProbeInput input) {
            return Result.ok(null, "");
        }
    }

    record ProbeInput(String password) {}
}
