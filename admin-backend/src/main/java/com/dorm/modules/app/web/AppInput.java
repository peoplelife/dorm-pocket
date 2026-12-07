package com.dorm.modules.app.web;

import com.dorm.business.error.BusinessException;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.databind.JsonNode;

/** Reject over-posting on App DTOs without changing template JSON compatibility. */
public interface AppInput {
    @JsonAnySetter
    default void unknownField(String name, JsonNode value) {
        throw BusinessException.field(name, "不支持的请求字段");
    }
}
