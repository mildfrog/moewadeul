package com.moewadeul.spot.bakji.infrastructure;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProtectedAreaEvidenceMapper {

    ProtectedAreaEvidenceRow selectAreaEvidence(@Param("id") long id);
}
