package com.dorm.modules.admin.service.management.customer;

import com.dorm.business.account.model.CustomerManagementModels;
import com.dorm.business.account.service.CustomerManagementService;
import com.dorm.common.exception.BizException;
import com.dorm.common.exception.BusinessError;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.PermissionChecker;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.customer.AdminCustomerDtos;
import com.dorm.modules.admin.service.management.AdminManagementInputs;
import com.dorm.modules.admin.service.management.audit.AdminAuditContext;
import com.dorm.modules.admin.service.management.audit.AdminAuditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Set;

@Service
public class AdminCustomerService {
    private final CustomerManagementService customers;
    private final PermissionChecker permissions;
    private final AdminAuditService audit;
    public AdminCustomerService(CustomerManagementService customers, PermissionChecker permissions, AdminAuditService audit) { this.customers = customers; this.permissions = permissions; this.audit = audit; }
    public AdminPage<AdminCustomerDtos.CustomerSummary> list(String id, String keyword, String status, Instant from, Instant to, int page, int size) {
        AdminManagementInputs.page(page, size); AdminManagementInputs.period(from, to);
        var found = customers.list(new CustomerManagementModels.Query(AdminManagementInputs.optionalId(id, "id"),
                AdminManagementInputs.optional(keyword, "keyword", 80), AdminManagementInputs.choice(status, "status", Set.of("active", "disabled")),
                AdminManagementInputs.utc(from), AdminManagementInputs.utc(to), page, size));
        return AdminPage.of(found.list().stream().map(AdminCustomerService::summary).toList(), page, size, found.total());
    }
    public AdminCustomerDtos.CustomerDetail detail(AuthenticatedUser actor, String id) {
        var found = customers.detail(AdminManagementInputs.id(id, "id"), has(actor, "orders:read"), has(actor, "group:read"));
        return new AdminCustomerDtos.CustomerDetail(summary(found.customer()), found.recentOrders() == null ? null : found.recentOrders().stream()
                .map(o -> new AdminCustomerDtos.OrderBrief(Long.toString(o.id()), o.lifecycleStatus(), o.totalCents(), timestamp(o.createdAt()))).toList(),
                found.recentGroups() == null ? null : found.recentGroups().stream().map(g -> new AdminCustomerDtos.GroupBrief(Long.toString(g.id()), g.status(), timestamp(g.createdAt()))).toList());
    }
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminCustomerDtos.CustomerDetail setStatus(AuthenticatedUser actor, String id, AdminCustomerDtos.StatusChange input) {
        long key = AdminManagementInputs.id(id, "id");
        AdminAuditContext.target("customer.status", "customer", Long.toString(key));
        var row = customers.setStatus(key, input.status(), input.reason(), input.expectedUpdatedAt());
        audit.success(actor, "customer.status", "customer", Long.toString(key), "status=" + row.status() + ";reason=" + input.reason());
        return detail(actor, id);
    }
    private boolean has(AuthenticatedUser actor, String permission) {
        try { permissions.requirePermissions(actor, permission); return true; }
        catch (BizException failure) {
            if (failure.error() == BusinessError.PERMISSION_DENIED || failure.error() == BusinessError.ACCOUNT_WITHOUT_ROLE || failure.error() == BusinessError.ACCOUNT_WITHOUT_PERMISSION) return false;
            throw failure;
        }
    }
    private static AdminCustomerDtos.CustomerSummary summary(CustomerManagementModels.CustomerRow row) {
        return new AdminCustomerDtos.CustomerSummary(Long.toString(row.id()), row.username(), row.nickname(), mask(row.phone()), row.status(), timestamp(row.createdAt()), timestamp(row.updatedAt()));
    }
    private static String mask(String phone) { return phone == null ? null : phone.length() == 11 ? phone.substring(0, 3) + "****" + phone.substring(7) : "***"; }
    private static Instant timestamp(LocalDateTime value) { return value == null ? null : value.toInstant(ZoneOffset.UTC); }
}
