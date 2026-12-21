package com.dorm.business.catalog.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.dorm.business.catalog.mapper.CatalogMapper;
import com.dorm.business.catalog.model.CatalogModels;
import com.dorm.business.catalog.model.CatalogModels.*;
import com.dorm.business.error.BusinessException;

import org.junit.jupiter.api.Test;

import java.util.List;

class CatalogServiceTest {
    private final CatalogMapper mapper = mock(CatalogMapper.class);
    private final CatalogService service = new CatalogService(mapper);

    private static VariantRow variant(long id, int stock, boolean enabled, String status) {
        return new VariantRow(
                id,
                1,
                "规格" + id,
                300,
                250,
                enabled,
                stock,
                status,
                true,
                "饼干",
                "https://images.test/1.png");
    }

    @Test
    void firstEnabledVariantRemainsDefaultWhenSoldOut() {
        when(mapper.products(null, null, "default", 20, 0))
                .thenReturn(List.of(new ProductRow(1, 1, "饼干", null, "https://images.test/1.png")));
        when(mapper.variantsForProducts(List.of(1L)))
                .thenReturn(List.of(variant(8, 5, true, "active"), variant(3, 0, true, "active")));
        when(mapper.count(null, null)).thenReturn(1L);
        var page = service.products(null, null, 1, 20);
        assertThat(page.items().getFirst().defaultVariant().id()).isEqualTo("3");
        assertThat(page.items().getFirst().defaultVariant().availability()).isEqualTo("sold_out");
        assertThat(page.total()).isEqualTo(1);
    }

    @Test
    void batchPreservesOrderAndHidesDisabledAndMissingData() {
        when(mapper.variants(List.of(9L, 3L, 8L)))
                .thenReturn(
                        List.of(variant(3, 0, true, "active"), variant(8, 10, false, "active")));
        var rows = service.batch(new CatalogModels.BatchRequest(List.of("9", "3", "8")));
        assertThat(rows)
                .extracting(CatalogModels.VariantStatus::variantId)
                .containsExactly("9", "3", "8");
        assertThat(rows)
                .extracting(CatalogModels.VariantStatus::availability)
                .containsExactly("not_found", "sold_out", "unavailable");
        assertThat(rows.get(2).productName()).isNull();
        assertThat(rows.get(2).priceCents()).isNull();
        assertThat(rows.get(2).availableQuantity()).isZero();
    }

    @Test
    void duplicateBatchIdsAndOversizedPagesAreRejectedBeforeQuery() {
        assertThatThrownBy(() -> service.batch(new CatalogModels.BatchRequest(List.of("1", "1"))))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.products(null, null, 1, 51))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(mapper);
    }

    @Test
    void selectedSortIsPassedAsAWhitelistedDomainValue() {
        when(mapper.products(null, null, "sales", 10, 10)).thenReturn(List.of());
        when(mapper.count(null, null)).thenReturn(0L);

        service.products(null, null, CatalogModels.ProductSort.SALES, 2, 10);

        verify(mapper).products(null, null, "sales", 10, 10);
    }
}
