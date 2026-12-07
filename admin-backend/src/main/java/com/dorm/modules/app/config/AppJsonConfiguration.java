package com.dorm.modules.app.config;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import com.fasterxml.jackson.databind.type.LogicalType;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.lang.reflect.Type;
import java.util.List;

@Configuration
public class AppJsonConfiguration implements WebMvcConfigurer {
    private final ObjectMapper mapper;

    public AppJsonConfiguration(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        ObjectMapper strict =
                mapper.copy()
                        .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                        .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
                        .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
        for (CoercionInputShape shape :
                List.of(
                        CoercionInputShape.Integer,
                        CoercionInputShape.Float,
                        CoercionInputShape.Boolean))
            strict.coercionConfigFor(LogicalType.Textual).setCoercion(shape, CoercionAction.Fail);
        strict.coercionConfigFor(LogicalType.Boolean)
                .setCoercion(CoercionInputShape.String, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail);
        strict.coercionConfigFor(LogicalType.Integer)
                .setCoercion(CoercionInputShape.String, CoercionAction.Fail);
        converters.addFirst(
                new MappingJackson2HttpMessageConverter(strict) {
                    @Override
                    public boolean canRead(Class<?> type, MediaType mediaType) {
                        return app(type) && super.canRead(type, mediaType);
                    }

                    @Override
                    public boolean canRead(Type type, Class<?> context, MediaType mediaType) {
                        return type instanceof Class<?> clazz
                                && app(clazz)
                                && super.canRead(type, context, mediaType);
                    }

                    @Override
                    public boolean canWrite(Class<?> type, MediaType mediaType) {
                        return false;
                    }

                    @Override
                    public boolean canWrite(Type type, Class<?> clazz, MediaType mediaType) {
                        return false;
                    }

                    private boolean app(Class<?> type) {
                        return type.getPackageName()
                                .startsWith("com.dorm.modules.app.dto");
                    }
                });
    }
}
