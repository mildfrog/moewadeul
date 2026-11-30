package com.moewadeul.content.post;

import static com.moewadeul.member.domain.MemberBuilder.aMember;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.TestImageStorage;
import com.moewadeul.content.image.AttachableImage;
import com.moewadeul.member.infra.MemberJpaRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class CommunityImageCleanupIntegrationTest {

    private static final Duration ONE_SECOND = Duration.ofSeconds(1);
    private static final DateTimeFormatter DATETIME_UTC =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS").withZone(ZoneOffset.UTC);

    @Autowired
    private CommunityImageCleanupService cleanupService;

    @Autowired
    private CommunityPostCommandService postCommandService;

    @Autowired
    private MemberJpaRepository memberRepository;

    @Autowired
    private TestImageStorage storage;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private final Map<Long, String> keys = new HashMap<>();
    private long memberId;
    private int sequence;

    @BeforeEach
    void setUp() {
        memberId = memberRepository.saveAndFlush(aMember().build()).getId();
    }

    @Test
    @DisplayName("[F-29][CM-06] 글에 붙지 않은 채 24시간보다 1초 더 지난 이미지는 행과 저장소 객체를 지우고, 정확히 24시간 된 이미지와 새 이미지는 남긴다")
    void deletesOnlyUnattachedImagesOlderThanTwentyFourHours() {
        // given
        Instant cutoff = clock.instant().minus(AttachableImage.UNATTACHED_RETENTION);
        long older = insertImage(cutoff.minus(ONE_SECOND));
        long exact = insertImage(cutoff);
        long newer = insertImage(cutoff.plus(ONE_SECOND));

        // when
        CommunityImageCleanupService.Result result = cleanupService.deleteExpiredObjectsThenRows();

        // then
        assertThat(result.deletedRows()).isEqualTo(1);
        assertThat(result.storageFailures()).isZero();
        assertThat(exists(older)).isFalse();
        assertThat(exists(exact)).isTrue();
        assertThat(exists(newer)).isTrue();
        assertThat(storage.deletedKeys()).containsExactly(keyOf(older));
    }

    @Test
    @DisplayName("[F-29][CM-06] 오래됐어도 글에 붙은 이미지는 행도 저장소 객체도 지우지 않는다")
    void keepsAttachedImages() {
        // given
        long postId = postCommandService.write(memberId, new CommunityPostWriteCommand("제목", "본문", null));
        Instant old = clock.instant().minus(Duration.ofDays(3));
        long attached = insertImage(old);
        long unattached = insertImage(old);
        jdbc.update("UPDATE community_image SET post_id = ?, display_order = 0 WHERE id = ?", postId, attached);

        // when
        CommunityImageCleanupService.Result result = cleanupService.deleteExpiredObjectsThenRows();

        // then
        assertThat(result.deletedRows()).isEqualTo(1);
        assertThat(exists(attached)).isTrue();
        assertThat(exists(unattached)).isFalse();
        assertThat(storage.deletedKeys()).doesNotContain(keyOf(attached));
    }

    @Test
    @DisplayName("[F-29][CM-06] 시계가 움직여 24시간을 넘기면 그때부터 지운다")
    void becomesDeletableWhenClockPassesRetention() {
        // given
        long image = insertImage(clock.instant());

        // when
        int before = cleanupService.deleteExpiredObjectsThenRows().deletedRows();
        clock.advance(AttachableImage.UNATTACHED_RETENTION);
        int atBoundary = cleanupService.deleteExpiredObjectsThenRows().deletedRows();
        clock.advance(ONE_SECOND);
        int after = cleanupService.deleteExpiredObjectsThenRows().deletedRows();

        // then
        assertThat(before).isZero();
        assertThat(atBoundary).isZero();
        assertThat(after).isEqualTo(1);
        assertThat(exists(image)).isFalse();
    }

    @Test
    @DisplayName("[F-29][CM-06] 저장소 객체 삭제가 한 이미지에서 실패해도 나머지를 계속 지우고, 실패한 이미지의 행은 남겨 다음 정리에서 다시 지운다")
    void storageDeleteFailureDoesNotStopCleanup() {
        // given
        Instant old = clock.instant().minus(Duration.ofDays(2));
        long failing = insertImage(old);
        long other = insertImage(old);
        storage.failDeleteOf(keyOf(failing));

        // when
        CommunityImageCleanupService.Result result = cleanupService.deleteExpiredObjectsThenRows();

        // then
        assertThat(result.deletedRows()).isEqualTo(1);
        assertThat(result.storageFailures()).isEqualTo(1);
        assertThat(exists(failing)).isTrue();
        assertThat(exists(other)).isFalse();
        assertThat(storage.deletedKeys()).doesNotContain(keyOf(failing));

        // when
        storage.allowDeleteOf(keyOf(failing));
        CommunityImageCleanupService.Result retried = cleanupService.deleteExpiredObjectsThenRows();

        // then
        assertThat(retried.deletedRows()).isEqualTo(1);
        assertThat(exists(failing)).isFalse();
        assertThat(storage.deletedKeys()).contains(keyOf(failing));
    }

    @Test
    @DisplayName("[F-29][CM-06] 썸네일이 있는 이미지는 원본과 썸네일 객체를 모두 지우고, 원본 삭제가 실패해도 썸네일은 지우고 행을 남기며 실패를 한 번 센다")
    void deletesOriginalAndThumbnailObjects() {
        // given
        Instant old = clock.instant().minus(Duration.ofDays(2));
        long withThumbnail = insertImageWithThumbnail(old);
        long failingOriginal = insertImageWithThumbnail(old);
        storage.failDeleteOf(keyOf(failingOriginal));

        // when
        CommunityImageCleanupService.Result result = cleanupService.deleteExpiredObjectsThenRows();

        // then
        assertThat(result.deletedRows()).isEqualTo(1);
        assertThat(result.storageFailures()).isEqualTo(1);
        assertThat(exists(failingOriginal)).isTrue();
        assertThat(storage.deletedKeys())
                .containsExactly(keyOf(withThumbnail), thumbnailKeyOf(withThumbnail), thumbnailKeyOf(failingOriginal));
    }

    @Test
    @DisplayName("[F-29][CM-06] 한 번에 읽는 상한보다 대상이 많아도 모두 지운다")
    void deletesBeyondBatchSize() {
        // given
        Instant old = clock.instant().minus(Duration.ofDays(2));
        int total = CommunityImageCleanupService.BATCH_SIZE + 1;
        for (int i = 0; i < total; i++) {
            insertImage(old);
        }

        // when
        CommunityImageCleanupService.Result result = cleanupService.deleteExpiredObjectsThenRows();

        // then
        assertThat(result.deletedRows()).isEqualTo(total);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM community_image", Integer.class))
                .isZero();
    }

    private long insertImage(Instant createdAt) {
        String key = "community/" + memberId + "/cleanup-" + (sequence++) + ".jpg";
        jdbc.update(
                "INSERT INTO community_image (member_id, post_id, object_key, content_type, size_bytes, display_order, created_at)"
                        + " VALUES (?, NULL, ?, 'image/jpeg', 1000, NULL, ?)",
                memberId,
                key,
                DATETIME_UTC.format(createdAt));
        long imageId = jdbc.queryForObject("SELECT MAX(id) FROM community_image", Long.class);
        keys.put(imageId, key);
        return imageId;
    }

    private long insertImageWithThumbnail(Instant createdAt) {
        long imageId = insertImage(createdAt);
        jdbc.update(
                "UPDATE community_image SET thumbnail_object_key = ?, thumbnail_size_bytes = 100 WHERE id = ?",
                thumbnailKeyOf(imageId),
                imageId);
        return imageId;
    }

    private String thumbnailKeyOf(long imageId) {
        String key = keyOf(imageId);
        return key.substring(0, key.length() - ".jpg".length()) + "_thumb.jpg";
    }

    private String keyOf(long imageId) {
        return keys.get(imageId);
    }

    private boolean exists(long imageId) {
        Integer found =
                jdbc.queryForObject("SELECT COUNT(*) FROM community_image WHERE id = ?", Integer.class, imageId);
        return found != null && found == 1;
    }
}
