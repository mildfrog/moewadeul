package com.moewadeul.moderation.review.infrastructure;

import com.moewadeul.moderation.review.domain.Moderatable;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

// @Repository라야 잠금 대기 초과가 Spring 예외로 바뀌어 503 RESOURCE_BUSY로 응답한다.
@Repository
@RequiredArgsConstructor
public class ModeratableRowLock {

    private final EntityManager entityManager;

    public void lockAndReload(Moderatable target) {
        entityManager.refresh(target, LockModeType.PESSIMISTIC_WRITE);
    }
}
