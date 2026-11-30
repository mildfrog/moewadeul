package com.moewadeul.member.verification;

import com.moewadeul.member.account.MemberSessionCleanup;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UnverifiedMemberDeleter {

    private final UnverifiedMemberMapper unverifiedMemberMapper;
    private final MemberSessionCleanup memberSessionCleanup;

    @Transactional
    int delete(List<Long> ids, Instant cutoff) {
        int deleted = unverifiedMemberMapper.deleteExpiredByIds(ids, cutoff);
        ids.forEach(memberSessionCleanup::recordInTransaction);
        return deleted;
    }
}
