package com.moewadeul.basecamp.lifecycle.domain;

import com.moewadeul.common.profile.AgeGroup;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
class AgeGroupConverter implements AttributeConverter<AgeGroup, Integer> {

    @Override
    public Integer convertToDatabaseColumn(AgeGroup attribute) {
        return attribute == null ? null : attribute.decade();
    }

    @Override
    public AgeGroup convertToEntityAttribute(Integer dbData) {
        return dbData == null ? null : AgeGroup.ofDecade(dbData);
    }
}
