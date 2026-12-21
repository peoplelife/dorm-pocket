package com.dorm.modules.admin.service.auth;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.dorm.common.exception.BizException;
import com.dorm.common.exception.BusinessError;
import com.dorm.modules.admin.entity.UserEntity;
import com.dorm.modules.admin.mapper.MenuMapper;
import com.dorm.modules.admin.mapper.UserMapper;
import com.dorm.modules.admin.mapper.UserRoleMapper;
import com.dorm.modules.admin.model.security.MenuPermission;
import com.dorm.modules.admin.model.security.ActiveRole;
import com.dorm.modules.admin.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;

import java.util.List;

class AdminPasswordLoginTest {
    @Test
    void acceptsTheInitialAdministratorsPasswordAndNeverTheStoredHashAsAPassword() {
        var user = new UserEntity();
        user.id = 1L;
        user.username = "admin";
        user.status = true;
        user.password = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8().encode("test-admin-password");
        var users = mock(UserMapper.class);
        var roles = mock(UserRoleMapper.class);
        var menus = mock(MenuMapper.class);
        when(users.selectOne(any(QueryWrapper.class))).thenReturn(user);
        when(roles.selectActiveRolesByUserId(1L)).thenReturn(List.of(new ActiveRole(1L, "super_admin", "Admin")));
        when(menus.selectActivePermissionsForAllMenus()).thenReturn(List.of(new MenuPermission("home", null)));
        var service = new AdminAuthService(users, roles, menus, new JwtService("01234567890123456789012345678901", false));

        assertThat(service.login("admin", "test-admin-password").token()).isNotBlank();
        for (String invalid : new String[] {"incorrect", user.password, null}) {
            assertThatThrownBy(() -> service.login("admin", invalid))
                    .isInstanceOf(BizException.class)
                    .hasFieldOrPropertyWithValue("error", BusinessError.INVALID_CREDENTIALS);
        }
        user.password = "$argon2id$invalid";
        assertThatThrownBy(() -> service.login("admin", user.password))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("error", BusinessError.INVALID_CREDENTIALS);

        user.password = "legacy-password";
        assertThatThrownBy(() -> service.login("admin", "legacy-password"))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("error", BusinessError.INVALID_CREDENTIALS);
    }
}
