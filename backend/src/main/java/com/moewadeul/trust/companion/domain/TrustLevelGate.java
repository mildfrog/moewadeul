package com.moewadeul.trust.companion.domain;

import com.moewadeul.common.profile.TrustLevel;

/** 신뢰 단계는 동행 후기로 계산하므로, 계산하는 profile 이 이 기능에 의존하도록 단계 확인을 이 인터페이스로 받는다. */
public interface TrustLevelGate {

    void requireLevel(long memberId, TrustLevel minLevel);
}
