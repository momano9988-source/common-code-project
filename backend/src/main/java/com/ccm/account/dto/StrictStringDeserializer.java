package com.ccm.account.dto;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/**
 * JSON 문자열만 받는다. Jackson 기본 동작은 숫자·불리언을 문자열로 바꿔 받아들이지만(예: {@code 123} → "123"),
 * 로그인 요청의 타입 불일치는 400 {@code BAD_REQUEST}여야 한다(API_SPEC 6.1, DEC-045). {@code null}은 호출되지 않고 null로 남는다.
 */
public class StrictStringDeserializer extends ValueDeserializer<String> {

    @Override
    public String deserialize(JsonParser p, DeserializationContext ctxt) {
        if (p.currentToken() == JsonToken.VALUE_STRING) {
            return p.getString();
        }
        return (String) ctxt.handleUnexpectedToken(String.class, p);
    }
}
