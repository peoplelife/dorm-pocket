package com.dorm.modules.admin.dto.management;

import com.dorm.business.error.BusinessException;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import java.io.IOException;

/** Local JSON rules for management DTOs; legacy system/App coercion is unchanged. */
public final class ManagementJson {
    private ManagementJson() {}

    public static final class IntegerValue extends JsonDeserializer<Integer> {
        @Override
        public Integer deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            if (parser.currentToken() != JsonToken.VALUE_NUMBER_INT)
                throw BusinessException.field(parser.currentName(), "必须是JSON整数，不能是小数或字符串");
            try {
                return parser.getBigIntegerValue().intValueExact();
            } catch (ArithmeticException error) {
                throw BusinessException.field(parser.currentName(), "整数超出范围");
            }
        }
    }

    public static final class StringValue extends JsonDeserializer<String> {
        @Override
        public String deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            if (parser.currentToken() != JsonToken.VALUE_STRING)
                throw BusinessException.field(parser.currentName(), "必须是JSON字符串");
            return parser.getText();
        }
    }

    public static final class BooleanValue extends JsonDeserializer<Boolean> {
        @Override
        public Boolean deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            if (parser.currentToken() != JsonToken.VALUE_TRUE && parser.currentToken() != JsonToken.VALUE_FALSE)
                throw BusinessException.field(parser.currentName(), "必须是JSON布尔值");
            return parser.getBooleanValue();
        }
    }
}
