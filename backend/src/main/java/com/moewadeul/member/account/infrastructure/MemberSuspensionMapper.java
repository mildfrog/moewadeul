package com.moewadeul.member.account.infrastructure;

import java.time.Instant;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MemberSuspensionMapper {

    int releaseExpired(@Param("now") Instant now);
}
