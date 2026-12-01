package com.moewadeul.content.like;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.content.memory.Memory;
import com.moewadeul.content.memory.MemoryRepository;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class MemoryLikeService {

    private final MemoryRepository memoryRepository;
    private final MemoryLikeMapper memoryLikeMapper;
    private final Clock clock;

    @Transactional
    public MemoryLikeResult like(long memberId, long memoryId) {
        lockVisibleMemory(memoryId);
        memoryLikeMapper.insertIgnoringDuplicate(memoryId, memberId, clock.instant());
        return new MemoryLikeResult(true, memoryLikeMapper.countByMemory(memoryId));
    }

    @Transactional
    public MemoryLikeResult unlike(long memberId, long memoryId) {
        lockVisibleMemory(memoryId);
        memoryLikeMapper.delete(memoryId, memberId);
        return new MemoryLikeResult(false, memoryLikeMapper.countByMemory(memoryId));
    }

    private void lockVisibleMemory(long memoryId) {
        memoryRepository
                .findByIdForUpdate(memoryId)
                .filter(Memory::isVisibleToOthers)
                .orElseThrow(BusinessException::notFound);
    }
}
