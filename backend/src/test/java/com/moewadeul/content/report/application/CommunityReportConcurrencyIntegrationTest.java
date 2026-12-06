package com.moewadeul.content.report.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.RowLockHolder;
import com.moewadeul.content.comment.application.CommunityCommentFixture;
import com.moewadeul.content.moderation.application.ContentModerationFixture;
import com.moewadeul.content.post.application.CommunityPostFixture;
import com.moewadeul.content.post.domain.CommunityErrorCode;
import com.moewadeul.moderation.review.domain.ContentReportReason;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@Tag("concurrency")
@IntegrationTest
class CommunityReportConcurrencyIntegrationTest {

    private static final long MISSING_MEMBER_ID = 999_999_999L;

    private static final Duration NO_LOCK_WAIT = Duration.ofSeconds(2);

    private static final int THREADS = 10;
    private static final int PENDING_REVIEW_REPORTS = 5;
    private static final ContentReportCommand REPORT = new ContentReportCommand(ContentReportReason.SPAM, "광고입니다");

    @Autowired
    private MemberFixture memberFixture;

    @Autowired
    private CommunityReportService communityReportService;

    @Autowired
    private ContentModerationFixture moderationFixture;

    @Autowired
    private CommunityPostFixture postFixture;

    @Autowired
    private CommunityCommentFixture commentFixture;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private DataSource dataSource;

    @RepeatedTest(5)
    @DisplayName("신고 3건인 글에 서로 다른 회원 2명이 동시에 신고하면 둘 다 저장하고 글이 PENDING_REVIEW가 된다")
    void concurrentReportsCrossingThresholdMoveToPendingReview() throws Exception {
        // given
        long postId = savePost(memberFixture.save().getId());
        for (int i = 0; i < PENDING_REVIEW_REPORTS - 2; i++) {
            communityReportService.reportPost(memberFixture.save().getId(), postId, REPORT);
        }
        List<Long> memberIds = saveMembers(2);

        // when
        List<Throwable> failures = runConcurrently(memberIds, memberId -> {
            communityReportService.reportPost(memberId, postId, REPORT);
            return null;
        });

        // then
        assertThat(failures).isEmpty();
        assertThat(reportCount("POST", postId)).isEqualTo(PENDING_REVIEW_REPORTS);
        assertThat(postStatus(postId)).isEqualTo("PENDING_REVIEW");
    }

    @RepeatedTest(5)
    @DisplayName("신고가 없는 글에 서로 다른 회원 10명이 동시에 신고하면 5건째에 PENDING_REVIEW가 되고, 그 뒤 신고는 NOT_FOUND이며 신고 행은 5건이다")
    void concurrentReportsStopAtThreshold() throws Exception {
        // given
        long postId = savePost(memberFixture.save().getId());
        List<Long> memberIds = saveMembers(THREADS);

        // when
        List<Throwable> failures = runConcurrently(memberIds, memberId -> {
            communityReportService.reportPost(memberId, postId, REPORT);
            return null;
        });

        // then
        assertThat(failures)
                .hasSize(THREADS - PENDING_REVIEW_REPORTS)
                .allSatisfy(failure -> assertThat(failure)
                        .isInstanceOfSatisfying(
                                BusinessException.class,
                                e -> assertThat(e.getErrorCode().name()).isEqualTo("NOT_FOUND")));
        assertThat(reportCount("POST", postId)).isEqualTo(PENDING_REVIEW_REPORTS);
        assertThat(postStatus(postId)).isEqualTo("PENDING_REVIEW");
    }

    @RepeatedTest(5)
    @DisplayName("같은 회원이 같은 글을 동시에 신고하면 1건만 성공하고 나머지는 COMMUNITY_ALREADY_REPORTED다")
    void sameMemberReportsOnlyOnce() throws Exception {
        // given
        long postId = savePost(memberFixture.save().getId());
        long memberId = memberFixture.save().getId();

        // when
        List<Throwable> failures = runConcurrently(Collections.nCopies(THREADS, memberId), id -> {
            communityReportService.reportPost(id, postId, REPORT);
            return null;
        });

        // then
        assertThat(failures)
                .hasSize(THREADS - 1)
                .allSatisfy(failure -> assertThat(failure)
                        .isInstanceOfSatisfying(
                                BusinessException.class,
                                e -> assertThat(e.getErrorCode())
                                        .isEqualTo(CommunityErrorCode.COMMUNITY_ALREADY_REPORTED)));
        assertThat(reportCount("POST", postId)).isEqualTo(1);
    }

    @RepeatedTest(5)
    @DisplayName("신고가 없는 댓글에 서로 다른 회원 10명이 동시에 신고하면 5건째에 PENDING_REVIEW가 되고 신고 행은 5건이다")
    void concurrentCommentReportsStopAtThreshold() throws Exception {
        // given
        long postId = savePost(memberFixture.save().getId());
        long commentId = commentFixture.write(memberFixture.save().getId(), postId);
        List<Long> memberIds = saveMembers(THREADS);

        // when
        List<Throwable> failures = runConcurrently(memberIds, memberId -> {
            communityReportService.reportComment(memberId, commentId, REPORT);
            return null;
        });

        // then
        assertThat(failures)
                .hasSize(THREADS - PENDING_REVIEW_REPORTS)
                .allSatisfy(failure -> assertThat(failure)
                        .isInstanceOfSatisfying(
                                BusinessException.class,
                                e -> assertThat(e.getErrorCode().name()).isEqualTo("NOT_FOUND")));
        assertThat(reportCount("COMMENT", commentId)).isEqualTo(PENDING_REVIEW_REPORTS);
        assertThat(commentStatus(commentId)).isEqualTo("PENDING_REVIEW");
    }

