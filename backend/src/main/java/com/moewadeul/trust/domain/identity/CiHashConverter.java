package com.moewadeul.trust.domain.identity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
class CiHashConverter implements AttributeConverter<CiHash, String> {

    @Override
    public String convertToDatabaseColumn(CiHash attribute) {
        return attribute == null ? null : attribute.value();
    }

    @Override
    public CiHash convertToEntityAttribute(String dbData) {
        return dbData == null ? null : new CiHash(dbData);
    }
}
