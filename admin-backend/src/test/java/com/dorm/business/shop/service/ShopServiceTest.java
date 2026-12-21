package com.dorm.business.shop.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.dorm.business.error.BusinessException;
import com.dorm.business.payment.gateway.PaymentGateway;
import com.dorm.business.payment.gateway.DisabledPaymentGateway;
import com.dorm.business.shop.entity.ShopSettings;
import com.dorm.business.shop.mapper.ShopMapper;

import org.junit.jupiter.api.Test;

import java.util.List;

class ShopServiceTest {
    private final ShopMapper mapper = mock(ShopMapper.class);
    private final PaymentGateway gateway = mock(PaymentGateway.class);
    private final ShopService service = new ShopService(mapper, gateway);

    @Test
    void placeholderChannelsAllowCheckoutWithValidShopSettings() {
        when(mapper.settings())
                .thenReturn(new ShopSettings(
                        1, "寝口袋", 100, 2000, 10, 30, 15, 2, 6, 30, null, null, null, null));
        var shop = new ShopService(mapper, new DisabledPaymentGateway()).shop("h5");
        assertThat(shop.canOrder()).isTrue();
        assertThat(shop.paymentScenes()).containsExactly("wechat_h5", "alipay_wap");
        assertThat(shop.unavailableReason()).isNull();
    }

    @Test
    void missingShopIsNotInventedAndUnconfiguredPaymentDisablesOrdering() {
        assertThatThrownBy(() -> service.shop("h5")).isInstanceOf(BusinessException.class);
        when(mapper.settings())
                .thenReturn(
                        new ShopSettings(
                                1, "寝口袋", 100, 2000, 10, 30, 15, 2, 6, 30, null, null, null, null));
        when(gateway.scenes("h5")).thenReturn(List.of());
        var disabled = service.shop("h5");
        assertThat(disabled.canOrder()).isFalse();
        assertThat(disabled.paymentScenes()).isEmpty();
        assertThat(disabled.unavailableReason()).isNotBlank();
        when(gateway.scenes("h5")).thenReturn(List.of("wechat_h5"));
        var enabled = service.shop("h5");
        assertThat(enabled.canOrder()).isTrue();
        assertThat(enabled.unavailableReason()).isNull();
    }
}
