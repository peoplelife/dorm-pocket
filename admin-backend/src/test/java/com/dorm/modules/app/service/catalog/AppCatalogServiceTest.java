package com.dorm.modules.app.service.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dorm.business.catalog.model.CatalogModels;
import com.dorm.business.catalog.service.CatalogService;
import com.dorm.modules.app.dto.catalog.AppCatalogDtos;

import org.junit.jupiter.api.Test;

import java.util.List;

class AppCatalogServiceTest {
    private final CatalogService catalog = mock(CatalogService.class);
    private final AppCatalogService service = new AppCatalogService(catalog);

    @Test
    void batchConvertsInputAndPreservesOrderingAndUnavailableFields() {
        var ids = List.of("9007199254740993", "12");
        var command = new CatalogModels.BatchRequest(ids);
        when(catalog.batch(command))
                .thenReturn(
                        List.of(
                                new CatalogModels.VariantStatus(
                                        ids.getFirst(),
                                        "4",
                                        "饼干",
                                        "大包",
                                        null,
                                        500,
                                        400,
                                        8,
                                        "available"),
                                new CatalogModels.VariantStatus(
                                        "12",
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        0,
                                        "unavailable")));

        var response = service.batch(new AppCatalogDtos.BatchRequest(ids));

        verify(catalog).batch(command);
        assertThat(response)
                .extracting(AppCatalogDtos.VariantStatus::variantId)
                .containsExactlyElementsOf(ids);
        assertThat(response.getFirst().groupPriceCents()).isEqualTo(400);
        assertThat(response.get(1).productName()).isNull();
        assertThat(response.get(1).priceCents()).isNull();
        assertThat(response.get(1).availability()).isEqualTo("unavailable");
    }

    @Test
    void detailConvertsNestedVariantsWithoutChoosingAnotherDefault() {
        var first = new CatalogModels.Variant("10", "小包", 300, null, 0, "sold_out");
        var second = new CatalogModels.Variant("11", "大包", 500, 400, 8, "available");
        when(catalog.detail(1))
                .thenReturn(
                        new CatalogModels.ProductDetail(
                                "1", "2", "饼干", null, "cover", "10", List.of(first, second)));

        var response = service.detail(1);

        assertThat(response.defaultVariantId()).isEqualTo("10");
        assertThat(response.variants())
                .extracting(AppCatalogDtos.Variant::id)
                .containsExactly("10", "11");
        assertThat(response.variants().getFirst().groupPriceCents()).isNull();
        assertThat(response.variants().getFirst().availability()).isEqualTo("sold_out");
    }
}
