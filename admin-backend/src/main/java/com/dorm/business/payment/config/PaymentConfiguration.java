package com.dorm.business.payment.config;

import com.dorm.business.payment.gateway.PlaceholderPaymentGateway;
import com.dorm.business.payment.gateway.PaymentGateway;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PaymentConfiguration {
    @Bean
    @ConditionalOnMissingBean(PaymentGateway.class)
    PaymentGateway paymentGateway() {
        return new PlaceholderPaymentGateway();
    }
}
