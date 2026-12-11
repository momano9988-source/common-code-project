package com.ccm.code.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** {@link DeleteType} ↔ {@code del_type CHAR(1)}('S'/'G', 사용 중이면 NULL). */
@Converter
public class DeleteTypeConverter implements AttributeConverter<DeleteType, Character> {

    @Override
    public Character convertToDatabaseColumn(DeleteType attribute) {
        return attribute == null ? null : attribute.code();
    }

    @Override
    public DeleteType convertToEntityAttribute(Character dbData) {
        return dbData == null ? null : DeleteType.of(dbData);
    }
}
