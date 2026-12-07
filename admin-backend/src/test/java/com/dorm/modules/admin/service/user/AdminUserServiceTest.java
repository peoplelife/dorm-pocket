package com.dorm.modules.admin.service.user;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.dorm.common.exception.BizException;
import com.dorm.common.exception.BusinessError;
import com.dorm.modules.admin.entity.UserEntity;
import com.dorm.modules.admin.mapper.RoleMapper;
import com.dorm.modules.admin.mapper.UserMapper;
import com.dorm.modules.admin.mapper.UserRoleMapper;

import org.junit.jupiter.api.Test;

class AdminUserServiceTest {
    @Test
    void preventsDeletingTheCurrentUser() {
        UserMapper users = mock(UserMapper.class);
        when(users.selectById(42L)).thenReturn(new UserEntity());
        AdminUserService service =
                new AdminUserService(users, mock(RoleMapper.class), mock(UserRoleMapper.class));

        assertThatThrownBy(() -> service.deleteUser(42L, 42L))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("error", BusinessError.CANNOT_DELETE_SELF);
    }
}
