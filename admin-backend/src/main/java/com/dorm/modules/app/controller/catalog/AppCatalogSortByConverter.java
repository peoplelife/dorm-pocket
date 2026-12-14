package com.dorm.modules.app.controller.catalog;

import com.dorm.modules.app.dto.catalog.AppCatalogDtos;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class AppCatalogSortByConverter implements Converter<String, AppCatalogDtos.SortBy> {
    @Override
    public AppCatalogDtos.SortBy convert(String source) {
        for (var sortBy : AppCatalogDtos.SortBy.values()) {
            if (sortBy.value().equals(source)) {
                return sortBy;
            }
        }
        throw new IllegalArgumentException("商品排序方式不正确");
    }
}
