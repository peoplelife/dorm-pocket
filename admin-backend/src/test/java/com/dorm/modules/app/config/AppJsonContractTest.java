package com.dorm.modules.app.config;

import static org.assertj.core.api.Assertions.*;

import com.dorm.modules.app.dto.account.AppAccountDtos;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.http.MockHttpInputMessage;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

class AppJsonContractTest {
    private MappingJackson2HttpMessageConverter converter() {
        var converters = new ArrayList<HttpMessageConverter<?>>();
        new AppJsonConfiguration(new ObjectMapper().findAndRegisterModules())
                .extendMessageConverters(converters);
        return (MappingJackson2HttpMessageConverter) converters.getFirst();
    }

    private Object read(String value) throws Exception {
        var input = new MockHttpInputMessage(value.getBytes(StandardCharsets.UTF_8));
        input.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return converter().read(AppAccountDtos.RegisterRequest.class, input);
    }

    @Test
    void requestTypesAndOverpostingAreRejectedRatherThanCoerced() throws Exception {
        assertThat(
                        read(
                                "{\"username\":\"student\",\"password\":\"correct dorm secret\",\"nickname\":\"同学\",\"acceptedTerms\":true}"))
                .isInstanceOf(AppAccountDtos.RegisterRequest.class);
        for (String body :
                new String[] {
                    "{\"username\":1234,\"password\":\"correct dorm secret\",\"nickname\":\"同学\",\"acceptedTerms\":true}",
                    "{\"username\":\"student\",\"password\":123456789012345,\"nickname\":\"同学\",\"acceptedTerms\":true}",
                    "{\"username\":\"student\",\"password\":\"correct dorm secret\",\"nickname\":\"同学\",\"acceptedTerms\":\"true\"}",
                    "{\"username\":\"student\",\"password\":\"correct dorm secret\",\"nickname\":\"同学\",\"acceptedTerms\":true,\"role\":\"admin\"}"
                })
            assertThatThrownBy(() -> read(body))
                    .isInstanceOf(
                            org.springframework.http.converter.HttpMessageNotReadableException
                                    .class);
    }

    @Test
    void scopedConverterNeverChangesTemplateRequestsOrAnyResponses() {
        var converter = converter();
        assertThat(
                        converter.canRead(
                                AppAccountDtos.RegisterRequest.class, MediaType.APPLICATION_JSON))
                .isTrue();
        assertThat(converter.canRead(String.class, MediaType.APPLICATION_JSON)).isFalse();
        assertThat(converter.canWrite(AppAccountDtos.Registered.class, MediaType.APPLICATION_JSON))
                .isFalse();
    }

    @Test
    void confirmedMoneyRequiresEveryAmountAndDoesNotTreatNullAsZero() throws Exception {
        String valid =
                "{\"itemsAmountCents\":500,\"discountCents\":0,\"deliveryFeeCents\":0,\"totalCents\":500}";
        for (String body :
                new String[] {
                    valid.replace("\"discountCents\":0,", ""),
                    valid.replace("\"discountCents\":0", "\"discountCents\":null")
                }) {
            var input = new MockHttpInputMessage(body.getBytes(StandardCharsets.UTF_8));
            input.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            assertThatThrownBy(
                            () ->
                                    converter()
                                            .read(
                                                    com.dorm.modules.app.dto.order
                                                            .AppOrderDtos.Money.class,
                                                    input))
                    .isInstanceOf(
                            org.springframework.http.converter.HttpMessageNotReadableException
                                    .class);
        }
    }
}
