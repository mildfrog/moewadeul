package com.moewadeul.member.account.application;

import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.account.domain.MemberRepository;
import com.moewadeul.outbox.event.domain.OutboxEventHandler;
import com.moewadeul.outbox.event.domain.OutboxMessage;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class MemberSessionCleanupHandler implements OutboxEventHandler {

    private final MemberSessions memberSessions;
    private final MemberRepository memberRepository;

    @Override
    public Set<String> eventTypes() {
        return Set.of(MemberSessionCleanup.EVENT_TYPE);
    }

    @Override
    public void handle(OutboxMessage message) {
        OutsideTransaction.require("세션 삭제는 트랜잭션 안에서 부르면 커넥션을 하나 더 잡는다.");
        long memberId = message.aggregateId();
        memberRepository
                .findById(memberId)
                .filter(Member::canHoldLoginSession)
                .ifPresentOrElse(
                        member -> memberSessions.invalidateNotLoggedInWith(memberId, member.getPasswordChangedAt()),
                        () -> memberSessions.invalidateAll(memberId));
    }
}
