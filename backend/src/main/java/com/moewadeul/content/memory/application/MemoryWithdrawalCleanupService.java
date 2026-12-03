package com.moewadeul.content.memory.application;

import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.content.memory.infrastructure.MemoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
class MemoryWithdrawalCleanupService {

    private final MemoryMapper memoryMapper;
    private final TransactionTemplate transaction;
    private final MemoryImageCleanupService memoryImageCleanupService;

    public void cleanUp(long memberId) {
        OutsideTransaction.require("추억 행 삭제를 먼저 커밋해야 저장소 사진을 지우는 동안 커넥션을 쥐지 않는다.");
        int deletedMemories = transaction.execute(status -> memoryMapper.deleteByMember(memberId));
        MemoryImageCleanupService.Result images = memoryImageCleanupService.deleteObjectsThenRowsOf(memberId);
        log.info("memory withdrawal cleanup memberId={} deletedMemories={}", memberId, deletedMemories);
        if (images.storageFailures() > 0) {
            throw new IllegalStateException(
                    "탈퇴한 회원의 추억 기록 사진 객체를 지우지 못했습니다. memberId=" + memberId + ", failures=" + images.storageFailures());
        }
    }
}