    @RepeatedTest(5)
    @DisplayName("관리자 숨김과 5번째 신고가 동시에 오면 글은 항상 HIDDEN이고, 신고가 숨김보다 늦으면 NOT_FOUND로만 거부된다")
    void hideRacingFifthReportEndsHidden() throws Exception {
        // given
        long postId = savePost(memberFixture.save().getId());
        for (int i = 0; i < PENDING_REVIEW_REPORTS - 1; i++) {
            communityReportService.reportPost(memberFixture.save().getId(), postId, REPORT);
        }
        long admin = memberFixture.save().getId();
        long fifthReporter = memberFixture.save().getId();

        // when
        List<Throwable> failures = runConcurrently(List.of(() -> moderationFixture.hidePost(postId, admin), () -> {
            communityReportService.reportPost(fifthReporter, postId, REPORT);
            return null;
        }));

        // then
        assertThat(postStatus(postId)).isEqualTo("HIDDEN");
        assertThat(auditCount("COMMUNITY_HIDE")).isEqualTo(1);
        if (failures.isEmpty()) {
            assertThat(reportCount("POST", postId)).isEqualTo(PENDING_REVIEW_REPORTS);
        } else {
            assertThat(failures).hasSize(1);
            assertThat(failures.get(0))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            e -> assertThat(e.getErrorCode().name()).isEqualTo("NOT_FOUND"));
            assertThat(reportCount("POST", postId)).isEqualTo(PENDING_REVIEW_REPORTS - 1);
        }
    }

    @Test
    @DisplayName("신고자가 없어서 외래 키가 깨지면 중복 신고로 바꾸지 않고 무결성 위반을 그대로 던진다")
    void foreignKeyViolationIsNotReportedAsDuplicate() {
        // given
        long postId = savePost(memberFixture.save().getId());

        // when, then
        assertThatThrownBy(() -> communityReportService.reportPost(MISSING_MEMBER_ID, postId, REPORT))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("다른 트랜잭션이 글 행을 잠그고 있어도 검토 대기 기준에 못 미치는 신고는 그 잠금을 기다리지 않고 저장된다")
    void postReportDoesNotWaitForLockedPost() throws Exception {
        // given
        long postId = savePost(memberFixture.save().getId());
        long memberId = memberFixture.save().getId();

        // when
        Duration took;
        try (RowLockHolder holder = RowLockHolder.open(dataSource).lockForUpdate("community_post", postId)) {
            took = timed(() -> communityReportService.reportPost(memberId, postId, REPORT));
        }

        // then
        assertThat(took).isLessThan(NO_LOCK_WAIT);
        assertThat(reportCount("POST", postId)).isEqualTo(1);
    }

    @Test
    @DisplayName("다른 트랜잭션이 댓글 행과 글 행을 잠그고 있어도 검토 대기 기준에 못 미치는 댓글 신고는 그 잠금을 기다리지 않고 저장된다")
    void commentReportDoesNotWaitForLockedCommentOrPost() throws Exception {
        // given
        long postId = savePost(memberFixture.save().getId());
        long commentId = commentFixture.write(memberFixture.save().getId(), postId);
        long memberId = memberFixture.save().getId();

        // when
        Duration took;
        try (RowLockHolder holder = RowLockHolder.open(dataSource)
                .lockForUpdate("community_comment", commentId)
                .lockForUpdate("community_post", postId)) {
            took = timed(() -> communityReportService.reportComment(memberId, commentId, REPORT));
        }

        // then
        assertThat(took).isLessThan(NO_LOCK_WAIT);
        assertThat(reportCount("COMMENT", commentId)).isEqualTo(1);
    }

    private long savePost(long authorId) {
        return postFixture.write(authorId);
    }

    private List<Long> saveMembers(int count) {
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ids.add(memberFixture.save().getId());
        }
        return ids;
    }

    private int reportCount(String targetType, long targetId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM community_report WHERE target_type = ? AND target_id = ?",
                Integer.class,
                targetType,
                targetId);
    }

    private String postStatus(long postId) {
        return jdbc.queryForObject("SELECT status FROM community_post WHERE id = ?", String.class, postId);
    }

    private String commentStatus(long commentId) {
        return jdbc.queryForObject("SELECT status FROM community_comment WHERE id = ?", String.class, commentId);
    }

    private int auditCount(String action) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM admin_audit_log WHERE action = ?", Integer.class, action);
    }

    private <T> List<Throwable> runConcurrently(List<Long> memberIds, MemberAction<T> action) throws Exception {
        List<Callable<Object>> tasks = new ArrayList<>();
        for (long memberId : memberIds) {
            tasks.add(() -> action.run(memberId));
        }
        return runConcurrently(tasks);
    }

    private List<Throwable> runConcurrently(List<Callable<Object>> tasks) throws Exception {
        int threads = tasks.size();
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Object>> futures = new ArrayList<>();
            for (Callable<Object> task : tasks) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return task.call();
                }));
            }
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            return collectFailures(futures);
        } finally {
            executor.shutdown();
            assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        }
    }

    private List<Throwable> collectFailures(List<Future<Object>> futures) throws InterruptedException {
        List<Throwable> failures = new ArrayList<>();
        for (Future<Object> future : futures) {
            try {
                future.get(30, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                failures.add(e.getCause());
            } catch (TimeoutException e) {
                failures.add(e);
            }
        }
        return failures;
    }

    private static Duration timed(Runnable action) {
        long startedAt = System.nanoTime();
        action.run();
        return Duration.ofNanos(System.nanoTime() - startedAt);
    }

    @FunctionalInterface
    private interface MemberAction<T> {
        T run(long memberId) throws Exception;
    }
}
