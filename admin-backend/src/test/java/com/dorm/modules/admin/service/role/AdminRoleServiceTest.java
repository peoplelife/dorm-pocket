package com.dorm.modules.admin.service.role;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.dorm.common.exception.BizException;
import com.dorm.common.exception.BusinessError;
import com.dorm.modules.admin.entity.RoleEntity;
import com.dorm.modules.admin.mapper.RoleMapper;
import com.dorm.modules.admin.mapper.RoleMenuMapper;
import com.dorm.modules.admin.mapper.UserRoleMapper;

import org.junit.jupiter.api.Test;

class AdminRoleServiceTest {
    @Test
    void protectsSystemRolesFromDeletion() {
        RoleEntity role = new RoleEntity();
        role.id = 9L;
        role.code = "admin";
        RoleMapper roles = mock(RoleMapper.class);
        when(roles.selectById(9L)).thenReturn(role);
        AdminRoleService service =
                new AdminRoleService(roles, mock(RoleMenuMapper.class), mock(UserRoleMapper.class));

        assertThatThrownBy(() -> service.delete(9L))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("error", BusinessError.SYSTEM_ROLE_PROTECTED);
    }
}
