package com.moewadeul.trip.solo;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
interface SoloTripMemberLockMapper {

    Long lockMember(@Param("memberId") long memberId);
}
