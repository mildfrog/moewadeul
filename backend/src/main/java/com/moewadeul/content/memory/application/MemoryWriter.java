package com.moewadeul.content.memory.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.content.memory.domain.Memory;
import com.moewadeul.content.memory.domain.MemoryDetails;
import com.moewadeul.content.memory.domain.MemoryRepository;
import com.moewadeul.content.memory.infrastructure.MemoryMapper;
import com.moewadeul.spot.place.application.ActiveSpotChecker;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class MemoryWriter {

    private final ActiveSpotChecker activeSpotChecker;
    private final MemoryRepository memoryRepository;
    private final MemoryMapper memoryMapper;
    private final MemoryImageAttachments memoryImageAttachments;
    private final MemoryViewReader memoryViewReader;
    private final Clock clock;

    @Transactional
    public long write(long memberId, MemoryWriteCommand command) {
        Instant now = clock.instant();
        MemoryDetails details = command.toDetails();
        if (details.spotId() != null) {
            requireLinkable(details.spotId());
        }
        long memoryId = memoryRepository
                .saveAndFlush(Memory.write(memberId, details, now))
                .getId();
        memoryImageAttachments.replace(memberId, memoryId, command.imageIds());
        return memoryId;
    }

    @Transactional
    public MemoryView revise(long memberId, long memoryId, MemoryReviseCommand command) {
        Memory memory = lockOwnMemory(memberId, memoryId);
        Instant now = clock.instant();
        MemoryDetails details = command.mergeInto(memory.details()).toDetails();
        if (command.linksNewSpot(memory.getSpotId())) {
            requireLinkable(details.spotId());
        }
        memory.revise(details, now);
        if (command.imageIds().present()) {
            memoryImageAttachments.replace(
                    memberId, memoryId, command.imageIds().value());
        }
        memoryRepository.flush();
        return memoryViewReader.read(memoryId, memberId).orElseThrow(BusinessException::notFound);
    }

    @Transactional
    public void delete(long memberId, long memoryId) {
        memoryRepository.delete(lockOwnMemory(memberId, memoryId));
    }

    @Transactional(readOnly = true)
    public void requireOwnMemory(long memberId, long memoryId) {
        loadOwnMemory(memberId, memoryId);
    }

    @Transactional
    public int deleteAllOf(long memberId) {
        return memoryMapper.deleteByMember(memberId);
    }

    private Memory lockOwnMemory(long memberId, long memoryId) {
        return requireOwn(memoryRepository.findByIdForUpdate(memoryId), memberId);
    }

    private Memory loadOwnMemory(long memberId, long memoryId) {
        return requireOwn(memoryRepository.findById(memoryId), memberId);
    }

    private static Memory requireOwn(Optional<Memory> found, long memberId) {
        Memory memory = found.orElseThrow(BusinessException::notFound);
        memory.requireWrittenBy(memberId);
        return memory;
    }

    private void requireLinkable(long spotId) {
        if (!activeSpotChecker.isActive(spotId)) {
            throw MemoryWriteCommand.invalid("spotId", "연결할 수 없는 장소예요.");
        }
    }
}
