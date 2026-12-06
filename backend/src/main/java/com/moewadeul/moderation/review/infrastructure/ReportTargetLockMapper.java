package com.moewadeul.moderation.review.infrastructure;

import com.moewadeul.moderation.review.domain.ReportTargetKind;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ReportTargetLockMapper {

    void lock(@Param("targetType") ReportTargetKind targetType, @Param("targetId") long targetId);
}
