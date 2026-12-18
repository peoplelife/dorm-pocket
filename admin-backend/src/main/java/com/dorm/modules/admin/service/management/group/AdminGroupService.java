package com.dorm.modules.admin.service.management.group;

import com.dorm.business.group.model.GroupManagementModels;
import com.dorm.business.group.service.GroupManagementService;
import com.dorm.common.exception.BizException;
import com.dorm.common.exception.BusinessError;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.PermissionChecker;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.group.AdminGroupDtos;
import com.dorm.modules.admin.service.management.AdminManagementInputs;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Set;

@Service
public class AdminGroupService {
    private final GroupManagementService groups;
    private final PermissionChecker permissions;
    public AdminGroupService(GroupManagementService groups, PermissionChecker permissions) { this.groups = groups; this.permissions = permissions; }
    public AdminPage<AdminGroupDtos.GroupSummary> list(String id, String owner, String status, Instant from, Instant to, int page, int size) {
        AdminManagementInputs.page(page, size); AdminManagementInputs.period(from, to);
        var found = groups.list(new GroupManagementModels.Query(AdminManagementInputs.optionalId(id, "id"), AdminManagementInputs.optionalId(owner, "ownerCustomerId"),
                AdminManagementInputs.choice(status, "status", Set.of("open", "locked", "completed", "expired", "cancelled")),
                AdminManagementInputs.utc(from), AdminManagementInputs.utc(to), page, size));
        return AdminPage.of(found.list().stream().map(AdminGroupService::summary).toList(), page, size, found.total());
    }
    public AdminGroupDtos.GroupDetail detail(AuthenticatedUser actor, String id) {
        var found = groups.detail(AdminManagementInputs.id(id, "id"));
        boolean privacy = has(actor, "orders:privacy:read"), invite = has(actor, "group:invite:read");
        var row = found.group();
        return new AdminGroupDtos.GroupDetail(summary(row), Long.toString(row.version()), invite ? row.invitationCode() : null,
                privacy ? new AdminGroupDtos.Shipping(row.buildingName(), row.room(), row.recipientName(), row.recipientPhone()) : null,
                found.members().stream().map(m -> new AdminGroupDtos.Member(Long.toString(m.id()), Long.toString(m.customerId()), m.nickname(), privacy ? m.phone() : mask(m.phone()), timestamp(m.joinedAt()), timestamp(m.leftAt()))).toList(),
                found.items().stream().map(i -> new AdminGroupDtos.Item(Long.toString(i.id()), Long.toString(i.memberId()), Long.toString(i.customerId()), Long.toString(i.variantId()), i.quantity(), i.productName(), i.variantName(), i.priceCents(), i.groupPriceCents())).toList(),
                found.membersTruncated(), found.itemsTruncated());
    }
    private boolean has(AuthenticatedUser actor, String permission) {
        try { permissions.requirePermissions(actor, permission); return true; }
        catch (BizException failure) {
            if (failure.error() == BusinessError.PERMISSION_DENIED || failure.error() == BusinessError.ACCOUNT_WITHOUT_ROLE || failure.error() == BusinessError.ACCOUNT_WITHOUT_PERMISSION) return false;
            throw failure;
        }
    }
    private static AdminGroupDtos.GroupSummary summary(GroupManagementModels.GroupRow row) {
        return new AdminGroupDtos.GroupSummary(Long.toString(row.id()), Long.toString(row.ownerCustomerId()), row.status(), row.minMembers(), row.maxMembers(), row.memberCount(), row.orderId() == null ? null : Long.toString(row.orderId()), timestamp(row.expiresAt()), timestamp(row.createdAt()), timestamp(row.updatedAt()));
    }
    private static String mask(String phone) { return phone == null ? null : phone.length() == 11 ? phone.substring(0, 3) + "****" + phone.substring(7) : "***"; }
    private static Instant timestamp(LocalDateTime value) { return value == null ? null : value.toInstant(ZoneOffset.UTC); }
}
