package com.moewadeul.basecamp.lifecycle.domain;

import com.moewadeul.common.module.ModuleApi;
import com.moewadeul.common.profile.TrustDetail;
import com.moewadeul.common.profile.TrustLevel;

/** 신뢰 단계는 베이스캠프 동행 기록으로 계산하므로, 계산하는 trust 가 이 모듈에 의존하도록 단계 확인을 이 인터페이스로 받는다. */
@ModuleApi
public interface TrustLookup {

    void requireLevel(long memberId, TrustLevel minLevel);

    TrustDetail detail(long memberId);
}
