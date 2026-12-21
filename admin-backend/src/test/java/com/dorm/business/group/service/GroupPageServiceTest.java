package com.dorm.business.group.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.dorm.business.address.service.AddressService;
import com.dorm.business.catalog.service.CatalogService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.group.entity.ShoppingGroup;
import com.dorm.business.group.mapper.GroupMapper;
import com.dorm.business.group.model.GroupModels.*;
import com.dorm.business.shop.entity.ShopSettings;
import com.dorm.business.shop.service.ShopService;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class GroupPageServiceTest {
    final GroupMapper mapper = mock(GroupMapper.class);
    final ShopService shop = mock(ShopService.class);
    final GroupService service = new GroupService(mapper, mock(AddressService.class), shop,
            mock(CatalogService.class), new GroupInvitationRateLimiter(), "");
    final LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

    ShoppingGroup group(long id, String status) {
        return new ShoppingGroup(id, 10, "a".repeat(32), status, 1, 3, 4,
                now.plusHours(1), "南苑6栋", "302", "联系人", "13800138000", now, now);
    }

    @Test
    void listMasksRoomAndBatchesMembersAndPricesWithoutDetailLookups() {
        when(mapper.countMine(eq(20L), eq("current"), any())).thenReturn(1L);
        when(mapper.pageMine(eq(20L), eq("current"), any(), eq(20), eq(0L)))
                .thenReturn(List.of(group(1, "open")));
        when(mapper.pageOverviews(List.of(1L))).thenReturn(List.of(new Overview(1, "阿眠", 2, null)));
        when(mapper.pageItems(List.of(1L))).thenReturn(List.of(
                new ItemView(1, 1, 10, "阿眠", 30, "薯片", "原味", "/chips.png", 2,
                        600, 500, 10, true, "active", true),
                new ItemView(1, 2, 20, "室友", 30, "薯片", "原味", "/chips.png", 1,
                        600, 500, 10, true, "active", true)));
        when(shop.settings()).thenReturn(new ShopSettings(1, "寝口袋", 200, 1900,
                15, 30, 15, 3, 4, 15, null, null, null, null));

        var page = service.page(20, "current", 1, 20);
        var item = page.items().getFirst();
        assertThat(page.total()).isEqualTo(1);
        assertThat(item.room()).isNull();
        assertThat(item.isHost()).isFalse();
        assertThat(item.memberCount()).isEqualTo(2);
        assertThat(item.minMembers()).isEqualTo(3);
        assertThat(item.itemCount()).isEqualTo(3);
        assertThat(item.previewImageUrls()).containsExactly("/chips.png");
        assertThat(item.money()).isEqualTo(new Money(1800, 300, 200, 1700));
        verify(shop, times(1)).settings();
        verify(mapper, never()).get(anyLong());
        verify(mapper, never()).items(anyLong());
    }

    @Test
    void historyHasNoEstimatedMoneyAndHostKeepsTheirRoom() {
        when(mapper.pageMine(eq(10L), eq("history"), any(), eq(20), eq(0L)))
                .thenReturn(List.of(group(1, "cancelled")));
        when(mapper.pageOverviews(List.of(1L))).thenReturn(List.of(new Overview(1, "阿眠", 1, null)));
        when(mapper.pageItems(List.of(1L))).thenReturn(List.of());
        var item = service.page(10, "history", 1, 20).items().getFirst();
        assertThat(item.status()).isEqualTo("cancelled");
        assertThat(item.room()).isEqualTo("302");
        assertThat(item.money()).isNull();
        assertThat(item.previewImageUrls()).isEmpty();
    }

    @Test
    void invalidPaginationAndScopeAreRejectedBeforeAnyQuery() {
        assertThatThrownBy(() -> service.page(10, "nearby", 1, 20)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.page(10, "current", 0, 20)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.page(10, "current", 1, 51)).isInstanceOf(BusinessException.class);
        verifyNoInteractions(mapper);
    }

    @Test
    void emptyPagesNeverRequestUnboundedBatchDataAndOffsetsUseLong() {
        when(mapper.pageMine(eq(10L), eq("history"), any(), eq(50), anyLong())).thenReturn(List.of());
        var page = service.page(10, "history", Integer.MAX_VALUE, 50);
        assertThat(page.items()).isEmpty();
        verify(mapper).pageMine(eq(10L), eq("history"), any(), eq(50), eq(107374182300L));
        verify(mapper, never()).pageOverviews(any());
        verify(mapper, never()).pageItems(any());
    }
}
