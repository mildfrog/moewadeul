package com.moewadeul.content.memory.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.paging.CursorSlice;
import com.moewadeul.common.paging.PageSlice;
import com.moewadeul.content.memory.domain.ApproximateLocation;
import com.moewadeul.content.memory.domain.Memory;
import com.moewadeul.content.memory.domain.MemoryVisibility;
import com.moewadeul.content.memory.infrastructure.MemoryFeedRow;
import com.moewadeul.content.memory.infrastructure.MemoryMapper;
import com.moewadeul.content.memory.infrastructure.MemorySummaryRow;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MemoryQueryService {

    private final MemoryViewReader memoryViewReader;
    private final MemoryMapper memoryMapper;
    private final MemoryImageReader memoryImageReader;

    @Transactional(readOnly = true)
    public MemoryView findVisible(long memoryId, Long viewerId) {
        return memoryViewReader
                .read(memoryId, viewerId)
                .filter(view -> view.viewedByAuthor() || Memory.isVisibleToOthers(view.visibility(), view.status()))
                .orElseThrow(BusinessException::notFound);
    }

    @Transactional(readOnly = true)
    public List<MemorySummary> listMine(long memberId) {
        return memoryMapper.selectByMember(memberId, null).stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public CursorSlice<MemoryFeedItem> listFeed(Long cursor, int size, Long viewerId) {
        List<MemoryFeedRow> rows = memoryMapper.selectPublicFeed(viewerId, cursor, PageSlice.fetchSize(size));
        return CursorSlice.of(rows, size, MemoryFeedRow::memoryId).map(this::toFeedItem);
    }

    @Transactional(readOnly = true)
    public List<PublicMemorySummary> listPublicOf(long memberId) {
        if (!memoryMapper.existsActiveMember(memberId)) {
            throw BusinessException.notFound();
        }
        return memoryMapper.selectByMember(memberId, MemoryVisibility.PUBLIC).stream()
                .map(this::toPublicSummary)
                .toList();
    }

    private MemoryFeedItem toFeedItem(MemoryFeedRow row) {
        String thumbnailUrl = row.thumbnailKey() == null ? null : memoryImageReader.viewUrlOf(row.thumbnailKey());
        return new MemoryFeedItem(
                row.memoryId(),
                row.authorId(),
                row.authorNickname(),
                row.spotId(),
                row.spotName(),
                ApproximateLocation.of(row.latitude(), row.longitude()),
                row.visitedDate(),
                row.nights(),
                row.excerpt(),
                thumbnailUrl,
                row.imageCount(),
                row.likeCount(),
                row.likedByMe(),
                row.createdAt());
    }

    private PublicMemorySummary toPublicSummary(MemorySummaryRow row) {
        String thumbnailUrl = row.thumbnailKey() == null ? null : memoryImageReader.viewUrlOf(row.thumbnailKey());
        return new PublicMemorySummary(
                row.memoryId(),
                row.spotId(),
                row.spotName(),
                ApproximateLocation.of(row.latitude(), row.longitude()),
                row.visitedDate(),
                row.nights(),
                row.excerpt(),
                thumbnailUrl,
                row.imageCount(),
                row.likeCount(),
                row.createdAt());
    }

    private MemorySummary toSummary(MemorySummaryRow row) {
        String thumbnailUrl = row.thumbnailKey() == null ? null : memoryImageReader.viewUrlOf(row.thumbnailKey());
        return new MemorySummary(
                row.memoryId(),
                row.spotId(),
                row.spotName(),
                row.latitude(),
                row.longitude(),
                row.visitedDate(),
                row.nights(),
                row.excerpt(),
                row.visibility(),
                row.status(),
                thumbnailUrl,
                row.imageCount(),
                row.likeCount(),
                row.createdAt());
    }
}
