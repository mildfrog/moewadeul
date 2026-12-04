package com.moewadeul.content.memory.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.InvalidFieldException;
import com.moewadeul.common.patch.PatchField;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.content.image.application.ImageAttachmentService;
import com.moewadeul.content.memory.domain.Memory;
import com.moewadeul.content.memory.domain.MemoryDetails;
import com.moewadeul.content.memory.domain.MemoryRepository;
import com.moewadeul.spot.place.application.ActiveSpotChecker;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class MemoryCommandService {

    private final ActiveSpotChecker activeSpotChecker;
    private final MemoryRepository memoryRepository;
    private final MemoryImageAttachments memoryImageAttachments;
    private final MemoryViewReader memoryViewReader;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public void precheckWrite(long memberId, MemoryWriteCommand command) {
        memoryImageAttachments.precheck(memberId, null, command.imageIds());
    }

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

    public MemoryView revise(long memberId, long memoryId, MemoryReviseCommand command) {
        OutsideTransaction.require("이미지 사전 검사는 저장소를 부르므로 수정 트랜잭션보다 먼저 끝나야 한다.");
        PatchField<List<Long>> imageIds = command.imageIds();
        if (imageIds.present()) {
            loadOwnMemory(memberId, memoryId);
            if (imageIds.value() == null) {
                throw new InvalidFieldException(
                        ImageAttachmentService.FIELD, "imageIds는 비울 수 없어요. 사진을 모두 떼려면 빈 배열을 보내 주세요.");
            }
            memoryImageAttachments.precheck(memberId, memoryId, imageIds.value());
        }
        return transaction.execute(status -> reviseLocked(memberId, memoryId, command));
    }

    @Transactional
    public void delete(long memberId, long memoryId) {
        memoryRepository.delete(lockOwnMemory(memberId, memoryId));
    }

    private MemoryView reviseLocked(long memberId, long memoryId, MemoryReviseCommand command) {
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
