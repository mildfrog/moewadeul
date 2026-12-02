package com.moewadeul.content.memory.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.error.InvalidFieldException;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.moderation.review.domain.ModerationTransition;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MemoryTest {

    private static final Instant NOW = MutableClock.DEFAULT_INSTANT;
    private static final LocalDate TODAY = LocalDate.of(2026, 10, 5);

    @ParameterizedTest
    @ValueSource(ints = {0, 30})
    @DisplayName("[F-33][MM-02] 박 수는 0박과 30박을 받는다")
    void acceptsNightsBoundary(int nights) {
        MemoryDetails details = details(nights, null);

        assertThat(details.nights()).isEqualTo(nights);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 31})
    @DisplayName("[F-33][MM-02] 박 수가 -1이거나 31이면 내용을 만들지 않는다")
    void rejectsNightsOutOfRange(int nights) {
        assertThatThrownBy(() -> details(nights, null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("[F-33][MM-02] 글은 없어도 되고, 2,000자까지 받으며 공백뿐이거나 2,001자이면 받지 않는다")
    void contentIsOptionalButBounded() {
        assertThat(details(1, null).content()).isNull();
        assertThat(details(1, "가".repeat(MemoryDetails.CONTENT_MAX_LENGTH)).content())
                .hasSize(MemoryDetails.CONTENT_MAX_LENGTH);
        assertThatThrownBy(() -> details(1, "   ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> details(1, "가".repeat(MemoryDetails.CONTENT_MAX_LENGTH + 1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("[F-33][MM-02] 위도가 90을, 경도가 180을 넘으면 내용을 만들지 않는다")
    void rejectsCoordinatesOutOfRange() {
        assertThatThrownBy(() -> new MemoryDetails(null, 90.000001, 127.0, TODAY, 1, null, MemoryVisibility.PRIVATE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MemoryDetails(null, 37.0, -180.000001, TODAY, 1, null, MemoryVisibility.PRIVATE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("[F-33][MM-02] 방문일이 오늘(한국 날짜)이면 기록을 만들 수 있고, 내일이면 visitedDate 필드 오류로 거부한다")
    void writeRejectsFutureVisitedDate() {
        assertThat(Memory.write(1L, detailsVisitedOn(TODAY), NOW).getVisitedDate())
                .isEqualTo(TODAY);
        assertThatThrownBy(() -> Memory.write(1L, detailsVisitedOn(TODAY.plusDays(1)), NOW))
                .isInstanceOfSatisfying(
                        InvalidFieldException.class,
                        e -> assertThat(e.getField()).isEqualTo("visitedDate"));
    }

    @Test
    @DisplayName("[F-33][MM-02] 고칠 때도 방문일이 오늘이면 받고 내일이면 거부하며, 거부하면 기록은 그대로다")
    void reviseRejectsFutureVisitedDate() {
        Memory memory = Memory.write(1L, details(1, "처음"), NOW);
        Instant later = NOW.plusSeconds(60);

        memory.revise(detailsVisitedOn(TODAY), later);
        assertThatThrownBy(() -> memory.revise(detailsVisitedOn(TODAY.plusDays(1)), later.plusSeconds(1)))
                .isInstanceOfSatisfying(
                        InvalidFieldException.class,
                        e -> assertThat(e.getField()).isEqualTo("visitedDate"));

        assertThat(memory.getVisitedDate()).isEqualTo(TODAY);
        assertThat(memory.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    @DisplayName("[F-33][MM-02] 방문일의 기준은 UTC가 아니라 한국 날짜라서, 한국에서 이미 다음 날인 시각에는 그 날짜까지 받는다")
    void futureCheckUsesKoreaDate() {
        Instant lateUtc = Instant.parse("2026-10-05T15:30:00Z");

        assertThat(Memory.write(1L, detailsVisitedOn(TODAY.plusDays(1)), lateUtc)
                        .getVisitedDate())
                .isEqualTo(TODAY.plusDays(1));
        assertThatThrownBy(() -> Memory.write(1L, detailsVisitedOn(TODAY.plusDays(2)), lateUtc))
                .isInstanceOf(InvalidFieldException.class);
    }

    @Test
    @DisplayName("[F-33][MM-04] 작성자가 고치면 내용을 통째로 바꾸고 수정 시각을 남기며, 작성자만 작성자로 본다")
    void reviseReplacesDetails() {
        Memory memory = Memory.write(1L, details(1, "처음"), NOW);
        MemoryDetails changed =
                new MemoryDetails(9L, 35.1, 129.0, TODAY.minusDays(3), 2, null, MemoryVisibility.PUBLIC);

        memory.revise(changed, NOW.plusSeconds(60));

        assertThat(memory.details()).isEqualTo(changed);
        assertThat(memory.getUpdatedAt()).isEqualTo(NOW.plusSeconds(60));
        assertThat(memory.getCreatedAt()).isEqualTo(NOW);
        assertThatCode(() -> memory.requireWrittenBy(1L)).doesNotThrowAnyException();
        assertThatThrownBy(() -> memory.requireWrittenBy(2L))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.ACCESS_DENIED));
    }

    @Test
    @DisplayName("[F-33][MM-10] 새 기록은 ACTIVE로 시작하고 공개이면서 ACTIVE일 때만 다른 사람에게 보이며, 검토 전 신고가 4건이면 그대로이고 5건이 되면 검토 대기가 된다")
    void newMemoryIsActiveAndVisibleOnlyWhenPublic() {
        Memory privateMemory = Memory.write(1L, details(1, null), NOW);
        Memory publicMemory = Memory.write(1L, publicDetails(), NOW);

        assertThat(privateMemory.getStatus()).isEqualTo(MemoryStatus.ACTIVE);
        assertThat(privateMemory.isVisibleToOthers()).isFalse();
        assertThat(publicMemory.isVisibleToOthers()).isTrue();

        publicMemory.receiveReport(4, NOW.plusSeconds(30));

        assertThat(publicMemory.isVisibleToOthers()).isTrue();
        assertThat(publicMemory.getUpdatedAt()).isEqualTo(NOW);

        publicMemory.receiveReport(5, NOW.plusSeconds(60));

        assertThat(publicMemory.getStatus()).isEqualTo(MemoryStatus.PENDING_REVIEW);
        assertThat(publicMemory.isVisibleToOthers()).isFalse();
        assertThat(publicMemory.getUpdatedAt()).isEqualTo(NOW.plusSeconds(60));
    }

    @Test
    @DisplayName("[F-33][MM-10] 검토 대기로는 ACTIVE에서만 바꾸고, 이미 검토 대기이거나 숨긴 기록의 신고가 5건이 되면 거부한다")
    void receiveReportOnlyFromActive() {
        Memory pending = Memory.write(1L, publicDetails(), NOW);
        pending.receiveReport(5, NOW);
        Memory hidden = Memory.write(1L, publicDetails(), NOW);
        hidden.hide(NOW);

        assertThatThrownBy(() -> pending.receiveReport(5, NOW)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> hidden.receiveReport(5, NOW)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("[F-33][MM-11] 관리자는 ACTIVE와 검토 대기 기록을 숨기고, 이미 숨긴 기록을 숨기면 MEMORY_INVALID_STATE다")
    void hideFromActiveOrPendingReview() {
        Memory active = Memory.write(1L, publicDetails(), NOW);
        Memory pending = Memory.write(1L, publicDetails(), NOW);
        pending.receiveReport(ModerationTransition.REPORT_THRESHOLD, NOW);

        active.hide(NOW.plusSeconds(60));
        pending.hide(NOW.plusSeconds(60));

        assertThat(active.getStatus()).isEqualTo(MemoryStatus.HIDDEN);
        assertThat(pending.getStatus()).isEqualTo(MemoryStatus.HIDDEN);
        assertThat(active.getUpdatedAt()).isEqualTo(NOW.plusSeconds(60));
        assertThatThrownBy(() -> active.hide(NOW))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(MemoryErrorCode.MEMORY_INVALID_STATE));
    }

    @Test
    @DisplayName("[F-33][MM-11] 관리자는 검토 대기와 숨긴 기록을 ACTIVE로 복구하고, ACTIVE 기록을 복구하면 MEMORY_INVALID_STATE다")
    void restoreFromPendingReviewOrHidden() {
        Memory pending = Memory.write(1L, publicDetails(), NOW);
        pending.receiveReport(ModerationTransition.REPORT_THRESHOLD, NOW);
        Memory hidden = Memory.write(1L, publicDetails(), NOW);
        hidden.hide(NOW);
        Memory active = Memory.write(1L, publicDetails(), NOW);

        pending.restore(NOW);
        hidden.restore(NOW);

        assertThat(pending.getStatus()).isEqualTo(MemoryStatus.ACTIVE);
        assertThat(hidden.getStatus()).isEqualTo(MemoryStatus.ACTIVE);
        assertThatThrownBy(() -> active.restore(NOW))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(MemoryErrorCode.MEMORY_INVALID_STATE));
    }

    @Test
    @DisplayName("[F-33][MM-10] 작성자가 숨긴 기록의 내용과 공개 범위를 고쳐도 상태는 그대로다")
    void reviseKeepsStatus() {
        Memory memory = Memory.write(1L, publicDetails(), NOW);
        memory.hide(NOW);

        memory.revise(details(2, "고친 글"), NOW.plusSeconds(60));
        memory.revise(publicDetails(), NOW.plusSeconds(120));

        assertThat(memory.getStatus()).isEqualTo(MemoryStatus.HIDDEN);
        assertThat(memory.isVisibleToOthers()).isFalse();
    }

    private static MemoryDetails publicDetails() {
        return new MemoryDetails(null, 37.25, 127.25, TODAY, 1, null, MemoryVisibility.PUBLIC);
    }

    private static MemoryDetails detailsVisitedOn(LocalDate visitedDate) {
        return new MemoryDetails(null, 37.25, 127.25, visitedDate, 1, null, MemoryVisibility.PRIVATE);
    }

    private static MemoryDetails details(int nights, String content) {
        return new MemoryDetails(null, 37.25, 127.25, TODAY, nights, content, MemoryVisibility.PRIVATE);
    }

    @Test
    @DisplayName("[F-33][MM-10] 다른 사람에게 보이는 조건은 공개이면서 ACTIVE일 때뿐이다")
    void staticVisibilityRequiresPublicAndActive() {
        for (MemoryVisibility visibility : MemoryVisibility.values()) {
            for (MemoryStatus status : MemoryStatus.values()) {
                boolean expected = visibility == MemoryVisibility.PUBLIC && status == MemoryStatus.ACTIVE;

                assertThat(Memory.isVisibleToOthers(visibility, status)).isEqualTo(expected);
            }
        }
    }
}
