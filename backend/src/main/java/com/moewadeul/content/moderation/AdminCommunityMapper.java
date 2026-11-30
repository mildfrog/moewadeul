package com.moewadeul.content.moderation;

import com.moewadeul.common.moderation.RecentReportRow;
import com.moewadeul.common.moderation.ReportReasonCount;
import com.moewadeul.content.comment.CommunityCommentStatus;
import com.moewadeul.content.post.CommunityPostStatus;
import com.moewadeul.content.report.CommunityReportTargetType;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
interface AdminCommunityMapper {

    List<AdminCommunityPostRow> selectPosts(
            @Param("status") CommunityPostStatus status, @Param("offset") long offset, @Param("limit") int limit);

    List<AdminCommunityCommentRow> selectComments(
            @Param("status") CommunityCommentStatus status, @Param("offset") long offset, @Param("limit") int limit);

    List<ReportReasonCount> selectReasonCounts(
            @Param("targetType") CommunityReportTargetType targetType, @Param("targetIds") Collection<Long> targetIds);

    List<RecentReportRow> selectRecentReports(
            @Param("targetType") CommunityReportTargetType targetType, @Param("targetIds") Collection<Long> targetIds);
}
