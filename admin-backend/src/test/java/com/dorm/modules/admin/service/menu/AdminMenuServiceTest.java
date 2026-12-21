package com.dorm.modules.admin.service.menu;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dorm.common.exception.BizException;
import com.dorm.common.exception.BusinessError;
import com.dorm.modules.admin.entity.MenuEntity;
import com.dorm.modules.admin.mapper.MenuMapper;
import com.dorm.modules.admin.mapper.RoleMapper;
import com.dorm.modules.admin.mapper.RoleMenuMapper;
import com.dorm.modules.admin.mapper.UserRoleMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;

import org.junit.jupiter.api.Test;

class AdminMenuServiceTest {
    @Test
    void preventsDeletingMenuWithActiveChildren() {
        MenuEntity menu = new MenuEntity();
        menu.id = 12L;
        menu.menuId = "parent";
        menu.status = true;
        MenuMapper menus = mock(MenuMapper.class);
        when(menus.selectById(12L)).thenReturn(menu);
        when(menus.selectCount(any(QueryWrapper.class))).thenReturn(1L);
        AdminMenuService service =
                new AdminMenuService(
                        menus,
                        mock(UserRoleMapper.class),
                        mock(RoleMapper.class),
                        mock(RoleMenuMapper.class));

        assertThatThrownBy(() -> service.delete(12L))
                .isInstanceOf(BizException.class)
                .hasFieldOrPropertyWithValue("error", BusinessError.MENU_HAS_CHILDREN);
        verify(menus, never()).updateById(any(MenuEntity.class));
    }
}
