package com.moewadeul.member.account.application;

import com.moewadeul.member.account.domain.LockedMember;
import com.moewadeul.member.account.domain.MemberRepository;
import com.moewadeul.member.account.infrastructure.MemberSuspensionMapper;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.modulith.NamedInterface;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@NamedInterface(name = "api", propagate = false)
public class MemberSuspensionService {

    private final MemberRepository memberRepository;
    private final MemberSuspensionMapper memberSuspensionMapper;
    private final MemberSessionCleanup memberSessionCleanup;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public LockedMember lockForSanction(long memberId) {
        return new LockedMember(memberRepository
                .findByIdForUpdate(memberId)
                .orElseThrow(() -> new IllegalStateException("제재할 회원이 없습니다. memberId=" + memberId)));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public LockedMember lockForSanctionAlongWith(long memberId, long otherMemberId) {
        LockedMember first = lockForSanction(Math.min(memberId, otherMemberId));
        LockedMember second = lockForSanction(Math.max(memberId, otherMemberId));
        return first.id() == memberId ? first : second;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void suspendTemporarily(LockedMember member, Instant until) {
        member.suspendTemporarily(until, Instant.now(clock));
        memberSessionCleanup.recordInTransaction(member.id());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void suspendPermanently(LockedMember member) {
        member.suspendPermanently(Instant.now(clock));
        memberSessionCleanup.recordInTransaction(member.id());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void resyncSuspension(LockedMember member, boolean permanent, Instant latestEnd) {
        member.resyncSuspension(permanent, latestEnd, Instant.now(clock));
    }

    @Transactional
    public boolean releaseIfExpired(long memberId) {
        return memberRepository
                .findByIdForUpdate(memberId)
                .map(member -> member.releaseSuspensionIfExpired(Instant.now(clock)))
                .orElse(false);
    }

    @Transactional
    public int releaseExpired(Instant now) {
        return memberSuspensionMapper.releaseExpired(now);
    }
}
