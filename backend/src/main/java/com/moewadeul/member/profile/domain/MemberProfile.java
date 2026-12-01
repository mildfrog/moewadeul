package com.moewadeul.member.profile.domain;

import com.moewadeul.common.module.ModuleApi;
import com.moewadeul.common.profile.AgeGroup;
import com.moewadeul.common.profile.Gender;
import com.moewadeul.member.account.domain.Member;

@ModuleApi
public record MemberProfile(long memberId, String nickname, AgeGroup selfAgeGroup, Gender selfGender) {

    public static MemberProfile from(Member member) {
        return new MemberProfile(
                member.getId(), member.getNickname(), member.getSelfAgeGroup(), member.getSelfGender());
    }
}
