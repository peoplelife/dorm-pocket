package com.dorm.business.payment.job;

import com.dorm.business.error.BusinessException;
import com.dorm.business.payment.service.PaymentService;
import com.dorm.business.refund.service.RefundService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Opt-in only after a real merchant adapter is installed; never calls a channel under DB locks. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(
        prefix = "dorm.payment",
        name = "reconciliation-enabled",
        havingValue = "true")
public class PaymentReconciliationJobs {
    private static final Logger LOGGER = LoggerFactory.getLogger(PaymentReconciliationJobs.class);
    private final PaymentService paymentService;
    private final RefundService refundService;

    public PaymentReconciliationJobs(PaymentService paymentService, RefundService refundService) {
        this.paymentService = paymentService;
        this.refundService = refundService;
    }

    @Scheduled(fixedDelayString = "${dorm.payment.reconciliation-delay-ms:10000}")
    public void reconcile() {
        for (Long id : paymentService.reconcilablePaymentIds())
            safely(() -> paymentService.reconcile(id));
        for (Long id : refundService.reconcilableRefundIds())
            safely(() -> refundService.executeApproved(id));
    }

    private void safely(Runnable operation) {
        try {
            operation.run();
        } catch (BusinessException failure) {
            LOGGER.warn("Payment channel reconciliation pending reason={}", failure.reason());
        } catch (RuntimeException failure) {
            LOGGER.error(
                    "Dorm channel reconciliation failed type={}",
                    failure.getClass().getSimpleName());
        }
    }
}
