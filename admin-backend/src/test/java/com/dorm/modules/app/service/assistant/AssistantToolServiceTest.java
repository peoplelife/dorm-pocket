package com.dorm.modules.app.service.assistant;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.dorm.business.assistant.service.AssistantRecommendationService;
import com.dorm.business.cart.model.CartModels;
import com.dorm.business.cart.service.CartService;
import com.dorm.business.catalog.service.*;
import com.dorm.business.error.*;
import com.dorm.business.shop.service.ShopService;
import com.dorm.modules.app.dto.assistant.AssistantToolDtos;
import com.dorm.modules.app.security.AssistantPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;

class AssistantToolServiceTest {
    private final CartService cart=mock(CartService.class);
    private final ObjectMapper json=new ObjectMapper().findAndRegisterModules();
    private final AssistantToolService service=new AssistantToolService(mock(CatalogService.class),mock(AssistantCatalogService.class),mock(ShopService.class),cart,mock(AssistantRecommendationService.class),json);
    private final AssistantPrincipal principal=new AssistantPrincipal(7,"h5","test",Instant.now().plusSeconds(25));
    @Test void currentCartOnlyUsesTrustedIdentityAndRejectsOverposting() throws Exception {
        when(cart.list(7)).thenReturn(new CartModels.Snapshot(List.of()));
        assertThat(service.execute("get_current_cart",json.readTree("{}"),principal)).isEqualTo(new AssistantToolDtos.CartFact(List.of()));
        assertThatThrownBy(() -> service.execute("get_current_cart",json.readTree("{\"customerId\":\"8\"}"),principal))
                .isInstanceOfSatisfying(BusinessException.class,e -> assertThat(e.reason()).isEqualTo(BusinessFailure.INVALID_INPUT));
        verify(cart,times(1)).list(7);
        verifyNoMoreInteractions(cart);
    }
    @Test void rejectsUndeclaredToolsAndIncompleteOrCoercedArguments() throws Exception {
        assertThatThrownBy(() -> service.execute("add_to_cart",json.readTree("{}"),principal)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.execute("build_recommendation",json.readTree("{\"mode\":\"recommend\",\"preferredVariants\":[]}"),principal)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.execute("search_variants",json.readTree("{\"maxUnitPriceCents\":\"300\"}"),principal)).isInstanceOf(BusinessException.class);
        verifyNoInteractions(cart);
    }
}
