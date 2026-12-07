package com.dorm.modules.app.service.address;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.dorm.business.address.entity.CustomerAddress;
import com.dorm.business.address.mapper.AddressMapper;
import com.dorm.business.address.service.AddressService;
import com.dorm.business.error.BusinessException;
import com.dorm.modules.app.dto.address.AppAddressDtos.*;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

class AppAddressServiceTest {
    private final AddressMapper mapper = mock(AddressMapper.class);
    private final AppAddressService service = new AppAddressService(new AddressService(mapper));
    private final ObjectMapper json = new ObjectMapper();
    private final LocalDateTime time = LocalDateTime.of(2026, 11, 26, 0, 0);

    @Test
    void omittedRoomIsPreservedButExplicitNullClearsIt() throws Exception {
        when(mapper.lockCustomer(1)).thenReturn(1L);
        when(mapper.owned(2, 1))
                .thenReturn(
                        new CustomerAddress(
                                2, 1, "8栋", "301", "小王", "13800138000", false, time, time));
        var keep =
                service.patch(
                        1, 2, PatchRequest.from(json.readTree("{\"recipientName\":\" 小李 \"}")));
        assertThat(keep.room()).isEqualTo("301");
        assertThat(keep.recipientName()).isEqualTo("小李");
        var clear = service.patch(1, 2, PatchRequest.from(json.readTree("{\"room\":null}")));
        assertThat(clear.room()).isNull();
        assertThat(clear.buildingName()).isEqualTo("8栋");
    }

    @Test
    void nullRequiredFieldsWrongTypesAndUnknownFieldsAreRejected() {
        for (String body :
                new String[] {
                    "{}",
                    "{\"buildingName\":null}",
                    "{\"isDefault\":null}",
                    "{\"isDefault\":1}",
                    "{\"locationId\":\"1\"}"
                }) {
            assertThatThrownBy(() -> PatchRequest.from(json.readTree(body)))
                    .isInstanceOf(BusinessException.class);
        }
    }

    @Test
    void defaultChangeSerializesOnCustomerAndClearsOtherDefaultBeforeWrite() throws Exception {
        when(mapper.lockCustomer(1)).thenReturn(1L);
        when(mapper.owned(2, 1))
                .thenReturn(
                        new CustomerAddress(
                                2, 1, "8栋", null, "王", "13800138000", false, time, time));
        var response =
                service.patch(1, 2, PatchRequest.from(json.readTree("{\"isDefault\":true}")));
        assertThat(response.isDefault()).isTrue();
        var order = inOrder(mapper);
        order.verify(mapper).lockCustomer(1);
        order.verify(mapper).owned(2, 1);
        order.verify(mapper).clearDefault(eq(1L), any());
        order.verify(mapper).update(any());
    }

    @Test
    void foreignAddressCannotBeDeletedAndMissingAddressDeletionIsIdempotent() {
        when(mapper.lockCustomer(1)).thenReturn(1L);
        when(mapper.owner(5)).thenReturn(2L);
        assertThatThrownBy(() -> service.delete(1, 5)).isInstanceOf(BusinessException.class);
        verify(mapper, never()).delete(5, 1);
        when(mapper.owner(6)).thenReturn(null);
        service.delete(1, 6);
        verify(mapper).delete(6, 1);
    }
}
