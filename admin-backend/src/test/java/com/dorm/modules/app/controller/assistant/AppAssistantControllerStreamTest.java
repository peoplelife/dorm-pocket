package com.dorm.modules.app.controller.assistant;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.dorm.common.web.TraceIdFilter;
import com.dorm.modules.app.client.assistant.AppAssistantClient;
import com.dorm.modules.app.dto.assistant.AppAssistantDtos;
import com.dorm.modules.app.security.*;
import com.dorm.modules.app.service.assistant.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Executors;

class AppAssistantControllerStreamTest {
    @Test void capturesTrustedIdentityAndRequestMetadataBeforeTheAsyncBodyRuns() throws Exception {
        var client=mock(AppAssistantClient.class);
        var controller=new AppAssistantController(new AppAssistantService(client,true),mock(AssistantObservability.class));
        var request=new MockHttpServletRequest();request.setAttribute(TraceIdFilter.ATTRIBUTE_NAME,"trace-before-async");
        request.addHeader("X-Customer-Id","99");request.addHeader("Authorization","Bearer customer-secret");
        var before=Instant.now();
        when(client.stream(eq(7L),eq("ios"),eq("trace-before-async"),any(),any())).thenAnswer(call->{
            Instant deadline=call.getArgument(3);AppAssistantDtos.MessageInput input=call.getArgument(4);
            assertThat(deadline).isAfter(before).isBefore(before.plusSeconds(31));
            assertThat(input.text()).isEqualTo("你好");
            return (StreamingResponseBody) output->{
                assertThat(AppIdentity.optionalCustomerId()).isNull();
                output.write("event: status\ndata: {\"text\":\"正在查询\"}\n\n".getBytes(StandardCharsets.UTF_8));output.flush();
            };
        });
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new AppPrincipal(7,new byte[32]),null,List.of()));
        org.springframework.http.ResponseEntity<StreamingResponseBody> response;
        try { response=controller.stream(new AppAssistantDtos.MessageInput(null," 你好 "),"ios",request); }
        finally { SecurityContextHolder.clearContext(); }
        assertThat(response.getHeaders().getContentType().toString()).isEqualTo("text/event-stream");
        assertThat(response.getHeaders().getFirst("X-Accel-Buffering")).isEqualTo("no");
        assertThat(response.getHeaders().getCacheControl()).contains("no-cache");
        var output=new ByteArrayOutputStream();
        try(var executor=Executors.newVirtualThreadPerTaskExecutor()) { executor.submit(()->{response.getBody().writeTo(output);return null;}).get(); }
        assertThat(output.toString(StandardCharsets.UTF_8)).contains("正在查询");
        verify(client).stream(eq(7L),eq("ios"),eq("trace-before-async"),any(),any());
    }
}
