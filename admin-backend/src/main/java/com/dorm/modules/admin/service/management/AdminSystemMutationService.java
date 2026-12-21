package com.dorm.modules.admin.service.management;

import com.dorm.common.exception.BizException;
import com.dorm.common.exception.BusinessError;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.modules.admin.dto.menu.MenuCreateRequest;
import com.dorm.modules.admin.dto.menu.MenuResponse;
import com.dorm.modules.admin.dto.menu.MenuUpdateRequest;
import com.dorm.modules.admin.dto.role.RoleCreateRequest;
import com.dorm.modules.admin.dto.role.RoleResponse;
import com.dorm.modules.admin.dto.role.RoleUpdateRequest;
import com.dorm.modules.admin.dto.user.UserCreateRequest;
import com.dorm.modules.admin.dto.user.UserResponse;
import com.dorm.modules.admin.dto.user.UserUpdateRequest;
import com.dorm.modules.admin.security.JwtAuthenticationFilter;
import com.dorm.modules.admin.service.management.audit.AdminAuditService;
import com.dorm.modules.admin.service.menu.AdminMenuService;
import com.dorm.modules.admin.service.role.AdminRoleService;
import com.dorm.modules.admin.service.user.AdminUserService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Existing system mutations keep their contracts and join one durable audit transaction. */
@Service
public class AdminSystemMutationService {
    private final AdminUserService users;
    private final AdminRoleService roles;
    private final AdminMenuService menus;
    private final AdminAuditService audit;

    public AdminSystemMutationService(AdminUserService users, AdminRoleService roles,
            AdminMenuService menus, AdminAuditService audit) {
        this.users = users;
        this.roles = roles;
        this.menus = menus;
        this.audit = audit;
    }

    @Transactional
    public UserResponse createUser(UserCreateRequest request) {
        var actor = actor();
        var result = users.createUser(request);
        audit.success(actor, "system.user.create", "admin_user", Long.toString(result.id()),
                "status=" + result.status() + "; roleCodes=" + bounded(result.roleCodes()));
        return result;
    }

    @Transactional
    public UserResponse updateUser(long id, UserUpdateRequest request) {
        var actor = actor();
        var before = users.getUserById(id);
        var result = users.updateUser(id, request);
        audit.success(actor, "system.user.update", "admin_user", Long.toString(id),
                "status=" + before.status() + "->" + result.status()
                        + "; roleCodes=" + bounded(before.roleCodes()) + "->" + bounded(result.roleCodes()));
        return result;
    }

    @Transactional
    public void deleteUser(long id, long currentUserId) {
        var actor = actor();
        users.deleteUser(id, currentUserId);
        audit.success(actor, "system.user.delete", "admin_user", Long.toString(id), "后台账号软删除");
    }

    @Transactional
    public RoleResponse createRole(RoleCreateRequest request) {
        var actor = actor();
        var result = roles.create(request);
        audit.success(actor, "system.role.create", "admin_role", Long.toString(result.id()),
                "status=" + result.status() + "; menuIds=" + bounded(result.menuIds()));
        return result;
    }

    @Transactional
    public RoleResponse updateRole(long id, RoleUpdateRequest request) {
        var actor = actor();
        var before = roles.get(id);
        var result = roles.update(id, request);
        audit.success(actor, "system.role.update", "admin_role", Long.toString(id),
                "status=" + before.status() + "->" + result.status()
                        + "; code=" + before.code() + "->" + result.code()
                        + "; menuIds=" + bounded(before.menuIds()) + "->" + bounded(result.menuIds()));
        return result;
    }

    @Transactional
    public void deleteRole(long id) {
        var actor = actor();
        roles.delete(id);
        audit.success(actor, "system.role.delete", "admin_role", Long.toString(id), "删除未被使用的角色与授权");
    }

    @Transactional
    public MenuResponse createMenu(MenuCreateRequest request) {
        var actor = actor();
        var result = menus.create(request);
        audit.success(actor, "system.menu.create", "admin_menu", Long.toString(result.id()), menuSummary(result));
        return result;
    }

    @Transactional
    public MenuResponse updateMenu(long id, MenuUpdateRequest request) {
        var actor = actor();
        var result = menus.update(id, request);
        audit.success(actor, "system.menu.update", "admin_menu", Long.toString(id), menuSummary(result));
        return result;
    }

    @Transactional
    public void deleteMenu(long id) {
        var actor = actor();
        menus.delete(id);
        audit.success(actor, "system.menu.delete", "admin_menu", Long.toString(id), "停用菜单及其授权入口");
    }

    private String menuSummary(MenuResponse menu) {
        return "menuId=" + shortText(menu.menuId()) + "; parentId=" + shortText(menu.parentId())
                + "; type=" + menu.type() + "; buttonPermission=" + shortText(menu.buttonPermission());
    }

    private String bounded(List<String> values) {
        return values == null ? "[]" : "count:" + values.size() + ",values:"
                + values.stream().limit(12).map(this::shortText).toList();
    }

    private String shortText(String value) {
        return value == null ? "null" : value.substring(0, Math.min(50, value.length()));
    }

    private AuthenticatedUser actor() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes context
                && context.getRequest().getAttribute(JwtAuthenticationFilter.USER_ATTRIBUTE) instanceof AuthenticatedUser actor)
            return actor;
        throw new BizException(BusinessError.AUTH_REQUIRED);
    }
}
