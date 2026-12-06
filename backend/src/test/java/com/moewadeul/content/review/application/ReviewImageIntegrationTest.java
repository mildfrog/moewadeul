package com.moewadeul.content.review.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.error.InvalidFieldException;
import com.moewadeul.common.error.RateLimitedException;
import com.moewadeul.common.image.ImageView;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.TestImageStorage;
import com.moewadeul.content.image.application.ImageUploadCommand;
import com.moewadeul.content.image.domain.AttachableImage;
import com.moewadeul.content.image.domain.ImageErrorCode;
import com.moewadeul.content.image.domain.ImageUpload;
import com.moewadeul.content.review.domain.ReviewImage;
import com.moewadeul.spot.place.domain.GeoPoint;
import com.moewadeul.spot.place.domain.ParkAreaJudgement;
import com.moewadeul.spot.place.domain.Spot;
import com.moewadeul.spot.place.domain.SpotRepository;
import com.moewadeul.spotdetail.page.application.SpotDetailQueryFixture;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class ReviewImageIntegrationTest {

    private static final LocalDate YESTERDAY = LocalDate.of(2026, 10, 4);
    private static final long SIZE = 1024;
    private static final long THUMBNAIL_SIZE = 64;
    private static final String THUMBNAIL_SIZE_REASON = "썸네일 크기는 1바이트 이상 256KB 이하여야 해요.";
    private static final String UNUSABLE = "붙일 수 없는 이미지가 있어요.";

    @Autowired
    private MemberFixture memberFixture;

    @Autowired
    private ReviewImageUploadService uploadService;

    @Autowired
    private SpotReviewCommandService commandService;

    @Autowired
    private SpotReviewQueryService queryService;

    @Autowired
    private ReviewImageCleanupService cleanupService;

    @Autowired
    private SpotDetailQueryFixture spotDetailQueryFixture;

    @Autowired
    private SpotRepository spotRepository;

    @Autowired
    private TestImageStorage storage;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private long memberId;
    private long spotId;

    @BeforeEach
    void setUp() {
        memberId = memberFixture.save().getId();
        spotId = saveSpot();
    }

    @Test
    @DisplayName("업로드 URL을 발급하면 후기에 붙지 않은 행을 만들고, 객체 키는 review/회원 ID/로 시작한다")
    void issueCreatesUnattachedRow() {
        // when
        ImageUpload upload = uploadService.issue(memberId, new ImageUploadCommand("image/webp", SIZE, null));

        // then
        assertThat(keyOf(upload.imageId()))
                .startsWith("review/" + memberId + "/")
                .endsWith(".webp");
        assertThat(jdbc.queryForObject("SELECT review_id FROM review_image WHERE id = ?", Long.class, upload.imageId()))
                .isNull();
        assertThat(upload.headers()).containsEntry("Content-Type", "image/webp");
    }

    @Test
    @DisplayName("썸네일 크기를 보내면 원본과 같은 UUID에 _thumb.jpg를 붙인 키로 JPEG 썸네일 업로드 URL도 발급한다")
    void issueWithThumbnailCreatesThumbnailKey() {
        // when
        ImageUpload upload = uploadService.issue(memberId, new ImageUploadCommand("image/png", SIZE, THUMBNAIL_SIZE));

        // then
        String key = keyOf(upload.imageId());
        String thumbnailKey = thumbnailKeyOf(upload.imageId());
        assertThat(thumbnailKey).isEqualTo(key.substring(0, key.length() - ".png".length()) + "_thumb.jpg");
        assertThat(upload.thumbnailUpload().uploadUrl()).contains(thumbnailKey);
        assertThat(upload.thumbnailUpload().headers())
                .containsEntry("Content-Type", "image/jpeg")
                .containsEntry("Content-Length", String.valueOf(THUMBNAIL_SIZE));
        assertThat(jdbc.queryForObject(
                        "SELECT thumbnail_size_bytes FROM review_image WHERE id = ?", Long.class, upload.imageId()))
                .isEqualTo(THUMBNAIL_SIZE);
    }

    @Test
    @DisplayName("썸네일 크기를 보내지 않으면 썸네일 업로드 URL도 키도 만들지 않는다")
    void issueWithoutThumbnailLeavesThumbnailEmpty() {
        // when
        ImageUpload upload = uploadService.issue(memberId, new ImageUploadCommand("image/png", SIZE, null));

        // then
        assertThat(upload.thumbnailUpload()).isNull();
        assertThat(thumbnailKeyOf(upload.imageId())).isNull();
    }

    @Test
    @DisplayName("썸네일 크기가 0이거나 256KB를 넘으면 thumbnailSizeBytes 필드의 INVALID_INPUT으로 거부한다")
    void issueRejectsThumbnailSize() {
        assertInvalid(
                () -> uploadService.issue(memberId, new ImageUploadCommand("image/png", SIZE, 0L)),
                "thumbnailSizeBytes",
                THUMBNAIL_SIZE_REASON);
        assertInvalid(
                () -> uploadService.issue(memberId, new ImageUploadCommand("image/png", SIZE, 256L * 1024 + 1)),
                "thumbnailSizeBytes",
                THUMBNAIL_SIZE_REASON);
    }

    @Test
    @DisplayName("허용하지 않는 형식이나 5MB를 넘는 크기는 INVALID_INPUT으로 거부한다")
    void issueRejectsTypeAndSize() {
        assertInvalid(
                () -> uploadService.issue(memberId, new ImageUploadCommand("image/gif", SIZE, null)),
                "contentType",
                "허용하지 않는 이미지 형식이에요.");
        assertInvalid(
                () -> uploadService.issue(memberId, new ImageUploadCommand("image/png", 5L * 1024 * 1024 + 1, null)),
                "sizeBytes",
                "이미지 크기는 1바이트 이상 5MB 이하여야 해요.");
    }

    @Test
    @DisplayName(
            "23시간 안에 발급해 후기에 붙지 않은 이미지가 9장이면 다음 발급은 429 IMAGE_UPLOAD_LIMITED이고 행을 만들지 않으며, 가장 오래된 이미지가 23시간을 넘겨 붙일 수 없게 되면 다시 발급한다")
    void issueLimitsUnattachedUploads() {
        // given
        uploadService.issue(memberId, new ImageUploadCommand("image/jpeg", SIZE, null));
        clock.advance(Duration.ofHours(1));
        for (int i = 1; i < ReviewImage.KIND.maxUnattachedPerMember(); i++) {
            uploadService.issue(memberId, new ImageUploadCommand("image/jpeg", SIZE, null));
        }

        // when
        ThrowingCallable overLimit =
                () -> uploadService.issue(memberId, new ImageUploadCommand("image/jpeg", SIZE, null));

        // then
        assertThatThrownBy(overLimit).isInstanceOfSatisfying(RateLimitedException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(ImageErrorCode.IMAGE_UPLOAD_LIMITED);
            assertThat(e.retryAfter()).isEqualTo(Duration.ofHours(22));
        });
        assertThat(imageRowCount()).isEqualTo(ReviewImage.KIND.maxUnattachedPerMember());
        clock.advance(Duration.ofHours(22));
        uploadService.issue(memberId, new ImageUploadCommand("image/jpeg", SIZE, null));
        assertThat(imageRowCount()).isEqualTo(ReviewImage.KIND.maxUnattachedPerMember() + 1);
    }

    @Test
    @DisplayName("올린 이미지를 붙여 후기를 쓰면 후기 목록과 장소 상세 최근 후기에 이미지가 순서대로 보인다")
    void writtenImagesAppearInListAndDetail() {
        // given
        long first = uploaded(memberId);
        long second = uploaded(memberId);

        // when
        long reviewId = commandService.write(memberId, spotId, write(List.of(second, first)));

        // then
        SpotReviewItem item = queryService.list(spotId, 0, 20).content().get(0);
        assertThat(item.reviewId()).isEqualTo(reviewId);
        assertThat(item.images()).extracting(ImageView::imageId).containsExactly(second, first);
        assertThat(item.images().get(0).url()).contains(keyOf(second));
        SpotDetailQueryFixture.Detail detail = spotDetailQueryFixture.find(spotId);
        assertThat(detail.recentReviews().get(0).images())
                .extracting(ImageView::imageId)
                .containsExactly(second, first);
    }

    @Test
    @DisplayName("후기 목록과 장소 상세 최근 후기는 썸네일이 있는 이미지에는 썸네일 URL을, 없는 이미지에는 원본 URL을 준다")
    void listAndDetailSignThumbnailWhenPresentElseOriginal() {
        // given
        long withThumbnail = uploadedWithThumbnail();
        long withoutThumbnail = uploaded(memberId);
        commandService.write(memberId, spotId, write(List.of(withThumbnail, withoutThumbnail)));

        // when
        List<ImageView> listed =
                queryService.list(spotId, 0, 20).content().get(0).images();
        List<ImageView> detailed =
                spotDetailQueryFixture.find(spotId).recentReviews().get(0).images();

        // then
        for (List<ImageView> images : List.of(listed, detailed)) {
            assertThat(images).extracting(ImageView::imageId).containsExactly(withThumbnail, withoutThumbnail);
            assertThat(images.get(0).url()).contains(thumbnailKeyOf(withThumbnail));
            assertThat(images.get(1).url()).contains(keyOf(withoutThumbnail));
        }
    }

    @Test
    @DisplayName("이미지 4장, 같은 ID 두 번, 다른 회원의 이미지, 저장소에 없는 이미지, 빈 ID는 imageIds 오류로 거부하고 후기를 저장하지 않는다")
    void rejectsUnusableImages() {
        // given
        long otherMember = memberFixture.save().getId();
        long others = uploaded(otherMember);
        long notUploaded = uploadService
                .issue(memberId, new ImageUploadCommand("image/png", SIZE, null))
                .imageId();
        List<Long> four = List.of(uploaded(memberId), uploaded(memberId), uploaded(memberId), uploaded(memberId));
        long mine = uploaded(memberId);

        // when, then
        assertInvalid(() -> commandService.write(memberId, spotId, write(four)), "imageIds", "이미지는 3장까지 붙일 수 있어요.");
        assertInvalid(
                () -> commandService.write(memberId, spotId, write(List.of(mine, mine))),
                "imageIds",
                "같은 이미지를 두 번 붙일 수 없어요.");
        assertInvalid(() -> commandService.write(memberId, spotId, write(List.of(others))), "imageIds", UNUSABLE);
        assertInvalid(() -> commandService.write(memberId, spotId, write(List.of(notUploaded))), "imageIds", UNUSABLE);
        assertInvalid(
                () -> commandService.write(memberId, spotId, write(Arrays.asList(mine, null))), "imageIds", UNUSABLE);
        assertInvalid(
                () -> commandService.write(memberId, spotId, write(Arrays.asList(null, null))), "imageIds", UNUSABLE);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM spot_review", Integer.class))
                .isZero();
    }

    @Test
    @DisplayName("다른 후기에 이미 붙은 이미지는 새 후기에 붙일 수 없다")
    void rejectsImageAttachedToAnotherReview() {
        // given
        long image = uploaded(memberId);
        commandService.write(memberId, spotId, write(List.of(image)));

        // when, then
        assertInvalid(
                () -> commandService.write(
                        memberId,
                        spotId,
                        new SpotReviewWriteCommand(YESTERDAY.minusDays(1), 4, "또 갔다", List.of(image))),
                "imageIds",
                UNUSABLE);
    }

    @Test
    @DisplayName("수정에서 imageIds를 보내면 목록을 통째로 바꾸고 빠진 이미지는 떨어지며, 보내지 않으면 그대로 둔다")
    void reviseReplacesOrKeepsImages() {
        // given
        long kept = uploaded(memberId);
        long removed = uploaded(memberId);
        long added = uploaded(memberId);
        long reviewId = commandService.write(memberId, spotId, write(List.of(kept, removed)));

        // when
        SpotReviewItem replaced =
                commandService.revise(memberId, reviewId, new SpotReviewReviseCommand(3, "고쳤다", List.of(added, kept)));
        SpotReviewItem untouched = commandService.revise(memberId, reviewId, new SpotReviewReviseCommand(2, "또 고쳤다"));
        SpotReviewItem cleared =
                commandService.revise(memberId, reviewId, new SpotReviewReviseCommand(2, "비웠다", List.of()));

        // then
        assertThat(replaced.images()).extracting(ImageView::imageId).containsExactly(added, kept);
        assertThat(reviewIdOf(removed)).isNull();
        assertThat(untouched.images()).extracting(ImageView::imageId).containsExactly(added, kept);
        assertThat(cleared.images()).isEmpty();
        assertThat(reviewIdOf(kept)).isNull();
    }

    @Test
    @DisplayName("후기를 지우면 이미지는 떨어지고, 24시간이 지나면 정리 작업이 행과 저장소 객체를 지운다")
    void deletedReviewImagesAreCleanedUp() {
        // given
        long image = uploaded(memberId);
        long reviewId = commandService.write(memberId, spotId, write(List.of(image)));
        String key = keyOf(image);

        // when
        commandService.delete(memberId, reviewId);
        Map<String, Object> detached =
                jdbc.queryForMap("SELECT review_id, display_order FROM review_image WHERE id = ?", image);
        int beforeRetention = cleanupService.deleteExpiredObjectsThenRows().deletedRows();
        clock.advance(AttachableImage.UNATTACHED_RETENTION.plus(Duration.ofSeconds(1)));
        ReviewImageCleanupService.Result result = cleanupService.deleteExpiredObjectsThenRows();

        // then
        assertThat(detached).containsEntry("review_id", null).containsEntry("display_order", null);
        assertThat(beforeRetention).isZero();
        assertThat(result.deletedRows()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM review_image WHERE id = ?", Integer.class, image))
                .isZero();
        assertThat(storage.deletedKeys()).containsExactly(key);
    }

    @Test
    @DisplayName("정리 작업은 썸네일이 있는 이미지의 원본과 썸네일 객체를 모두 지운다")
    void cleanupDeletesOriginalAndThumbnail() {
        // given
        long image = uploadedWithThumbnail();
        String key = keyOf(image);
        String thumbnailKey = thumbnailKeyOf(image);
        clock.advance(AttachableImage.UNATTACHED_RETENTION.plus(Duration.ofSeconds(1)));

        // when
        ReviewImageCleanupService.Result result = cleanupService.deleteExpiredObjectsThenRows();

        // then
        assertThat(result.deletedRows()).isEqualTo(1);
        assertThat(result.storageFailures()).isZero();
        assertThat(storage.deletedKeys()).containsExactly(key, thumbnailKey);
    }

    @Test
    @DisplayName("정리 작업은 원본 객체 삭제가 실패해도 썸네일 객체를 지우고, 행을 남겨 다음 정리에서 다시 지우며 실패를 한 번 센다")
    void cleanupDeletesThumbnailEvenWhenOriginalDeleteFails() {
        // given
        long image = issueWithThumbnail();
        String thumbnailKey = thumbnailKeyOf(image);
        storage.failDeleteOf(keyOf(image));
        clock.advance(AttachableImage.UNATTACHED_RETENTION.plus(Duration.ofSeconds(1)));

        // when
        ReviewImageCleanupService.Result result = cleanupService.deleteExpiredObjectsThenRows();

        // then
        assertThat(result.deletedRows()).isZero();
        assertThat(result.storageFailures()).isEqualTo(1);
        assertThat(storage.deletedKeys()).containsExactly(thumbnailKey);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM review_image WHERE id = ?", Integer.class, image))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("오래됐어도 후기에 붙은 이미지는 정리 작업이 지우지 않는다")
    void cleanupKeepsAttachedImages() {
        // given
        long attached = uploaded(memberId);
        long unattached = uploaded(memberId);
        commandService.write(memberId, spotId, write(List.of(attached)));
        clock.advance(Duration.ofDays(3));

        // when
        ReviewImageCleanupService.Result result = cleanupService.deleteExpiredObjectsThenRows();

        // then
        assertThat(result.deletedRows()).isEqualTo(1);
        assertThat(storage.hasObject(keyOf(attached))).isTrue();
        assertThat(storage.deletedKeys()).doesNotContain(keyOf(attached));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM review_image WHERE id = ?", Integer.class, unattached))
                .isZero();
    }

    @Test
    @DisplayName("업로드 확인 없이 붙이면 저장소에 올라와 있어도 imageIds 오류로 거부한다")
    void attachBeforeConfirmIsRejected() {
        // given
        long imageId = uploadService
                .issue(memberId, new ImageUploadCommand("image/jpeg", SIZE, null))
                .imageId();
        storage.markUploaded(keyOf(imageId), SIZE);

        // when, then
        assertInvalid(() -> commandService.write(memberId, spotId, write(List.of(imageId))), "imageIds", UNUSABLE);
    }

    @Test
    @DisplayName("업로드 확인은 저장소에 없거나 크기가 다르거나 썸네일이 빠진 이미지을 imageId 오류로 거부하고 붙일 수 없는 채로 둔다")
    void confirmRejectsMissingOrMismatchedObjects() {
        // given
        long missing = uploadService
                .issue(memberId, new ImageUploadCommand("image/jpeg", SIZE, null))
                .imageId();
        long wrongSize = uploadService
                .issue(memberId, new ImageUploadCommand("image/jpeg", SIZE, null))
                .imageId();
        storage.markUploaded(keyOf(wrongSize), SIZE + 1);
        long missingThumbnail = issueWithThumbnail();
        storage.markUploaded(keyOf(missingThumbnail), SIZE);
        long wrongThumbnail = issueWithThumbnail();
        storage.markUploaded(keyOf(wrongThumbnail), SIZE);
        storage.markUploaded(thumbnailKeyOf(wrongThumbnail), THUMBNAIL_SIZE + 1);

        // when, then
        for (long imageId : List.of(missing, wrongSize, missingThumbnail, wrongThumbnail)) {
            assertInvalid(() -> uploadService.confirmUpload(memberId, imageId), "imageId", UNUSABLE);
            assertInvalid(() -> commandService.write(memberId, spotId, write(List.of(imageId))), "imageIds", UNUSABLE);
        }
        long complete = uploadedWithThumbnail();
        long reviewId = commandService.write(memberId, spotId, write(List.of(complete)));
        assertThat(reviewIdOf(complete)).isEqualTo(reviewId);
    }

    @Test
    @DisplayName("확인을 마친 이미지을 붙이는 요청은 저장소를 한 번도 부르지 않고, 같은 이미지을 다시 확인해도 저장소를 부르지 않는다")
    void attachAndSecondConfirmMakeNoStorageCall() {
        // given
        long imageId = uploaded(memberId);
        storage.reset();

        // when
        uploadService.confirmUpload(memberId, imageId);
        commandService.write(memberId, spotId, write(List.of(imageId)));

        // then
        assertThat(storage.sizeCheckCalls()).isZero();
    }

    @Test
    @DisplayName("다른 회원이 올린 이미지이나 없는 이미지을 확인하면 404 NOT_FOUND다")
    void confirmOthersOrMissingIsNotFound() {
        // given
        long othersImage = uploadService
                .issue(memberId, new ImageUploadCommand("image/jpeg", SIZE, null))
                .imageId();

        // when, then
        for (long imageId : List.of(othersImage, 999_999L)) {
            assertThatThrownBy(() ->
                            uploadService.confirmUpload(memberFixture.save().getId(), imageId))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.NOT_FOUND));
        }
    }

    @Test
    @DisplayName("확인할 때 저장소가 동시 호출 한도에 닿으면 IMAGE_STORAGE_UNAVAILABLE이고 이미지은 확인되지 않는다")
    void confirmStorageRejected() {
        // given
        long imageId = uploadService
                .issue(memberId, new ImageUploadCommand("image/jpeg", SIZE, null))
                .imageId();
        storage.markUploaded(keyOf(imageId), SIZE);
        storage.rejectSizeChecks();

        // when, then
        assertThatThrownBy(() -> uploadService.confirmUpload(memberId, imageId))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.IMAGE_STORAGE_UNAVAILABLE));
        assertThat(jdbc.queryForObject(
                        "SELECT upload_confirmed FROM review_image WHERE id = ?", Boolean.class, imageId))
                .isFalse();
    }

    private static SpotReviewWriteCommand write(List<Long> imageIds) {
        return new SpotReviewWriteCommand(YESTERDAY, 4, "물이 가까웠다", imageIds);
    }

    private long uploaded(long ownerId) {
        long imageId = uploadService
                .issue(ownerId, new ImageUploadCommand("image/jpeg", SIZE, null))
                .imageId();
        storage.markUploaded(keyOf(imageId), SIZE);
        uploadService.confirmUpload(ownerId, imageId);
        return imageId;
    }

    private long issueWithThumbnail() {
        return uploadService
                .issue(memberId, new ImageUploadCommand("image/jpeg", SIZE, THUMBNAIL_SIZE))
                .imageId();
    }

    private long uploadedWithThumbnail() {
        long imageId = issueWithThumbnail();
        storage.markUploaded(keyOf(imageId), SIZE);
        storage.markUploaded(thumbnailKeyOf(imageId), THUMBNAIL_SIZE);
        uploadService.confirmUpload(memberId, imageId);
        return imageId;
    }

    private String thumbnailKeyOf(long imageId) {
        return jdbc.queryForObject("SELECT thumbnail_object_key FROM review_image WHERE id = ?", String.class, imageId);
    }

    private String keyOf(long imageId) {
        return jdbc.queryForObject("SELECT object_key FROM review_image WHERE id = ?", String.class, imageId);
    }

    private Long reviewIdOf(long imageId) {
        return jdbc.queryForObject("SELECT review_id FROM review_image WHERE id = ?", Long.class, imageId);
    }

    private int imageRowCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM review_image", Integer.class);
    }

    private long saveSpot() {
        Spot spot = Spot.bakji(
                "능선 끝 평지",
                new GeoPoint(37.25, 127.25),
                ParkAreaJudgement.outside(MutableClock.DEFAULT_INSTANT),
                MutableClock.DEFAULT_INSTANT);
        return spotRepository.save(spot).getId();
    }

    private static void assertInvalid(ThrowingCallable action, String field, String reason) {
        assertThatThrownBy(action).isInstanceOfSatisfying(InvalidFieldException.class, e -> {
            assertThat(e.getField()).isEqualTo(field);
            assertThat(e.getMessage()).isEqualTo(reason);
        });
    }
}
