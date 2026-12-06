package com.moewadeul.moderation.review.application;

import com.moewadeul.moderation.review.domain.Moderatable;
import com.moewadeul.moderation.review.domain.ModerationTransition;
import com.moewadeul.moderation.review.domain.ReportTargetKind;
import com.moewadeul.moderation.review.infrastructure.ReportTargetLockMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.modulith.NamedInterface;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * InnoDB의 기본 격리 수준(REPEATABLE READ)에서는 트랜잭션이 첫 일반 SELECT를 실행한 시점의 스냅샷을 읽는다. 그래서 4번째와 5번째 신고가
 * 동시에 들어오면 두 트랜잭션이 서로의 미커밋 행을 보지 못해 둘 다 4건으로 세고, 검토 대기로 바꾸는 일을 놓친다. 이를 막으려고 신고 트랜잭션은
 * 어떤 조회보다 먼저 enter로 대상별 줄 행을 잠근다. INSERT는 스냅샷을 만들지 않으므로, 같은 대상의 뒤 트랜잭션은 앞 트랜잭션이 커밋한 뒤 첫
 * 조회에서 스냅샷을 만들어 커밋된 신고를 모두 센다. 대상 행은 검토 대기로 바꿀 때만 잠그므로, 신고와 상관없는 쓰기가 대상 행을 쥐고 있어도
 * 기준에 못 미치는 신고는 그 잠금을 기다리지 않는다.
 */
@NamedInterface(name = "api", propagate = false)
@Component
@RequiredArgsConstructor
public class ReportQueue {

    private final ReportTargetLockMapper reportTargetLockMapper;
    private final EntityManager entityManager;

    @Transactional(propagation = Propagation.MANDATORY)
    public void enter(ReportTargetKind kind, long targetId) {
        reportTargetLockMapper.lock(kind, targetId);
    }

    // 대상은 이미 일반 읽기로 영속 상태라 잠금 조회를 다시 해도 같은 인스턴스가 돌아온다. refresh로 잠그며 최신 행을 다시 읽어야
    // 그사이 커밋된 작성자 수정을 덮어쓰지 않고, 관리자가 숨긴 대상을 검토 대기로 되돌리지 않는다.
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean lockIfReachesPendingReview(Moderatable target, long unreviewedReportCount) {
        if (unreviewedReportCount < ModerationTransition.REPORT_THRESHOLD) {
            return false;
        }
        entityManager.refresh(target, LockModeType.PESSIMISTIC_WRITE);
        return target.getStatus().isActive();
    }
}
