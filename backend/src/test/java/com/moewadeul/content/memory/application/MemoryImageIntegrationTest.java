package com.moewadeul.content.memory.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.error.InvalidFieldException;
import com.moewadeul.common.error.RateLimitedException;
import com.moewadeul.common.image.ImageView;
import com.moewadeul.common.patch.PatchField;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.TestImageStorage;
import com.moewadeul.content.image.application.ImageUploadCommand;
import com.moewadeul.content.image.domain.AttachableImage;
import com.moewadeul.content.image.domain.ImageErrorCode;
import com.moewadeul.content.image.domain.ImageUpload;
import com.moewadeul.content.memory.domain.MemoryImage;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class MemoryImageIntegrationTest {

    private static final LocalDate YESTERDAY = LocalDate.of(2026, 10, 4);
    private static final long SIZE = 1024;
    private static final long THUMBNAIL_SIZE = 64;
    private static final String UNUSABLE = "붙일 수 없는 사진이 있어요.";
    private static final String THUMBNAIL_SIZE_REASON = "썸네일 크기는 1바이트 이상 256KB 이하여야 해요.";

    @Autowired
    private MemberFixture memberFixture;

    @Autowired
    private MemoryImageUploadService uploadService;

    @Autowired
    private MemoryCommandService commandService;

    @Autowired
    private MemoryImageCleanupService cleanupService;

    @Autowired
    private TestImageStorage storage;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private long memberId;

    @BeforeEach
    void setUp() {
        memberId = memberFixture.save().getId();
    }

    @Test
    @DisplayName("업로드 URL을 발급하면 기록에 붙지 않은 행을 만들고, 객체 키는 memory/회원 ID/로 시작한다")
    void issueCreatesUnattachedRow() {
        // when
        ImageUpload upload = uploadService.issue(memberId, command("image/webp", SIZE));

        // then
        assertThat(keyOf(upload.imageId()))
                .startsWith("memory/" + memberId + "/")
                .endsWith(".webp");
        assertThat(memoryIdOf(upload.imageId())).isNull();
        assertThat(upload.headers()).containsEntry("Content-Type", "image/webp");
        assertThat(upload.thumbnailUpload()).isNull();
        assertThat(thumbnailKeyOf(upload.imageId())).isNull();
    }

    @Test
    @DisplayName("썸네일 크기를 보내면 원본과 같은 UUID에 _thumb.jpg를 붙인 키로 JPEG 썸네일 업로드 URL도 발급한다")
    void issueWithThumbnailCreatesThumbnailKey() {
        // when
        ImageUpload upload = uploadService.issue(memberId, withThumbnail("image/png", SIZE, THUMBNAIL_SIZE));

        // then
        String key = keyOf(upload.imageId());
        String thumbnailKey = thumbnailKeyOf(upload.imageId());
        assertThat(thumbnailKey).isEqualTo(key.substring(0, key.length() - ".png".length()) + "_thumb.jpg");
        assertThat(upload.thumbnailUpload().uploadUrl()).contains(thumbnailKey);
        assertThat(upload.thumbnailUpload().headers())
                .containsEntry("Content-Type", "image/jpeg")
                .containsEntry("Content-Length", String.valueOf(THUMBNAIL_SIZE));
        assertThat(jdbc.queryForObject(
                        "SELECT thumbnail_size_bytes FROM memory_image WHERE id = ?", Long.class, upload.imageId()))
                .isEqualTo(THUMBNAIL_SIZE);
    }

    @Test
    @DisplayName("썸네일 크기가 0이거나 256KB를 넘으면 thumbnailSizeBytes 필드의 INVALID_INPUT으로 거부한다")
    void issueRejectsThumbnailSize() {
        assertInvalid(
                () -> uploadService.issue(memberId, withThumbnail("image/png", SIZE, 0)),
                "thumbnailSizeBytes",
                THUMBNAIL_SIZE_REASON);
        assertInvalid(
                () -> uploadService.issue(memberId, withThumbnail("image/png", SIZE, 256L * 1024 + 1)),
                "thumbnailSizeBytes",
                THUMBNAIL_SIZE_REASON);
    }

    @Test
    @DisplayName("허용하지 않는 형식이나 5MB를 넘는 크기는 INVALID_INPUT으로 거부한다")
    void issueRejectsTypeAndSize() {
        assertInvalid(
                () -> uploadService.issue(memberId, command("image/gif", SIZE)), "contentType", "허용하지 않는 사진 형식이에요.");
        assertInvalid(
                () -> uploadService.issue(memberId, command("image/png", 5L * 1024 * 1024 + 1)),
                "sizeBytes",
                "사진 크기는 1바이트 이상 5MB 이하여야 해요.");
    }

    @Test
    @DisplayName(
            "23시간 안에 발급해 기록에 붙지 않은 사진이 30장이면 다음 발급은 429 IMAGE_UPLOAD_LIMITED이고 행을 만들지 않으며, 가장 오래된 사진이 23시간을 넘겨 붙일 수 없게 되면 다시 발급한다")
    void issueLimitsUnattachedUploads() {
        // given
        uploadService.issue(memberId, command("image/jpeg", SIZE));
        clock.advance(Duration.ofHours(1));
        for (int i = 1; i < MemoryImage.KIND.maxUnattachedPerMember(); i++) {
            uploadService.issue(memberId, command("image/jpeg", SIZE));
        }

        // when
        ThrowingCallable overLimit = () -> uploadService.issue(memberId, command("image/jpeg", SIZE));

        // then
        assertThatThrownBy(overLimit).isInstanceOfSatisfying(RateLimitedException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(ImageErrorCode.IMAGE_UPLOAD_LIMITED);
            assertThat(e.getErrorCode().httpStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
            assertThat(e.retryAfter()).isEqualTo(Duration.ofHours(22));
        });
        assertThat(imageRowCount()).isEqualTo(MemoryImage.KIND.maxUnattachedPerMember());
        clock.advance(Duration.ofHours(22));
        uploadService.issue(memberId, command("image/jpeg", SIZE));
        assertThat(imageRowCount()).isEqualTo(MemoryImage.KIND.maxUnattachedPerMember() + 1);
    }

    @Test
    @DisplayName("기록에 붙인 사진과 다른 회원의 사진은 발급 상한에 세지 않는다")
    void issueLimitCountsOnlyOwnUnattachedUploads() {
        // given
        List<Long> attached = uploadedImages(MemoryImage.MAX_PER_MEMORY);
        uploadedImages(MemoryImage.KIND.maxUnattachedPerMember() - MemoryImage.MAX_PER_MEMORY);
        createMemory(memberId, write(attached));
        long otherMemberId = memberFixture.save().getId();
        for (int i = 0; i < MemoryImage.KIND.maxUnattachedPerMember(); i++) {
            uploadService.issue(otherMemberId, command("image/jpeg", SIZE));
        }

        // when
        ImageUpload upload = uploadService.issue(memberId, command("image/jpeg", SIZE));

        // then
        assertThat(memoryIdOf(upload.imageId())).isNull();
    }

    @Test
    @DisplayName("사진 10장은 붙이고, 11장, 같은 ID 두 번, 저장소에 없는 사진, 다른 기록에 붙은 사진은 imageIds 오류로 거부한다")
    void attachRules() {
        // given
        List<Long> ten = uploadedImages(10);
        List<Long> eleven = uploadedImages(11);
        long mine = uploaded(memberId);
        long notUploaded =
                uploadService.issue(memberId, command("image/png", SIZE)).imageId();
        long attached = uploaded(memberId);
        createMemory(memberId, write(List.of(attached)));

        // when
        long memoryId = createMemory(memberId, write(ten));

        // then
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM memory_image WHERE memory_id = ?", Integer.class, memoryId))
                .isEqualTo(10);
        assertInvalid(() -> createMemory(memberId, write(eleven)), "imageIds", "사진은 10장까지 붙일 수 있어요.");
        assertInvalid(() -> createMemory(memberId, write(List.of(mine, mine))), "imageIds", "같은 사진을 두 번 붙일 수 없어요.");
        assertInvalid(() -> createMemory(memberId, write(List.of(notUploaded))), "imageIds", UNUSABLE);
        assertInvalid(() -> createMemory(memberId, write(List.of(attached))), "imageIds", UNUSABLE);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM memory", Integer.class))
                .isEqualTo(2);
    }

    @Test
    @DisplayName("다른 회원의 사진과 빈 사진 ID는 붙일 수 없는 사진으로 거부하고, 수정에서 imageIds를 null로 보내면 빈 배열을 보내라고 안내한다")
    void reviseRejectsOthersImagesAndNullIds() {
        // given
        long others = uploaded(memberFixture.save().getId());
        long mine = uploaded(memberId);
        long memoryId = createMemory(memberId, write(List.of()));

        // when, then
        assertInvalid(
                () -> commandService.revise(memberId, memoryId, imagesOnly(List.of(others))), "imageIds", UNUSABLE);
        assertInvalid(
                () -> commandService.revise(memberId, memoryId, imagesOnly(Arrays.asList(mine, null))),
                "imageIds",
                UNUSABLE);
        assertInvalid(
                () -> commandService.revise(memberId, memoryId, imagesOnly(Arrays.asList(null, null))),
                "imageIds",
                UNUSABLE);
        assertInvalid(
                () -> commandService.revise(memberId, memoryId, imagesOnly(null)),
                "imageIds",
                "imageIds는 비울 수 없어요. 사진을 모두 떼려면 빈 배열을 보내 주세요.");
        assertThat(memoryIdOf(others)).isNull();
        assertThat(memoryIdOf(mine)).isNull();
    }

    @Test
    @DisplayName("수정에서 imageIds를 보내면 목록을 통째로 바꾸고 빠진 사진은 떨어지며, 보내지 않으면 그대로 둔다")
    void reviseReplacesOrKeepsImages() {
        // given
        long kept = uploaded(memberId);
        long removed = uploaded(memberId);
        long added = uploaded(memberId);
        long memoryId = createMemory(memberId, write(List.of(kept, removed)));

        // when
        MemoryView replaced = commandService.revise(memberId, memoryId, imagesOnly(List.of(added, kept)));
        MemoryView untouched = commandService.revise(memberId, memoryId, nightsOnly(2));
        MemoryView cleared = commandService.revise(memberId, memoryId, imagesOnly(List.of()));

        // then
        assertThat(replaced.images()).extracting(ImageView::imageId).containsExactly(added, kept);
        assertThat(memoryIdOf(removed)).isNull();
        assertThat(untouched.images()).extracting(ImageView::imageId).containsExactly(added, kept);
        assertThat(untouched.nights()).isEqualTo(2);
        assertThat(cleared.images()).isEmpty();
        assertThat(memoryIdOf(kept)).isNull();
    }

    @Test
    @DisplayName("기록을 지우면 사진은 떨어지고, 24시간이 지나면 정리 작업이 행과 저장소 객체를 지운다")
    void deletedMemoryImagesAreCleanedUp() {
        // given
        long image = uploaded(memberId);
        long memoryId = createMemory(memberId, write(List.of(image)));
        String key = keyOf(image);

        // when
        commandService.delete(memberId, memoryId);
        int beforeRetention = cleanupService.deleteExpiredObjectsThenRows().deletedRows();
        clock.advance(AttachableImage.UNATTACHED_RETENTION.plus(Duration.ofSeconds(1)));
        MemoryImageCleanupService.Result result = cleanupService.deleteExpiredObjectsThenRows();

        // then
        assertThat(beforeRetention).isZero();
        assertThat(result.deletedRows()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM memory_image WHERE id = ?", Integer.class, image))
                .isZero();
        assertThat(storage.deletedKeys()).containsExactly(key);
    }

    @Test
    @DisplayName("사진을 붙인 기록들을 지워 떨어진 사진이 30장이어도 다음 업로드 URL 발급은 막히지 않는다")
    void detachedImagesDoNotCountTowardUploadLimit() {
        // given
        int perMemory = MemoryImage.KIND.maxPerParent();
        int memories = MemoryImage.KIND.maxUnattachedPerMember() / perMemory;
        for (int i = 0; i < memories; i++) {
            long memoryId = createMemory(memberId, write(uploadedImages(perMemory)));
            commandService.delete(memberId, memoryId);
        }

        // when & then
        assertThatCode(() -> uploadService.issue(memberId, command("image/jpeg", SIZE)))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("정리 작업은 썸네일이 있는 사진의 원본과 썸네일 객체를 모두 지운다")
    void cleanupDeletesOriginalAndThumbnail() {
        // given
        long image = issueWithThumbnail();
        String key = keyOf(image);
        String thumbnailKey = thumbnailKeyOf(image);
        storage.markUploaded(key, SIZE);
        storage.markUploaded(thumbnailKey, THUMBNAIL_SIZE);
        clock.advance(AttachableImage.UNATTACHED_RETENTION.plus(Duration.ofSeconds(1)));

        // when
        MemoryImageCleanupService.Result result = cleanupService.deleteExpiredObjectsThenRows();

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
        String key = keyOf(image);
        String thumbnailKey = thumbnailKeyOf(image);
        storage.failDeleteOf(key);
        clock.advance(AttachableImage.UNATTACHED_RETENTION.plus(Duration.ofSeconds(1)));

        // when
        MemoryImageCleanupService.Result result = cleanupService.deleteExpiredObjectsThenRows();

        // then
        assertThat(result.deletedRows()).isZero();
        assertThat(result.storageFailures()).isEqualTo(1);
        assertThat(storage.deletedKeys()).containsExactly(thumbnailKey);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM memory_image WHERE id = ?", Integer.class, image))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("오래됐어도 기록에 붙은 사진은 정리 작업이 지우지 않는다")
    void cleanupKeepsAttachedImages() {
        // given
        long attached = uploaded(memberId);
        long unattached = uploaded(memberId);
        createMemory(memberId, write(List.of(attached)));
        clock.advance(Duration.ofDays(3));

        // when
        MemoryImageCleanupService.Result result = cleanupService.deleteExpiredObjectsThenRows();

        // then
        assertThat(result.deletedRows()).isEqualTo(1);
        assertThat(storage.hasObject(keyOf(attached))).isTrue();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM memory_image WHERE id = ?", Integer.class, unattached))
                .isZero();
    }

    @Test
    @DisplayName("저장소 삭제가 계속 실패하는 사진이 한 묶음을 채워도 정리 작업은 건너뛰고 뒤의 사진까지 지운다")
    void cleanupSkipsPastPersistentlyFailingBatch() {
        // given
        long template = uploaded(memberId);
        List<String> failingKeys = new ArrayList<>(List.of(keyOf(template)));
        while (failingKeys.size() < MemoryImageCleanupService.BATCH_SIZE) {
            failingKeys.add(keyOf(insertUnattachedLike(template)));
        }
        failingKeys.forEach(storage::failDeleteOf);
        long behind = insertUnattachedLike(template);
        clock.advance(AttachableImage.UNATTACHED_RETENTION.plus(Duration.ofSeconds(1)));

        // when
        MemoryImageCleanupService.Result result = cleanupService.deleteExpiredObjectsThenRows();

        // then
        assertThat(result.deletedRows()).isEqualTo(1);
        assertThat(result.storageFailures()).isEqualTo(failingKeys.size());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM memory_image WHERE id = ?", Integer.class, behind))
                .isZero();
        assertThat(imageRowCount()).isEqualTo(failingKeys.size());
    }

    @Test
    @DisplayName("붙지 않은 채 정리 작업이 지울 때가 가까운 사진은 새 기록에 붙이지 못한다")
    void attachRejectsImageNearCleanup() {
        // given
        long image = uploaded(memberId);
        clock.advance(AttachableImage.UNATTACHED_RETENTION.minus(Duration.ofMinutes(30)));

        // when, then
        assertInvalid(() -> createMemory(memberId, write(List.of(image))), "imageIds", UNUSABLE);
        assertThat(memoryIdOf(image)).isNull();
    }

    @Test
    @DisplayName("이미 붙어 있는 사진은 오래돼도 같은 기록을 고칠 때 그대로 둘 수 있다")
    void attachedImageStaysOnReviseWhenOld() {
        // given
        long kept = uploaded(memberId);
        long memoryId = createMemory(memberId, write(List.of(kept)));
        clock.advance(Duration.ofDays(3));
        long added = uploaded(memberId);

        // when
        MemoryView revised = commandService.revise(memberId, memoryId, imagesOnly(List.of(added, kept)));

        // then
        assertThat(revised.images()).extracting(ImageView::imageId).containsExactly(added, kept);
    }

    private long insertUnattachedLike(long templateId) {
        jdbc.update(
                "INSERT INTO memory_image (member_id, object_key, content_type, size_bytes, created_at) "
                        + "SELECT member_id, CONCAT('memory/', member_id, '/', UUID(), '.jpg'), content_type, size_bytes, created_at "
                        + "FROM memory_image WHERE id = ?",
                templateId);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private static ImageUploadCommand command(String contentType, long sizeBytes) {
        return new ImageUploadCommand(contentType, sizeBytes, null);
    }

    @Test
    @DisplayName("업로드 확인 없이 붙이면 저장소에 올라와 있어도 imageIds 오류로 거부한다")
    void attachBeforeConfirmIsRejected() {
        // given
        long imageId =
                uploadService.issue(memberId, command("image/jpeg", SIZE)).imageId();
        storage.markUploaded(keyOf(imageId), SIZE);

        // when, then
        assertInvalid(() -> createMemory(memberId, write(List.of(imageId))), "imageIds", UNUSABLE);
    }

    @Test
    @DisplayName("업로드 확인은 저장소에 없거나 크기가 다르거나 썸네일이 빠진 사진을 imageId 오류로 거부하고 붙일 수 없는 채로 둔다")
    void confirmRejectsMissingOrMismatchedObjects() {
        // given
        long missing =
                uploadService.issue(memberId, command("image/jpeg", SIZE)).imageId();
        long wrongSize =
                uploadService.issue(memberId, command("image/jpeg", SIZE)).imageId();
        storage.markUploaded(keyOf(wrongSize), SIZE + 1);
        long missingThumbnail = issueWithThumbnail();
        storage.markUploaded(keyOf(missingThumbnail), SIZE);
        long wrongThumbnail = issueWithThumbnail();
        storage.markUploaded(keyOf(wrongThumbnail), SIZE);
        storage.markUploaded(thumbnailKeyOf(wrongThumbnail), THUMBNAIL_SIZE + 1);

        // when, then
        for (long imageId : List.of(missing, wrongSize, missingThumbnail, wrongThumbnail)) {
            assertInvalid(() -> uploadService.confirmUpload(memberId, imageId), "imageId", UNUSABLE);
            assertInvalid(() -> createMemory(memberId, write(List.of(imageId))), "imageIds", UNUSABLE);
        }
        long complete = uploadedWithThumbnail();
        long memoryId = createMemory(memberId, write(List.of(complete)));
        assertThat(memoryIdOf(complete)).isEqualTo(memoryId);
    }

    @Test
    @DisplayName("확인을 마친 사진을 붙이는 요청은 저장소를 한 번도 부르지 않고, 같은 사진을 다시 확인해도 저장소를 부르지 않는다")
    void attachAndSecondConfirmMakeNoStorageCall() {
        // given
        long imageId = uploaded(memberId);
        storage.reset();

        // when
        uploadService.confirmUpload(memberId, imageId);
        createMemory(memberId, write(List.of(imageId)));

        // then
        assertThat(storage.sizeCheckCalls()).isZero();
    }

    @Test
    @DisplayName("다른 회원이 올린 사진이나 없는 사진을 확인하면 404 NOT_FOUND다")
    void confirmOthersOrMissingIsNotFound() {
        // given
        long othersImage =
                uploadService.issue(memberId, command("image/jpeg", SIZE)).imageId();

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
    @DisplayName("확인할 때 저장소가 동시 호출 한도에 닿으면 IMAGE_STORAGE_UNAVAILABLE이고 사진은 확인되지 않는다")
    void confirmStorageRejected() {
        // given
        long imageId =
                uploadService.issue(memberId, command("image/jpeg", SIZE)).imageId();
        storage.markUploaded(keyOf(imageId), SIZE);
        storage.rejectSizeChecks();

        // when, then
        assertThatThrownBy(() -> uploadService.confirmUpload(memberId, imageId))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.IMAGE_STORAGE_UNAVAILABLE));
        assertThat(jdbc.queryForObject(
                        "SELECT upload_confirmed FROM memory_image WHERE id = ?", Boolean.class, imageId))
                .isFalse();
    }

    private static ImageUploadCommand withThumbnail(String contentType, long sizeBytes, long thumbnailSizeBytes) {
        return new ImageUploadCommand(contentType, sizeBytes, thumbnailSizeBytes);
    }

    private long issueWithThumbnail() {
        return uploadService
                .issue(memberId, withThumbnail("image/jpeg", SIZE, THUMBNAIL_SIZE))
                .imageId();
    }

    private long uploadedWithThumbnail() {
        long imageId = issueWithThumbnail();
        storage.markUploaded(keyOf(imageId), SIZE);
        storage.markUploaded(thumbnailKeyOf(imageId), THUMBNAIL_SIZE);
        uploadService.confirmUpload(memberId, imageId);
        return imageId;
    }

    private long createMemory(long memberId, MemoryWriteCommand command) {
        commandService.precheckWrite(memberId, command);
        return commandService.write(memberId, command);
    }

    private static MemoryWriteCommand write(List<Long> imageIds) {
        return new MemoryWriteCommand(null, 37.25, 127.25, YESTERDAY, 1, "물가 옆 평지", null, imageIds);
    }

    private static MemoryReviseCommand imagesOnly(List<Long> imageIds) {
        return revise(PatchField.absent(), PatchField.of(imageIds));
    }

    private static MemoryReviseCommand nightsOnly(int nights) {
        return revise(PatchField.of(nights), PatchField.absent());
    }

    private static MemoryReviseCommand revise(PatchField<Integer> nights, PatchField<List<Long>> imageIds) {
        return new MemoryReviseCommand(
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent(),
                nights,
                PatchField.absent(),
                PatchField.absent(),
                imageIds);
    }

    private List<Long> uploadedImages(int count) {
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ids.add(uploaded(memberId));
        }
        return ids;
    }

    private long uploaded(long ownerId) {
        long imageId = uploadService.issue(ownerId, command("image/jpeg", SIZE)).imageId();
        storage.markUploaded(keyOf(imageId), SIZE);
        uploadService.confirmUpload(ownerId, imageId);
        return imageId;
    }

    private String keyOf(long imageId) {
        return jdbc.queryForObject("SELECT object_key FROM memory_image WHERE id = ?", String.class, imageId);
    }

    private String thumbnailKeyOf(long imageId) {
        return jdbc.queryForObject("SELECT thumbnail_object_key FROM memory_image WHERE id = ?", String.class, imageId);
    }

    private Long memoryIdOf(long imageId) {
        return jdbc.queryForObject("SELECT memory_id FROM memory_image WHERE id = ?", Long.class, imageId);
    }

    private int imageRowCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM memory_image", Integer.class);
    }

    private static void assertInvalid(ThrowingCallable action, String field, String reason) {
        assertThatThrownBy(action).isInstanceOfSatisfying(InvalidFieldException.class, e -> {
            assertThat(e.getField()).isEqualTo(field);
            assertThat(e.getMessage()).isEqualTo(reason);
        });
    }
}
