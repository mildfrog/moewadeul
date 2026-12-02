package com.moewadeul.content.moderation.infrastructure;

import com.moewadeul.content.comment.domain.CommunityCommentStatus;
import com.moewadeul.content.post.domain.CommunityPostStatus;
import com.moewadeul.content.report.domain.CommunityReportTargetType;
import com.moewadeul.moderation.review.domain.ReportReasonCount;
import com.moewadeul.moderation.review.infrastructure.RecentReportRow;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AdminCommunityMapper {

    List<AdminCommunityPostRow> selectPosts(
            @Param("status") CommunityPostStatus status, @Param("offset") long offset, @Param("limit") int limit);

    List<AdminCommunityCommentRow> selectComments(
            @Param("status") CommunityCommentStatus status, @Param("offset") long offset, @Param("limit") int limit);

    List<ReportReasonCount> selectReasonCounts(
            @Param("targetType") CommunityReportTargetType targetType, @Param("targetIds") Collection<Long> targetIds);

    List<RecentReportRow> selectRecentReports(
            @Param("targetType") CommunityReportTargetType targetType, @Param("targetIds") Collection<Long> targetIds);
}
