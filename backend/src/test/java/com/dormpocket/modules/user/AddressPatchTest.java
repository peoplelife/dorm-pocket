package com.dormpocket.modules.user;

import com.dormpocket.modules.user.dto.AddressModels.AddressPatch;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidNullException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AddressPatchTest {

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void roomCanBeClearedButAnOmittedRoomIsUnchanged() throws Exception {
        AddressPatch omitted = json.readValue("{\"isDefault\":true}", AddressPatch.class);
        AddressPatch cleared = json.readValue("{\"room\":null}", AddressPatch.class);

        assertThat(omitted.roomWasSupplied()).isFalse();
        assertThat(cleared.roomWasSupplied()).isTrue();
        assertThat(cleared.getRoom()).isNull();
    }

    @Test
    void nullCannotClearRequiredAddressFields() {
        for (String field : new String[]{"serviceLocationId", "contactName", "contactPhone", "isDefault"}) {
            assertThatThrownBy(() -> json.readValue("{\"" + field + "\":null}", AddressPatch.class))
                    .isInstanceOf(InvalidNullException.class);
        }
    }
}
