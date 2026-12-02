package com.moewadeul.member.verification.application;

import com.moewadeul.member.account.application.MemberSessionCleanup;
import com.moewadeul.member.verification.infrastructure.UnverifiedMemberMapper;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class UnverifiedMemberDeleter {

    private final UnverifiedMemberMapper unverifiedMemberMapper;
    private final MemberSessionCleanup memberSessionCleanup;

    @Transactional
    int delete(List<Long> ids, Instant cutoff) {
        int deleted = unverifiedMemberMapper.deleteExpiredByIds(ids, cutoff);
        ids.forEach(memberSessionCleanup::recordInTransaction);
        return deleted;
    }
}
