package com.dorm.modules.admin.service.auth;

import com.dorm.common.exception.BizException;
import com.dorm.common.exception.BusinessError;
import com.dorm.modules.admin.dto.auth.LoginResponse;
import com.dorm.modules.admin.entity.UserEntity;
import com.dorm.modules.admin.entity.UserOAuthAccountEntity;
import com.dorm.modules.admin.entity.UserRoleEntity;
import com.dorm.modules.admin.mapper.RoleMapper;
import com.dorm.modules.admin.mapper.UserMapper;
import com.dorm.modules.admin.mapper.UserOAuthAccountMapper;
import com.dorm.modules.admin.mapper.UserRoleMapper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
public class AdminGitHubRegistrationService {
    private final UserMapper users;
    private final RoleMapper roles;
    private final UserRoleMapper userRoles;
    private final UserOAuthAccountMapper accounts;
    private final AdminAuthService auth;

    public AdminGitHubRegistrationService(
            UserMapper users,
            RoleMapper roles,
            UserRoleMapper userRoles,
            UserOAuthAccountMapper accounts,
            AdminAuthService auth) {
        this.users = users;
        this.roles = roles;
        this.userRoles = userRoles;
        this.accounts = accounts;
        this.auth = auth;
    }

    @Transactional
    public LoginResponse register(AdminGitHubOAuthClient.Profile profile) {
        var role = roles.selectActiveByCode("user");
        if (role == null) throw new BizException(BusinessError.ACCOUNT_WITHOUT_ROLE);
        var now = LocalDateTime.now(ZoneOffset.UTC);
        var user = new UserEntity();
        user.username = "github_" + UUID.randomUUID().toString().replace("-", "");
        user.nickname = profile.login().substring(0, Math.min(profile.login().length(), 50));
        user.status = true;
        user.createdAt = now;
        user.updatedAt = now;
        users.insert(user);

        var assignment = new UserRoleEntity();
        assignment.userId = user.id;
        assignment.roleId = role.id;
        assignment.createdAt = now;
        assignment.updatedAt = now;
        userRoles.insert(assignment);

        var account = new UserOAuthAccountEntity();
        account.userId = user.id;
        account.provider = "github";
        account.providerUserId = profile.id();
        account.providerUsername = profile.login();
        account.createdAt = now;
        account.updatedAt = now;
        accounts.insert(account);
        // Login permission checks join this transaction, so an unusable account is rolled back too.
        return auth.loginTrustedUser(user.id);
    }
}
