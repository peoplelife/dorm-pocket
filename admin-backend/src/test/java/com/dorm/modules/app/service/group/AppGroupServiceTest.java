package com.dorm.modules.app.service.group;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.dorm.business.group.model.GroupModels;
import com.dorm.business.group.service.GroupService;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

class AppGroupServiceTest {
    @Test
    void detailPreservesPrivateAddressMaskAndUnavailableMoney() {
        var groups = mock(GroupService.class);
        var time = Instant.parse("2026-11-26T00:00:00Z");
        var detail =
                new GroupModels.Detail(
                        "1",
                        "open",
                        "7",
                        "10",
                        false,
                        2,
                        4,
                        2,
                        time,
                        "a".repeat(32),
                        null,
                        null,
                        new GroupModels.Address("8栋", null, null, null),
                        List.of(new GroupModels.Member("20", "室友", false, time)),
                        List.of(
                                new GroupModels.Item(
                                        "5",
                                        "20",
                                        "室友",
                                        "30",
                                        "饼干",
                                        "大包",
                                        null,
                                        2,
                                        null,
                                        null,
                                        0,
                                        "unavailable")),
                        null,
                        List.of("invite", "edit_own_items", "leave"));
        when(groups.detail(20, 1, "h5")).thenReturn(detail);

        var response = new AppGroupService(groups).detail(20, 1, "h5");

        assertThat(response.deliveryAddress().buildingName()).isEqualTo("8栋");
        assertThat(response.deliveryAddress().room()).isNull();
        assertThat(response.deliveryAddress().recipientPhone()).isNull();
        assertThat(response.members().getFirst().customerId()).isEqualTo("20");
        assertThat(response.items().getFirst().selectedByCustomerId()).isEqualTo("20");
        assertThat(response.items().getFirst().payableUnitPriceCents()).isNull();
        assertThat(response.money()).isNull();
        assertThat(response.allowedActions()).containsExactly("invite", "edit_own_items", "leave");
    }
}
