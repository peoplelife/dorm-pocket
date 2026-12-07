package com.dorm.business.account.service;

import static org.assertj.core.api.Assertions.*;

import com.dorm.business.account.client.RedisSmsStore;
import com.dorm.business.account.client.SmsSender;
import com.dorm.business.account.client.SmsStore;
import com.dorm.business.account.config.AuthProperties;
import com.dorm.business.account.security.AuthRateLimit;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Explicitly opts into an isolated local Redis, database15; never flushes any database. */
@EnabledIfEnvironmentVariable(named = "DORM_TEST_REDIS_PORT", matches = "[0-9]+")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SmsRedisTest {
    private LettuceConnectionFactory connection;
    private StringRedisTemplate redis;
    private RedisSmsStore store;
    private SmsService sms;
    private AuthProperties settings;
    private final AtomicReference<String> delivered = new AtomicReference<>();
    private final AtomicBoolean supplierFailure = new AtomicBoolean();
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();

    @BeforeAll
    void open() {
        var config =
                new RedisStandaloneConfiguration(
                        "127.0.0.1", Integer.parseInt(System.getenv("DORM_TEST_REDIS_PORT")));
        config.setDatabase(15);
        connection = new LettuceConnectionFactory(config);
        connection.afterPropertiesSet();
        connection.start();
        redis = new StringRedisTemplate(connection);
    }

    @BeforeEach
    void reset() {
        clean();
        settings = new AuthProperties();
        delivered.set(null);
        supplierFailure.set(false);
        store = new RedisSmsStore(redis, json, settings);
        var beans = new StaticListableBeanFactory();
        beans.addBean(
                "testOnlySender",
                (SmsSender)
                        (phone, purpose, code) -> {
                            if (supplierFailure.get())
                                throw new IllegalStateException("test-only unavailable");
                            delivered.set(code);
                        });
        sms = new SmsService(store, beans.getBeanProvider(SmsSender.class), settings);
    }

    private void clean() {
        var keys = redis.keys("dorm:*");
        if (keys != null && !keys.isEmpty()) redis.delete(keys);
    }

    @AfterAll
    void close() {
        if (redis != null) clean();
        if (connection != null) connection.destroy();
    }

    private void error(
            BusinessFailure reason, org.assertj.core.api.ThrowableAssert.ThrowingCallable action) {
        assertThatThrownBy(action)
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.reason()).isEqualTo(reason));
    }

    @Test
    void missingSupplierFailsWithoutInventingCodeOrSuccess() {
        var beans = new StaticListableBeanFactory();
        var disabled = new SmsService(store, beans.getBeanProvider(SmsSender.class), settings);
        error(
                BusinessFailure.FEATURE_UNAVAILABLE,
                () -> disabled.send("13900000101", "login", null, "127.0.0.1"));
        assertThat(redis.keys("dorm:*")).isEmpty();
    }

    @Test
    void storesSaltedHashWithTtlAndBindsPurposePhoneAndCustomer() throws Exception {
        var response = sms.send("13900000102", "bind_phone", 7L, "127.0.0.1");
        String code = delivered.get();
        assertThat(code).matches("[0-9]{6}");
        assertThat(response.resendAfterSeconds()).isEqualTo(60);
        String stored = redis.opsForValue().get("dorm:sms:challenge:" + response.challengeId());
        var challenge = json.readValue(stored, SmsStore.Challenge.class);
        assertThat(challenge.hash()).startsWith("$argon2id$").isNotEqualTo(code);
        assertThat(redis.getExpire("dorm:sms:challenge:" + response.challengeId()))
                .isBetween(1L, 300L);
        error(
                BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> sms.verify(response.challengeId(), "13900000102", "login", 7L, code));
        error(
                BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> sms.verify(response.challengeId(), "13900000103", "bind_phone", 7L, code));
        error(
                BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> sms.verify(response.challengeId(), "13900000102", "bind_phone", 8L, code));
        sms.verify(response.challengeId(), "13900000102", "bind_phone", 7L, code);
        error(
                BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> sms.verify(response.challengeId(), "13900000102", "bind_phone", 7L, code));
    }

    @Test
    void fiveWrongAttemptsExhaustChallenge() {
        var response = sms.send("13900000104", "login", null, "127.0.0.1");
        String code = delivered.get();
        String wrong = "000000".equals(code) ? "000001" : "000000";
        for (int attempt = 0; attempt < 5; attempt++)
            error(
                    BusinessFailure.INVALID_VERIFICATION_CODE,
                    () -> sms.verify(response.challengeId(), "13900000104", "login", null, wrong));
        error(
                BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> sms.verify(response.challengeId(), "13900000104", "login", null, code));
    }

    @Test
    void parallelCorrectCodeCanBeConsumedOnlyOnce() throws Exception {
        var response = sms.send("13900000105", "login", null, "127.0.0.1");
        String code = delivered.get();
        var start = new CountDownLatch(1);
        var successful = new AtomicInteger();
        try (var pool = Executors.newFixedThreadPool(4)) {
            var tasks =
                    java.util.stream.IntStream.range(0, 4)
                            .mapToObj(
                                    i ->
                                            pool.submit(
                                                    () -> {
                                                        start.await();
                                                        try {
                                                            sms.verify(
                                                                    response.challengeId(),
                                                                    "13900000105",
                                                                    "login",
                                                                    null,
                                                                    code);
                                                            successful.incrementAndGet();
                                                        } catch (BusinessException e) {
                                                            assertThat(e.reason())
                                                                    .isEqualTo(
                                                                            BusinessFailure
                                                                                    .INVALID_VERIFICATION_CODE);
                                                        }
                                                        return true;
                                                    }))
                            .toList();
            start.countDown();
            for (var task : tasks) task.get(15, TimeUnit.SECONDS);
        }
        assertThat(successful).hasValue(1);
    }

    @Test
    void onlySuccessfulResendInvalidatesPriorCode() {
        String phone = "13900000106";
        var first = sms.send(phone, "login", null, "127.0.0.1");
        String firstCode = delivered.get();
        error(BusinessFailure.RATE_LIMITED, () -> sms.send(phone, "login", null, "127.0.0.1"));
        redis.delete("dorm:sms:cooldown:" + phone);
        var second = sms.send(phone, "login", null, "127.0.0.1");
        String secondCode = delivered.get();
        error(
                BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> sms.verify(first.challengeId(), phone, "login", null, firstCode));
        redis.delete("dorm:sms:cooldown:" + phone);
        supplierFailure.set(true);
        error(
                BusinessFailure.DEPENDENCY_UNAVAILABLE,
                () -> sms.send(phone, "login", null, "127.0.0.1"));
        sms.verify(second.challengeId(), phone, "login", null, secondCode);
    }

    @Test
    void enforcesPhoneSourceAndGlobalQuotaAtomically() {
        settings.setSmsPhoneHourlyLimit(1);
        store.reserveSend("13900000107", "source-a");
        redis.delete("dorm:sms:cooldown:13900000107");
        error(BusinessFailure.RATE_LIMITED, () -> store.reserveSend("13900000107", "source-b"));
        clean();
        settings.setSmsSourceHourlyLimit(1);
        store.reserveSend("13900000108", "source-c");
        error(BusinessFailure.RATE_LIMITED, () -> store.reserveSend("13900000109", "source-c"));
        clean();
        settings.setSmsGlobalHourlyLimit(1);
        store.reserveSend("13900000110", "source-d");
        error(BusinessFailure.RATE_LIMITED, () -> store.reserveSend("13900000111", "source-e"));
    }

    @Test
    void loginThrottleUsesIdentityAndSourceRatherThanClientClaims() {
        settings.setAuthAttemptsPerMinute(1);
        var limit = new AuthRateLimit(redis, settings);
        limit.check("student-a", "source-a");
        error(BusinessFailure.RATE_LIMITED, () -> limit.check("student-a", "source-b"));
        error(BusinessFailure.RATE_LIMITED, () -> limit.check("student-b", "source-a"));
    }
}
