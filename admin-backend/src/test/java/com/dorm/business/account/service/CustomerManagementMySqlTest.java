package com.dorm.business.account.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.dorm.business.account.mapper.AccountMapper;
import com.dorm.business.account.mapper.CustomerManagementMapper;
import com.dorm.business.account.config.AuthProperties;
import com.dorm.business.account.model.AccountModels.LoginCommand;
import com.dorm.business.account.security.Passwords;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.PermissionChecker;
import com.dorm.modules.admin.dto.management.customer.AdminCustomerDtos.StatusChange;
import com.dorm.modules.admin.mapper.audit.AdminAuditMapper;
import com.dorm.modules.admin.service.management.audit.AdminAuditService;
import com.dorm.modules.admin.service.management.customer.AdminCustomerService;
import com.dorm.testsupport.MySqlTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@EnabledIfEnvironmentVariable(named = "DORM_TEST_JDBC_URL", matches = ".+")
class CustomerManagementMySqlTest {
    @Test
    void disablingCustomerRevokesEverySessionAndEnablingDoesNotRestoreThem() throws Exception {
        try (var db = new MySqlTestSupport()) {
            db.jdbc.update("INSERT INTO customers(id,username,password_hash,phone,nickname,status,created_at,updated_at) VALUES(1,'test_user','test_hash','13800138000','同学','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
            db.jdbc.update("INSERT INTO customer_sessions(customer_id,token_hash,client_type,expires_at,created_at) VALUES(1,UNHEX(SHA2('session1',256)),'h5',DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 1 DAY),UTC_TIMESTAMP(6)),(1,UNHEX(SHA2('session2',256)),'ios',DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 1 DAY),UTC_TIMESTAMP(6))");
            var accounts = db.mapper(AccountMapper.class);
            var service = new CustomerManagementService(db.mapper(CustomerManagementMapper.class), accounts);
            var version = accounts.username("test_user").updatedAt().toInstant(ZoneOffset.UTC);
            db.tx(() -> service.setStatus(1, "disabled", "经营状态调整", version));
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM customer_sessions WHERE revoked_at IS NULL", Integer.class)).isZero();
            var disabledVersion = accounts.username("test_user").updatedAt().toInstant(ZoneOffset.UTC);
            db.tx(() -> service.setStatus(1, "active", "经营状态调整", disabledVersion));
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM customer_sessions WHERE revoked_at IS NULL", Integer.class)).isZero();
            assertThat(accounts.username("test_user").phone()).isEqualTo("13800138000");
        }
    }

    @Test
    void failedAuditRollsBackCustomerStatusAndRevocationTogether() throws Exception {
        try (var db = new MySqlTestSupport()) {
            db.jdbc.update("INSERT INTO customers(id,phone,nickname,status,created_at,updated_at) VALUES(1,'13800138000','同学','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
            db.jdbc.update("INSERT INTO customer_sessions(customer_id,token_hash,client_type,expires_at,created_at) VALUES(1,UNHEX(SHA2('session1',256)),'h5',DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 1 DAY),UTC_TIMESTAMP(6))");
            var accounts = db.mapper(AccountMapper.class);
            var domain = new CustomerManagementService(db.mapper(CustomerManagementMapper.class), accounts);
            var failingAudit = mock(AdminAuditMapper.class);
            when(failingAudit.insert(any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                    .thenThrow(new IllegalStateException("test audit unavailable"));
            var entry = new AdminCustomerService(domain, mock(PermissionChecker.class), new AdminAuditService(failingAudit));
            var request = new StatusChange("disabled", "经营调整", db.mapper(CustomerManagementMapper.class).get(1).updatedAt().toInstant(ZoneOffset.UTC));
            assertThatThrownBy(() -> db.tx(() -> entry.setStatus(new AuthenticatedUser(7, "owner", List.of()), "1", request)))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(db.mapper(CustomerManagementMapper.class).get(1).status()).isEqualTo("active");
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM customer_sessions WHERE revoked_at IS NULL", Integer.class)).isEqualTo(1);
        }
    }

    @Test
    void passwordLoginWaitingOnCustomerLockCannotIssueAnActiveSessionAfterDisable() throws Exception {
        try (var db = new MySqlTestSupport(); var pool = Executors.newSingleThreadExecutor()) {
            var passwords = new Passwords();
            String password = "B3 customer login fixture phrase";
            db.jdbc.update("INSERT INTO customers(id,username,password_hash,nickname,status,created_at,updated_at) VALUES(1,'test_user',?,'同学','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))", passwords.encode(password));
            var accounts = db.mapper(AccountMapper.class);
            var domain = new CustomerManagementService(db.mapper(CustomerManagementMapper.class), accounts);
            var login = new AccountService(accounts, passwords, mock(SmsService.class), db.transactions, new AuthProperties());
            var started = new CountDownLatch(1);
            var task = new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.Future<BusinessFailure>>();
            db.tx(() -> {
                var before = accounts.lock(1);
                task.set(pool.submit(() -> {
                    started.countDown();
                    try { login.login(new LoginCommand("test_user", password), "h5"); throw new AssertionError("Disabled login unexpectedly succeeded"); }
                    catch (BusinessException error) { return error.reason(); }
                }));
                try {
                    assertThat(started.await(10, TimeUnit.SECONDS)).isTrue();
                    assertThatThrownBy(() -> task.get().get(250, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
                } catch (InterruptedException error) { Thread.currentThread().interrupt(); throw new AssertionError(error); }
                domain.setStatus(1, "disabled", "经营禁用", before.updatedAt().toInstant(ZoneOffset.UTC));
            });
            assertThat(task.get().get(10, TimeUnit.SECONDS)).isEqualTo(BusinessFailure.FORBIDDEN);
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM customer_sessions WHERE revoked_at IS NULL", Integer.class)).isZero();
        }
    }
}
