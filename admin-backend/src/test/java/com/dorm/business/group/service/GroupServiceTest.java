package com.dorm.business.group.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.dorm.business.address.service.AddressService;
import com.dorm.business.catalog.model.CatalogModels.VariantRow;
import com.dorm.business.catalog.service.CatalogService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.group.entity.ShoppingGroup;
import com.dorm.business.group.entity.ShoppingGroupMember;
import com.dorm.business.group.mapper.GroupMapper;
import com.dorm.business.group.model.GroupModels.*;
import com.dorm.business.shop.service.ShopService;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

class GroupServiceTest {
    private final GroupMapper mapper = mock(GroupMapper.class);
    private final CatalogService catalog = mock(CatalogService.class);
    private final GroupService service =
            new GroupService(
                    mapper,
                    mock(AddressService.class),
                    mock(ShopService.class),
                    catalog,
                    new GroupInvitationRateLimiter(),
                    "");
    private final LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

    private ShoppingGroup group(String status) {
        return new ShoppingGroup(
                1,
                10,
                "a".repeat(32),
                status,
                7,
                2,
                4,
                now.plusHours(1),
                "8栋",
                "301",
                "王",
                "13800138000",
                now,
                now);
    }

    private ShoppingGroupMember member(long customer, LocalDateTime left) {
        return new ShoppingGroupMember(5, 1, customer, now, left, now, now);
    }

    @Test
    void increasingQuantityReadsCatalogThroughServiceBeforeWriting() {
        when(mapper.lock(1)).thenReturn(group("open"));
        when(mapper.membership(1, 20)).thenReturn(member(20, null));
        when(mapper.quantity(5, 30)).thenReturn(null);
        when(catalog.variants(List.of(30L)))
                .thenReturn(
                        List.of(
                                new VariantRow(
                                        30, 1, "大包", 500, 400, true, 8, "active", true, "饼干",
                                        null)));

        var response = service.quantity(20, 1, 30, 2);

        assertThat(response.quantity()).isEqualTo(2);
        var order = inOrder(mapper, catalog);
        order.verify(mapper).lock(1);
        order.verify(mapper).membership(1, 20);
        order.verify(mapper).quantity(5, 30);
        order.verify(catalog).variants(List.of(30L));
        order.verify(mapper).itemCount(1);
        order.verify(mapper).addItem(eq(1L), eq(5L), eq(30L), eq(2), any());
        order.verify(mapper).bump(eq(1L), any());
    }

    @Test
    void insufficientCatalogAvailabilityDoesNotChangeSelectionsOrVersion() {
        when(mapper.lock(1)).thenReturn(group("open"));
        when(mapper.membership(1, 20)).thenReturn(member(20, null));
        when(catalog.variants(List.of(30L)))
                .thenReturn(
                        List.of(
                                new VariantRow(
                                        30, 1, "大包", 500, 400, true, 1, "active", true, "饼干",
                                        null)));

        assertThatThrownBy(() -> service.quantity(20, 1, 30, 2))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        error ->
                                assertThat(error.reason()).isEqualTo(BusinessFailure.OUT_OF_STOCK));

        verify(mapper, never()).addItem(anyLong(), anyLong(), anyLong(), anyInt(), any());
        verify(mapper, never()).bump(anyLong(), any());
    }

    @Test
    void sameTargetQuantityDoesNotWriteOrAdvanceVersion() {
        when(mapper.lock(1)).thenReturn(group("open"));
        when(mapper.membership(1, 20)).thenReturn(member(20, null));
        when(mapper.quantity(5, 30)).thenReturn(2);
        var response = service.quantity(20, 1, 30, 2);
        assertThat(response.version()).isEqualTo("7");
        assertThat(response.quantity()).isEqualTo(2);
        verify(mapper, never()).bump(anyLong(), any());
        verifyNoInteractions(catalog);
    }

    @Test
    void removingDisabledVariantDoesNotDependOnCatalogAvailability() {
        when(mapper.lock(1)).thenReturn(group("open"));
        when(mapper.membership(1, 20)).thenReturn(member(20, null));
        when(mapper.quantity(5, 30)).thenReturn(2);
        var response = service.quantity(20, 1, 30, 0);
        assertThat(response.version()).isEqualTo("8");
        verify(mapper).removeItem(5, 30);
        verifyNoInteractions(catalog);
    }

    @Test
    void formerMemberCannotChangeSelectionsAndHostCannotLeave() {
        when(mapper.lock(1)).thenReturn(group("open"));
        when(mapper.membership(1, 20)).thenReturn(member(20, now));
        assertThatThrownBy(() -> service.quantity(20, 1, 30, 1))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.leave(10, 1)).isInstanceOf(BusinessException.class);
        verify(mapper, never()).bump(anyLong(), any());
    }

    @Test
    void openExpiredAndLockedExpiredArePresentedExpiredButCompletedRemainsCompleted() {
        assertThat(GroupService.effectiveStatus(group("open"), now.plusDays(1)))
                .isEqualTo("expired");
        assertThat(GroupService.effectiveStatus(group("locked"), now.plusDays(1)))
                .isEqualTo("expired");
        assertThat(GroupService.effectiveStatus(group("completed"), now.plusDays(1)))
                .isEqualTo("completed");
    }

    @Test
    void repeatJoinKeepsOriginalMemberAndDoesNotCountTwice() {
        when(mapper.lockByCode("a".repeat(32))).thenReturn(group("open"));
        when(mapper.membership(1, 20)).thenReturn(member(20, null));
        var response = service.join(20, "a".repeat(32));
        assertThat(response.version()).isEqualTo("7");
        verify(mapper, never()).addMember(anyLong(), anyLong(), any());
        verify(mapper, never()).bump(anyLong(), any());
    }

    @Test
    void nonHostDetailMasksPrivateAddressAndDoesNotGrantHostActions() {
        when(mapper.get(1)).thenReturn(group("open"));
        when(mapper.membership(1, 20)).thenReturn(member(20, null));
        when(mapper.members(1))
                .thenReturn(
                        List.of(
                                new MemberView(3, 10, "发起人", now),
                                new MemberView(5, 20, "室友", now)));
        when(mapper.items(1)).thenReturn(List.of());
        var response = service.detail(20, 1, "h5");
        assertThat(response.deliveryAddress().buildingName()).isEqualTo("8栋");
        assertThat(response.deliveryAddress().room()).isNull();
        assertThat(response.deliveryAddress().recipientName()).isNull();
        assertThat(response.deliveryAddress().recipientPhone()).isNull();
        assertThat(response.allowedActions())
                .contains("invite", "edit_own_items", "leave")
                .doesNotContain("checkout", "cancel");
        assertThat(response.money()).isNull();
    }

    @Test
    void fullGroupCannotJoinAndFormerMemberSelectionsAreNotRestored() {
        when(mapper.lockByCode("a".repeat(32))).thenReturn(group("open"));
        when(mapper.membership(1, 20)).thenReturn(member(20, now));
        when(mapper.memberCount(1)).thenReturn(4);
        assertThatThrownBy(() -> service.join(20, "a".repeat(32)))
                .isInstanceOf(BusinessException.class);
        verify(mapper, never()).rejoin(anyLong(), any());
        when(mapper.memberCount(1)).thenReturn(3);
        var response = service.join(20, "a".repeat(32));
        assertThat(response.version()).isEqualTo("8");
        verify(mapper).rejoin(eq(5L), any());
        verify(mapper, never()).addItem(anyLong(), anyLong(), anyLong(), anyInt(), any());
    }
}
