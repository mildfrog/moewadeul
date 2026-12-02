package com.moewadeul.content.post.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.paging.CursorSlice;
import com.moewadeul.common.paging.PageSlice;
import com.moewadeul.content.post.domain.CommunityPost;
import com.moewadeul.content.post.domain.CommunityPostListCondition;
import com.moewadeul.content.post.infrastructure.CommunityPostMapper;
import com.moewadeul.content.post.infrastructure.CommunityPostRow;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommunityPostQueryService {

    private final CommunityPostMapper communityPostMapper;
    private final CommunityPostItemReader communityPostItemReader;
    private final CommunityViewCountBuffer viewCountBuffer;

    @Transactional(readOnly = true)
    public CursorSlice<CommunityPostItem> list(CommunityPostListQuery query, Long cursor, int size) {
        List<CommunityPostRow> rows =
                communityPostMapper.selectActive(toCondition(query, cursor), PageSlice.fetchSize(size));
        return CursorSlice.of(rows, size, CommunityPostRow::postId).map(communityPostItemReader::toListItem);
    }

    @Transactional(readOnly = true)
    public CommunityPostItem detail(long postId, Long viewerId) {
        CommunityPostItem item =
                communityPostItemReader.findDetail(postId, viewerId).orElseThrow(BusinessException::notFound);
        if (viewerId != null && viewerId == item.authorId()) {
            return item;
        }
        return item.withMoreViews(viewCountBuffer.add(postId, 1));
    }

    private CommunityPostListCondition toCondition(CommunityPostListQuery query, Long cursor) {
        Integer minLikeCount = query.popular() ? CommunityPost.POPULAR_LIKE_THRESHOLD : null;
        if (query.keyword() == null) {
            return new CommunityPostListCondition(query.spotId(), minLikeCount, null, null, null, cursor);
        }
        return new CommunityPostListCondition(
                query.spotId(),
                minLikeCount,
                query.searchType().name(),
                escapeLike(query.keyword()),
                communityPostMapper.selectActiveIdAfter(CommunityPost.SEARCH_RECENT_POST_LIMIT - 1),
                cursor);
    }

    private static String escapeLike(String keyword) {
        return keyword.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
