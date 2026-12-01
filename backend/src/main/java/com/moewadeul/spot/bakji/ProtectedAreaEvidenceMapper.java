package com.moewadeul.spot.bakji;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
interface ProtectedAreaEvidenceMapper {

    ProtectedAreaEvidenceRow selectAreaEvidence(@Param("id") long id);
}
