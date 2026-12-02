package com.moewadeul.trust.identity.domain;

import com.moewadeul.common.profile.TrustLevel;
import java.time.Instant;

/** 신뢰 단계는 본인확인 결과로 계산하므로, 계산하는 profile 이 이 기능에 의존하도록 판정을 이 인터페이스로 받는다. */
public interface TrustLevelJudge {

    TrustLevel judgeAfterVerification(IdentityVerification verification, long memberId, Instant now);
}
