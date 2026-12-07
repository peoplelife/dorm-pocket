package com.dorm.business.group.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import java.time.Instant;

class GroupInvitationRateLimiterTest {
    @Test
    void invitationSourcesHaveIndependentTenAttemptWindows() {
        var limiter = new GroupInvitationRateLimiter();
        var now = Instant.parse("2026-11-26T00:00:00Z");
        for (int attempt = 0; attempt < 10; attempt++) {
            assertThat(limiter.tryAcquire("dorm-group-preview:source-a", now)).isTrue();
        }
        assertThat(limiter.tryAcquire("dorm-group-preview:source-a", now.plusSeconds(59)))
                .isFalse();
        assertThat(limiter.tryAcquire("dorm-group-preview:source-b", now.plusSeconds(59))).isTrue();
        assertThat(limiter.tryAcquire("dorm-group-preview:source-a", now.plusSeconds(60))).isTrue();
    }
}
